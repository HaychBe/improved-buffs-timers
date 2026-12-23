package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The compact style: no panel behind it and no names, just a small icon with the time left or
 * boost amount beside it, like the compact display of RuneLite's Boosts Information plugin.
 * With icons switched off, the effect's name takes the icon's place.
 */
public class CompactRenderer implements StyleRenderer
{
	private static final int ICON_GAP = 4;
	private static final int ROW_GAP = 2;

	private final IconCache icons;
	private final Dimension size = new Dimension();

	public CompactRenderer(IconCache icons)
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

		final FontMetrics fm = g.getFontMetrics();
		final boolean showIcons = options.showIcons;
		final int rowHeight = showIcons ? Math.max(options.compactSize, fm.getHeight()) : fm.getHeight();
		final int baselineOffset = (rowHeight - fm.getHeight()) / 2 + fm.getAscent();

		// With no icons, names sit in a left column sized to the longest one
		int labelWidth = showIcons ? rowHeight : 0;
		if (!showIcons)
		{
			for (int i = 0; i < count; i++)
			{
				labelWidth = Math.max(labelWidth, fm.stringWidth(effects.get(i).getName()));
			}
		}
		final int valueX = labelWidth + ICON_GAP;

		int width = labelWidth;
		int y = 0;
		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(anchor.row(i, count));
			final int baseline = y + baselineOffset;

			if (!showIcons)
			{
				Draw.text(g, e.getName(), 0, baseline, Draw.nameColor(e, options, now));
			}
			else if (e.getIcon() == null)
			{
				Draw.clock(g, 0, y, rowHeight);
			}
			else
			{
				final BufferedImage icon = icons.get(e.getIcon(), rowHeight);
				if (icon != null)
				{
					g.drawImage(icon, 0, y, null);
				}
			}

			final int valueWidth = Draw.fullValueWidth(fm, e, now);
			if (valueWidth > 0)
			{
				Draw.fullValue(g, fm, e, options, now, valueX, baseline);
				width = Math.max(width, valueX + valueWidth + 1);
			}

			y += rowHeight + ROW_GAP;
		}

		size.setSize(width, y - ROW_GAP);
		return size;
	}
}
