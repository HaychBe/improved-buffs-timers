package com.improvedbuffstimers.alert;

import com.google.common.collect.ImmutableSet;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.effect.EffectType;
import java.awt.Color;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Each effect's alert settings, saved as JSON in the plugin's config (per profile).
 */
@Slf4j
public class AlertStore
{
	private static final String KEY = "alerts";
	private static final Type SAVED_TYPE = new TypeToken<Map<String, AlertSettings>>()
	{
	}.getType();

	/** Effects that show a number or count up, so never run out. */
	private static final Set<String> NO_COUNTDOWN = ImmutableSet.of(
		EffectType.BURN_DAMAGE_ACCUMULATED.id(), EffectType.BURN_DAMAGE_NEXT_HIT.id(),
		EffectType.COLOSSEUM_DOOM.id(), EffectType.CURSE_OF_THE_MOONS_BLUE.id(),
		EffectType.CURSE_OF_THE_MOONS_ECLIPSE.id(), EffectType.STONE_OF_JAS_EMPOWERMENT.id(),
		EffectType.FIGHT_CAVES.id(), EffectType.INFERNO.id());

	private final ConfigManager configManager;
	private final Gson gson;
	private volatile Map<String, AlertSettings> settings = Collections.emptyMap();

	public AlertStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	/** Whether alerts make sense for this effect: it has to be a countdown of its own. */
	public static boolean supports(CatalogEntry entry)
	{
		return entry.getCategory() != EffectCategory.BOOST && !NO_COUNTDOWN.contains(entry.getId());
	}

	public void load()
	{
		final Map<String, AlertSettings> loaded = new HashMap<>();
		final String json = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY);
		if (json != null && !json.isEmpty())
		{
			try
			{
				final Map<String, AlertSettings> saved = gson.fromJson(json, SAVED_TYPE);
				if (saved != null)
				{
					for (Map.Entry<String, AlertSettings> e : saved.entrySet())
					{
						if (e.getKey() != null && e.getValue() != null && !e.getValue().isDefault())
						{
							loaded.put(e.getKey(), e.getValue());
						}
					}
				}
			}
			catch (JsonParseException e)
			{
				log.warn("Saved alerts could not be read; starting with none", e);
			}
		}
		settings = Collections.unmodifiableMap(loaded);
	}

	/** Every effect's alert settings that differ from the default, by effect id. Never changed in place. */
	public Map<String, AlertSettings> all()
	{
		return settings;
	}

	/** Replaces every effect's alert settings at once. */
	public void replaceAll(Map<String, AlertSettings> values)
	{
		final Map<String, AlertSettings> next = new HashMap<>();
		for (Map.Entry<String, AlertSettings> e : values.entrySet())
		{
			if (e.getKey() != null && e.getValue() != null && !e.getValue().isDefault())
			{
				next.put(e.getKey(), e.getValue());
			}
		}
		settings = Collections.unmodifiableMap(next);
		configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY, gson.toJson(new TreeMap<>(next), SAVED_TYPE));
	}

	public AlertSettings get(String effectId)
	{
		final AlertSettings s = settings.get(effectId);
		return s != null ? s : AlertSettings.NONE;
	}

	public void set(String effectId, AlertSettings value)
	{
		final Map<String, AlertSettings> next = new HashMap<>(settings);
		// Keep a chosen colour or sound even with everything off, so switching back on remembers it
		if (!value.isDefault())
		{
			next.put(effectId, value);
		}
		else
		{
			next.remove(effectId);
		}
		settings = Collections.unmodifiableMap(next);
		configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY, gson.toJson(new TreeMap<>(next), SAVED_TYPE));
	}

	/**
	 * Flash colours by the id of the line that should flash. When potion timers are shown on
	 * the stats they boost, the potion's flash moves to those stats' lines with it.
	 */
	public Map<String, Color> flashColors(boolean linkBoosts)
	{
		final Map<String, Color> colors = new HashMap<>();
		for (Map.Entry<String, AlertSettings> e : settings.entrySet())
		{
			if (!e.getValue().isFlash())
			{
				continue;
			}
			final Color color = e.getValue().flashColor();
			colors.put(e.getKey(), color);
			if (linkBoosts)
			{
				for (String boostId : EffectFeed.linkedBoosts(e.getKey()))
				{
					colors.putIfAbsent(boostId, color);
				}
			}
		}
		return Collections.unmodifiableMap(colors);
	}
}
