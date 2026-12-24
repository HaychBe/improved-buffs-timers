/*
 * Copyright (c) 2016-2017, Adam <Adam@sigterm.info>
 * Copyright (c) 2026, Hayche
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.improvedbuffstimers.effect;

import com.google.common.collect.ImmutableSet;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.gameval.SpriteID;

/**
 * Tracks boosted and drained stats and the time until they next move back toward their base
 * level. The timing rules are adapted from RuneLite's Boosts Information plugin.
 * Must only be used on the client thread.
 */
public class BoostTracker
{
	public enum Shown
	{
		NONE,
		COMBAT,
		NON_COMBAT,
		BOTH
	}

	public static final String NEXT_DRAIN_ID = "BOOST_NEXT_DRAIN";
	public static final String NEXT_RESTORE_ID = "BOOST_NEXT_RESTORE";

	static final Color DRAINED = new Color(238, 51, 51);
	static final Color BOOSTED = Color.GREEN;

	/** The game's stats icon, with which way the stats are about to move. */
	private static final IconRef NEXT_DRAIN_ICON = IconRef.sprite(SpriteID.SideIcons._1, IconRef.Sign.MINUS);
	private static final IconRef NEXT_RESTORE_ICON = IconRef.sprite(SpriteID.SideIcons._1, IconRef.Sign.PLUS);

	private static final Set<Skill> COMBAT_SKILLS = ImmutableSet.of(
		Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC);

	private static final Set<Skill> NON_COMBAT_SKILLS = ImmutableSet.of(
		Skill.MINING, Skill.AGILITY, Skill.SMITHING, Skill.HERBLORE, Skill.FISHING, Skill.THIEVING,
		Skill.COOKING, Skill.CRAFTING, Skill.FIREMAKING, Skill.FLETCHING, Skill.WOODCUTTING, Skill.RUNECRAFT,
		Skill.SLAYER, Skill.FARMING, Skill.CONSTRUCTION, Skill.HUNTER, Skill.SAILING);

	private static final Skill[] SKILLS = Skill.values();

	private final Client client;

	private Shown shown = Shown.BOTH;
	private boolean showNextChange = true;

	private final int[] lastSkillLevels = new int[SKILLS.length];
	private boolean anyBoosted;
	private boolean anyDrained;
	private int lastChangeDown = -1;
	private int lastChangeUp = -1;
	private boolean preserveBeenActive;
	private long lastTickMillis = System.currentTimeMillis();

	private volatile List<ActiveEffect> active = Collections.emptyList();

	public BoostTracker(Client client)
	{
		this.client = client;
		Arrays.fill(lastSkillLevels, -1);
	}

	static String boostId(Skill skill)
	{
		return "BOOST_" + skill.name();
	}

	/** Every boost entry that can appear, for listing in the side panel. */
	static List<CatalogEntry> catalog()
	{
		final List<CatalogEntry> list = new ArrayList<>();
		for (Skill skill : SKILLS)
		{
			if (COMBAT_SKILLS.contains(skill) || NON_COMBAT_SKILLS.contains(skill))
			{
				list.add(new CatalogEntry(boostId(skill), skill.getName(), EffectCategory.BOOST, IconRef.skill(skill)));
			}
		}
		list.add(new CatalogEntry(NEXT_DRAIN_ID, "Next drain", EffectCategory.BOOST, NEXT_DRAIN_ICON));
		list.add(new CatalogEntry(NEXT_RESTORE_ID, "Next restore", EffectCategory.BOOST, NEXT_RESTORE_ICON));
		return list;
	}

	public List<ActiveEffect> getActive()
	{
		return active;
	}

	public void configure(Shown shown, boolean showNextChange)
	{
		this.shown = shown;
		this.showNextChange = showNextChange;
	}

	public void reset()
	{
		Arrays.fill(lastSkillLevels, -1);
		resetTimers();
		active = Collections.emptyList();
	}

	/** After a world hop or logout the game's drain timers are in an unknown state. */
	public void resetTimers()
	{
		lastChangeDown = -1;
		lastChangeUp = -1;
		preserveBeenActive = false;
	}

