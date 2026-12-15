package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.IconCache;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The icon style: a row of icons, each darkened clockwise as its time runs out, with the
 * time left (or boost amount) underneath.
 */
public class IconGridRenderer implements StyleRenderer
{
	private static final int BOX = 36;
	private static final int ICON = BOX - 4;
	private static final int CELL_WIDTH = 40;
	private static final int ROW_GAP = 3;
	private static final int MAX_COLUMNS = 6;
	private static final Color SWEEP = new Color(0, 0, 0, 150);

	private final IconCache icons;
	private final Dimension size = new Dimension();

	public IconGridRenderer(IconCache icons)
	{
		this.icons = icons;
	}

	@Override
	public Dimension render(Graphics2D g, List<ActiveEffect> effects, RenderOptions options, long now)
	{
		final int count = effects.size();
		if (count == 0)
		{
			return null;
		}

		final FontMetrics fm = g.getFontMetrics();
		final int cellHeight = BOX + fm.getHeight();
		final int boxInset = (CELL_WIDTH - BOX) / 2;

		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(i);
			final int x = (i % MAX_COLUMNS) * CELL_WIDTH + boxInset;
			final int y = (i / MAX_COLUMNS) * (cellHeight + ROW_GAP);
			final boolean expiring = Draw.isExpiring(e, options, now);

			g.setColor(Draw.BOX_FILL);
			g.fillRect(x, y, BOX, BOX);

			if (e.getIcon() == null)
			{
				Draw.clock(g, x + 2, y + 2, ICON);
			}
			else
			{
				final BufferedImage icon = icons.get(e.getIcon(), ICON);
				if (icon != null)
				{
					g.drawImage(icon, x + 2, y + 2, null);
				}
			}

			if (e.isTimed())
			{
				final int elapsedDegrees = (int) Math.round(360 * (1 - e.fractionLeft(now)));
				if (elapsedDegrees > 0)
				{
					// A pie slice larger than the box, cut off at the box edges
					final Shape clip = g.getClip();
					g.clipRect(x + 1, y + 1, BOX - 2, BOX - 2);
					g.setColor(SWEEP);
					g.fillArc(x - BOX / 2, y - BOX / 2, BOX * 2, BOX * 2, 90, -elapsedDegrees);
					g.setClip(clip);
				}
			}

			g.setColor(expiring ? options.warningColor : Draw.BOX_BORDER);
			g.drawRect(x, y, BOX - 1, BOX - 1);

			final String value = Draw.value(e, now);
			if (!value.isEmpty())
			{
				final int textX = x + (BOX - fm.stringWidth(value)) / 2;
				Draw.text(g, value, textX, y + BOX + fm.getAscent(), Draw.valueColor(e, options, now));
			}
		}

		final int columns = Math.min(count, MAX_COLUMNS);
		final int rows = (count + MAX_COLUMNS - 1) / MAX_COLUMNS;
		size.setSize(columns * CELL_WIDTH, rows * cellHeight + (rows - 1) * ROW_GAP);
		return size;
	}
}
