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
	/** Stable id. The overlay's saved position is keyed on it, so it never changes. */
	private final String id;
	private volatile String name;
	private volatile GroupStyle style;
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

	/** Built-in groups cannot be deleted, because something has to catch each category. */
	public boolean isBuiltIn()
	{
		return !categories.isEmpty();
	}
}
