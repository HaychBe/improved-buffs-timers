package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Point;
import javax.annotation.Nullable;

/**
 * Keeps one corner of an overlay fixed while its size changes.
 *
 * RuneLite places a dragged overlay by its top left corner, so a group that should grow
 * upwards or to the left has to be moved each time it changes size. This remembers where the
 * fixed corner is, works out where the top left has to be for the current size, and notices
 * when the user has dragged the overlay somewhere new.
 */
public class AnchorTracker
{
	/** Frames a new corner position has to stay unchanged before it is worth saving. */
	private static final int SAVE_AFTER_FRAMES = 30;

	private GroupAnchor anchor = GroupAnchor.TOP_LEFT;
	private boolean known;
	private int cornerX;
	private int cornerY;
	private Point lastSet;
	private int lastWidth;
	private int lastHeight;
	private int framesSinceChange = -1;

	/** Uses a corner position saved in an earlier session. */
	public void restore(GroupAnchor anchor, @Nullable Point corner)
	{
		this.anchor = anchor;
		known = corner != null && anchor != GroupAnchor.TOP_LEFT;
		if (known)
		{
			cornerX = corner.x;
			cornerY = corner.y;
		}
		lastSet = null;
		framesSinceChange = -1;
	}

	/**
	 * Call once per frame with the overlay's current position and the size just drawn.
	 *
	 * @param current where RuneLite has the overlay's top left, or null if it is not freely placed
	 * @return where the top left should be moved to, or null to leave it alone
	 */
	@Nullable
	public Point update(GroupAnchor wanted, @Nullable Point current, int width, int height)
	{
		if (wanted != anchor)
		{
			// A different corner: work it out afresh from where the overlay is now
			anchor = wanted;
			known = false;
			lastSet = null;
		}
		if (anchor == GroupAnchor.TOP_LEFT || current == null)
		{
			// RuneLite already keeps the top left fixed; and an overlay snapped to one of
			// RuneLite's own positions is laid out by RuneLite
			known = false;
			lastSet = null;
			framesSinceChange = -1;
			return null;
		}

		if (!known)
		{
			setCorner(current, width, height);
		}
		else if (lastSet != null && !lastSet.equals(current))
		{
			// Moved by the user since the last frame
			setCorner(current, lastWidth, lastHeight);
		}
		else if (framesSinceChange >= 0 && framesSinceChange < SAVE_AFTER_FRAMES)
		{
			framesSinceChange++;
		}

		final Point target = new Point(cornerX - (anchor.isRight() ? width : 0), cornerY - (anchor.isBottom() ? height : 0));
		lastSet = target;
		lastWidth = width;
		lastHeight = height;
		return target.equals(current) ? null : target;
	}

	private void setCorner(Point topLeft, int width, int height)
	{
		cornerX = topLeft.x + (anchor.isRight() ? width : 0);
		cornerY = topLeft.y + (anchor.isBottom() ? height : 0);
		known = true;
		framesSinceChange = 0;
	}

	/**
	 * @return the fixed corner if it has moved and then settled, so it should be saved now; otherwise null.
	 *         Returns it once per move.
	 */
	@Nullable
	public Point cornerToSave()
	{
		if (!known || framesSinceChange < SAVE_AFTER_FRAMES)
		{
			return null;
		}
		framesSinceChange = -1;
		return new Point(cornerX, cornerY);
	}

	/** True when there is no fixed corner to remember, so any saved one should be forgotten. */
	public boolean isUnanchored()
	{
		return !known;
	}
}
