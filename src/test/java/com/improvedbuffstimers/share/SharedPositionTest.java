package com.improvedbuffstimers.share;

import java.awt.Dimension;
import java.awt.Point;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class SharedPositionTest
{
	private static final Dimension SMALL = new Dimension(800, 600);
	private static final Dimension LARGE = new Dimension(1920, 1080);

	@Test
	public void comesBackToTheSamePlaceInTheSameWindow()
	{
		for (Point corner : new Point[]{new Point(10, 20), new Point(790, 20), new Point(10, 590), new Point(700, 500), new Point(400, 300)})
		{
			assertEquals(corner, SharedPosition.of("g", corner, corner, SMALL).resolve(SMALL));
		}
	}

	@Test
	public void aGroupNearTheTopLeftStaysThatFarFromTheTopLeft()
	{
		final SharedPosition p = SharedPosition.of("g", new Point(30, 40), new Point(30, 40), SMALL);

		assertFalse(p.right);
		assertFalse(p.bottom);
		assertEquals(new Point(30, 40), p.resolve(LARGE));
	}

	@Test
	public void aGroupNearTheBottomRightStaysThatFarFromTheBottomRight()
	{
		// 50 from the right edge and 100 from the bottom, such as beside the inventory
		final SharedPosition p = SharedPosition.of("g", new Point(750, 500), new Point(750, 500), SMALL);

		assertTrue(p.right);
		assertTrue(p.bottom);
		assertEquals(new Point(1870, 980), p.resolve(LARGE));
	}

	@Test
	public void aGroupInTheMiddleStaysInTheMiddle()
	{
		// 100 by 60, centred across the window and 50 from the top
		final SharedPosition p = SharedPosition.of("g", new Point(350, 50), new Point(400, 80), SMALL);

		assertEquals(new Point(350, 50), p.resolve(SMALL));
		assertEquals(new Point(910, 50), p.resolve(LARGE));
	}

	@Test
	public void theMiddleOfTheGroupDecidesTheEdgeNotItsCorner()
	{
		// Its top left is left of centre, but most of it is on the right
		final SharedPosition p = SharedPosition.of("g", new Point(390, 50), new Point(540, 80), SMALL);

		assertTrue(p.right);
		assertEquals(new Point(1920 - 410, 50), p.resolve(LARGE));
	}

	@Test
	public void shiftingMovesItOnScreenWhateverItIsMeasuredFrom()
	{
		for (Point corner : new Point[]{new Point(30, 40), new Point(750, 500), new Point(400, 300)})
		{
			final SharedPosition p = SharedPosition.of("g", corner, corner, SMALL).shifted(20, -10);

			assertEquals(new Point(corner.x + 20, corner.y - 10), p.resolve(SMALL));
		}
	}

	@Test
	public void aPositionThatDoesNotFitIsKeptInsideTheWindow()
	{
		final SharedPosition p = SharedPosition.of("g", new Point(820, 400), new Point(820, 400), LARGE);

		assertEquals(new Point(800, 400), p.resolve(SMALL));

		final SharedPosition far = new SharedPosition();
		far.right = true;
		far.x = 5000;
		assertEquals(0, far.resolve(SMALL).x);
	}
}