	public void onStatChanged(Skill skill)
	{
		if (!COMBAT_SKILLS.contains(skill) && !NON_COMBAT_SKILLS.contains(skill))
		{
			return;
		}

		final int idx = skill.ordinal();
		final int last = lastSkillLevels[idx];
		final int cur = client.getBoostedSkillLevel(skill);

		if (cur == last - 1)
		{
			// A boosted stat dropped by one: the drain cycle just ticked.
			lastChangeDown = client.getTickCount();
		}
		if (cur == last + 1)
		{
			// A drained stat rose by one: the restore cycle just ticked.
			lastChangeUp = client.getTickCount();
		}

		lastSkillLevels[idx] = cur;
		refresh();
	}

	public void onGameTick()
	{
		lastTickMillis = System.currentTimeMillis();
		refresh();
	}

	/** Re-reads the player's stats and rebuilds the list of things to show. */
	public void refresh()
	{
		final List<ActiveEffect> list = new ArrayList<>();
		anyBoosted = false;
		anyDrained = false;

		for (Skill skill : SKILLS)
		{
			if (!isShown(skill))
			{
				continue;
			}

			final int boost = client.getBoostedSkillLevel(skill) - client.getRealSkillLevel(skill);
			if (boost == 0)
			{
				continue;
			}

			anyBoosted |= boost > 0;
			anyDrained |= boost < 0;
			list.add(new ActiveEffect(boostId(skill), skill.getName(), EffectCategory.BOOST, IconRef.skill(skill),
				0, 0, boost > 0 ? "+" + boost : Integer.toString(boost), boost > 0 ? BOOSTED : DRAINED));
		}

		if (showNextChange)
		{
			final int down = changeDownTicks();
			if (down > 0)
			{
				list.add(countdown(NEXT_DRAIN_ID, "Next drain", NEXT_DRAIN_ICON, down, Math.max(down, 100)));
			}
			else
			{
				lastChangeDown = -1;
			}

			final int up = changeUpTicks();
			if (up > 0)
			{
				list.add(countdown(NEXT_RESTORE_ID, "Next restore", NEXT_RESTORE_ICON, up, 100));
			}
			else
			{
				lastChangeUp = -1;
			}
		}

		active = Collections.unmodifiableList(list);
	}

	private ActiveEffect countdown(String id, String name, IconRef icon, int ticks, int totalTicks)
	{
		return new ActiveEffect(id, name, EffectCategory.BOOST, icon,
			lastTickMillis + ticks * EffectTracker.TICK_MILLIS, totalTicks * EffectTracker.TICK_MILLIS, null, null);
	}

	private boolean isShown(Skill skill)
	{
		switch (shown)
		{
			case COMBAT:
				return COMBAT_SKILLS.contains(skill);
			case NON_COMBAT:
				return NON_COMBAT_SKILLS.contains(skill);
			case BOTH:
				return COMBAT_SKILLS.contains(skill) || NON_COMBAT_SKILLS.contains(skill);
			default:
				return false;
		}
	}

	/**
	 * Ticks until boosted stats next drop by one, or -1 when unknown or nothing is boosted.
	 * A boost normally drops every 100 ticks. Preserve stretches that to 150 ticks, as long as
	 * the prayer is on during the later part of the cycle.
	 */
	private int changeDownTicks()
	{
		if (lastChangeDown == -1 || !anyBoosted)
		{
			return -1;
		}

		final int ticksSinceChange = client.getTickCount() - lastChangeDown;
		final boolean preserveActive = client.isPrayerActive(Prayer.PRESERVE);

		if ((preserveActive && (ticksSinceChange < 75 || preserveBeenActive)) || ticksSinceChange > 125)
		{
			preserveBeenActive = true;
			return 150 - ticksSinceChange;
		}

		preserveBeenActive = false;
		return ticksSinceChange > 100 ? 125 - ticksSinceChange : 100 - ticksSinceChange;
	}

	/** Ticks until drained stats next rise by one (always a 100 tick cycle), or -1. */
	private int changeUpTicks()
	{
		if (lastChangeUp == -1 || !anyDrained)
		{
			return -1;
		}
		return 100 - (client.getTickCount() - lastChangeUp);
	}
}
