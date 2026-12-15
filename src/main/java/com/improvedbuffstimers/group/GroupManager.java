package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.overlay.BarRenderer;
import com.improvedbuffstimers.overlay.CompactRenderer;
import com.improvedbuffstimers.overlay.GroupOverlay;
import com.improvedbuffstimers.overlay.IconGridRenderer;
import com.improvedbuffstimers.overlay.RenderOptions;
import com.improvedbuffstimers.overlay.StyleRenderer;
import com.improvedbuffstimers.overlay.TextListRenderer;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import java.util.concurrent.ConcurrentHashMap;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * Loads and saves the groups, keeps one overlay per group registered with RuneLite, and
 * applies the changes made in the side panel.
 */
public class GroupManager
{
	private static final String GROUPS_KEY = "groups";
	private static final String DISABLED_KEY = "disabledEffects";
	/** Prefix of the keys holding each group's fixed corner; see {@link #saveCorner}. */
	public static final String CORNER_KEY_PREFIX = "anchorCorner_";
	/** A test countdown runs through at least this much warning, even with the colour warning off. */
	private static final long MIN_TEST_WARNING_MILLIS = 1000;

	private final Plugin plugin;
	private final OverlayManager overlayManager;
	private final ConfigManager configManager;
	private final Gson gson;
	private final EffectFeed feed;
	private final RenderOptions options;
	private final Runnable openPanel;
	private final Map<GroupStyle, StyleRenderer> renderers = new EnumMap<>(GroupStyle.class);
	private final Map<String, GroupOverlay> overlays = new HashMap<>();
	private final Map<String, List<ActiveEffect>> samples = new ConcurrentHashMap<>();

	private volatile GroupModel model = GroupModel.defaults();
	private volatile Set<String> disabled = Collections.emptySet();
	private volatile boolean layoutMode;
	private volatile long layoutModeSince;
	private volatile int sampleCount = Samples.DEFAULT_COUNT;
	private volatile long testStart;
	private volatile Predicate<String> sampleFirst = id -> false;

	public GroupManager(Plugin plugin, OverlayManager overlayManager, ConfigManager configManager, Gson gson,
		EffectFeed feed, IconCache icons, RenderOptions options, Runnable openPanel)
	{
		this.openPanel = openPanel;
		this.plugin = plugin;
		this.overlayManager = overlayManager;
		this.configManager = configManager;
		this.gson = gson;
		this.feed = feed;
		this.options = options;
		renderers.put(GroupStyle.TEXT_LIST, new TextListRenderer(icons));
		renderers.put(GroupStyle.BARS, new BarRenderer(icons));
		renderers.put(GroupStyle.ICON_GRID, new IconGridRenderer(icons));
		renderers.put(GroupStyle.COMPACT, new CompactRenderer(icons));
	}

