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
	/** Distance right of the window's centre, for a group in the middle; used instead of {@link #x} when set. */
	public Integer centreX;
	/** Distance below the window's centre, for a group in the middle; used instead of {@link #y} when set. */
	public Integer centreY;
	/** One of RuneLite's own snap positions, when the group sits in one instead of being freely placed. */
	public String snap;

	// The share of the window counted as its middle, the same as RuneLite uses for an overlay the user drags
	private static final float MIDDLE_FROM = 0.45f;
	private static final float MIDDLE_TO = 0.55f;

	/**
	 * @param corner the group's fixed corner on screen
	 * @param middle the middle of the group on screen, which decides what it is measured from
	 */
	public static SharedPosition of(String name, Point corner, Point middle, Dimension canvas)
	{
		final SharedPosition p = new SharedPosition();
		p.name = name;
		p.right = middle.x > canvas.width * MIDDLE_TO;
		p.bottom = middle.y > canvas.height * MIDDLE_TO;
		// The edge distances are written for a group in the middle too, for versions that only know those.
		// They cannot be negative, which only matters for a corner outside the window.
		p.x = Math.max(0, p.right ? canvas.width - corner.x : corner.x);
		p.y = Math.max(0, p.bottom ? canvas.height - corner.y : corner.y);
		if (!p.right && middle.x >= canvas.width * MIDDLE_FROM)
		{
			p.centreX = corner.x - canvas.width / 2;
		}
		if (!p.bottom && middle.y >= canvas.height * MIDDLE_FROM)
		{
			p.centreY = corner.y - canvas.height / 2;
		}
		return p;
	}

	/** The same place under another name. */
	public SharedPosition named(String name)
	{
		final SharedPosition p = new SharedPosition();
		p.name = name;
		p.x = x;
		p.y = y;
		p.right = right;
		p.bottom = bottom;
		p.centreX = centreX;
		p.centreY = centreY;
		p.snap = snap;
		return p;
	}

	/** The place this far right of and below this one, measured from the same edges or centre. */
	public SharedPosition shifted(int dx, int dy)
	{
		final SharedPosition p = named(name);
		p.x = Math.max(0, right ? x - dx : x + dx);
		p.y = Math.max(0, bottom ? y - dy : y + dy);
		p.centreX = centreX == null ? null : Integer.valueOf(centreX + dx);
		p.centreY = centreY == null ? null : Integer.valueOf(centreY + dy);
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
		final int px = centreX != null ? canvas.width / 2 + centreX : right ? canvas.width - x : x;
		final int py = centreY != null ? canvas.height / 2 + centreY : bottom ? canvas.height - y : y;
		return new Point(clamp(px, canvas.width), clamp(py, canvas.height));
	}

	private static int clamp(int value, int max)
	{
		return Math.max(0, Math.min(Math.max(0, max), value));
	}
}
