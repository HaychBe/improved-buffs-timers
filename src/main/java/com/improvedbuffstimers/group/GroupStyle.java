package com.improvedbuffstimers.group;

/**
 * How a group of effects is drawn.
 */
public enum GroupStyle
{
	TEXT_LIST("Text list"),
	BARS("Bars"),
	ICON_GRID("Icon grid"),
	COMPACT("Compact (no background)"),
	HIDDEN("Hidden");

	private final String label;

	GroupStyle(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
