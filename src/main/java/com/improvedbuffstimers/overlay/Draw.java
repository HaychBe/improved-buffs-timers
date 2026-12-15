package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Small drawing helpers shared by the styles.
 */
final class Draw
{
	static final Color BOX_FILL = new Color(46, 40, 32);
	static final Color BOX_BORDER = new Color(28, 24, 18);
	private static final Color PLACEHOLDER = new Color(232, 224, 200);
	/** Space between a boost amount and the time that follows it. */
	private static final int PART_GAP = 6;
	/** Shown in place of the time left once a countdown has run out. */
	private static final String EXPIRED = "Expired";

	private Draw()
	{
	}

	/** Text with the one-pixel drop shadow RuneLite's overlays use. */
	static void text(Graphics2D g, String text, int x, int y, Color color)
	{
		g.setColor(Color.BLACK);
		g.drawString(text, x + 1, y + 1);
		g.setColor(color);
		g.drawString(text, x, y);
	}

	/** The single most important value for an effect: its fixed text (such as "+5"), else the time left. */
	static String value(ActiveEffect e, long now)
	{
		if (e.getText() != null)
		{
			return e.getText();
		}
		if (e.isExpired(now))
		{
			// Short enough to fit under an icon
			return TimeFormat.format(0);
		}
		final String time = time(e, now);
		return time != null ? time : "";
	}

	/** Time left for a countdown, time so far for a count-up, or null when the effect has neither. */
	private static String time(ActiveEffect e, long now)
	{
		if (e.isExpired(now))
		{
			return EXPIRED;
		}
		if (e.isTimed())
		{
			return TimeFormat.format(e.remainingMillis(now));
		}
		return e.isCountingUp() ? TimeFormat.format(now - e.getStartMillis()) : null;
	}

	static Color valueColor(ActiveEffect e, RenderOptions options, long now)
	{
		if (e.getTextColor() != null)
		{
			return e.getTextColor();
		}
		return timeColor(e, options, now);
	}

	private static final long FLASH_MILLIS = 400;

	static boolean isExpiring(ActiveEffect e, RenderOptions options, long now)
	{
		return e.isTimed() && e.remainingMillis(now) < options.warningMillis;
	}

	/** Smallest warning window for a line's own flash, so it still shows with the colour warning turned off. */
	private static final long MIN_ALERT_MILLIS = 1000;

	/**
	 * The effect's own flash colour if it has one, is about to run out, and this is an "on"
	 * beat of the flash; otherwise null.
	 */
	static Color flash(ActiveEffect e, RenderOptions options, long now)
	{
		if (!e.isTimed() || e.isExpired(now) || options.flashColors.isEmpty()
			|| e.remainingMillis(now) >= Math.max(options.warningMillis, MIN_ALERT_MILLIS)
			|| (now / FLASH_MILLIS) % 2 == 1)
		{
			return null;
		}
		return options.flashColors.get(e.getId());
	}

	static Color nameColor(ActiveEffect e, RenderOptions options, long now)
	{
		final Color flash = flash(e, options, now);
		return flash != null ? flash : options.nameColor;
	}

	private static Color timeColor(ActiveEffect e, RenderOptions options, long now)
	{
		final Color flash = flash(e, options, now);
		if (flash != null)
		{
			return flash;
		}
		if (e.isExpired(now))
		{
			// Steady, not flashing: there is nothing left to act on
			return options.warningColor;
		}
		if (!isExpiring(e, options, now))
		{
			return options.timeColor;
		}
		// Flashing alternates between the two colours a little over twice a second
		return options.flashWarning && (now / FLASH_MILLIS) % 2 == 1 ? options.timeColor : options.warningColor;
	}

	/**
	 * Width of everything an effect has to say: the fixed text, the time left, or both side by
	 * side ("+12 3:54") for a boost that is being held up by a timed potion.
	 */
	static int fullValueWidth(FontMetrics fm, ActiveEffect e, long now)
	{
		final String text = e.getText();
		final String time = time(e, now);
		if (text == null)
		{
			return time != null ? fm.stringWidth(time) : 0;
		}
		int width = fm.stringWidth(text);
		if (time != null)
		{
			width += PART_GAP + fm.stringWidth(time);
		}
		return width;
	}

	/** Draws what {@link #fullValueWidth} measured, starting at x. */
	static void fullValue(Graphics2D g, FontMetrics fm, ActiveEffect e, RenderOptions options, long now, int x, int baseline)
	{
		final String text = e.getText();
		if (text != null)
		{
			text(g, text, x, baseline, e.getTextColor() != null ? e.getTextColor() : options.timeColor);
			x += fm.stringWidth(text) + PART_GAP;
		}
		final String time = time(e, now);
		if (time != null)
		{
			text(g, time, x, baseline, timeColor(e, options, now));
		}
	}

	/** A small clock face, for countdowns that have no icon of their own. */
	static void clock(Graphics2D g, int x, int y, int size)
	{
		final int d = Math.max(6, size - 6);
		final int ox = x + (size - d) / 2;
		final int oy = y + (size - d) / 2;
		final int cx = ox + d / 2;
		final int cy = oy + d / 2;
		g.setColor(Color.BLACK);
		g.drawOval(ox + 1, oy + 1, d, d);
		g.setColor(PLACEHOLDER);
		g.drawOval(ox, oy, d, d);
		g.drawLine(cx, cy, cx, oy + 2);
		g.drawLine(cx, cy, cx + d / 4, cy);
	}
}
