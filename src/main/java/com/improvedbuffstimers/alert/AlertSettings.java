package com.improvedbuffstimers.alert;

import java.awt.Color;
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
	public static final AlertSettings NONE = new AlertSettings(false, false, false, DEFAULT_FLASH_RGB);

	/** Send a RuneLite notification. */
	boolean notify;
	/** Play a sound in the game. */
	boolean sound;
	/** Flash the effect's line in {@link #getFlashRgb()}. */
	boolean flash;
	/** Flash colour as 0xRRGGBB. */
	int flashRgb;

	public boolean isAny()
	{
		return notify || sound || flash;
	}

	public Color flashColor()
	{
		return new Color(flashRgb & 0xFFFFFF);
	}
}