	public void start()
	{
		final String json = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, GROUPS_KEY);
		model = GroupStore.fromJson(gson, json, this::legacyStyle);
		feed.setShown((id, category) -> model.ownerOf(id, category).getStyle() != GroupStyle.HIDDEN);
		disabled = loadDisabled();
		feed.setDisabled(disabled);
		for (EffectGroup group : model.getGroups())
		{
			addOverlay(group);
		}
	}

	private Set<String> loadDisabled()
	{
		final String json = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, DISABLED_KEY);
		if (json != null && !json.isEmpty())
		{
			try
			{
				final String[] ids = gson.fromJson(json, String[].class);
				if (ids != null)
				{
					final Set<String> set = new HashSet<>();
					for (String id : ids)
					{
						if (id != null)
						{
							set.add(id);
						}
					}
					return Collections.unmodifiableSet(set);
				}
			}
			catch (JsonParseException e)
			{
				// Unreadable: treat everything as switched on
			}
		}
		return Collections.emptySet();
	}

	public void stop()
	{
		overlays.values().forEach(overlayManager::remove);
		overlays.clear();
		samples.clear();
		layoutMode = false;
	}

	/**
	 * Before the side panel existed, each built-in group's style was an ordinary setting.
	 * Those values seed the groups the first time they are saved.
	 */
	private GroupStyle legacyStyle(EffectCategory category)
	{
		final String key;
		switch (category)
		{
			case COMBAT:
				key = "combatStyle";
				break;
			case COOLDOWN:
				key = "cooldownsStyle";
				break;
			case BOOST:
				key = "boostsStyle";
				break;
			default:
				key = "buffsStyle";
				break;
		}
		return configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, key, GroupStyle.class);
	}

	private void addOverlay(EffectGroup group)
	{
		final GroupOverlay overlay = new GroupOverlay(plugin, group, this, feed, renderers, options, openPanel);
		overlays.put(group.getId(), overlay);
		overlayManager.add(overlay);
	}

	private void changed()
	{
		samples.clear();
		feed.invalidate();
		configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, GROUPS_KEY, GroupStore.toJson(gson, model));
	}

	// ---- read side (overlays, panel) ----

	/** Any one of the plugin's overlays, or null before the groups have been loaded. */
	@Nullable
	public GroupOverlay anyOverlay()
	{
		final EffectGroup first = model.getGroups().isEmpty() ? null : model.getGroups().get(0);
		return first != null ? overlays.get(first.getId()) : null;
	}

	public List<EffectGroup> getGroups()
	{
		return model.getGroups();
	}

	public boolean owns(EffectGroup group, ActiveEffect effect)
	{
		return model.owns(group, effect.getId(), effect.getCategory());
	}

	/** The catalog entries that belong to a group, in catalog order. */
	public List<CatalogEntry> membersOf(EffectGroup group)
	{
		final List<CatalogEntry> members = new ArrayList<>();
		for (CatalogEntry entry : EffectCatalog.all())
		{
			if (model.owns(group, entry.getId(), entry.getCategory()))
			{
				members.add(entry);
			}
		}
		return members;
	}

	public boolean isLayoutMode()
	{
		return layoutMode;
	}

	/** Stand-in effects drawn in layout mode, so a group with nothing active can still be seen and dragged. */
