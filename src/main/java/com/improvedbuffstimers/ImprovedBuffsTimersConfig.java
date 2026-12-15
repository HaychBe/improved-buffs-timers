package com.improvedbuffstimers;

import com.improvedbuffstimers.effect.BoostTracker;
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
		description = "Colour of timer and boost names",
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
		description = "Timers turn red when less than this much time is left. 0 turns the warning off.",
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
