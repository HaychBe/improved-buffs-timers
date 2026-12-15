package com.improvedbuffstimers.effect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The full list of effects the plugin knows about.
 */
public final class EffectCatalog
{
	private static final List<CatalogEntry> ALL = build();

	private EffectCatalog()
	{
	}

	public static List<CatalogEntry> all()
	{
		return ALL;
	}

	private static List<CatalogEntry> build()
	{
		final List<CatalogEntry> list = new ArrayList<>();
		final Set<String> names = new HashSet<>();
		for (EffectType type : EffectType.values())
		{
			// Two effects can share a display name (the two overloads); tell them apart in lists.
			String name = type.getDisplayName();
			if (!names.add(name))
			{
				name = name + " (" + type.name().toLowerCase().replace('_', ' ') + ")";
			}
			list.add(new CatalogEntry(type.id(), name, type.getCategory(), type.getIcon()));
		}
		list.addAll(BoostTracker.catalog());
		return Collections.unmodifiableList(list);
	}
}
