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

import com.google.common.collect.ImmutableSet;
import static com.improvedbuffstimers.effect.EffectType.*;
import java.time.Duration;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemVariationMapping;

/**
 * Timers that start or stop on a chat message, or on an equipment or NPC change. Detection is
 * adapted from RuneLite's Timers &amp; Buffs plugin. Must only be used on the client thread.
 */
public class ChatTimers
{
	private static final String ABYSSAL_SIRE_STUN_MESSAGE = "The Sire has been disorientated temporarily.";
	private static final String CANNON_BASE_MESSAGE = "You place the cannon base on the ground.";
	private static final String CANNON_STAND_MESSAGE = "You add the stand.";
	private static final String CANNON_BARRELS_MESSAGE = "You add the barrels.";
	private static final String CANNON_FURNACE_MESSAGE = "You add the furnace.";
	private static final String CANNON_PICKUP_MESSAGE = "You pick up the cannon. It's really heavy.";
	private static final String CANNON_REPAIR_MESSAGE = "You repair your cannon, restoring it to working order.";
	private static final String CANNON_DESTROYED_MESSAGE = "Your cannon has been destroyed!";
	private static final String CANNON_BROKEN_MESSAGE = "<col=ef1020>Your cannon has broken!";
	private static final String STAFF_OF_THE_DEAD_SPEC_EXPIRED_MESSAGE = "Your protection fades away";
	private static final String STAFF_OF_THE_DEAD_SPEC_MESSAGE = "Spirits of deceased evildoers offer you their protection";
	private static final String PRAYER_ENHANCE_EXPIRED = "<col=ff0000>Your prayer enhance effect has worn off.</col>";
	private static final String SHADOW_VEIL_MESSAGE = "Your thieving abilities have been enhanced.</col>";
	private static final String RESURRECT_THRALL_MESSAGE_START = "You resurrect a ";
	private static final String RESURRECT_THRALL_MESSAGE_END = " thrall.</col>";
	private static final String WARD_OF_ARCEUUS_MESSAGE = "Your defence against Arceuus magic has been strengthened.</col>";
	private static final String MARK_OF_DARKNESS_MESSAGE = "You have placed a Mark of Darkness upon yourself.</col>";
	private static final String PICKPOCKET_FAILURE_MESSAGE = "You fail to pick ";
	private static final String DODGY_NECKLACE_PROTECTION_MESSAGE = "Your dodgy necklace protects you.";
	private static final String SHADOW_VEIL_PROTECTION_MESSAGE = "Your attempt to steal goes unnoticed.";
	private static final String SILK_DRESSING_MESSAGE = "You quickly apply the dressing to your wounds.";
	private static final String BLESSED_CRYSTAL_SCARAB_MESSAGE = "You crack the crystal in your hand.";
	private static final String LIQUID_ADRENALINE_MESSAGE = "You drink some of the potion, reducing the energy cost of your special attacks.</col>";

	private static final Set<Integer> STAVES_OF_THE_DEAD = new ImmutableSet.Builder<Integer>()
		.addAll(ItemVariationMapping.getVariations(ItemID.SOTD))
		.addAll(ItemVariationMapping.getVariations(ItemID.TOXIC_SOTD))
		.add(ItemID.STAFF_OF_LIGHT)
		.add(ItemID.STAFF_OF_BALANCE)
		.build();

	private final Client client;
	private final EffectTracker tracker;

	public ChatTimers(Client client, EffectTracker tracker)
	{
		this.client = client;
		this.tracker = tracker;
	}

