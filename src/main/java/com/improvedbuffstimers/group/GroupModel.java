package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;

/**
 * Which groups exist and which of them each effect shows in. An effect can be in any number of
 * groups. One that has never been put anywhere is in the starting group for its category, or in
 * none when that group has been deleted.
 *
 * It is kept the way it always has been saved, as one group the effect "belongs" to and any others
 * it "also" shows in, so that setups move freely between versions. Outside this class and the
 * saving of it there is no difference between the two.
 *
 * Changes are made from the side panel; overlays read on the client thread. Readers only ever
 * see complete snapshots, so no locking is needed on the read side.
 */
public class GroupModel
{
	private volatile List<EffectGroup> groups;
	/** Starting groups that the user has deleted, remembered so that they are not put back. */
	private volatile List<EffectGroup> deleted;
	/** Effect id to group id, only for effects moved out of their category's built-in group. */
	private volatile Map<String, String> moved;
	/** Effect id to the ids of groups it also shows in, on top of the one it belongs to. Never changed in place. */
	private volatile Map<String, Set<String>> also;

	public GroupModel(List<EffectGroup> groups, Map<String, String> moved)
	{
		this(groups, moved, Collections.emptyMap(), Collections.emptyList());
	}

	public GroupModel(List<EffectGroup> groups, Map<String, String> moved, Map<String, Set<String>> also, List<EffectGroup> deleted)
	{
		this.deleted = Collections.unmodifiableList(new ArrayList<>(deleted));
		this.groups = Collections.unmodifiableList(new ArrayList<>(groups));
		this.moved = Collections.unmodifiableMap(new HashMap<>(moved));
		this.also = copyOf(also);
	}

	private static Map<String, Set<String>> copyOf(Map<String, Set<String>> also)
	{
		final Map<String, Set<String>> copy = new HashMap<>();
		for (Map.Entry<String, Set<String>> e : also.entrySet())
		{
			if (!e.getValue().isEmpty())
			{
				copy.put(e.getKey(), Collections.unmodifiableSet(new HashSet<>(e.getValue())));
			}
		}
		return Collections.unmodifiableMap(copy);
	}

	public Map<String, Set<String>> getAlso()
	{
		return also;
	}

	public static GroupModel defaults()
	{
		final List<EffectGroup> list = new ArrayList<>();
		for (EffectCategory category : EffectCategory.values())
		{
			list.add(builtIn(category, null));
		}
		return new GroupModel(list, Collections.emptyMap());
	}

	static EffectGroup builtIn(EffectCategory category, @Nullable GroupStyle style)
	{
		switch (category)
		{
			case COMBAT:
				return new EffectGroup("combat", "Combat", style != null ? style : GroupStyle.ICON_GRID, EnumSet.of(category));
			case COOLDOWN:
				return new EffectGroup("cooldowns", "Cooldowns", style != null ? style : GroupStyle.BARS, EnumSet.of(category));
			case BOOST:
				return new EffectGroup("boosts", "Stat boosts", style != null ? style : GroupStyle.TEXT_LIST, EnumSet.of(category));
			default:
				return new EffectGroup("buffs", "Buffs", style != null ? style : GroupStyle.TEXT_LIST, EnumSet.of(category));
		}
	}

	public List<EffectGroup> getGroups()
	{
		return groups;
	}

	/** The starting groups that the user has deleted. */
	public List<EffectGroup> getDeleted()
	{
		return deleted;
	}

	public Map<String, String> getMoved()
	{
		return moved;
	}

	@Nullable
	public EffectGroup find(String groupId)
	{
		for (EffectGroup group : groups)
		{
			if (group.getId().equals(groupId))
			{
				return group;
			}
		}
		return null;
	}

	/** True when the effect with this id and category shows in the group. */
	public boolean owns(EffectGroup group, String effectId, EffectCategory category)
	{
		if (isHome(group, effectId, category))
		{
			return true;
		}
		final Set<String> extra = also.get(effectId);
		return extra != null && extra.contains(group.getId());
	}

	/** The ids of the groups the effect shows in, in the order the groups are in. */
	public List<String> groupsOf(String effectId, EffectCategory category)
	{
		final List<String> ids = new ArrayList<>();
		for (EffectGroup group : groups)
		{
			if (owns(group, effectId, category))
			{
				ids.add(group.getId());
			}
		}
		return ids;
	}

