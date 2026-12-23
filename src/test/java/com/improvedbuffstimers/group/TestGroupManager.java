package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.overlay.RenderOptions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Keeps what it saves in a map, and gives groups no overlays, so that it runs without RuneLite. */
public class TestGroupManager extends GroupManager
{
	/** What would be in RuneLite's settings, by key. */
	public final Map<String, String> saved = new HashMap<>();

	public TestGroupManager()
	{
		super(null, null, null, new Gson(), new EffectFeed(null, null), null, new RenderOptions(), null, null);
	}

	@Override
	String read(String key)
	{
		return saved.get(key);
	}

	@Override
	void save(String key, String json)
	{
		saved.put(key, json);
	}

	@Override
	void addOverlay(EffectGroup group)
	{
	}

	/** The group with this name. */
	public EffectGroup named(String name)
	{
		return getGroups().stream().filter(g -> g.getName().equals(name)).findFirst().get();
	}

	/** The ids of the effects a group shows, in alphabetical order. */
	public List<String> idsIn(String name)
	{
		return effectsIn(named(name)).stream().map(e -> e.getId()).sorted().collect(Collectors.toList());
	}
}
