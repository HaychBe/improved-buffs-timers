package com.improvedbuffstimers;

import com.improvedbuffstimers.effect.BoostTracker;
import com.improvedbuffstimers.overlay.FontChoice;
import java.awt.Color;
import java.time.Instant;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(ImprovedBuffsTimersConfig.GROUP)
public interface ImprovedBuffsTimersConfig extends Config
{
	String GROUP = "improved-buffs-timers";
	String OPEN_PANEL_KEY = "openSidePanel";

	@ConfigItem(
		keyName = OPEN_PANEL_KEY,
		name = "Open side panel",
		description = "Click to open the side panel, where groups, styles and individual effects are set up."
			+ " It works as a button: it does not matter whether the box ends up ticked.",
		position = 0
	)
	default boolean openSidePanel()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showIcons",
		name = "Show icons",
		description = "Show a small icon next to each timer and boost",
		position = 1
	)
	default boolean showIcons()
	{
		return true;
	}

	@ConfigItem(
		keyName = "nameColor",
		name = "Name colour",
		description = "Colour of timer and boost names. Has no effect where names are not shown: the icon grid style, and the compact style with icons on.",
		position = 2
	)
	default Color nameColor()
	{
		return Color.YELLOW;
	}

	@Range(max = 120)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "warningSeconds",
		name = "Warn when under",
		description = "Timers change colour when less than this much time is left; 0 turns that off."
			+ " Alerts set on an effect in the side panel also go off at this point (in the last second if this is 0).",
		position = 3
	)
	default int warningSeconds()
	{
		return 10;
	}

	@ConfigItem(
		keyName = "boostsShown",
		name = "Stat boosts",
		description = "Which boosted or drained stats to show",
		position = 4
	)
	default BoostTracker.Shown boostsShown()
	{
		return BoostTracker.Shown.BOTH;
	}

	@ConfigItem(
		keyName = "showNextBoostChange",
		name = "Show next drain / restore",
		description = "Show the time until boosted stats next drop, and drained stats next recover",
		position = 5
	)
	default boolean showNextBoostChange()
	{
		return true;
	}

	@ConfigItem(
		keyName = "linkBoostTimers",
		name = "Combine potion timers with stat boosts",
		description = "Show a timed potion's time left on the stats it boosts (such as Ranged +12 3:54 for a divine ranging potion)"
			+ " instead of as a separate timer",
		position = 6
	)
	default boolean linkBoostTimers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "timeColor",
		name = "Time colour",
		description = "Colour of the time left on a timer",
		position = 7
	)
	default Color timeColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		keyName = "warningColor",
		name = "Warning colour",
		description = "Colour a timer turns when it is about to run out",
		position = 8
	)
	default Color warningColor()
	{
		return new Color(255, 80, 60);
	}

	@ConfigItem(
		keyName = "flashWarning",
		name = "Flash when about to run out",
		description = "Make a timer flash, as well as change colour, when it is about to run out",
		position = 9
	)
	default boolean flashWarning()
	{
		return false;
	}

	@Range(min = 24, max = 64)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "iconSize",
		name = "Icon grid size",
		description = "Size of each icon in groups that use the icon grid style",
		position = 10
	)
	default int iconSize()
	{
		return 36;
	}

	@Range(min = 100, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "barWidth",
		name = "Bar width",
		description = "Width of the bars in groups that use the bars style",
		position = 11
	)
	default int barWidth()
	{
		return 150;
	}

	@Range(min = 14, max = 40)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "barHeight",
		name = "Bar height",
		description = "Height of the bars in groups that use the bars style. Bars never get shorter than the text on them.",
		position = 12
	)
	default int barHeight()
	{
		return 18;
	}

	@Range(min = 12, max = 40)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "compactSize",
		name = "Compact icon size",
		description = "Size of the icons in groups that use the compact style. Text size follows RuneLite's overlay font setting.",
		position = 13
	)
	default int compactSize()
	{
		return 18;
	}

	@ConfigItem(
		keyName = "font",
		name = "Font",
		description = "Font for the plugin's overlays. The first option follows RuneLite's own overlay font setting.",
		position = 14
	)
	default FontChoice font()
	{
		return FontChoice.OVERLAY_DEFAULT;
	}

	@Range(min = 8, max = 32)
	@ConfigItem(
		keyName = "textSize",
		name = "Text size",
		description = "Size of the text in the plugin's overlays."
			+ " The RuneScape fonts look sharpest at their normal size (16) or double it (32).",
		position = 15
	)
	default int textSize()
	{
		return 16;
	}

	@Range(min = 1, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "alertVolume",
		name = "Alert sound volume",
		description = "How loud alert sounds are. This is separate from the game's own sound effect volume,"
			+ " so alerts can be heard even with game sounds turned down or muted.",
		position = 16
	)
	default int alertVolume()
	{
		return 100;
	}

	@Range(max = 30)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "lingerSeconds",
		name = "Keep expired timers for",
		description = "Show a timer as Expired for this long after it runs out, instead of it vanishing; 0 turns that off."
			+ " Effects that end early, such as when you die, still go straight away.",
		position = 17
	)
	default int lingerSeconds()
	{
		return 0;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "textListBackground",
		name = "Text list background",
		description = "How solid the panel behind the text list style is. 100 matches RuneLite's own overlay background,"
			+ " lower is more see-through, and 0 removes it.",
		position = 18
	)
	default int textListBackground()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "gridTimeInside",
		name = "Icon grid: time inside icon",
		description = "Draw the time left on top of each icon in the icon grid style, instead of underneath. Makes the grid shorter.",
		position = 19
	)
	default boolean gridTimeInside()
	{
		return false;
	}

	@ConfigItem(
		keyName = "tzhaarStartTime",
		name = "",
		description = "",
		hidden = true
	)
	Instant tzhaarStartTime();

	@ConfigItem(
		keyName = "tzhaarStartTime",
		name = "",
		description = ""
	)
	void tzhaarStartTime(Instant tzhaarStartTime);

	@ConfigItem(
		keyName = "tzhaarLastTime",
		name = "",
		description = "",
		hidden = true
	)
	Instant tzhaarLastTime();

	@ConfigItem(
		keyName = "tzhaarLastTime",
		name = "",
		description = ""
	)
	void tzhaarLastTime(Instant tzhaarLastTime);
}
