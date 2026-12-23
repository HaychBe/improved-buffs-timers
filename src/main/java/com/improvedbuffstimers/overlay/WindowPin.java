package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.share.SharedPosition;
import java.awt.Dimension;
import java.awt.Point;
import javax.annotation.Nullable;

/**
 * Keeps a group that the plugin placed (from a saved or pasted setup) at the same distance from
 * the edges or centre of the window when the window changes size.
 *
 * <p>RuneLite does this itself for overlays the user drags, but always measures one placed by a
 * plugin from the top left. So this only acts until the user moves the group, then leaves it to
 * RuneLite. The place is always worked out from what was first saved, never from the last window,
 * so a spell in a small window does not lose it.
 */
class WindowPin
{
	/** Frames to wait before forgetting a saved pin, in case the plugin is only being stopped or the profile switched. */
	private static final int FORGET_AFTER_FRAMES = 30;

	private SharedPosition position;
	private int width = -1;
	private int height = -1;
	private Point expected;
	private int framesToForget = -1;

	/** Starts holding a place, or none. */
	void set(@Nullable SharedPosition position)
	{
		this.position = position != null && position.snap == null ? position : null;
		width = -1;
		height = -1;
		expected = null;
		framesToForget = -1;
	}

	@Nullable
	SharedPosition get()
	{
		return position;
	}

	/**
	 * Call at the start of each frame.
	 *
	 * @param current where RuneLite has the overlay now, or null when it is not freely placed
	 * @return where the group's fixed corner belongs, when the window has a new size; else null
	 */
	@Nullable
	Point update(@Nullable Point current, Dimension window)
	{
		if (framesToForget > 0)
		{
			framesToForget--;
		}
		if (position == null)
		{
			return null;
		}
		if (current == null || (expected != null && !expected.equals(current)))
		{
			// Moved by the user: RuneLite looks after it from here
			position = null;
			framesToForget = FORGET_AFTER_FRAMES;
			return null;
		}
		expected = current;
		if (window.width == width && window.height == height)
		{
			return null;
		}
		width = window.width;
		height = window.height;
		return position.resolve(window);
	}

	/**
	 * Call after the plugin itself moves the overlay, so that it is not taken for the user doing it.
	 *
	 * @param from where the overlay was just before. If the user dragged it there during this
	 *             frame, that is left for the next {@link #update} to notice.
	 */
	void moved(@Nullable Point from, Point to)
	{
		if (expected != null && expected.equals(from))
		{
			expected = to;
		}
	}

	/**
	 * Holds the group by another of its corners, without moving it. Worked out from the held place
	 * and not from where the overlay is now, which is out of date if the window changed size while
	 * the group had nothing to draw. The next {@link #update} gives the new corner's place.
	 *
	 * @return the new place to save, or null when nothing is being held
	 */
	@Nullable
	SharedPosition regrow(GroupAnchor before, GroupAnchor after, int groupWidth, int groupHeight)
	{
		if (position == null)
		{
			return null;
		}
		position = position.shifted(
			(after.isRight() ? groupWidth : 0) - (before.isRight() ? groupWidth : 0),
			(after.isBottom() ? groupHeight : 0) - (before.isBottom() ? groupHeight : 0));
		width = -1;
		height = -1;
		return position;
	}

	/** True once, a little after the user moved the group, when the saved pin should be forgotten. */
	boolean shouldForget()
	{
		if (framesToForget != 0)
		{
			return false;
		}
		framesToForget = -1;
		return true;
	}
}
