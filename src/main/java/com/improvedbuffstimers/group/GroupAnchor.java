package com.improvedbuffstimers.group;

/**
 * Which corner of a group stays put as effects come and go, and so which way it grows. The first
 * effect is drawn in that corner, with the rest running away from it.
 */
public enum GroupAnchor
{
	TOP_LEFT(false, false),
	BOTTOM_LEFT(false, true),
	TOP_RIGHT(true, false),
	BOTTOM_RIGHT(true, true);

	private final boolean right;
	private final boolean bottom;

	GroupAnchor(boolean right, boolean bottom)
	{
		this.right = right;
		this.bottom = bottom;
	}

	/** True when the right-hand edge is the fixed one. */
	public boolean isRight()
	{
		return right;
	}

	/** True when the bottom edge is the fixed one. */
	public boolean isBottom()
	{
		return bottom;
	}

	public static GroupAnchor of(boolean right, boolean bottom)
	{
		if (bottom)
		{
			return right ? BOTTOM_RIGHT : BOTTOM_LEFT;
		}
		return right ? TOP_RIGHT : TOP_LEFT;
	}

	/** Where a row is drawn, counting down from the top, given its place in the order and how many there are. */
	public int row(int index, int rows)
	{
		return bottom ? rows - 1 - index : index;
	}

	/** Where an icon is drawn along its row, counting from the left, given its place in the order and how wide the grid is. */
	public int column(int index, int columns)
	{
		return right ? columns - 1 - index : index;
	}
}
