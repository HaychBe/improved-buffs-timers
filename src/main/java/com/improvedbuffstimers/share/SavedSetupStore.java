package com.improvedbuffstimers.share;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * The setups the user has saved under a name, to switch between. Each is kept as the same text
 * that sharing produces, so loading one goes through the same checks as pasting one.
 */
@Slf4j
public class SavedSetupStore
{
	static final String KEY = "savedSetups";
	static final String CURRENT_KEY = "currentSetup";
	public static final int MAX_SETUPS = 20;
	public static final int MAX_NAME_LENGTH = 30;

	private static final Type SAVED_TYPE = new TypeToken<List<Entry>>()
	{
	}.getType();

	static class Entry
	{
		String name;
		String data;

		Entry(String name, String data)
		{
			this.name = name;
			this.data = data;
		}
	}

	private final ConfigManager configManager;
	private final Gson gson;
	private List<Entry> entries = Collections.emptyList();
	private String current;

	public SavedSetupStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	public void load()
	{
		entries = parse(gson, configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY));
		final String name = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, CURRENT_KEY);
		current = find(entries, name) != null ? find(entries, name).name : null;
	}

	public List<String> names()
	{
		final List<String> names = new ArrayList<>();
		for (Entry e : entries)
		{
			names.add(e.name);
		}
		return names;
	}

	/** The setup last saved or loaded, or null. What is on screen may have changed since. */
	@Nullable
	public String current()
	{
		return current;
	}

	public void setCurrent(@Nullable String name)
	{
		final Entry entry = find(entries, name);
		current = entry != null ? entry.name : null;
		if (current == null)
		{
			configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, CURRENT_KEY);
		}
		else
		{
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, CURRENT_KEY, current);
		}
	}

	public boolean has(String name)
	{
		return find(entries, name) != null;
	}

	public boolean isFull()
	{
		return entries.size() >= MAX_SETUPS;
	}

	@Nullable
	public String data(String name)
	{
		final Entry entry = find(entries, name);
		return entry != null ? entry.data : null;
	}

	/** Saves under a name, replacing a setup that already has it. */
	public void put(String name, String data)
	{
		save(put(entries, name, data));
	}

	public void rename(String from, String to)
	{
		final boolean wasCurrent = current != null && current.equalsIgnoreCase(from);
		save(rename(entries, from, to));
		if (wasCurrent)
		{
			setCurrent(to);
		}
	}

	public void remove(String name)
	{
		save(remove(entries, name));
		setCurrent(current);
	}

	private void save(List<Entry> next)
	{
		entries = next;
		if (next.isEmpty())
		{
			configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY);
		}
		else
		{
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, KEY, gson.toJson(next, SAVED_TYPE));
		}
	}

	// ---- the list itself, kept free of RuneLite so that it can be tested ----

	@Nullable
	static Entry find(List<Entry> list, @Nullable String name)
	{
		if (name != null)
		{
			for (Entry e : list)
			{
				if (e.name.equalsIgnoreCase(name.trim()))
				{
					return e;
				}
			}
		}
		return null;
	}

	static List<Entry> put(List<Entry> list, String name, String data)
	{
		final List<Entry> next = new ArrayList<>();
		boolean replaced = false;
		for (Entry e : list)
		{
			if (e.name.equalsIgnoreCase(name.trim()))
			{
				next.add(new Entry(e.name, data));
				replaced = true;
			}
			else
			{
				next.add(e);
			}
		}
		if (!replaced && next.size() < MAX_SETUPS)
		{
			next.add(new Entry(cleanName(name), data));
		}
		return next;
	}

	static List<Entry> rename(List<Entry> list, String from, String to)
	{
		final Entry taken = find(list, to);
		final Entry moving = find(list, from);
		if (moving == null || (taken != null && taken != moving))
		{
			return list;
		}
		final List<Entry> next = new ArrayList<>();
		for (Entry e : list)
		{
			next.add(e == moving ? new Entry(cleanName(to), e.data) : e);
		}
		return next;
	}

	static List<Entry> remove(List<Entry> list, String name)
	{
		final Entry going = find(list, name);
		final List<Entry> next = new ArrayList<>(list);
		next.remove(going);
		return next;
	}

	static String cleanName(String name)
	{
		String cleaned = name.replaceAll("[<>\\p{Cntrl}]", "").trim();
		if (cleaned.length() > MAX_NAME_LENGTH)
		{
			cleaned = cleaned.substring(0, MAX_NAME_LENGTH).trim();
		}
		return cleaned.isEmpty() ? "Setup" : cleaned;
	}

	static String toJson(Gson gson, List<Entry> list)
	{
		return gson.toJson(list, SAVED_TYPE);
	}

	static List<Entry> parse(Gson gson, @Nullable String json)
	{
		if (json == null || json.isEmpty())
		{
			return Collections.emptyList();
		}
		try
		{
			final List<Entry> saved = gson.fromJson(json, SAVED_TYPE);
			final List<Entry> loaded = new ArrayList<>();
			if (saved != null)
			{
				for (Entry e : saved)
				{
					if (e != null && e.name != null && e.data != null && ShareCodec.looksShared(e.data)
						&& find(loaded, e.name) == null && loaded.size() < MAX_SETUPS)
					{
						loaded.add(new Entry(cleanName(e.name), e.data));
					}
				}
			}
			return loaded;
		}
		catch (JsonParseException e)
		{
			log.warn("Saved setups could not be read", e);
			return Collections.emptyList();
		}
	}
}
