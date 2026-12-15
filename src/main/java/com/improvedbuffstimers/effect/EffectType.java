/*
 * Copyright (c) 2017, Seth <Sethtroll3@gmail.com>
 * Copyright (c) 2017, Adam <Adam@sigterm.info>
 * Copyright (c) 2018, Jordan Atwood <jordan.atwood423@gmail.com>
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

import static com.improvedbuffstimers.effect.EffectCategory.BUFF;
import static com.improvedbuffstimers.effect.EffectCategory.COMBAT;
import static com.improvedbuffstimers.effect.EffectCategory.COOLDOWN;
import java.time.Duration;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;

/**
 * The timers and buffs this plugin tracks. Adapted from RuneLite's GameTimer and GameCounter.
 */
@Getter
public enum EffectType
{
	STAMINA("Stamina", IconRef.item(ItemID._4DOSESTAMINA), BUFF, false),
	ANTIFIRE("Antifire", IconRef.item(ItemID._4DOSE1ANTIDRAGON), BUFF, false),
	SUPERANTIFIRE("Super antifire", IconRef.item(ItemID._4DOSE3ANTIDRAGON), BUFF, false),
	ANTIPOISON("Antipoison", IconRef.item(ItemID._4DOSEANTIPOISON), BUFF, false),
	ANTIVENOM("Anti-venom", IconRef.item(ItemID.ANTIVENOM4), BUFF, false),
	OVERLOAD("Overload", IconRef.item(ItemID.NZONE4DOSEOVERLOADPOTION), BUFF, false),
	OVERLOAD_RAID("Overload", IconRef.item(ItemID.RAIDS_VIAL_OVERLOAD_STRONG_4), BUFF, false),
	BLIGHTED_OVERLOAD("Blighted overload", IconRef.item(ItemID.DEADMAN4DOSEOVERLOAD), BUFF, false),
	DIVINE_SUPER_ATTACK("Divine attack", IconRef.item(ItemID._4DOSEDIVINEATTACK), BUFF, false),
	DIVINE_SUPER_STRENGTH("Divine strength", IconRef.item(ItemID._4DOSEDIVINESTRENGTH), BUFF, false),
	DIVINE_SUPER_DEFENCE("Divine defence", IconRef.item(ItemID._4DOSEDIVINEDEFENCE), BUFF, false),
	DIVINE_SUPER_COMBAT("Divine combat", IconRef.item(ItemID._4DOSEDIVINECOMBAT), BUFF, false),
	DIVINE_RANGING("Divine ranging", IconRef.item(ItemID._4DOSEDIVINERANGE), BUFF, false),
	DIVINE_MAGIC("Divine magic", IconRef.item(ItemID._4DOSEDIVINEMAGIC), BUFF, false),
	DIVINE_BASTION("Divine bastion", IconRef.item(ItemID._4DOSEDIVINEBASTION), BUFF, false),
	DIVINE_BATTLEMAGE("Divine battlemage", IconRef.item(ItemID._4DOSEDIVINEBATTLEMAGE), BUFF, false),
	MOONLIGHT_POTION("Moonlight", IconRef.item(ItemID._4DOSEMOONLIGHTPOTION), BUFF, false),
	CHARGE("Charge", IconRef.sprite(SpriteID.Magicon2.CHARGE), BUFF, false),
	MAGICIMBUE("Magic imbue", IconRef.sprite(SpriteID.LunarMagicOn.MAGIC_IMBUE), BUFF, false),

	VENGEANCE_ACTIVE("Vengeance active", IconRef.sprite(SpriteID.LunarMagicOn.VENGEANCE_OTHER), COMBAT, false),
	TELEBLOCK("Teleblock", IconRef.sprite(SpriteID.Magicon2.TELE_BLOCK), COMBAT, false),
	BIND("Bind", IconRef.sprite(SpriteID.Magicon2.BIND), COMBAT, true, ticks(8)),
	SNARE("Snare", IconRef.sprite(SpriteID.Magicon2.SNARE), COMBAT, true, ticks(16)),
	ENTANGLE("Entangle", IconRef.sprite(SpriteID.Magicon2.ENTANGLE), COMBAT, true, ticks(24)),
	ICERUSH("Ice rush", IconRef.sprite(SpriteID.Magicon2.ICE_RUSH), COMBAT, true, ticks(8)),
	ICEBURST("Ice burst", IconRef.sprite(SpriteID.Magicon2.ICE_BURST), COMBAT, true, ticks(16)),
	ICEBLITZ("Ice blitz", IconRef.sprite(SpriteID.Magicon2.ICE_BLITZ), COMBAT, true, ticks(24)),
	ICEBARRAGE("Ice barrage", IconRef.sprite(SpriteID.Magicon2.ICE_BARRAGE), COMBAT, true, ticks(32)),

	VENGEANCE("Vengeance", IconRef.sprite(SpriteID.LunarMagicOn.VENGEANCE), COOLDOWN, false, Duration.ofSeconds(30)),
	IMBUEDHEART("Imbued heart", IconRef.item(ItemID.IMBUED_HEART), COOLDOWN, false),
	HOME_TELEPORT("Home teleport", IconRef.sprite(SpriteID.Magicon2.LUMBRIDGE_HOME_TELEPORT), COOLDOWN, false, Duration.ofMinutes(30)),
	MINIGAME_TELEPORT("Minigame teleport", IconRef.sprite(SpriteID.SideiconsInterface.MINIGAMES), COOLDOWN, false, Duration.ofMinutes(20)),
	;

	private final String displayName;
	private final IconRef icon;
	private final EffectCategory category;
	private final boolean removedOnDeath;
	/** Fixed length, or null when the game tells us how long is left. */
	@Nullable
	private final Duration duration;

	EffectType(String displayName, IconRef icon, EffectCategory category, boolean removedOnDeath)
	{
		this(displayName, icon, category, removedOnDeath, null);
	}

	EffectType(String displayName, IconRef icon, EffectCategory category, boolean removedOnDeath, @Nullable Duration duration)
	{
		this.displayName = displayName;
		this.icon = icon;
		this.category = category;
		this.removedOnDeath = removedOnDeath;
		this.duration = duration;
	}

	private static Duration ticks(int gameTicks)
	{
		return Duration.ofMillis(gameTicks * 600L);
	}

	/** Stable id used when assigning effects to groups. Never rename an entry without a migration. */
	public String id()
	{
		return name();
	}
}
