package com.improvedbuffstimers.group;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * Where a group shows. With no places it shows everywhere, like any group. Never changed once
 * made: the {@code with} methods give a copy.
 *
 * <p>A place the player points out is kept as a map square (64 by 64 tiles), and for an instanced
 * area as the square the instance was copied from, so it holds for every instance of it.
 */
public final class GroupPlaces
{
	public static final GroupPlaces NONE = new GroupPlaces();
	public static final int MAX_REGIONS = 40;
	private static final int MAX_REGION_ID = 0xFFFF;

	private List<Integer> regions = Collections.emptyList();
	private List<BuiltInPlace> builtIns = Collections.emptyList();
	/** While the group shows, its effects are left out of groups that show everywhere. */
	private Boolean exclusive;

	public List<Integer> getRegions()
	{
		return regions != null ? regions : Collections.emptyList();
	}

	public List<BuiltInPlace> getBuiltIns()
	{
		return builtIns != null ? builtIns : Collections.emptyList();
	}

	public boolean isExclusive()
	{
		return exclusive != null && exclusive;
	}

	/** True when the group shows everywhere. */
	public boolean isEmpty()
	{
		return getRegions().isEmpty() && getBuiltIns().isEmpty();
	}

	public int size()
	{
		return getRegions().size() + getBuiltIns().size();
	}

	/**
	 * @param region  the map square the player is in, or a negative number when not in the game
	 * @param signals the built-in places the game itself says the player is in
	 */
	public boolean matches(int region, Set<BuiltInPlace> signals)
	{
		if (region < 0)
		{
			return false;
		}
		final List<Integer> squares = getRegions();
		for (int i = 0, n = squares.size(); i < n; i++)
		{
			if (squares.get(i) == region)
			{
				return true;
			}
		}
		final List<BuiltInPlace> places = getBuiltIns();
		for (int i = 0, n = places.size(); i < n; i++)
		{
			final BuiltInPlace place = places.get(i);
			if (signals.contains(place) || place.hasRegion(region))
			{
				return true;
			}
		}
		return false;
	}

	private static GroupPlaces of(List<Integer> regions, List<BuiltInPlace> builtIns, @Nullable Boolean exclusive)
	{
		final GroupPlaces p = new GroupPlaces();
		p.regions = Collections.unmodifiableList(regions);
		p.builtIns = Collections.unmodifiableList(builtIns);
		// Only worth remembering while there is a place for it to apply to
		p.exclusive = exclusive != null && exclusive && !(regions.isEmpty() && builtIns.isEmpty()) ? Boolean.TRUE : null;
		return p;
	}

	public GroupPlaces withRegion(int region, boolean on)
	{
		final List<Integer> next = new ArrayList<>(getRegions());
		next.remove(Integer.valueOf(region));
		if (on && next.size() < MAX_REGIONS)
		{
			next.add(region);
		}
		return of(next, new ArrayList<>(getBuiltIns()), exclusive).cleaned();
	}

	public GroupPlaces withBuiltIn(BuiltInPlace place, boolean on)
	{
		final List<BuiltInPlace> next = new ArrayList<>(getBuiltIns());
		next.remove(place);
		if (on)
		{
			next.add(place);
		}
		return of(new ArrayList<>(getRegions()), next, exclusive).cleaned();
	}

	public GroupPlaces withExclusive(boolean on)
	{
		return of(new ArrayList<>(getRegions()), new ArrayList<>(getBuiltIns()), on).cleaned();
	}

	/** A copy with anything unusable dropped. Saved and shared places go through this. */
	public GroupPlaces cleaned()
	{
		final List<Integer> squares = new ArrayList<>();
		for (Integer region : getRegions())
		{
			if (region != null && region >= 0 && region <= MAX_REGION_ID && !squares.contains(region) && squares.size() < MAX_REGIONS)
			{
				squares.add(region);
			}
		}
		final List<BuiltInPlace> places = new ArrayList<>();
		for (BuiltInPlace place : getBuiltIns())
		{
			if (place != null && !places.contains(place))
			{
				places.add(place);
			}
		}
		if (squares.isEmpty() && places.isEmpty())
		{
			return NONE;
		}
		return of(squares, places, exclusive);
	}
}