	/**
	 * True when any group showing the effect is one that draws.
	 *
	 * @param showing whether a group that is not hidden shows just now, such as for being at its place
	 */
	public boolean isShown(String effectId, EffectCategory category, Predicate<EffectGroup> showing)
	{
		for (EffectGroup group : groups)
		{
			if (group.getStyle() != GroupStyle.HIDDEN && owns(group, effectId, category) && showing.test(group))
			{
				return true;
			}
		}
		return false;
	}

	private boolean isHome(EffectGroup group, String effectId, EffectCategory category)
	{
		final String movedTo = moved.get(effectId);
		if (movedTo != null)
		{
			return movedTo.equals(group.getId());
		}
		return group.getCategories().contains(category);
	}

	public synchronized EffectGroup create(String name, GroupStyle style)
	{
		String id;
		int n = groups.size();
		do
		{
			id = "custom" + (++n);
		}
		while (find(id) != null);

		final EffectGroup group = new EffectGroup(id, name, style, Collections.emptySet());
		final List<EffectGroup> next = new ArrayList<>(groups);
		next.add(group);
		groups = Collections.unmodifiableList(next);
		return group;
	}

	/**
	 * Deletes a group. An effect that was in no other group goes back to the starting group for its
	 * category, or is left in none when that is the one being deleted or is already gone.
	 *
	 * @return false when the group does not exist or is the only one left
	 */
	public synchronized boolean delete(String groupId)
	{
		final EffectGroup group = find(groupId);
		if (group == null || groups.size() == 1)
		{
			return false;
		}

		// Read before anything changes: which of its effects are in other groups too
		final Map<CatalogEntry, List<String>> elsewhere = new HashMap<>();
		for (CatalogEntry entry : EffectCatalog.all())
		{
			final List<String> ids = groupsOf(entry.getId(), entry.getCategory());
			if (ids.remove(groupId))
			{
				elsewhere.put(entry, ids);
			}
		}

		// Publish the membership change first so no effect ever points at a missing group
		final Map<String, String> nextMoved = new HashMap<>(moved);
		nextMoved.values().removeIf(groupId::equals);
		final Map<String, Set<String>> nextAlso = new HashMap<>();
		for (Map.Entry<String, Set<String>> e : also.entrySet())
		{
			final Set<String> left = new HashSet<>(e.getValue());
			left.remove(groupId);
			nextAlso.put(e.getKey(), left);
		}
		also = copyOf(nextAlso);
		moved = Collections.unmodifiableMap(nextMoved);

		final List<EffectGroup> next = new ArrayList<>(groups);
		next.remove(group);
		groups = Collections.unmodifiableList(next);
		if (group.isBuiltIn())
		{
			final List<EffectGroup> gone = new ArrayList<>(deleted);
			gone.add(group);
			deleted = Collections.unmodifiableList(gone);
		}

		elsewhere.forEach((entry, ids) ->
		{
			if (!ids.isEmpty())
			{
				put(entry.getId(), entry.getCategory(), ids);
			}
		});
		return true;
	}

	/**
	 * Shows an effect in exactly these groups.
	 *
	 * @param groupIds at least one; any that do not exist are left out, and with none left nothing changes
	 */
	public synchronized void put(String effectId, EffectCategory category, Collection<String> groupIds)
	{
		String starting = null;
		String first = null;
		final Set<String> rest = new HashSet<>();
		for (EffectGroup group : groups)
		{
			if (!groupIds.contains(group.getId()))
			{
				continue;
			}
			if (group.getCategories().contains(category))
			{
				starting = group.getId();
			}
			if (first == null)
			{
				first = group.getId();
			}
			rest.add(group.getId());
		}
		if (first == null)
		{
			return;
		}
		final String home = starting != null ? starting : first;
		rest.remove(home);

		final Map<String, Set<String>> nextAlso = new HashMap<>(also);
		nextAlso.put(effectId, rest);
		final Map<String, String> nextMoved = new HashMap<>(moved);
		if (starting != null)
		{
			// Where it is to begin with: no need to record it
			nextMoved.remove(effectId);
		}
		else
		{
			nextMoved.put(effectId, home);
		}
		also = copyOf(nextAlso);
		moved = Collections.unmodifiableMap(nextMoved);
	}
}
