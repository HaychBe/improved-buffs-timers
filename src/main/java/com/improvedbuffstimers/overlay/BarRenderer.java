package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The bar style: an icon followed by a bar that drains as the effect runs out, with the
 * name and the time left written on the bar.
 */
public class BarRenderer implements StyleRenderer
{
	private static final int ROW_GAP = 2;
	private static final int ICON_GAP = 2;
	private static final int TEXT_INSET = 4;

	private static final Color BUFF = new Color(150, 118, 32);
	private static final Color COMBAT = new Color(150, 50, 44);
	private static final Color COOLDOWN = new Color(47, 105, 150);
	private static final Color BOOST = new Color(60, 125, 45);

	private final IconCache icons;
	private final Dimension size = new Dimension();

	public BarRenderer(IconCache icons)
	{
		this.icons = icons;
	}

	@Override
	public Dimension render(Graphics2D g, List<ActiveEffect> effects, RenderOptions options, int columns, GroupAnchor anchor, long now)
	{
		final int barWidth = options.barWidth;
		final int count = effects.size();
		if (count == 0)
		{
			return null;
		}

		final FontMetrics fm = g.getFontMetrics();
		final int rowHeight = Math.max(options.barHeight, fm.getHeight() + 2);
		final boolean showIcons = options.showIcons;
		final int barX = showIcons ? rowHeight + ICON_GAP : 0;
		final int baselineOffset = (rowHeight - fm.getHeight()) / 2 + fm.getAscent();

		int y = 0;
		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(anchor.row(i, count));

			if (showIcons)
			{
				box(g, 0, y, rowHeight, rowHeight);
				if (e.getIcon() == null)
				{
					Draw.clock(g, 0, y, rowHeight);
				}
				else
				{
					final BufferedImage icon = icons.get(e.getIcon(), rowHeight - 2);
					if (icon != null)
					{
						g.drawImage(icon, 1, y + 1, null);
					}
				}
			}

			box(g, barX, y, barWidth, rowHeight);
			final int fill = (int) Math.round((barWidth - 2) * e.fractionLeft(now));
			if (fill > 0)
			{
				final Color chosen = options.barColors.get(e.getId());
				g.setColor(chosen != null ? chosen : fillColor(e));
				g.fillRect(barX + 1, y + 1, fill, rowHeight - 2);
			}

			final int baseline = y + baselineOffset;
			Draw.text(g, e.getName(), barX + TEXT_INSET, baseline, Draw.nameColor(e, options, now));

			Draw.fullValue(g, fm, e, options, now, barX + barWidth - TEXT_INSET - Draw.fullValueWidth(fm, e, now), baseline);

			y += rowHeight + ROW_GAP;
		}

		size.setSize(barX + barWidth, y - ROW_GAP);
		return size;
	}

	private static void box(Graphics2D g, int x, int y, int w, int h)
	{
		g.setColor(Draw.BOX_FILL);
		g.fillRect(x, y, w, h);
		g.setColor(Draw.BOX_BORDER);
		g.drawRect(x, y, w - 1, h - 1);
	}

	private static Color fillColor(ActiveEffect e)
	{
		// A drained stat is shown in the combat (red) colour
		if (e.getCategory() == EffectCategory.BOOST && e.getText() != null && e.getText().startsWith("-"))
		{
			return COMBAT;
		}
		return defaultColor(e.getCategory());
	}

	/** The bar colour effects of a category have unless the user has chosen another. */
	public static Color defaultColor(EffectCategory category)
	{
		switch (category)
		{
			case COMBAT:
				return COMBAT;
			case COOLDOWN:
				return COOLDOWN;
			case BOOST:
				return BOOST;
			default:
				return BUFF;
		}
	}
}
