package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.group.GroupLook;
import java.awt.Color;
import java.awt.Font;
import java.util.Collections;
import java.util.Map;
import net.runelite.client.ui.overlay.components.ComponentConstants;

/**
 * Display settings, copied out of the config when it changes so overlays do not query the
 * config every frame.
 */
public class RenderOptions
{
	public volatile boolean showIcons = true;
	public volatile Color nameColor = Color.YELLOW;
	public volatile Color timeColor = Color.WHITE;
	public volatile Color warningColor = new Color(255, 80, 60);
	public volatile long warningMillis = 10_000;
	public volatile boolean flashWarning;
	/** How long a countdown that has run out stays on show as expired. */
	public volatile long lingerMillis;
	/** Lines that flash in their own colour when about to run out, by effect id. Never changed in place. */
	public volatile Map<String, Color> flashColors = Collections.emptyMap();
	/** Bar colours chosen for individual effects, by effect id. Never changed in place. */
	public volatile Map<String, Color> barColors = Collections.emptyMap();
	public volatile int iconSize = 36;
	public volatile int barWidth = 150;
	public volatile int barHeight = 18;
	public volatile int compactSize = 18;
	/** Draw the time left on top of the icon in the icon grid, instead of underneath. */
	public volatile boolean gridTimeInside;

	/**
	 * Makes this the plugin's settings with one group's own choices laid over them. Cheap enough
	 * to do every frame: it only copies values.
	 */
	public RenderOptions copyFrom(RenderOptions base, GroupLook look)
	{
		showIcons = base.showIcons;
		warningColor = base.warningColor;
		warningMillis = base.warningMillis;
		flashWarning = base.flashWarning;
		lingerMillis = base.lingerMillis;
		flashColors = base.flashColors;
		barColors = base.barColors;
		gridTimeInside = base.gridTimeInside;
		backgroundColor = base.backgroundColor;

		final Color name = look.nameColorValue();
		nameColor = name != null ? name : base.nameColor;
		final Color time = look.timeColorValue();
		timeColor = time != null ? time : base.timeColor;
		iconSize = look.getIconSize() != null ? look.getIconSize() : base.iconSize;
		barWidth = look.getBarWidth() != null ? look.getBarWidth() : base.barWidth;
		barHeight = look.getBarHeight() != null ? look.getBarHeight() : base.barHeight;
		compactSize = look.getCompactSize() != null ? look.getCompactSize() : base.compactSize;
		font = look.getFont() != null ? look.fontValue() : base.font;
		textSize = look.getTextSize() != null ? look.getTextSize() : base.textSize;
		return this;
	}

	private volatile Font font;
	private volatile int textSize;
	// Last font worked out by fontFor; only touched while drawing
	private Font cachedFrom;
	private int cachedSize;
	private Font cached;

	/**
	 * @param font     font to draw in, or null to use the one RuneLite gives the overlay
	 * @param textSize text size in points, or 0 to keep the font's normal size
	 */
	public void setFont(Font font, int textSize)
	{
		this.font = font;
		this.textSize = textSize;
	}

	/**
	 * The font to draw in, given the one RuneLite set on the overlay. The resized font is kept
	 * between frames, so this only does work when a setting changes.
	 */
	public Font fontFor(Font overlayFont)
	{
		final Font chosen = font;
		final Font base = chosen != null ? chosen : overlayFont;
		final int size = textSize;
		if (size <= 0 || base.getSize() == size)
		{
			return base;
		}
		if (cached == null || cachedSize != size || !base.equals(cachedFrom))
		{
			cachedFrom = base;
			cachedSize = size;
			cached = base.deriveFont((float) size);
		}
		return cached;
	}
	public volatile Color backgroundColor = ComponentConstants.STANDARD_BACKGROUND_COLOR;
}
