package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.EffectCategory;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;

/**
 * A set of effects that are drawn together in one movable overlay.
 */
@Getter
public class EffectGroup
{
	public static final int DEFAULT_COLUMNS = 6;
	public static final int MAX_COLUMNS = 12;

	/** Stable id. The overlay's saved position is keyed on it, so it never changes. */
	private final String id;
	private volatile String name;
	private volatile GroupStyle style;
	private volatile GroupSort sort = GroupSort.DEFAULT;
	private volatile GroupAnchor anchor = GroupAnchor.TOP_LEFT;
	/** Icons per row in the icon grid style. */
	private volatile int columns = DEFAULT_COLUMNS;
	/** What this group sets for itself instead of following the plugin's settings. */
	private volatile GroupLook look = GroupLook.NONE;
	/** Where the group shows; empty for everywhere. */
	private volatile GroupPlaces places = GroupPlaces.NONE;
	/**
	 * Categories whose effects land here unless they have been moved elsewhere. Built-in groups
	 * each own one; groups the user creates own none and only hold effects moved into them.
	 */
	private final Set<EffectCategory> categories;

	public EffectGroup(String id, String name, GroupStyle style, Set<EffectCategory> categories)
	{
		this.id = id;
		this.name = name;
		this.style = style;
		this.categories = categories.isEmpty()
			? Collections.emptySet()
			: Collections.unmodifiableSet(EnumSet.copyOf(categories));
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public void setStyle(GroupStyle style)
	{
		this.style = style;
	}

	public void setSort(GroupSort sort)
	{
		this.sort = sort;
	}

	public void setAnchor(GroupAnchor anchor)
	{
		this.anchor = anchor;
	}

	public void setColumns(int columns)
	{
		this.columns = Math.max(1, Math.min(MAX_COLUMNS, columns));
	}

	public void setLook(GroupLook look)
	{
		this.look = look != null ? look.cleaned() : GroupLook.NONE;
	}

	public void setPlaces(GroupPlaces places)
	{
		this.places = places != null ? places.cleaned() : GroupPlaces.NONE;
	}

	/** True for the groups the plugin starts with, which take in the effects of a category. */
	public boolean isBuiltIn()
	{
		return !categories.isEmpty();
	}
}
