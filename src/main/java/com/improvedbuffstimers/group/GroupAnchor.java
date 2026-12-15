package com.improvedbuffstimers.group;

/**
 * Which corner of a group stays put as effects come and go, and so which way it grows.
 */
public enum GroupAnchor
{
	TOP_LEFT("Down and right", false, false),
	BOTTOM_LEFT("Up and right", false, true),
	TOP_RIGHT("Down and left", true, false),
	BOTTOM_RIGHT("Up and left", true, true);

	private final String label;
	private final boolean right;
	private final boolean bottom;

	GroupAnchor(String label, boolean right, boolean bottom)
	{
		this.label = label;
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

	@Override
	public String toString()
	{
		return label;
	}
}
