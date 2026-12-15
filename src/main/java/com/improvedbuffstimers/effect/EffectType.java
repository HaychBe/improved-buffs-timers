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
	CANNON("Cannon", IconRef.item(ItemID.TWPART3), BUFF, false, Duration.ofMinutes(25)),
	CANNON_REPAIR("Broken cannon", IconRef.item(ItemID.MCANNONTOOLKIT), BUFF, false, Duration.ofMinutes(10)),
	PRAYER_ENHANCE("Prayer enhance", IconRef.item(ItemID.RAIDS_VIAL_PRAYER_WEAK_4), BUFF, true, Duration.ofSeconds(290)),
	SHADOW_VEIL("Shadow veil", IconRef.sprite(SpriteID.MagicNecroOn.SHADOW_VEIL), BUFF, true),
	RESURRECT_THRALL("Thrall", IconRef.sprite(SpriteID.MagicNecroOn.RESURRECT_SUPERIOR_SKELETON), BUFF, false),
	WARD_OF_ARCEUUS("Ward of Arceuus", IconRef.sprite(SpriteID.MagicNecroOn.WARD_OF_ARCEUUS), BUFF, true),
	DEATH_CHARGE("Death charge", IconRef.sprite(SpriteID.MagicNecroOn.DEATH_CHARGE), BUFF, false, Duration.ofSeconds(60)),
	MARK_OF_DARKNESS("Mark of Darkness", IconRef.sprite(SpriteID.MagicNecroOn.MARK_OF_DARKNESS), BUFF, true),
	FARMERS_AFFINITY("Farmer's Affinity", IconRef.item(ItemID.GRAIN), BUFF, false),
	SMELLING_SALTS("Smelling salts", IconRef.item(ItemID.TOA_SUPPLY_STATS_2), BUFF, false),
	MENAPHITE_REMEDY("Menaphite remedy", IconRef.item(ItemID._4DOSESTATRENEWAL), BUFF, false),
	LIQUID_ADRENALINE("Liquid adrenaline", IconRef.item(ItemID.TOA_SUPPLY_ENERGY_2), BUFF, false, Duration.ofSeconds(150)),
	SILK_DRESSING("Silk dressing", IconRef.item(ItemID.TOA_SUPPLY_HEAL_OVERTIME_2), BUFF, true, ticks(100)),
	BLESSED_CRYSTAL_SCARAB("Blessed crystal scarab", IconRef.item(ItemID.TOA_SUPPLY_PRAYER_OVERTIME_2), BUFF, true, ticks(40)),
	SMOULDERING_HEART("Smouldering heart", IconRef.item(ItemID.SMOULDERING_HEART), BUFF, false),
	SMOULDERING_GLAND("Smouldering gland", IconRef.item(ItemID.SMOULDERING_GLAND), BUFF, false),
	GOADING("Goading", IconRef.item(ItemID._4DOSEGOADING), BUFF, false),
	PRAYER_REGENERATION("Prayer regeneration", IconRef.item(ItemID._4DOSE1PRAYER_REGENERATION), BUFF, false),
	SURGE_POTION("Surge", IconRef.item(ItemID._4DOSESURGE), BUFF, false),

	VENGEANCE_ACTIVE("Vengeance active", IconRef.sprite(SpriteID.LunarMagicOn.VENGEANCE_OTHER), COMBAT, false),
	TELEBLOCK("Teleblock", IconRef.sprite(SpriteID.Magicon2.TELE_BLOCK), COMBAT, false),
	BIND("Bind", IconRef.sprite(SpriteID.Magicon2.BIND), COMBAT, true, ticks(8)),
	SNARE("Snare", IconRef.sprite(SpriteID.Magicon2.SNARE), COMBAT, true, ticks(16)),
	ENTANGLE("Entangle", IconRef.sprite(SpriteID.Magicon2.ENTANGLE), COMBAT, true, ticks(24)),
	ICERUSH("Ice rush", IconRef.sprite(SpriteID.Magicon2.ICE_RUSH), COMBAT, true, ticks(8)),
	ICEBURST("Ice burst", IconRef.sprite(SpriteID.Magicon2.ICE_BURST), COMBAT, true, ticks(16)),
	ICEBLITZ("Ice blitz", IconRef.sprite(SpriteID.Magicon2.ICE_BLITZ), COMBAT, true, ticks(24)),
	ICEBARRAGE("Ice barrage", IconRef.sprite(SpriteID.Magicon2.ICE_BARRAGE), COMBAT, true, ticks(32)),
	STAFF_OF_THE_DEAD("Staff of the Dead", IconRef.item(ItemID.SOTD), COMBAT, false, Duration.ofMinutes(1)),
	ABYSSAL_SIRE_STUN("Sire stun", IconRef.item(ItemID.ABYSSALSIRE_PET), COMBAT, true, ticks(46)),
	PICKPOCKET_STUN("Stunned", IconRef.sprite(SpriteID.Staticons.THIEVING), COMBAT, true),
	BURN_DAMAGE_ACCUMULATED("Burn damage", IconRef.sprite(SpriteID.Hitmark.BURN_DAMAGE), COMBAT, false),
	BURN_DAMAGE_NEXT_HIT("Next burn hit", IconRef.item(ItemID.BONE_CLAW), COMBAT, false),
	COLOSSEUM_DOOM("Doom", IconRef.sprite(SpriteID.Hitmark.COLOSSEUM_DOOM), COMBAT, false),
	CURSE_OF_THE_MOONS_BLUE("Curse (Blue Moon)", IconRef.item(ItemID.FROST_MOON_HELM), COMBAT, false),
	CURSE_OF_THE_MOONS_ECLIPSE("Curse (Eclipse Moon)", IconRef.item(ItemID.ECLIPSE_MOON_HELM), COMBAT, false),
	STONE_OF_JAS_EMPOWERMENT("Stone of Jas", IconRef.item(ItemID.WGS_STONE_OF_JAS_DUMMY_ITEM), COMBAT, false),
	FIGHT_CAVES("Fight Caves", IconRef.item(ItemID.TZHAAR_CAPE_FIRE), COMBAT, false),
	INFERNO("Inferno", IconRef.item(ItemID.INFERNAL_CAPE), COMBAT, false),

	VENGEANCE("Vengeance", IconRef.sprite(SpriteID.LunarMagicOn.VENGEANCE), COOLDOWN, false, Duration.ofSeconds(30)),
	IMBUEDHEART("Imbued heart", IconRef.item(ItemID.IMBUED_HEART), COOLDOWN, false),
	HOME_TELEPORT("Home teleport", IconRef.sprite(SpriteID.Magicon2.LUMBRIDGE_HOME_TELEPORT), COOLDOWN, false, Duration.ofMinutes(30)),
	MINIGAME_TELEPORT("Minigame teleport", IconRef.sprite(SpriteID.SideiconsInterface.MINIGAMES), COOLDOWN, false, Duration.ofMinutes(20)),
	HEAL_GROUP("Heal Group", IconRef.sprite(SpriteID.LunarMagicOn.HEAL_GROUP), COOLDOWN, false, ticks(150)),
	SPELLBOOK_SWAP("Spellbook reset", IconRef.sprite(SpriteID.LunarMagicOn.SPELLBOOK_SWAP), COOLDOWN, false, Duration.ofSeconds(120)),
	GOD_WARS_ALTAR("God Wars altar", IconRef.sprite(SpriteID.Staticons.PRAYER), COOLDOWN, false),
	SCURRIUS_FOOD_PILE("Scurrius food pile", IconRef.item(ItemID.CHEESE), COOLDOWN, false),
	DRAGON_FIRE_SHIELD("Dragonfire shield", IconRef.item(ItemID.DRAGONFIRE_SHIELD), COOLDOWN, false),
	SHADOW_VEIL_COOLDOWN("Shadow veil cooldown", IconRef.sprite(SpriteID.MagicNecroOff.SHADOW_VEIL_DISABLED), COOLDOWN, false, Duration.ofSeconds(30)),
	RESURRECT_THRALL_COOLDOWN("Thrall cooldown", IconRef.sprite(SpriteID.MagicNecroOff.RESURRECT_SUPERIOR_SKELETON_DISABLED), COOLDOWN, false, ticks(17)),
	WARD_OF_ARCEUUS_COOLDOWN("Ward cooldown", IconRef.sprite(SpriteID.MagicNecroOff.WARD_OF_ARCEUUS_DISABLED), COOLDOWN, false, Duration.ofSeconds(30)),
	DEATH_CHARGE_COOLDOWN("Death charge cooldown", IconRef.sprite(SpriteID.MagicNecroOff.DEATH_CHARGE_DISABLED), COOLDOWN, false, Duration.ofSeconds(60)),
	CORRUPTION_COOLDOWN("Corruption cooldown", IconRef.sprite(SpriteID.MagicNecroOff.GREATER_CORRUPTION_DISABLED), COOLDOWN, false, Duration.ofSeconds(30)),
	MARK_OF_DARKNESS_COOLDOWN("Mark cooldown", IconRef.sprite(SpriteID.MagicNecroOff.MARK_OF_DARKNESS_DISABLED), COOLDOWN, true, ticks(10)),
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
