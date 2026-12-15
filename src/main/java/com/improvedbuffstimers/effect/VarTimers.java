/*
 * Copyright (c) 2017, Seth <Sethtroll3@gmail.com>
 * Copyright (c) 2018, Jordan Atwood <jordan.atwood423@gmail.com>
 * Copyright (c) 2019, winterdaze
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

import static com.improvedbuffstimers.effect.EffectType.*;
import java.time.Duration;
import java.time.Instant;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Turns game variable changes into timers. The detection rules are adapted from
 * RuneLite's Timers &amp; Buffs plugin. Must only be used on the client thread.
 */
public class VarTimers
{
	private static final int NONE = -1;

	private static final int VENOM_VALUE_CUTOFF = -38; // Antivenom < -38 <= Antipoison < 0
	private static final int POISON_TICK_LENGTH = 30;
	private static final int OVERLOAD_TICK_LENGTH = 25;
	private static final int ANTIFIRE_TICK_LENGTH = 30;
	private static final int SUPERANTIFIRE_TICK_LENGTH = 20;

	/** Variables read back when the plugin starts mid-session. Single potions come before their combined versions. */
	private static final int[] REPLAY_VARBITS = {
		VarbitID.VENGEANCE_REBOUND,
		VarbitID.NZONE_OVERLOAD_POTION_EFFECTS,
		VarbitID.RAIDS_OVERLOAD_TIMER,
		VarbitID.DEADMAN_OVERLOAD_POTION_EFFECTS,
		VarbitID.TELEBLOCK_CYCLES,
		VarbitID.IMBUED_HEART_TIMER,
		VarbitID.STAMINA_DURATION,
		VarbitID.ANTIFIRE_POTION,
		VarbitID.SUPER_ANTIFIRE_POTION,
		VarbitID.MAGIC_IMBUE_ACTIVE,
		VarbitID.DIVINEATTACK_POTION_TIME,
		VarbitID.DIVINESTRENGTH_POTION_TIME,
		VarbitID.DIVINEDEFENCE_POTION_TIME,
		VarbitID.DIVINERANGE_POTION_TIME,
		VarbitID.DIVINEMAGIC_POTION_TIME,
		VarbitID.DIVINECOMBAT_POTION_TIME,
		VarbitID.DIVINEBASTION_POTION_TIME,
		VarbitID.DIVINEBATTLEMAGE_POTION_TIME,
		VarbitID.MOONLIGHT_POTION_TIME,
	};

	private static final int[] REPLAY_VARPS = {
		VarPlayerID.POISON,
		VarPlayerID.MAGEARENA_CHARGE,
	};

	private final Client client;
	private final EffectTracker tracker;

	private int nextPoisonTick;
	private int nextOverloadRefreshTick;
	private int nextAntifireTick;
	private int nextSuperAntifireTick;

	public VarTimers(Client client, EffectTracker tracker)
	{
		this.client = client;
		this.tracker = tracker;
	}

	public void reset()
	{
		nextPoisonTick = 0;
		nextOverloadRefreshTick = 0;
		nextAntifireTick = 0;
		nextSuperAntifireTick = 0;
	}

	/**
	 * Picks up effects that were already running when the plugin started. Times for potions that
	 * the game counts in steps (antifire, antipoison, overload) can read up to one step long until
	 * the game next updates them.
	 */
	public void readCurrentState()
	{
		for (int varbit : REPLAY_VARBITS)
		{
			final int value = client.getVarbitValue(varbit);
			if (value != 0)
			{
				onVarChanged(varbit, NONE, value);
			}
		}
		for (int varp : REPLAY_VARPS)
		{
			final int value = client.getVarpValue(varp);
			if (value != 0)
			{
				onVarChanged(NONE, varp, value);
			}
		}
		checkTeleports();
	}

	public void checkTeleports()
	{
		checkTeleport(VarPlayerID.AIDE_TELE_TIMER, HOME_TELEPORT);
		checkTeleport(VarPlayerID.SLUG2_REGIONUID, MINIGAME_TELEPORT);
	}

	/**
	 * Handles one changed variable.
	 *
	 * @param varbitId the varbit that changed, or -1
	 * @param varpId   the varp that changed, or -1
	 * @param value    its new value
	 */
	public void onVarChanged(int varbitId, int varpId, int value)
	{
		if (varbitId != NONE)
		{
			onVarbit(varbitId, value);
			onDivineVarbit(varbitId, value);
		}
		if (varpId != NONE)
		{
			onVarp(varpId, value);
		}
	}

