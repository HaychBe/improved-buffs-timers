package com.improvedbuffstimers.group;

import com.google.common.collect.ImmutableSet;
import java.util.EnumSet;
import java.util.Set;

/**
 * Places the plugin knows how to recognise without the player pointing them out. Raids are here
 * because they are not one piece of the map: their rooms are spread out or built afresh each time. Each also
 * takes in where its party gathers and banks, as that is where people drink before going in.
 */
public enum BuiltInPlace
{
	/** The raid is recognised by the game's own "inside the raid" value; the square is its entrance on Mount Quidamortem. */
	CHAMBERS_OF_XERIC("Chambers of Xeric", 4919),
	/** The raid is recognised by the game's own party state, while in an instance; the square is Ver Sinhaza. */
	THEATRE_OF_BLOOD("Theatre of Blood", 14642),
	/** Recognised by the map squares its rooms are copied from, after that of the entrance hall. */
	TOMBS_OF_AMASCUT("Tombs of Amascut",
		13454, 14160, 15698, 15700, 14162, 14164, 15186, 15188, 14674, 14676, 15184, 15696, 14672);

	/** The Theatre of Blood party state from which the party's raid is under way; 3 is having died in it. */
	private static final int TOB_UNDER_WAY = 2;

	private final String label;
	private final Set<Integer> regions;

	BuiltInPlace(String label, Integer... regions)
	{
		this.label = label;
		this.regions = ImmutableSet.copyOf(regions);
	}

	/**
	 * The places the game's own values say the player is in.
	 *
	 * @param coxInside      {@code VarbitID.RAIDS_CLIENT_INDUNGEON}
	 * @param tobPartyStatus {@code VarbitID.TOB_CLIENT_PARTYSTATUS}
	 * @param inInstance     whether the player is in an instance. The party state changes for the whole
	 *                       party when its raid starts, so on its own it is also true of someone who
	 *                       is not in the raid, wherever they are; the raid is always an instance.
	 */
	public static Set<BuiltInPlace> signalled(int coxInside, int tobPartyStatus, boolean inInstance)
	{
		final Set<BuiltInPlace> signals = EnumSet.noneOf(BuiltInPlace.class);
		if (coxInside == 1)
		{
			signals.add(CHAMBERS_OF_XERIC);
		}
		if (tobPartyStatus >= TOB_UNDER_WAY && inInstance)
		{
			signals.add(THEATRE_OF_BLOOD);
		}
		return signals;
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
