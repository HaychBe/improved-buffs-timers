package com.improvedbuffstimers.share;

import java.awt.Dimension;
import java.awt.Point;

/**
 * Where a group sits, written so that it still makes sense in a game window of another size:
 * as a distance from whichever edges of the window it is nearest. A group tucked beside the
 * inventory stays beside the inventory.
 */
public class SharedPosition
{
	/** Value of {@link #snap} for a group that has never been moved. */
	public static final String DEFAULT = "DEFAULT";

	/** The group's name when it was shared, to match it up where ids differ. */
	public String name;
	/** Distance of the group's fixed corner from the left edge, or from the right when {@link #right}. */
	public int x;
	/** Distance from the top edge, or from the bottom when {@link #bottom}. */
	public int y;
	public boolean right;
	public boolean bottom;
	/** One of RuneLite's own snap positions, when the group sits in one instead of being freely placed. */
	public String snap;

	public static SharedPosition of(String name, Point corner, Dimension canvas)
	{
		final SharedPosition p = new SharedPosition();
		p.name = name;
		p.right = corner.x > canvas.width / 2;
		p.bottom = corner.y > canvas.height / 2;
		p.x = p.right ? canvas.width - corner.x : corner.x;
		p.y = p.bottom ? canvas.height - corner.y : corner.y;
		return p;
	}

	public static SharedPosition snapped(String name, String snap)
	{
		final SharedPosition p = new SharedPosition();
		p.name = name;
		p.snap = snap;
		return p;
	}

	/** The corner's place in a window of the given size, kept inside the window. */
	public Point resolve(Dimension canvas)
	{
		final int px = right ? canvas.width - x : x;
		final int py = bottom ? canvas.height - y : y;
		return new Point(clamp(px, canvas.width), clamp(py, canvas.height));
	}

	private static int clamp(int value, int max)
	{
		return Math.max(0, Math.min(Math.max(0, max), value));
	}
}
