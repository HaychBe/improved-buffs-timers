package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

/** Draws groups for real, to check which end the first effect comes out at. */
public class GrowthDirectionTest
{
	private static final long NOW = 1_000_000;
	/** Only the first effect is about to run out, so its warning colour shows where it was drawn. */
	private static final Color MARK = new Color(1, 2, 3);

	private final RenderOptions options = new RenderOptions();
	private BufferedImage image;
	private Dimension size;

	@Before
	public void setUp()
	{
		options.showIcons = false;
		options.warningColor = MARK;
		options.backgroundColor = new Color(0, 0, 0, 0);
	}

	private static ActiveEffect timer(String name, long left)
	{
		return new ActiveEffect(name, name, EffectCategory.BUFF, null, NOW + left, 100_000, null, null);
	}

	private static ActiveEffect boost(String name)
	{
		return new ActiveEffect(name, name, EffectCategory.BOOST, null, 0, 0, "+5", null);
	}

	private static List<ActiveEffect> firstOf(int count)
	{
		final List<ActiveEffect> effects = new ArrayList<>();
		effects.add(timer("first", 5_000));
		for (int i = 1; i < count; i++)
		{
			effects.add(timer("other", 60_000));
		}
		return effects;
	}

	private void draw(StyleRenderer renderer, List<ActiveEffect> effects, int columns, GroupAnchor anchor)
	{
		image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		size = new Dimension(renderer.render(g, effects, options, columns, anchor, NOW));
		g.dispose();
	}

	/** The top left of everything drawn in a colour. */
	private Point find(Color color)
	{
		int x = Integer.MAX_VALUE;
		int y = Integer.MAX_VALUE;
		for (int j = 0; j < image.getHeight(); j++)
		{
			for (int i = 0; i < image.getWidth(); i++)
			{
				if (image.getRGB(i, j) == color.getRGB())
				{
					x = Math.min(x, i);
					y = Math.min(y, j);
				}
			}
		}
		assertTrue("not drawn", x != Integer.MAX_VALUE);
		return new Point(x, y);
	}

	/** Which quarter of the drawing the first icon's box starts in: true for right, true for bottom. */
	private void assertFirstIcon(GroupAnchor anchor, int count, boolean right, boolean bottom)
	{
		draw(new IconGridRenderer(null), firstOf(count), 3, anchor);
		final Point at = find(MARK);
		assertEquals(anchor + " right", right, at.x > size.width / 2);
		assertEquals(anchor + " bottom", bottom, at.y >= size.height / 2);
	}

	@Test
	public void theFirstIconIsInTheFixedCorner()
	{
		for (final int count : new int[]{4, 6})
		{
			assertFirstIcon(GroupAnchor.TOP_LEFT, count, false, false);
			assertFirstIcon(GroupAnchor.TOP_RIGHT, count, true, false);
			assertFirstIcon(GroupAnchor.BOTTOM_LEFT, count, false, true);
			assertFirstIcon(GroupAnchor.BOTTOM_RIGHT, count, true, true);
		}
	}

	@Test
	public void aShortRowOfIconsStillReachesTheRightEdge()
	{
		draw(new IconGridRenderer(null), firstOf(1), 3, GroupAnchor.TOP_RIGHT);
		assertTrue(find(MARK).x < options.iconSize);
		draw(new IconGridRenderer(null), firstOf(2), 6, GroupAnchor.TOP_RIGHT);
		final int x = find(MARK).x;
		assertTrue(x > size.width / 2 && x + options.iconSize <= size.width);
	}

	@Test
	public void theDirectionDoesNotChangeTheSize()
	{
		for (final StyleRenderer renderer : Arrays.asList(new IconGridRenderer(null), new BarRenderer(null),
			new CompactRenderer(null), new TextListRenderer(null)))
		{
			draw(renderer, firstOf(5), 3, GroupAnchor.TOP_LEFT);
			final Dimension usual = size;
			draw(renderer, firstOf(5), 3, GroupAnchor.BOTTOM_RIGHT);
			assertEquals(usual, size);
		}
	}

	@Test
	public void linesStartFromTheBottomWhenGrowingUp()
	{
		for (final StyleRenderer renderer : Arrays.asList(new BarRenderer(null), new CompactRenderer(null), new TextListRenderer(null)))
		{
			for (final GroupAnchor anchor : GroupAnchor.values())
			{
				draw(renderer, firstOf(4), 1, anchor);
				assertEquals(renderer.getClass().getSimpleName() + " " + anchor, anchor.isBottom(), find(MARK).y >= size.height / 2);
			}
		}
	}

	/** The height of the line across the text list, or -1 without one. */
	private int divider()
	{
		for (int y = 0; y < size.height; y++)
		{
			boolean line = true;
			for (int x = 4; line && x < size.width - 4; x++)
			{
				line = image.getRGB(x, y) >>> 24 != 0;
			}
			if (line)
			{
				return y;
			}
		}
		return -1;
	}

	@Test
	public void theDividerStaysBetweenTimersAndBoosts()
	{
		final List<ActiveEffect> effects = Arrays.asList(timer("a", 60_000), boost("b"), boost("c"), boost("d"));
		draw(new TextListRenderer(null), effects, 1, GroupAnchor.TOP_LEFT);
		final int down = divider();
		assertTrue(down > 0 && down < size.height / 2);
		draw(new TextListRenderer(null), effects, 1, GroupAnchor.BOTTOM_LEFT);
		final int up = divider();
		assertTrue(up > size.height / 2);
		// One line from the top before, so one line from the bottom now
		assertEquals(down, size.height - 1 - up, 1);

		draw(new TextListRenderer(null), Collections.singletonList(boost("b")), 1, GroupAnchor.BOTTOM_LEFT);
		assertEquals(-1, divider());
	}
}
