package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.EffectCategory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Which groups exist and which group each effect belongs to. Every effect is in exactly one
 * group: the one it was moved to, or otherwise the built-in group for its category.
 *
 * Changes are made from the side panel; overlays read on the client thread. Readers only ever
 * see complete snapshots, so no locking is needed on the read side.
 */
public class GroupModel
{
	private volatile List<EffectGroup> groups;
	/** Effect id to group id, only for effects moved out of their category's built-in group. */
	private volatile Map<String, String> moved;

	public GroupModel(List<EffectGroup> groups, Map<String, String> moved)
	{
		this.groups = Collections.unmodifiableList(new ArrayList<>(groups));
		this.moved = Collections.unmodifiableMap(new HashMap<>(moved));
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

	/** True when the effect with this id and category belongs to the group. */
	public boolean owns(EffectGroup group, String effectId, EffectCategory category)
	{
		final String movedTo = moved.get(effectId);
		if (movedTo != null)
		{
			return movedTo.equals(group.getId());
		}
		return group.getCategories().contains(category);
	}

	public EffectGroup ownerOf(String effectId, EffectCategory category)
	{
		for (EffectGroup group : groups)
		{
			if (owns(group, effectId, category))
			{
				return group;
			}
		}
		// Unreachable while every category has a built-in group
		return groups.get(0);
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
	 * Deletes a group the user created. Its effects go back to their category's built-in group.
	 *
	 * @return false when the group is built in or does not exist
	 */
	public synchronized boolean delete(String groupId)
	{
		final EffectGroup group = find(groupId);
		if (group == null || group.isBuiltIn())
		{
			return false;
		}

		final Map<String, String> nextMoved = new HashMap<>(moved);
		nextMoved.values().removeIf(groupId::equals);
		final List<EffectGroup> next = new ArrayList<>(groups);
		next.remove(group);

		// Publish the membership change first so no effect ever points at a missing group
		moved = Collections.unmodifiableMap(nextMoved);
		groups = Collections.unmodifiableList(next);
		return true;
	}

	/** Moves one effect into a group. */
	public synchronized void move(String effectId, EffectCategory category, String groupId)
	{
		final EffectGroup target = find(groupId);
		if (target == null)
		{
			return;
		}

		final Map<String, String> next = new HashMap<>(moved);
		if (target.getCategories().contains(category))
		{
			// Back to where it lives by default: no need to record it
			next.remove(effectId);
		}
		else
		{
			next.put(effectId, groupId);
		}
		moved = Collections.unmodifiableMap(next);
	}
}
