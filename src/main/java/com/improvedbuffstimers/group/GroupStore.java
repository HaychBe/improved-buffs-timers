package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;

/**
 * Turns the groups into JSON for saving in the plugin's config, and back. Loading is forgiving:
 * anything unreadable or inconsistent falls back to defaults so a bad save never hides effects.
 */
@Slf4j
public final class GroupStore
{
	private static final class SavedGroup
	{
		String id;
		String name;
		GroupStyle style;
		GroupSort sort;
		GroupAnchor anchor;
		Integer columns;
		GroupLook look;
		GroupPlaces places;
		List<EffectCategory> categories;
		List<String> effects;
		/** Effects shown here on top of the group they belong to. Left out when there are none. */
		List<String> also;
		/**
		 * True for a starting group the user has deleted, saved so that it is not put back. Versions
		 * before this was added see a group that is hidden.
		 */
		Boolean deleted;
	}

	private GroupStore()
	{
	}

	public static String toJson(Gson gson, GroupModel model)
	{
		final List<SavedGroup> out = new ArrayList<>();
		for (EffectGroup group : model.getGroups())
		{
			final SavedGroup saved = new SavedGroup();
			saved.id = group.getId();
			saved.name = group.getName();
			saved.style = group.getStyle();
			saved.sort = group.getSort();
			saved.anchor = group.getAnchor();
			saved.columns = group.getColumns();
			saved.look = group.getLook().isEmpty() ? null : group.getLook();
			saved.places = group.getPlaces().isEmpty() ? null : group.getPlaces();
			saved.categories = new ArrayList<>(group.getCategories());
			saved.effects = new ArrayList<>();
			for (Map.Entry<String, String> e : model.getMoved().entrySet())
			{
				if (e.getValue().equals(group.getId()))
				{
					saved.effects.add(e.getKey());
				}
			}
			saved.effects.sort(null);
			for (Map.Entry<String, Set<String>> e : model.getAlso().entrySet())
			{
				if (e.getValue().contains(group.getId()))
				{
					if (saved.also == null)
					{
						saved.also = new ArrayList<>();
					}
					saved.also.add(e.getKey());
				}
			}
			if (saved.also != null)
			{
				saved.also.sort(null);
			}
			out.add(saved);
		}
		for (EffectGroup group : model.getDeleted())
		{
			final SavedGroup saved = new SavedGroup();
			saved.id = group.getId();
			saved.name = group.getName();
			saved.style = GroupStyle.HIDDEN;
			saved.categories = new ArrayList<>(group.getCategories());
			saved.deleted = true;
			out.add(saved);
		}
		return gson.toJson(out);
	}

	/**
	 * @param json        saved groups, or null when nothing has been saved yet
	 * @param firstStyles style to give a built-in group when it is created fresh, or null for its default
	 */
	public static GroupModel fromJson(Gson gson, @Nullable String json, Function<EffectCategory, GroupStyle> firstStyles)
	{
		final List<EffectGroup> groups = new ArrayList<>();
		final Map<String, String> moved = new HashMap<>();
		final Map<String, Set<String>> also = new HashMap<>();
		final Set<String> ids = new HashSet<>();
		final Set<EffectCategory> owned = EnumSet.noneOf(EffectCategory.class);
		final List<EffectGroup> deleted = new ArrayList<>();

		SavedGroup[] saved = null;
		if (json != null && !json.isEmpty())
		{
			try
			{
				saved = gson.fromJson(json, SavedGroup[].class);
			}
			catch (JsonParseException e)
			{
				log.warn("Saved groups could not be read; using the default groups", e);
			}
		}

		if (saved != null)
		{
			for (SavedGroup s : saved)
			{
				if (s == null || s.id == null || s.id.isEmpty() || !ids.add(s.id))
				{
					continue;
				}

				final Set<EffectCategory> categories = EnumSet.noneOf(EffectCategory.class);
				if (s.categories != null)
				{
					for (EffectCategory c : s.categories)
					{
						// A category can only have one home
						if (c != null && owned.add(c))
						{
							categories.add(c);
						}
					}
				}

				final EffectGroup group = new EffectGroup(s.id,
					s.name == null || s.name.trim().isEmpty() ? "Group" : s.name,
					s.style != null ? s.style : GroupStyle.TEXT_LIST,
					categories);
				if (s.deleted != null && s.deleted)
				{
					if (group.isBuiltIn())
					{
						deleted.add(group);
					}
					continue;
				}
				if (s.sort != null)
				{
					group.setSort(s.sort);
				}
				if (s.anchor != null)
				{
					group.setAnchor(s.anchor);
				}
				if (s.columns != null)
				{
					group.setColumns(s.columns);
				}
				group.setLook(s.look);
				group.setPlaces(s.places);
				groups.add(group);

				if (s.effects != null)
				{
					for (String effectId : s.effects)
					{
						if (effectId != null)
						{
							moved.putIfAbsent(effectId, s.id);
						}
					}
				}
				if (s.also != null)
				{
					for (String effectId : s.also)
					{
						if (effectId != null)
						{
							also.computeIfAbsent(effectId, k -> new HashSet<>()).add(s.id);
						}
					}
				}
			}
		}

		if (groups.isEmpty())
		{
			// There has to be something to show effects in
			for (EffectGroup group : deleted)
			{
				owned.removeAll(group.getCategories());
				ids.remove(group.getId());
			}
			deleted.clear();
		}

		// Every category starts with a group of its own, unless the user has deleted it
		for (EffectCategory category : EffectCategory.values())
		{
			if (!owned.contains(category))
			{
				EffectGroup group = GroupModel.builtIn(category, firstStyles.apply(category));
				if (!ids.add(group.getId()))
				{
					group = new EffectGroup(group.getId() + "-" + category.name().toLowerCase(), group.getName(),
						group.getStyle(), group.getCategories());
					ids.add(group.getId());
				}
				groups.add(group);
			}
		}

		return new GroupModel(groups, moved, also, deleted);
	}
}