public List<ActiveEffect> samplesFor(EffectGroup group)
	{
		final long test = testStart;
		final long now = System.currentTimeMillis();
		if (test > 0 ? now > Samples.testEnd(test, testWarningMillis(), sampleCount) + options.lingerMillis : now - layoutModeSince > Samples.RESTART_MILLIS)
		{
			// The test countdown has run out, or the ordinary stand-ins have been counting for a
			// while: start the ordinary stand-ins afresh
			testStart = 0;
			layoutModeSince = now;
			samples.clear();
		}
		return samples.computeIfAbsent(group.getId(), id -> Samples.build(membersOf(group), sampleCount,
			disabled::contains, sampleFirst, feed.isLinkBoosts(), layoutModeSince, testStart, testWarningMillis()));
	}

	private long testWarningMillis()
	{
		return Math.max(MIN_TEST_WARNING_MILLIS, options.warningMillis);
	}

	public int getSampleCount()
	{
		return sampleCount;
	}

	/** How many stand-in effects each group shows in layout mode. */
	public void setSampleCount(int count)
	{
		sampleCount = Math.max(1, Math.min(Samples.MAX_COUNT, count));
		samples.clear();
	}

	/** Effects to prefer as stand-ins: those with an alert set, so the alert can be tried. */
	public void setSampleFirst(Predicate<String> sampleFirst)
	{
		this.sampleFirst = sampleFirst;
		samples.clear();
	}

	/**
	 * Restarts every stand-in just above the warning time and lets it run out, so the warning
	 * colour, flashing and alerts can be seen without waiting for a real timer.
	 */
	public void startTestCountdown()
	{
		testStart = System.currentTimeMillis();
		samples.clear();
	}

	/** The stand-ins of every group while a test countdown is running; empty otherwise. */
	public List<ActiveEffect> testSamples()
	{
		if (!layoutMode || testStart == 0)
		{
			return Collections.emptyList();
		}
		final List<ActiveEffect> all = new ArrayList<>();
		for (EffectGroup group : model.getGroups())
		{
			if (group.getStyle() != GroupStyle.HIDDEN)
			{
				all.addAll(samplesFor(group));
			}
		}
		return all;
	}

	/** Call when a display setting changes, so layout mode's stand-ins match it. */
	public void settingsChanged()
	{
		samples.clear();
	}

	public boolean isEnabled(CatalogEntry entry)
	{
		return isEnabled(entry.getId());
	}

	public boolean isEnabled(String effectId)
	{
		return !disabled.contains(effectId);
	}

	// ---- changes from the side panel ----

	/** Switches one effect on or off. A switched-off effect is never shown, in any group. */
	public void setEnabled(CatalogEntry entry, boolean enabled)
	{
		final Set<String> next = new HashSet<>(disabled);
		if (enabled ? next.remove(entry.getId()) : next.add(entry.getId()))
		{
			disabled = Collections.unmodifiableSet(next);
			feed.setDisabled(disabled);
			samples.clear();
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, DISABLED_KEY,
				gson.toJson(next.stream().sorted().toArray(String[]::new)));
		}
	}

	public void setLayoutMode(boolean on)
	{
		layoutModeSince = System.currentTimeMillis();
		testStart = 0;
		samples.clear();
		layoutMode = on;
	}

	public EffectGroup createGroup(String name)
	{
		final EffectGroup group = model.create(name, GroupStyle.TEXT_LIST);
		addOverlay(group);
		changed();
		return group;
	}

	public void deleteGroup(EffectGroup group)
	{
		if (model.delete(group.getId()))
		{
			final GroupOverlay overlay = overlays.remove(group.getId());
			if (overlay != null)
			{
				overlayManager.remove(overlay);
			}
			saveCorner(group, null);
			changed();
		}
	}

	public void rename(EffectGroup group, String name)
	{
		group.setName(name);
		changed();
	}

	public void setStyle(EffectGroup group, GroupStyle style)
	{
		group.setStyle(style);
		changed();
	}

	public void setSort(EffectGroup group, GroupSort sort)
	{
		group.setSort(sort);
		changed();
	}

	public void setAnchor(EffectGroup group, GroupAnchor anchor)
	{
		group.setAnchor(anchor);
		changed();
	}

	/**
	 * The saved position of a group's fixed corner, for groups that grow up or to the left.
	 * RuneLite only saves an overlay's top left, which is not enough to put such a group back
	 * when it starts a session at a different size.
	 */
	@Nullable
	public Point loadCorner(EffectGroup group)
	{
		final String saved = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, CORNER_KEY_PREFIX + group.getId());
		if (saved == null)
		{
			return null;
		}
		final String[] parts = saved.split(",");
		if (parts.length != 2)
		{
			return null;
		}
		try
		{
			return new Point(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	/** @param corner the corner to remember, or null to forget it */
	public void saveCorner(EffectGroup group, @Nullable Point corner)
	{
		final String key = CORNER_KEY_PREFIX + group.getId();
		if (corner == null)
		{
			configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, key, corner.x + "," + corner.y);
		}
	}

	public void setColumns(EffectGroup group, int columns)
	{
		group.setColumns(columns);
		changed();
	}

	public void move(CatalogEntry entry, EffectGroup target)
	{
		model.move(entry.getId(), entry.getCategory(), target.getId());
		changed();
	}

	/** Gives one effect a new group of its own, so it can be placed independently. */
	public EffectGroup popOut(CatalogEntry entry)
	{
		final EffectGroup group = model.create(entry.getName(), GroupStyle.ICON_GRID);
		model.move(entry.getId(), entry.getCategory(), group.getId());
		addOverlay(group);
		changed();
		return group;
	}
}
