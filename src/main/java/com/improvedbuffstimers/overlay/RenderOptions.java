package com.improvedbuffstimers.overlay;

import java.awt.Color;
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
	public volatile int iconSize = 36;
	public volatile int barWidth = 150;
	public volatile Color backgroundColor = ComponentConstants.STANDARD_BACKGROUND_COLOR;
}
