package com.improvedbuffstimers.share;

/**
 * The parts of a setup that can be shared, pasted in or reset independently.
 */
public enum SharePart
{
	GROUPS("Groups, their styles and effects"),
	POSITIONS("Positions on screen"),
	EFFECT_SETTINGS("Alerts, bar colours and switched-off effects"),
	APPEARANCE("Colours, sizes and font");

	private final String label;

	SharePart(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