	public void onGameMessage(String message)
	{
		if (message.contains(DODGY_NECKLACE_PROTECTION_MESSAGE) || message.contains(SHADOW_VEIL_PROTECTION_MESSAGE))
		{
			tracker.remove(PICKPOCKET_STUN);
		}

		if (message.contains(PICKPOCKET_FAILURE_MESSAGE) && message.contains("pocket"))
		{
			final boolean longStun = message.contains("hero") || message.contains("elf");
			tracker.start(PICKPOCKET_STUN, Duration.ofSeconds(longStun ? 6 : 5));
		}

		if (message.equals(ABYSSAL_SIRE_STUN_MESSAGE))
		{
			tracker.start(ABYSSAL_SIRE_STUN);
		}

		if (message.equals(CANNON_BASE_MESSAGE) || message.equals(CANNON_STAND_MESSAGE)
			|| message.equals(CANNON_BARRELS_MESSAGE) || message.equals(CANNON_FURNACE_MESSAGE)
			|| message.contains(CANNON_REPAIR_MESSAGE))
		{
			tracker.remove(CANNON_REPAIR);
			tracker.start(CANNON);
		}
		else if (message.equals(CANNON_BROKEN_MESSAGE))
		{
			tracker.remove(CANNON);
			tracker.start(CANNON_REPAIR);
		}
		else if (message.equals(CANNON_PICKUP_MESSAGE) || message.equals(CANNON_DESTROYED_MESSAGE))
		{
			tracker.remove(CANNON);
			tracker.remove(CANNON_REPAIR);
		}

		if (message.startsWith("You drink some of your") && message.contains("prayer enhance"))
		{
			tracker.start(PRAYER_ENHANCE);
		}

		if (message.equals(PRAYER_ENHANCE_EXPIRED))
		{
			tracker.remove(PRAYER_ENHANCE);
		}

		if (message.contains(STAFF_OF_THE_DEAD_SPEC_MESSAGE))
		{
			tracker.start(STAFF_OF_THE_DEAD);
		}

		if (message.contains(STAFF_OF_THE_DEAD_SPEC_EXPIRED_MESSAGE))
		{
			tracker.remove(STAFF_OF_THE_DEAD);
		}

		onArceuusMessage(message);

		if (message.equals(SILK_DRESSING_MESSAGE))
		{
			tracker.start(SILK_DRESSING);
		}

		if (message.equals(BLESSED_CRYSTAL_SCARAB_MESSAGE))
		{
			tracker.start(BLESSED_CRYSTAL_SCARAB);
		}

		if (message.equals(LIQUID_ADRENALINE_MESSAGE))
		{
			tracker.start(LIQUID_ADRENALINE);
		}
	}

	private void onArceuusMessage(String message)
	{
		final int magicLevel = client.getRealSkillLevel(Skill.MAGIC);
		if (message.endsWith(SHADOW_VEIL_MESSAGE))
		{
			tracker.start(SHADOW_VEIL, ticks(magicLevel));
		}
		else if (message.endsWith(WARD_OF_ARCEUUS_MESSAGE))
		{
			tracker.start(WARD_OF_ARCEUUS, ticks(magicLevel));
		}
		else if (message.endsWith(MARK_OF_DARKNESS_MESSAGE))
		{
			tracker.start(MARK_OF_DARKNESS, markOfDarknessDuration(magicLevel));
			tracker.start(MARK_OF_DARKNESS_COOLDOWN);
		}
		else if (message.contains(RESURRECT_THRALL_MESSAGE_START) && message.endsWith(RESURRECT_THRALL_MESSAGE_END))
		{
			// A thrall lasts one tick per (boosted) magic level, doubled with the master combat achievements
			int t = client.getBoostedSkillLevel(Skill.MAGIC);
			if (client.getVarbitValue(VarbitID.CA_TIER_STATUS_MASTER) == 2)
			{
				t += t;
			}
			tracker.start(RESURRECT_THRALL, ticks(t));
		}
	}

	private Duration markOfDarknessDuration(int magicLevel)
	{
		final Duration duration = ticks(magicLevel * 3);

		final ItemContainer container = client.getItemContainer(InventoryID.WORN);
		if (container != null)
		{
			final Item weapon = container.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
			if (weapon != null && weapon.getId() == ItemID.PURGING_STAFF)
			{
				return duration.multipliedBy(5);
			}
		}
		return duration;
	}

	/** The Staff of the Dead effect ends when the staff is unequipped. */
	public void onItemContainerChanged(int containerId, ItemContainer container)
	{
		if (containerId != InventoryID.WORN)
		{
			return;
		}

		final Item weapon = container.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		if (weapon == null || !STAVES_OF_THE_DEAD.contains(weapon.getId()))
		{
			tracker.remove(STAFF_OF_THE_DEAD);
		}
	}

	public void onNpcDespawned(NPC npc)
	{
		if (!npc.isDead())
		{
			return;
		}

		// Killing Vorkath's spawn ends the freeze it causes
		final int npcId = npc.getId();
		if (npcId == NpcID.VORKATH_SPAWN_QUEST || npcId == NpcID.VORKATH_SPAWN)
		{
			tracker.remove(ICEBARRAGE);
		}
	}

	public void onNpcSpawnedOrChanged(NPC npc)
	{
		if (npc.getId() == NpcID.ABYSSALSIRE_SIRE_PUPPET)
		{
			tracker.remove(ABYSSAL_SIRE_STUN);
		}
	}

	private static Duration ticks(int gameTicks)
	{
		return Duration.ofMillis(gameTicks * EffectTracker.TICK_MILLIS);
	}
}
