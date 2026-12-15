package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Point;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AnchorTrackerTest
{
	private final AnchorTracker tracker = new AnchorTracker();

	@Test
	public void topLeftIsLeftToRuneLite()
	{
		assertNull(tracker.update(GroupAnchor.TOP_LEFT, new Point(100, 100), 50, 40));
		assertNull(tracker.update(GroupAnchor.TOP_LEFT, new Point(100, 100), 50, 80));
		assertTrue(tracker.isUnanchored());
	}

	@Test
	public void bottomLeftGrowsUpwards()
	{
		// First frame fixes the bottom edge at y = 140
		assertNull(tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40));
		// One more row: the top has to move up by the extra height
		assertEquals(new Point(100, 80), tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 60));
		// Once moved, nothing more to do
		assertNull(tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 80), 50, 60));
		// Shrinking moves it back down
		assertEquals(new Point(100, 120), tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 80), 50, 20));
	}

	@Test
	public void bottomRightKeepsBothEdges()
	{
		assertNull(tracker.update(GroupAnchor.BOTTOM_RIGHT, new Point(100, 100), 50, 40));
		assertEquals(new Point(70, 90), tracker.update(GroupAnchor.BOTTOM_RIGHT, new Point(100, 100), 80, 50));
	}

	@Test
	public void draggingMovesTheFixedCorner()
	{
		tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40);
		// The user drags it 200 to the right and 50 down
		assertNull(tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(300, 150), 50, 40));
		// It now grows up from the new bottom edge (190)
		assertEquals(new Point(300, 130), tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(300, 150), 50, 60));
	}

	@Test
	public void restoredCornerIsUsedWhateverSizeTheGroupStartsAt()
	{
		tracker.restore(GroupAnchor.BOTTOM_LEFT, new Point(100, 140));
		// RuneLite restores the top left it saved for a taller group; it is corrected at once
		assertEquals(new Point(100, 120), tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 60), 50, 20));
	}

	@Test
	public void changingCornerStartsFromWhereTheGroupIsNow()
	{
		tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40);
		assertNull(tracker.update(GroupAnchor.TOP_RIGHT, new Point(100, 100), 50, 40));
		assertEquals(new Point(80, 100), tracker.update(GroupAnchor.TOP_RIGHT, new Point(100, 100), 70, 40));
	}

	@Test
	public void resetByRuneLiteForgetsTheCorner()
	{
		tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40);
		assertNull(tracker.update(GroupAnchor.BOTTOM_LEFT, null, 50, 40));
		assertTrue(tracker.isUnanchored());
	}

	@Test
	public void cornerIsSavedOnceAfterItSettles()
	{
		tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40);
		assertNull(tracker.cornerToSave());
		for (int i = 0; i < 40; i++)
		{
			tracker.update(GroupAnchor.BOTTOM_LEFT, new Point(100, 100), 50, 40);
		}
		final Point saved = tracker.cornerToSave();
		assertNotNull(saved);
		assertEquals(new Point(100, 140), saved);
		assertNull(tracker.cornerToSave());
	}
}
