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
			assertEquals(corner, SharedPosition.of("g", corner, SMALL).resolve(SMALL));
		}
	}

	@Test
	public void aGroupNearTheTopLeftStaysThatFarFromTheTopLeft()
	{
		final SharedPosition p = SharedPosition.of("g", new Point(30, 40), SMALL);

		assertFalse(p.right);
		assertFalse(p.bottom);
		assertEquals(new Point(30, 40), p.resolve(LARGE));
	}

	@Test
	public void aGroupNearTheBottomRightStaysThatFarFromTheBottomRight()
	{
		// 50 from the right edge and 100 from the bottom, such as beside the inventory
		final SharedPosition p = SharedPosition.of("g", new Point(750, 500), SMALL);

		assertTrue(p.right);
		assertTrue(p.bottom);
		assertEquals(new Point(1870, 980), p.resolve(LARGE));
	}

	@Test
	public void aPositionThatDoesNotFitIsKeptInsideTheWindow()
	{
		final SharedPosition p = SharedPosition.of("g", new Point(900, 500), LARGE);

		assertEquals(new Point(800, 500), p.resolve(SMALL));

		final SharedPosition far = new SharedPosition();
		far.right = true;
		far.x = 5000;
		assertEquals(0, far.resolve(SMALL).x);
	}
}
