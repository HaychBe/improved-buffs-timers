package com.improvedbuffstimers.alert;

import net.runelite.api.SoundEffectID;

/**
 * The sounds an alert can play. All are the game's own sound effects, so they follow the
 * in-game sound effect volume.
 */
public enum AlertSound
{
	BELL("Bell", SoundEffectID.TOWN_CRIER_BELL_DING),
	DEEP_BELL("Deep bell", SoundEffectID.TOWN_CRIER_BELL_DONG),
	BOOP("Boop", SoundEffectID.UI_BOOP),
	DING_A_LING("Ding-a-ling", SoundEffectID.GE_ADD_OFFER_DINGALING),
	BLOOP("Bloop", SoundEffectID.GE_COLLECT_BLOOP),
	COINS("Coins", SoundEffectID.GE_COIN_TINKLE),
	TWINKLE("Twinkle", SoundEffectID.PRAYER_DEPLETE_TWINKLE);

	private final String label;
	private final int soundEffectId;

	AlertSound(String label, int soundEffectId)
	{
		this.label = label;
		this.soundEffectId = soundEffectId;
	}

	public int soundEffectId()
	{
		return soundEffectId;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
