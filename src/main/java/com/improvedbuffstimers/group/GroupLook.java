package com.improvedbuffstimers.group;

import com.improvedbuffstimers.overlay.FontChoice;
import java.awt.Color;
import java.awt.Font;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * The parts of its look that a group sets for itself. Anything left null follows the plugin's
 * settings, like every other group. Never changed once made: the {@code with} methods give a copy.
 */
@Getter
public final class GroupLook
{
	public static final GroupLook NONE = new GroupLook();

	public static final int MIN_TEXT_SIZE = 8;
	public static final int MAX_TEXT_SIZE = 32;
	public static final int MIN_ICON_SIZE = 24;
	public static final int MAX_ICON_SIZE = 64;
	public static final int MIN_BAR_WIDTH = 100;
	public static final int MAX_BAR_WIDTH = 300;
	public static final int MIN_BAR_HEIGHT = 14;
	public static final int MAX_BAR_HEIGHT = 40;
	public static final int MIN_COMPACT_SIZE = 12;
	public static final int MAX_COMPACT_SIZE = 40;

	private FontChoice font;
	private Integer textSize;
	/** Colours are 0xRRGGBB. */
	private Integer nameColor;
	private Integer timeColor;
	private Integer iconSize;
	private Integer barWidth;
	private Integer barHeight;
	private Integer compactSize;

	// Worked out on first use, so that drawing a frame makes nothing new
	private transient Font madeFont;
	private transient boolean fontMade;
	private transient Color madeNameColor;
	private transient Color madeTimeColor;

	public boolean isEmpty()
	{
		return font == null && textSize == null && nameColor == null && timeColor == null
			&& iconSize == null && barWidth == null && barHeight == null && compactSize == null;
	}

	private GroupLook copy()
	{
		final GroupLook c = new GroupLook();
		c.font = font;
		c.textSize = textSize;
		c.nameColor = nameColor;
		c.timeColor = timeColor;
		c.iconSize = iconSize;
		c.barWidth = barWidth;
		c.barHeight = barHeight;
		c.compactSize = compactSize;
		return c;
	}

	public GroupLook withFont(@Nullable FontChoice value)
	{
		final GroupLook c = copy();
		c.font = value;
		return c;
	}

	public GroupLook withTextSize(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.textSize = value;
		return c;
	}

	public GroupLook withNameColor(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.nameColor = value;
		return c;
	}

	public GroupLook withTimeColor(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.timeColor = value;
		return c;
	}

	public GroupLook withIconSize(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.iconSize = value;
		return c;
	}

	public GroupLook withBarWidth(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.barWidth = value;
		return c;
	}

	public GroupLook withBarHeight(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.barHeight = value;
		return c;
	}

	public GroupLook withCompactSize(@Nullable Integer value)
	{
		final GroupLook c = copy();
		c.compactSize = value;
		return c;
	}

	/** A copy with every value brought inside what the plugin can draw. Saved and shared looks go through this. */
	public GroupLook cleaned()
	{
		if (isEmpty())
		{
			return NONE;
		}
		final GroupLook c = new GroupLook();
		c.font = font;
		c.textSize = clamp(textSize, MIN_TEXT_SIZE, MAX_TEXT_SIZE);
		c.nameColor = nameColor != null ? Integer.valueOf(nameColor & 0xFFFFFF) : null;
		c.timeColor = timeColor != null ? Integer.valueOf(timeColor & 0xFFFFFF) : null;
		c.iconSize = clamp(iconSize, MIN_ICON_SIZE, MAX_ICON_SIZE);
		c.barWidth = clamp(barWidth, MIN_BAR_WIDTH, MAX_BAR_WIDTH);
		c.barHeight = clamp(barHeight, MIN_BAR_HEIGHT, MAX_BAR_HEIGHT);
		c.compactSize = clamp(compactSize, MIN_COMPACT_SIZE, MAX_COMPACT_SIZE);
		return c;
	}

	private static Integer clamp(@Nullable Integer value, int min, int max)
	{
		return value == null ? null : Integer.valueOf(Math.max(min, Math.min(max, value)));
	}

	/** The group's own font; null means the one RuneLite gives overlays. Only meaningful when {@link #getFont} is set. */
	@Nullable
	public Font fontValue()
	{
		if (!fontMade)
		{
			madeFont = font != null ? font.font() : null;
			fontMade = true;
		}
		return madeFont;
	}

	@Nullable
	public Color nameColorValue()
	{
		if (madeNameColor == null && nameColor != null)
		{
			madeNameColor = new Color(nameColor & 0xFFFFFF);
		}
		return madeNameColor;
	}

	@Nullable
	public Color timeColorValue()
	{
		if (madeTimeColor == null && timeColor != null)
		{
			madeTimeColor = new Color(timeColor & 0xFFFFFF);
		}
		return madeTimeColor;
	}
}
