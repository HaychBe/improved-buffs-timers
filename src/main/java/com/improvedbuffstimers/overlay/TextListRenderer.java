package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.client.ui.overlay.components.BackgroundComponent;

/**
 * The plain panel style: one line per effect with its name on the left and the time left
 * (or the boost amount) on the right, like RuneLite's own Boosts panel. Stat boosts are set
 * apart from timers by a divider.
 */
public class TextListRenderer implements StyleRenderer
{
	private static final int PADDING = 4;
	private static final int ICON_GAP = 3;
	private static final int COLUMN_GAP = 10;
	private static final int MIN_WIDTH = 110;
	private static final int MIN_ICON = 14;
	private static final int DIVIDER_HEIGHT = 5;
	private static final Color DIVIDER = new Color(0, 0, 0, 110);

	private final IconCache icons;
	private final BackgroundComponent background = new BackgroundComponent();
	private final Rectangle bounds = new Rectangle();
	private final Dimension size = new Dimension();

	public TextListRenderer(IconCache icons)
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
		final int rowHeight = Math.max(fm.getHeight(), showIcons ? MIN_ICON : 0);
		final int iconSize = showIcons ? rowHeight : 0;
		final int textX = PADDING + (showIcons ? iconSize + ICON_GAP : 0);

		// Measure
		int widest = 0;
		int dividerBefore = -1;
		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(i);
			final int w = fm.stringWidth(e.getName()) + COLUMN_GAP + Draw.fullValueWidth(fm, e, now);
			widest = Math.max(widest, w);
			if (dividerBefore < 0 && i > 0 && e.getCategory() == EffectCategory.BOOST
				&& effects.get(i - 1).getCategory() != EffectCategory.BOOST)
			{
				dividerBefore = i;
			}
		}

		// Drawn from the bottom up, the divider goes above the last timer rather than above the first boost
		final int dividerRow = dividerBefore > 0 && anchor.isBottom() ? count - dividerBefore : dividerBefore;

		final int width = Math.max(MIN_WIDTH, textX + widest + PADDING);
		final int height = PADDING * 2 + rowHeight * count + (dividerBefore > 0 ? DIVIDER_HEIGHT : 0);

		final Color backgroundColor = options.backgroundColor;
		if (backgroundColor.getAlpha() > 0)
		{
			bounds.setBounds(0, 0, width, height);
			background.setRectangle(bounds);
			background.setBackgroundColor(backgroundColor);
			background.render(g);
		}

		// Draw
		final int baselineOffset = (rowHeight - fm.getHeight()) / 2 + fm.getAscent();
		int y = PADDING;
		for (int i = 0; i < count; i++)
		{
			final ActiveEffect e = effects.get(anchor.row(i, count));

			if (i == dividerRow)
			{
				g.setColor(DIVIDER);
				g.fillRect(PADDING, y + DIVIDER_HEIGHT / 2, width - PADDING * 2, 1);
				y += DIVIDER_HEIGHT;
			}

			if (showIcons)
			{
				if (e.getIcon() == null)
				{
					Draw.clock(g, PADDING, y, iconSize);
				}
				else
				{
					final BufferedImage icon = icons.get(e.getIcon(), iconSize);
					if (icon != null)
					{
						g.drawImage(icon, PADDING, y, null);
					}
				}
			}

			final int baseline = y + baselineOffset;
			Draw.text(g, e.getName(), textX, baseline, Draw.nameColor(e, options, now));

			Draw.fullValue(g, fm, e, options, now, width - PADDING - Draw.fullValueWidth(fm, e, now), baseline);

			y += rowHeight;
		}

		size.setSize(width, height);
		return size;
	}
}
