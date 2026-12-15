package com.improvedbuffstimers.alert;

import java.awt.Color;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * What should happen when one effect is about to run out. Immutable; change it with the
 * {@code with...} methods.
 */
@Value
@With
public class AlertSettings
{
	public static final int DEFAULT_FLASH_RGB = 0xFF3C3C;
	public static final AlertSettings NONE = new AlertSettings(false, false, false, DEFAULT_FLASH_RGB, null);

	/** Send a RuneLite notification. */
	boolean notify;
	/** Play a sound in the game. */
	boolean sound;
	/** Flash the effect's line in {@link #getFlashRgb()}. */
	boolean flash;
	/** Flash colour as 0xRRGGBB. */
	int flashRgb;
	/** Which sound to play; null (also what older saves have) means the default. */
	@Nullable
	AlertSound soundChoice;

	public AlertSound soundOrDefault()
	{
		return soundChoice != null ? soundChoice : AlertSound.BELL;
	}

	/** True when nothing here differs from a fresh effect, so there is nothing worth saving. */
	public boolean isDefault()
	{
		return !isAny() && flashRgb == DEFAULT_FLASH_RGB && soundOrDefault() == AlertSound.BELL;
	}

	public boolean isAny()
	{
		return notify || sound || flash;
	}

	public Color flashColor()
	{
		return new Color(flashRgb & 0xFFFFFF);
	}
}
