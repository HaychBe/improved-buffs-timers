package com.improvedbuffstimers.group;

import java.awt.Point;
import java.awt.Rectangle;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class FixedCornerTest
{
	// A 100 by 60 group drawn with its top left at 700,400 on screen
	private static final Rectangle DRAWN = new Rectangle(700, 400, 100, 60);

	@Test
	public void aGroupGrowingDownAndRightIsFixedAtItsTopLeft()
	{
		// RuneLite is measuring this one from the bottom right of the game, hence the negative location
		assertEquals(new Point(700, 400), GroupManager.fixedCorner(DRAWN, new Point(-300, -200), null, GroupAnchor.TOP_LEFT));
	}

	@Test
	public void theScreenPositionIsUsedNotTheEdgeRelativeLocation()
	{
		// Same group and place, once measured from the top left and once from the bottom right
		final Point fromTopLeft = GroupManager.fixedCorner(DRAWN, new Point(700, 400), new Point(800, 460), GroupAnchor.BOTTOM_RIGHT);
		final Point fromBottomRight = GroupManager.fixedCorner(DRAWN, new Point(-300, -200), new Point(-200, -140), GroupAnchor.BOTTOM_RIGHT);

		assertEquals(new Point(800, 460), fromTopLeft);
		assertEquals(fromTopLeft, fromBottomRight);
	}

	@Test
	public void theSavedCornerStillWorksWhileTheGroupHasNothingToDraw()
	{
		// Nothing active, so no size; but the corner was saved when it last had one
		final Rectangle empty = new Rectangle(700, 400, 0, 0);

		assertEquals(new Point(700, 460), GroupManager.fixedCorner(empty, new Point(-300, -200), new Point(-300, -140), GroupAnchor.BOTTOM_LEFT));
	}

	@Test
	public void withoutASavedCornerTheDrawnSizeIsUsed()
	{
		assertEquals(new Point(800, 400), GroupManager.fixedCorner(DRAWN, new Point(700, 400), null, GroupAnchor.TOP_RIGHT));
		assertEquals(new Point(700, 460), GroupManager.fixedCorner(DRAWN, new Point(700, 400), null, GroupAnchor.BOTTOM_LEFT));
	}
}
