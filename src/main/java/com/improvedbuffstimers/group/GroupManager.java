package com.improvedbuffstimers.group;

import com.google.common.collect.ImmutableSet;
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
import com.improvedbuffstimers.share.SharedGroup;
import com.improvedbuffstimers.share.SharedPosition;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import java.util.concurrent.ConcurrentHashMap;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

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
	/** Prefix of the keys holding where the plugin placed a group; see {@link #savePin}. */
	public static final String PIN_KEY_PREFIX = "placedAt_";
	/** A test countdown runs through at least this much warning, even with the colour warning off. */
	private static final long MIN_TEST_WARNING_MILLIS = 1000;

	private final Plugin plugin;
	private final OverlayManager overlayManager;
	private final ConfigManager configManager;
	private final Gson gson;
	private final EffectFeed feed;
	private final RenderOptions options;
	private final Runnable openPanel;
	private final Supplier<Dimension> window;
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
	/** The map square the player is in, or negative when not in the game or not yet known. */
	private volatile int region = NO_REGION;
	private volatile Set<BuiltInPlace> signals = Collections.emptySet();
	/** Groups with places whose place the player is in. Never changed in place. */
	private volatile Set<String> atTheirPlace = Collections.emptySet();
	/** Effects taken out of the groups that show everywhere, by a group showing at its place: effect id to that group. */
	private volatile Map<String, EffectGroup> claimed = Collections.emptyMap();
	private static final int NO_REGION = -1;

	public GroupManager(Plugin plugin, OverlayManager overlayManager, ConfigManager configManager, Gson gson,
		EffectFeed feed, IconCache icons, RenderOptions options, Runnable openPanel, Supplier<Dimension> window)
	{
		this.window = window;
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
		final String json = read(GROUPS_KEY);
		model = GroupStore.fromJson(gson, json, this::legacyStyle);
		feed.setShown(this::isShown);
		disabled = loadDisabled();
		feed.setDisabled(disabled);
		for (EffectGroup group : model.getGroups())
		{
			addOverlay(group);
		}
		refreshPlaces();
	}

	/** Uses these groups, without saving them or giving them overlays. */
	void setModel(GroupModel model)
	{
		this.model = model;
		refreshPlaces();
	}

	private Set<String> loadDisabled()
	{
		final String json = read(DISABLED_KEY);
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

	/** Not private, so that tests can do without RuneLite's overlays. */
	void addOverlay(EffectGroup group)
	{
		final GroupOverlay overlay = new GroupOverlay(plugin, group, this, feed, renderers, options, openPanel);
		overlays.put(group.getId(), overlay);
		overlayManager.add(overlay);
	}

	private void changed()
	{
		samples.clear();
		feed.invalidate();
		save(GROUPS_KEY, GroupStore.toJson(gson, model));
		refreshPlaces();
	}

	/** Not private, so that tests can do without RuneLite's settings. */
	@Nullable
	String read(String key)
	{
		return configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, key);
	}

	/** Not private, so that tests can do without RuneLite's settings. */
	void save(String key, String json)
	{
		configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, key, json);
	}

	// ---- places ----

	/**
	 * Tells the groups where the player is. Call every game tick; it only does work when the
	 * player has moved to another map square or in or out of a raid.
	 *
	 * @param region  the map square the player is in (the one an instance was copied from), or
	 *                negative when not in the game
	 * @param signals the built-in places the game itself says the player is in
	 * @return true when the player has moved to another map square, or in or out of a raid
	 */
	public synchronized boolean setLocation(int region, Set<BuiltInPlace> signals)
	{
		final boolean moved = region != this.region || !signals.equals(this.signals);
		if (moved)
		{
			this.region = region;
			this.signals = signals;
			refreshPlaces();
		}
		return moved;
	}

	/** The map square the player is in, or negative when not in the game. */
	public int currentRegion()
	{
		return region;
	}

	/** True when the group shows where the player is now: it shows everywhere, or this is one of its places. */
	public boolean isAtPlace(EffectGroup group)
	{
		return group.getPlaces().isEmpty() || atTheirPlace.contains(group.getId());
	}

	/** True when some group is drawing the effect just now, or would if the effect were active. */
	boolean isShown(String effectId, EffectCategory category)
	{
		return model.isShown(effectId, category, group -> layoutMode || isAtPlace(group));
	}

	/**
	 * Works out again which groups are at their place. The panel and the game each call this from
	 * their own thread; one at a time, so that neither can leave behind an answer for the place before.
	 */
	private synchronized void refreshPlaces()
	{
		final int here = region;
		final Set<BuiltInPlace> now = signals;
		final Set<String> active = new HashSet<>();
		final Map<String, EffectGroup> taken = new HashMap<>();
		for (EffectGroup group : model.getGroups())
		{
			final GroupPlaces places = group.getPlaces();
			if (places.isEmpty() || group.getStyle() == GroupStyle.HIDDEN || !places.matches(here, now))
			{
				continue;
			}
			active.add(group.getId());
			if (places.isExclusive())
			{
				for (CatalogEntry entry : membersOf(group))
				{
					taken.putIfAbsent(entry.getId(), group);
				}
			}
		}
		claimed = taken.isEmpty() ? Collections.emptyMap() : taken;
		atTheirPlace = active.isEmpty() ? Collections.emptySet() : active;
		// A potion is only shown on a stat's row while a group is drawing that row
		feed.invalidate();
	}

	public void setPlaces(EffectGroup group, GroupPlaces places)
	{
		group.setPlaces(places);
		changed();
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
		if (!model.owns(group, effect.getId(), effect.getCategory()))
		{
			return false;
		}
		// A group showing at its place can take its effects out of the groups that show everywhere
		return !group.getPlaces().isEmpty() || !claimed.containsKey(effect.getId());
	}

	/** The group's effects that are left out of it just now, each with the group at its place that has taken it. */
	public Map<CatalogEntry, EffectGroup> takenFrom(EffectGroup group)
	{
		final Map<String, EffectGroup> now = claimed;
		if (now.isEmpty() || !group.getPlaces().isEmpty())
		{
			return Collections.emptyMap();
		}
		final Map<CatalogEntry, EffectGroup> taken = new LinkedHashMap<>();
		for (CatalogEntry entry : membersOf(group))
		{
			final EffectGroup by = now.get(entry.getId());
			if (by != null && isEnabled(entry))
			{
				taken.put(entry, by);
			}
		}
		return taken;
	}

	/** The catalog entries that show in a group when they are not turned off, in catalog order. */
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

	/** The effects a group shows: those put in it that are not turned off, in catalog order. */
	public List<CatalogEntry> effectsIn(EffectGroup group)
	{
		final List<CatalogEntry> in = membersOf(group);
		in.removeIf(entry -> !isEnabled(entry));
		return in;
	}

	/** True when the group shows this effect. */
	public boolean isIn(EffectGroup group, CatalogEntry entry)
	{
		return isEnabled(entry) && model.owns(group, entry.getId(), entry.getCategory());
	}

	/** The effects that show nowhere, in catalog order. */
	public List<CatalogEntry> turnedOff()
	{
		final List<CatalogEntry> off = new ArrayList<>();
		for (CatalogEntry entry : EffectCatalog.all())
		{
			if (isTurnedOff(entry.getId(), entry.getCategory()))
			{
				off.add(entry);
			}
		}
		return off;
	}

	/** True when no group shows the effect, hidden or not: it was turned off, or its only group was deleted. */
	public boolean isTurnedOff(String effectId, EffectCategory category)
	{
		return !isEnabled(effectId) || model.groupsOf(effectId, category).isEmpty();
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

	/** Turns an effect off, so that no group shows it. The groups it was in are remembered for {@link #turnOn}. */
	public void turnOff(CatalogEntry entry)
	{
		setEnabled(entry, false);
	}

	/**
	 * Puts an effect back in the groups it was in when it was turned off.
	 *
	 * @return false when there are none left, so that it has to be added to a group instead
	 */
	public boolean turnOn(CatalogEntry entry)
	{
		if (model.groupsOf(entry.getId(), entry.getCategory()).isEmpty())
		{
			return false;
		}
		setEnabled(entry, true);
		return true;
	}

	private void setEnabled(CatalogEntry entry, boolean enabled)
	{
		final Set<String> next = new HashSet<>(disabled);
		if (enabled ? next.remove(entry.getId()) : next.add(entry.getId()))
		{
			replaceDisabled(next);
		}
	}

	/** Adds an effect to a group, or takes it out. Its other groups are left alone; out of its last one, it is turned off. */
	public void setIn(EffectGroup group, CatalogEntry entry, boolean in)
	{
		if (place(group, entry, in))
		{
			changed();
		}
		if (in)
		{
			setEnabled(entry, true);
		}
	}

	/** @return true when the groups the effect is in have changed; the caller saves them */
	private boolean place(EffectGroup group, CatalogEntry entry, boolean in)
	{
		// One that was turned off is in no group as far as the user can see, so it comes back only where it is added
		final List<String> ids = isEnabled(entry) ? model.groupsOf(entry.getId(), entry.getCategory()) : new ArrayList<>();
		if (in ? ids.contains(group.getId()) : !ids.remove(group.getId()))
		{
			return false;
		}
		if (in)
		{
			ids.add(group.getId());
		}
		if (ids.isEmpty())
		{
			turnOff(entry);
			return false;
		}
		model.put(entry.getId(), entry.getCategory(), ids);
		return true;
	}

	/** The ids of the effects that are switched off. Never changed in place. */
	public Set<String> getDisabled()
	{
		return disabled;
	}

	/** Replaces the set of switched-off effects at once. */
	public void replaceDisabled(Set<String> ids)
	{
		final Set<String> next = new HashSet<>(ids);
		disabled = Collections.unmodifiableSet(next);
		feed.setDisabled(disabled);
		samples.clear();
		save(DISABLED_KEY, gson.toJson(next.stream().sorted().toArray(String[]::new)));
	}

	// ---- sharing, pasting and resetting ----

	/** RuneLite's own snap positions that a shared layout may put a group in. */
	private static final Set<String> SNAP_POSITIONS = ImmutableSet.of(
		"TOP_LEFT", "TOP_CENTER", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT", "ABOVE_CHATBOX_RIGHT", "CANVAS_TOP_RIGHT");

	/**
	 * @param only one group to describe on its own, with a full list of what is in it; or null for all
	 */
	public List<SharedGroup> shareGroups(@Nullable EffectGroup only)
	{
		final List<SharedGroup> out = new ArrayList<>();
		for (EffectGroup group : model.getGroups())
		{
			if (only != null && only != group)
			{
				continue;
			}
			final SharedGroup shared = new SharedGroup();
			shared.id = group.getId();
			shared.name = group.getName();
			shared.style = group.getStyle();
			shared.sort = group.getSort();
			shared.anchor = group.getAnchor();
			shared.columns = group.getColumns();
			shared.look = group.getLook().isEmpty() ? null : group.getLook();
			shared.places = group.getPlaces().isEmpty() ? null : group.getPlaces();
			shared.categories = new ArrayList<>(group.getCategories());
			shared.effects = new ArrayList<>();
			for (Map.Entry<String, String> e : model.getMoved().entrySet())
			{
				if (e.getValue().equals(group.getId()))
				{
					shared.effects.add(e.getKey());
				}
			}
			shared.effects.sort(null);
			for (Map.Entry<String, Set<String>> e : model.getAlso().entrySet())
			{
				if (e.getValue().contains(group.getId()))
				{
					if (shared.also == null)
					{
						shared.also = new ArrayList<>();
					}
					shared.also.add(e.getKey());
				}
			}
			if (shared.also != null)
			{
				shared.also.sort(null);
			}
			if (only != null)
			{
				// As extras, so that whoever uses it keeps them in their own groups too
				shared.effects.clear();
				shared.members = new ArrayList<>();
				shared.also = new ArrayList<>();
				for (CatalogEntry entry : effectsIn(group))
				{
					shared.also.add(entry.getId());
				}
			}
			out.add(shared);
		}
		if (only == null)
		{
			for (EffectGroup group : model.getDeleted())
			{
				final SharedGroup shared = new SharedGroup();
				shared.id = group.getId();
				shared.name = group.getName();
				shared.style = GroupStyle.HIDDEN;
				shared.categories = new ArrayList<>(group.getCategories());
				shared.deleted = true;
				out.add(shared);
			}
		}
		return out;
	}

	/** Where each group sits, by group id, measured against a game window of the given size. */
	public Map<String, SharedPosition> sharePositions(@Nullable EffectGroup only, Dimension canvas)
	{
		final Map<String, SharedPosition> out = new TreeMap<>();
		for (EffectGroup group : model.getGroups())
		{
			final GroupOverlay overlay = overlays.get(group.getId());
			if (overlay == null || (only != null && only != group))
			{
				continue;
			}
			final SharedPosition held = overlay.heldAt();
			if (held != null)
			{
				// Still where a setup put it, so hand on exactly that: measuring it again in a window too
				// small to hold it would lose the real place
				out.put(group.getId(), held.named(group.getName()));
				continue;
			}
			final Point location = overlay.getPreferredLocation();
			final OverlayPosition snap = overlay.getPreferredPosition();
			if (snap != null || location == null)
			{
				out.put(group.getId(), SharedPosition.snapped(group.getName(), snap != null ? snap.name() : SharedPosition.DEFAULT));
				continue;
			}
			if (!overlay.hasBeenDrawn())
			{
				// Not laid out yet this session, so where it is on screen is not known
				continue;
			}
			final Point corner = fixedCorner(overlay.getBounds(), location, loadCorner(group), group.getAnchor());
			final Rectangle bounds = overlay.getBounds();
			out.put(group.getId(), SharedPosition.of(group.getName(), corner,
				new Point(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2), canvas));
		}
		return out;
	}

	/**
	 * Where a group's fixed corner is on screen.
	 *
	 * RuneLite keeps an overlay's preferred location relative to whichever edge of the game it
	 * was last dragged nearest, so that location (and the saved corner, which is measured the
	 * same way) cannot be used as a screen position. The overlay's bounds can: RuneLite sets
	 * them to where the top left was actually drawn.
	 *
	 * @param bounds      where the overlay was last drawn
	 * @param location    the overlay's preferred location
	 * @param savedCorner the group's saved fixed corner, measured like {@code location}; or null
	 */
	static Point fixedCorner(Rectangle bounds, Point location, @Nullable Point savedCorner, GroupAnchor anchor)
	{
		if (anchor == GroupAnchor.TOP_LEFT)
		{
			return new Point(bounds.x, bounds.y);
		}
		if (savedCorner != null)
		{
			// Still right when the group is not being drawn just now and so has no size
			return new Point(bounds.x + savedCorner.x - location.x, bounds.y + savedCorner.y - location.y);
		}
		return new Point(bounds.x + (anchor.isRight() ? bounds.width : 0), bounds.y + (anchor.isBottom() ? bounds.height : 0));
	}

	/**
	 * True once every group has been laid out by RuneLite, which happens when the game is
	 * showing. Until then positions on screen cannot be read.
	 */
	public boolean positionsKnown()
	{
		for (GroupOverlay overlay : overlays.values())
		{
			if (!overlay.hasBeenDrawn())
			{
				return false;
			}
		}
		return true;
	}

	/**
	 * Replaces every group. Anything missing or unusable in the list falls back to the starting
	 * groups, so an empty list resets them.
	 */
	public void replaceGroups(List<SharedGroup> shared)
	{
		final Map<String, GroupAnchor> grew = new HashMap<>();
		for (EffectGroup group : model.getGroups())
		{
			final GroupOverlay overlay = overlays.get(group.getId());
			if (overlay == null)
			{
				continue;
			}
			if (!group.isBuiltIn())
			{
				// A new group that happens to reuse this one's id must not turn up in its old place
				overlayManager.resetOverlay(overlay);
				forgetPlace(group);
			}
			else
			{
				grew.put(group.getId(), group.getAnchor());
				// Where it is right now, which RuneLite otherwise only saves when the user drags it
				overlayManager.saveOverlay(overlay);
			}
			overlayManager.remove(overlay);
		}
		overlays.clear();

		model = GroupStore.fromJson(gson, gson.toJson(shared), category -> null);
		for (EffectGroup group : model.getGroups())
		{
			final GroupAnchor before = grew.get(group.getId());
			if (before != null && before != group.getAnchor())
			{
				// Saved for a different corner of the group, so it would put this one out by the group's size
				forgetPlace(group);
			}
			addOverlay(group);
		}
		changed();
	}

	/**
	 * Adds one shared group alongside the existing ones. A starting group updates the user's
	 * matching starting group, and a group with the name of one the user already made updates
	 * that one, so pasting the same group twice does not pile up copies. Its effects stay in the
	 * user's other groups as well.
	 */
	public EffectGroup importGroup(SharedGroup shared)
	{
		EffectGroup target = null;
		final boolean builtIn = shared.categories != null && !shared.categories.isEmpty();
		for (EffectGroup group : model.getGroups())
		{
			if (builtIn ? group.getCategories().contains(shared.categories.get(0))
				: !group.isBuiltIn() && group.getName().equalsIgnoreCase(shared.name))
			{
				target = group;
				break;
			}
		}
		final GroupStyle style = shared.style != null ? shared.style : GroupStyle.TEXT_LIST;
		if (target == null)
		{
			target = model.create(shared.name, style);
			addOverlay(target);
		}
		target.setName(shared.name);
		target.setStyle(style);
		if (shared.sort != null)
		{
			target.setSort(shared.sort);
		}
		if (shared.anchor != null)
		{
			target.setAnchor(shared.anchor);
		}
		if (shared.columns != null)
		{
			target.setColumns(shared.columns);
		}
		target.setLook(shared.look);
		target.setPlaces(shared.places);

		final Set<String> wanted = new HashSet<>();
		for (List<String> ids : Arrays.asList(shared.members != null ? shared.members : shared.effects, shared.also))
		{
			if (ids != null)
			{
				wanted.addAll(ids);
			}
		}
		addAll(target, entry -> wanted.contains(entry.getId()));
		changed();
		return target;
	}

	/** Adds every effect that fits to a group, turning on any that were off. The caller saves the groups. */
	private void addAll(EffectGroup group, Predicate<CatalogEntry> wanted)
	{
		final Set<String> off = new HashSet<>(disabled);
		for (CatalogEntry entry : EffectCatalog.all())
		{
			if (wanted.test(entry))
			{
				place(group, entry, true);
				off.remove(entry.getId());
			}
		}
		if (off.size() != disabled.size())
		{
			replaceDisabled(off);
		}
	}

	/**
	 * Moves groups to shared positions.
	 *
	 * @param canvas the size of the game window now
	 * @param added  groups just added from the same shared text, by the id they had there
	 * @return how many groups were moved
	 */
	public int applyPositions(Map<String, SharedPosition> positions, Dimension canvas, Map<String, EffectGroup> added)
	{
		int moved = 0;
		for (Map.Entry<String, SharedPosition> e : positions.entrySet())
		{
			final SharedPosition position = e.getValue();
			EffectGroup group = added.get(e.getKey());
			if (group == null)
			{
				group = match(e.getKey(), position.name);
			}
			final GroupOverlay overlay = group != null ? overlays.get(group.getId()) : null;
			if (overlay != null)
			{
				place(group, overlay, position, canvas);
				moved++;
			}
		}
		return moved;
	}

	/** The user's group that a shared position is meant for: the same id where that is the same group, else the same name. */
	@Nullable
	private EffectGroup match(String id, @Nullable String name)
	{
		final EffectGroup byId = model.find(id);
		if (byId != null && (byId.isBuiltIn() || name == null || byId.getName().equalsIgnoreCase(name)))
		{
			return byId;
		}
		if (name != null)
		{
			for (EffectGroup group : model.getGroups())
			{
				if (group.getName().equalsIgnoreCase(name))
				{
					return group;
				}
			}
		}
		return null;
	}

	private void place(EffectGroup group, GroupOverlay overlay, SharedPosition position, Dimension canvas)
	{
		// Resetting first puts the overlay back to being measured from the top left of the game,
		// whichever edge it was measured from before. Only then is a screen position what it expects.
		overlayManager.resetOverlay(overlay);
		if (position.snap != null)
		{
			forgetPlace(group);
			if (SNAP_POSITIONS.contains(position.snap))
			{
				overlay.setPreferredPosition(OverlayPosition.valueOf(position.snap));
				overlayManager.saveOverlay(overlay);
			}
			overlay.placed(null, null);
			return;
		}

		final Point corner = position.resolve(canvas);
		final boolean anchored = group.getAnchor() != GroupAnchor.TOP_LEFT;
		saveCorner(group, anchored ? corner : null);
		// For a group that grows up or left this is only a starting point: the overlay moves its
		// top left to suit its size the next time it is drawn
		overlay.setPreferredLocation(corner);
		overlayManager.saveOverlay(overlay);
		savePin(group, position);
		overlay.placed(anchored ? corner : null, position);
	}

	/** Puts every group back where RuneLite places a new overlay. */
	public void resetPositions()
	{
		for (EffectGroup group : model.getGroups())
		{
			final GroupOverlay overlay = overlays.get(group.getId());
			if (overlay != null)
			{
				forgetPlace(group);
				overlayManager.resetOverlay(overlay);
				overlay.placed(null, null);
			}
		}
	}

	public void setLayoutMode(boolean on)
	{
		layoutModeSince = System.currentTimeMillis();
		testStart = 0;
		samples.clear();
		layoutMode = on;
		feed.invalidate();
	}

	/** Makes a group that shows these effects at these places, or everywhere when there are none. */
	public EffectGroup createGroup(String name, GroupPlaces places, Collection<CatalogEntry> effects)
	{
		final EffectGroup group = model.create(name, GroupStyle.TEXT_LIST);
		group.setPlaces(places);
		addAll(group, effects::contains);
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
				// A new group that happens to reuse this one's id must not turn up in its old place
				overlayManager.resetOverlay(overlay);
				forgetPlace(group);
				overlayManager.remove(overlay);
			}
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

	/** The size of the game window that overlays are placed in. */
	public Dimension windowSize()
	{
		return window.get();
	}

	/** Where the plugin placed a group and is still holding it, or null. */
	@Nullable
	public SharedPosition loadPin(EffectGroup group)
	{
		final String saved = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, PIN_KEY_PREFIX + group.getId());
		if (saved == null)
		{
			return null;
		}
		try
		{
			return gson.fromJson(saved, SharedPosition.class);
		}
		catch (JsonParseException e)
		{
			return null;
		}
	}

	/** @param position the place to hold the group at in windows of other sizes, or null to forget it */
	public void savePin(EffectGroup group, @Nullable SharedPosition position)
	{
		final String key = PIN_KEY_PREFIX + group.getId();
		if (position == null)
		{
			configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, key, gson.toJson(position));
		}
	}

	private void forgetPlace(EffectGroup group)
	{
		saveCorner(group, null);
		savePin(group, null);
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

	public void setLook(EffectGroup group, GroupLook look)
	{
		group.setLook(look);
		changed();
	}

	public void setColumns(EffectGroup group, int columns)
	{
		group.setColumns(columns);
		changed();
	}

	/** Moves an effect out of a group into a new one of its own, so it can be placed independently. */
	public EffectGroup popOut(CatalogEntry entry, EffectGroup from)
	{
		final EffectGroup group = model.create(entry.getName(), GroupStyle.ICON_GRID);
		// Added before it is taken out, so that it is never in no group at all
		place(group, entry, true);
		place(from, entry, false);
		addOverlay(group);
		changed();
		return group;
	}
}
