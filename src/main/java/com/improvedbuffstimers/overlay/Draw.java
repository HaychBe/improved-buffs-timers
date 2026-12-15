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
		return e.isTimed() ? TimeFormat.format(e.remainingMillis(now)) : "";
	}

	static Color valueColor(ActiveEffect e, RenderOptions options, long now)
	{
		if (e.getTextColor() != null)
		{
			return e.getTextColor();
		}
		return timeColor(e, options, now);
	}

	static boolean isExpiring(ActiveEffect e, RenderOptions options, long now)
	{
		return e.isTimed() && e.remainingMillis(now) < options.warningMillis;
	}

	private static Color timeColor(ActiveEffect e, RenderOptions options, long now)
	{
		return isExpiring(e, options, now) ? options.warningColor : options.timeColor;
	}

	/**
	 * Width of everything an effect has to say: the fixed text, the time left, or both side by
	 * side ("+12 3:54") for a boost that is being held up by a timed potion.
	 */
	static int fullValueWidth(FontMetrics fm, ActiveEffect e, long now)
	{
		final String text = e.getText();
		if (text == null)
		{
			return e.isTimed() ? fm.stringWidth(TimeFormat.format(e.remainingMillis(now))) : 0;
		}
		int width = fm.stringWidth(text);
		if (e.isTimed())
		{
			width += PART_GAP + fm.stringWidth(TimeFormat.format(e.remainingMillis(now)));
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
		if (e.isTimed())
		{
			text(g, TimeFormat.format(e.remainingMillis(now)), x, baseline, timeColor(e, options, now));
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
