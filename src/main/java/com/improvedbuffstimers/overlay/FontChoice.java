package com.improvedbuffstimers.overlay;

import java.awt.Font;
import javax.annotation.Nullable;
import net.runelite.client.ui.FontManager;

/**
 * The font the plugin's overlays are drawn in.
 */
public enum FontChoice
{
	OVERLAY_DEFAULT("RuneLite overlay font"),
	RUNESCAPE("RuneScape"),
	RUNESCAPE_SMALL("RuneScape small"),
	RUNESCAPE_BOLD("RuneScape bold"),
	SANS_SERIF("Sans-serif"),
	SANS_SERIF_BOLD("Sans-serif bold"),
	MONOSPACED("Monospaced");

	private static final int PLAIN_FONT_SIZE = 12;

	private final String label;

	FontChoice(String label)
	{
		this.label = label;
	}

	/** The font at its normal size, or null to use whatever RuneLite gives the overlay. */
	@Nullable
	public Font font()
	{
		switch (this)
		{
			case RUNESCAPE:
				return FontManager.getRunescapeFont();
			case RUNESCAPE_SMALL:
				return FontManager.getRunescapeSmallFont();
			case RUNESCAPE_BOLD:
				return FontManager.getRunescapeBoldFont();
			case SANS_SERIF:
				return new Font(Font.SANS_SERIF, Font.PLAIN, PLAIN_FONT_SIZE);
			case SANS_SERIF_BOLD:
				return new Font(Font.SANS_SERIF, Font.BOLD, PLAIN_FONT_SIZE);
			case MONOSPACED:
				return new Font(Font.MONOSPACED, Font.PLAIN, PLAIN_FONT_SIZE);
			default:
				return null;
		}
	}

	@Override
	public String toString()
	{
		return label;
	}
}
