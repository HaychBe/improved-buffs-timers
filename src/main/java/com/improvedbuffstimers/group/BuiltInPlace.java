package com.improvedbuffstimers.group;

import com.google.common.collect.ImmutableSet;
import java.util.Set;

/**
 * Places the plugin knows how to recognise without the player pointing them out. Raids are here
 * because they are not one piece of the map: their rooms are spread out or built afresh each time.
 */
public enum BuiltInPlace
{
	/** Recognised by the game's own "inside the raid" value. */
	CHAMBERS_OF_XERIC("Chambers of Xeric"),
	/** Recognised by the game's own party state. */
	THEATRE_OF_BLOOD("Theatre of Blood"),
	/** Recognised by the map squares its rooms are copied from. The lobby is left out. */
	TOMBS_OF_AMASCUT("Tombs of Amascut",
		14160, 15698, 15700, 14162, 14164, 15186, 15188, 14674, 14676, 15184, 15696, 14672);

	private final String label;
	private final Set<Integer> regions;

	BuiltInPlace(String label, Integer... regions)
	{
		this.label = label;
		this.regions = ImmutableSet.copyOf(regions);
	}

	/** True when this place is recognised by map square and the player is in one of its squares. */
	public boolean hasRegion(int region)
	{
		return regions.contains(region);
	}

	@Override
	public String toString()
	{
		return label;
	}
}