	private void onVarp(int varpId, int value)
	{
		final int tickCount = client.getTickCount();

		switch (varpId)
		{
			case VarPlayerID.POISON:
				if (value == 0)
				{
					nextPoisonTick = -1;
				}
				else if (nextPoisonTick - tickCount <= 0)
				{
					nextPoisonTick = tickCount + POISON_TICK_LENGTH;
				}

				tracker.updateVar(ANTIPOISON, value,
					i -> i >= 0 || i < VENOM_VALUE_CUTOFF,
					i -> nextPoisonTick - tickCount + Math.abs((i + 1) * POISON_TICK_LENGTH));
				tracker.updateVar(ANTIVENOM, value,
					i -> i >= VENOM_VALUE_CUTOFF,
					i -> nextPoisonTick - tickCount + Math.abs((i + 1 - VENOM_VALUE_CUTOFF) * POISON_TICK_LENGTH));
				break;
			case VarPlayerID.MAGEARENA_CHARGE:
				tracker.updateVar(CHARGE, value, i -> i * 2);
				break;
			case VarPlayerID.AIDE_TELE_TIMER:
				checkTeleport(VarPlayerID.AIDE_TELE_TIMER, HOME_TELEPORT);
				break;
			case VarPlayerID.SLUG2_REGIONUID:
				checkTeleport(VarPlayerID.SLUG2_REGIONUID, MINIGAME_TELEPORT);
				break;
		}
	}

	private void onVarbit(int varbitId, int value)
	{
		final int tickCount = client.getTickCount();

		switch (varbitId)
		{
			case VarbitID.RAIDS_CLIENT_INDUNGEON:
				tracker.remove(OVERLOAD_RAID);
				break;
			case VarbitID.VENGEANCE_TIMELIMIT:
				if (value == 1)
				{
					tracker.start(VENGEANCE);
				}
				else
				{
					tracker.remove(VENGEANCE);
				}
				break;
			case VarbitID.VENGEANCE_REBOUND:
				tracker.setOn(VENGEANCE_ACTIVE, value != 0);
				break;
			case VarbitID.NZONE_OVERLOAD_POTION_EFFECTS:
			case VarbitID.RAIDS_OVERLOAD_TIMER:
			case VarbitID.DEADMAN_OVERLOAD_POTION_EFFECTS:
			{
				if (value <= 0)
				{
					nextOverloadRefreshTick = -1;
				}
				else if (nextOverloadRefreshTick - tickCount <= 0)
				{
					nextOverloadRefreshTick = tickCount + OVERLOAD_TICK_LENGTH;
				}

				final EffectType overload;
				if (varbitId == VarbitID.DEADMAN_OVERLOAD_POTION_EFFECTS)
				{
					overload = BLIGHTED_OVERLOAD;
				}
				else
				{
					overload = client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1 ? OVERLOAD_RAID : OVERLOAD;
				}

				tracker.updateVar(overload, value, i -> nextOverloadRefreshTick - tickCount + (i - 1) * OVERLOAD_TICK_LENGTH);
				break;
			}
			case VarbitID.TELEBLOCK_CYCLES:
				tracker.updateVar(TELEBLOCK, value - 100, i -> i <= 0, IntUnaryOperator.identity());
				break;
			case VarbitID.IMBUED_HEART_TIMER:
				tracker.updateVar(IMBUEDHEART, value, i -> i * 10);
				break;
			case VarbitID.STAMINA_ACTIVE:
			case VarbitID.STAMINA_DURATION:
				// Both are read, matching the game's own buff bar script.
				if (client.getVarbitValue(VarbitID.STAMINA_ACTIVE) == 1)
				{
					tracker.updateVar(STAMINA, client.getVarbitValue(VarbitID.STAMINA_DURATION), i -> i * 10);
				}
				break;
			case VarbitID.ANTIFIRE_POTION:
				if (value == 0)
				{
					nextAntifireTick = -1;
				}
				else if (nextAntifireTick - tickCount <= 0)
				{
					nextAntifireTick = tickCount + ANTIFIRE_TICK_LENGTH;
				}

				tracker.updateVar(ANTIFIRE, value, i -> nextAntifireTick - tickCount + (i - 1) * ANTIFIRE_TICK_LENGTH);
				break;
			case VarbitID.SUPER_ANTIFIRE_POTION:
				if (value == 0)
				{
					nextSuperAntifireTick = -1;
				}
				else if (nextSuperAntifireTick - tickCount <= 0)
				{
					nextSuperAntifireTick = tickCount + SUPERANTIFIRE_TICK_LENGTH;
				}

				tracker.updateVar(SUPERANTIFIRE, value, i -> nextSuperAntifireTick - tickCount + (i - 1) * SUPERANTIFIRE_TICK_LENGTH);
				break;
			case VarbitID.MAGIC_IMBUE_ACTIVE:
				tracker.updateVar(MAGICIMBUE, value, i -> i * 10);
				break;
		}
	}

