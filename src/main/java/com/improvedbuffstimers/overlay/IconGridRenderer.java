package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.group.GroupAnchor;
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
	private static final int CELL_GAP = 4;
	private static final int ROW_GAP = 3;
	private static final Color SWEEP = new Color(0, 0, 0, 150);
	private static final Color TEXT_BAND = new Color(0, 0, 0, 130);

	private final IconCache icons;
	private final Dimension size = new Dimension();

	public IconGridRenderer(IconCache icons)
	{
		this.icons = icons;
	}

	@Override
	public Dimension render(Graphics2D g, List<ActiveEffect> effects, RenderOptions options, int columns, GroupAnchor anchor, long now)
	{
		final int count = effects.size();
		if (count == 0)
		{
			return null;
		}

		final int box = options.iconSize;
		final int iconSize = box - 4;
		final int cellWidth = box + CELL_GAP;
		final int perRow = Math.max(1, columns);
		final FontMetrics fm = g.getFontMetrics();
		final boolean timeInside = options.gridTimeInside;
		final int cellHeight = timeInside ? box : box + fm.getHeight();
		// Inside the icon the text sits on the bottom edge, where it covers least
		final int textBaseline = timeInside ? box - 2 - fm.getDescent() : box + fm.getAscent();
		final int boxInset = CELL_GAP / 2;
		final int used = Math.min(count, perRow);
		final int rows = (count + perRow - 1) / perRow;

		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(i);
			final int x = anchor.column(i % perRow, used) * cellWidth + boxInset;
			final int y = anchor.row(i / perRow, rows) * (cellHeight + ROW_GAP);
			final boolean expiring = Draw.isExpiring(e, options, now);

			g.setColor(Draw.BOX_FILL);
			g.fillRect(x, y, box, box);

			if (e.getIcon() == null)
			{
				Draw.clock(g, x + 2, y + 2, iconSize);
			}
			else
			{
				final BufferedImage icon = icons.get(e.getIcon(), iconSize);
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
					g.clipRect(x + 1, y + 1, box - 2, box - 2);
					g.setColor(SWEEP);
					g.fillArc(x - box / 2, y - box / 2, box * 2, box * 2, 90, -elapsedDegrees);
					g.setClip(clip);
				}
			}

			final Color flash = Draw.flash(e, options, now);
			g.setColor(flash != null ? flash : expiring ? options.warningColor : Draw.BOX_BORDER);
			g.drawRect(x, y, box - 1, box - 1);

			final String value = Draw.value(e, now);
			if (!value.isEmpty())
			{
				final int textX = x + (box - fm.stringWidth(value)) / 2;
				if (timeInside)
				{
					// A dark band so the text reads over any icon
					g.setColor(TEXT_BAND);
					g.fillRect(x + 1, y + box - 1 - fm.getHeight(), box - 2, fm.getHeight());
				}
				Draw.text(g, value, textX, y + textBaseline, Draw.valueColor(e, options, now));
			}
		}

		size.setSize(used * cellWidth, rows * cellHeight + (rows - 1) * ROW_GAP);
		return size;
	}
}
