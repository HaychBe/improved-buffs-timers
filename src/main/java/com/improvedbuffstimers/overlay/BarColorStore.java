package com.improvedbuffstimers.overlay;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import java.awt.Color;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * The bar colours the user has chosen for individual effects, for groups drawn as bars.
 * Effects without one use their category's colour.
 */
@Slf4j
public class BarColorStore
{
	private static final String KEY = "barColors";
	/** Effect id to colour as 0xRRGGBB. */
	private static final Type SAVED_TYPE = new TypeToken<Map<String, Integer>>()
	{
	}.getType();

	private final ConfigManager configManager;
	private final Gson gson;
	private volatile Map<String, Color> colors = Collections.emptyMap();

	public BarColorStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	public void load()
	{
		colors = parse(gson, configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY));
	}

	/** Every chosen colour by effect id. Never changed in place. */
	public Map<String, Color> colors()
	{
		return colors;
	}

	@Nullable
	public Color get(String effectId)
	{
		return colors.get(effectId);
	}

	/** @param color the colour to use, or null to go back to the category's colour */
	public void set(String effectId, @Nullable Color color)
	{
		final Map<String, Color> next = new HashMap<>(colors);
		if (color != null)
		{
			next.put(effectId, color);
		}
		else
		{
			next.remove(effectId);
		}
		replaceAll(next);
	}

	/** Replaces every effect's chosen colour at once. */
	public void replaceAll(Map<String, Color> values)
	{
		final Map<String, Color> next = new HashMap<>(values);
		colors = Collections.unmodifiableMap(next);
		if (next.isEmpty())
		{
			configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY);
		}
		else
		{
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY, toJson(gson, next));
		}
	}

	static String toJson(Gson gson, Map<String, Color> colors)
	{
		final Map<String, Integer> saved = new TreeMap<>();
		for (Map.Entry<String, Color> e : colors.entrySet())
		{
			saved.put(e.getKey(), e.getValue().getRGB() & 0xFFFFFF);
		}
		return gson.toJson(saved, SAVED_TYPE);
	}

	static Map<String, Color> parse(Gson gson, @Nullable String json)
	{
		if (json == null || json.isEmpty())
		{
			return Collections.emptyMap();
		}
		try
		{
			final Map<String, Integer> saved = gson.fromJson(json, SAVED_TYPE);
			if (saved == null)
			{
				return Collections.emptyMap();
			}
			final Map<String, Color> loaded = new HashMap<>();
			for (Map.Entry<String, Integer> e : saved.entrySet())
			{
				if (e.getKey() != null && e.getValue() != null)
				{
					loaded.put(e.getKey(), new Color(e.getValue() & 0xFFFFFF));
				}
			}
			return Collections.unmodifiableMap(loaded);
		}
		catch (JsonParseException | NumberFormatException e)
		{
			log.warn("Saved bar colours could not be read; using the usual colours", e);
			return Collections.emptyMap();
		}
	}
}