	/**
	 * Divine potions. A combined potion (combat, bastion, battlemage) also sets the single-stat
	 * variables, so the single timers are hidden while the combined one covers them.
	 */
	private void onDivineVarbit(int varbitId, int value)
	{
		switch (varbitId)
		{
			case VarbitID.DIVINEATTACK_POTION_TIME:
				if (client.getVarbitValue(VarbitID.DIVINECOMBAT_POTION_TIME) > value)
				{
					return;
				}
				tracker.updateVar(DIVINE_SUPER_ATTACK, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINESTRENGTH_POTION_TIME:
				if (client.getVarbitValue(VarbitID.DIVINECOMBAT_POTION_TIME) > value)
				{
					return;
				}
				tracker.updateVar(DIVINE_SUPER_STRENGTH, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINEDEFENCE_POTION_TIME:
				if (client.getVarbitValue(VarbitID.DIVINECOMBAT_POTION_TIME) > value
					|| client.getVarbitValue(VarbitID.DIVINEBASTION_POTION_TIME) > value
					|| client.getVarbitValue(VarbitID.DIVINEBATTLEMAGE_POTION_TIME) > value
					// Drinking moonlight while it is already active can leave this variable one tick
					// ahead of the moonlight one.
					|| client.getVarbitValue(VarbitID.MOONLIGHT_POTION_TIME) >= value)
				{
					return;
				}
				if (client.getVarbitValue(VarbitID.MOONLIGHT_POTION_TIME) < value)
				{
					tracker.remove(MOONLIGHT_POTION);
				}
				tracker.updateVar(DIVINE_SUPER_DEFENCE, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINERANGE_POTION_TIME:
				if (client.getVarbitValue(VarbitID.DIVINEBASTION_POTION_TIME) > value)
				{
					return;
				}
				tracker.updateVar(DIVINE_RANGING, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINEMAGIC_POTION_TIME:
				if (client.getVarbitValue(VarbitID.DIVINEBATTLEMAGE_POTION_TIME) > value)
				{
					return;
				}
				tracker.updateVar(DIVINE_MAGIC, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINECOMBAT_POTION_TIME:
				removeIfSame(VarbitID.DIVINEATTACK_POTION_TIME, value, DIVINE_SUPER_ATTACK);
				removeIfSame(VarbitID.DIVINESTRENGTH_POTION_TIME, value, DIVINE_SUPER_STRENGTH);
				removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, DIVINE_SUPER_DEFENCE);
				tracker.updateVar(DIVINE_SUPER_COMBAT, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINEBASTION_POTION_TIME:
				removeIfSame(VarbitID.DIVINERANGE_POTION_TIME, value, DIVINE_RANGING);
				removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, DIVINE_SUPER_DEFENCE);
				tracker.updateVar(DIVINE_BASTION, value, IntUnaryOperator.identity());
				break;
			case VarbitID.DIVINEBATTLEMAGE_POTION_TIME:
				removeIfSame(VarbitID.DIVINEMAGIC_POTION_TIME, value, DIVINE_MAGIC);
				removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, DIVINE_SUPER_DEFENCE);
				tracker.updateVar(DIVINE_BATTLEMAGE, value, IntUnaryOperator.identity());
				break;
			case VarbitID.MOONLIGHT_POTION_TIME:
			{
				int moonlightValue = value;
				// Allow for the one tick gap described above, so the timer is not a tick short.
				if (client.getVarbitValue(VarbitID.DIVINEDEFENCE_POTION_TIME) == moonlightValue + 1)
				{
					moonlightValue++;
				}
				tracker.updateVar(MOONLIGHT_POTION, moonlightValue, IntUnaryOperator.identity());
				break;
			}
		}
	}

	private void removeIfSame(int singleVarbit, int value, EffectType single)
	{
		if (client.getVarbitValue(singleVarbit) == value)
		{
			tracker.remove(single);
		}
	}

	/** The teleport variables hold the time of the last teleport, in minutes since the epoch. */
	private void checkTeleport(int varPlayer, EffectType teleport)
	{
		final long lastTeleportSeconds = (long) client.getVarpValue(varPlayer) * 60;
		final Instant expires = Instant.ofEpochSecond(lastTeleportSeconds).plus(teleport.getDuration());
		final Duration remaining = Duration.between(Instant.now(), expires);

		if (remaining.getSeconds() > 0)
		{
			tracker.start(teleport, remaining);
		}
		else
		{
			tracker.remove(teleport);
		}
	}
}
