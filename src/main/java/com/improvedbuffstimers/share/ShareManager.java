package com.improvedbuffstimers.share;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import com.improvedbuffstimers.alert.AlertSettings;
import com.improvedbuffstimers.alert.AlertStore;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupManager;
import com.improvedbuffstimers.overlay.BarColorStore;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.runelite.client.config.ConfigManager;

/**
 * Copies the user's setup out as text, applies one pasted in, and resets parts of it to their
 * defaults. Call from the Swing thread, like the rest of the side panel's changes.
 */
public class ShareManager
{
	/**
	 * The settings that travel with a shared setup: how things look. Left out on purpose are
	 * the alert volume, which is personal, and the plugin's internal keys.
	 */
	static final List<String> APPEARANCE_KEYS = ImmutableList.of(
		"showIcons", "nameColor", "timeColor", "warningColor", "warningSeconds", "flashWarning",
		"boostsShown", "showNextBoostChange", "linkBoostTimers",
		"iconSize", "barWidth", "barHeight", "compactSize", "font", "textSize",
		"lingerSeconds", "textListBackground", "gridTimeInside");

	private final GroupManager groups;
	private final AlertStore alerts;
	private final BarColorStore barColors;
	private final ConfigManager configManager;
	private final Gson gson;
	private final Supplier<Dimension> canvas;
	private final Runnable alertsChanged;
	private final Runnable barColorsChanged;
	private final Set<String> knownEffects = new HashSet<>();

	/** The setup as it was before the last paste or reset, for undoing it. Not kept between sessions. */
	private SharePayload undo;
	/** The saved setup that was current before the last paste, reset or load. */
	private String undoCurrent;
	private final SavedSetupStore saved;

	/**
	 * @param canvas the size of the game window, which positions are measured against
	 */
	public ShareManager(GroupManager groups, AlertStore alerts, BarColorStore barColors, ConfigManager configManager,
		Gson gson, Supplier<Dimension> canvas, Runnable alertsChanged, Runnable barColorsChanged)
	{
		this(groups, alerts, barColors, configManager, gson, canvas, alertsChanged, barColorsChanged, new SavedSetupStore(configManager, gson));
		saved.load();
	}

	/** For tests, which have no RuneLite settings to load the saved setups from. */
	ShareManager(GroupManager groups, AlertStore alerts, BarColorStore barColors, ConfigManager configManager,
		Gson gson, Supplier<Dimension> canvas, Runnable alertsChanged, Runnable barColorsChanged, SavedSetupStore saved)
	{
		this.groups = groups;
		this.alerts = alerts;
		this.barColors = barColors;
		this.configManager = configManager;
		this.gson = gson;
		this.canvas = canvas;
		this.alertsChanged = alertsChanged;
		this.barColorsChanged = barColorsChanged;
		this.saved = saved;
		for (CatalogEntry entry : EffectCatalog.all())
		{
			knownEffects.add(entry.getId());
		}
	}

	/**
	 * @param only one group to share on its own, or null for the whole setup
	 * @return text to hand to someone else
	 */
	public String export(Set<SharePart> parts, @Nullable EffectGroup only)
	{
		return ShareCodec.encode(gson, build(parts, only));
	}

	/**
	 * Positions are measured on screen, so they can only be read, and sensibly set, once the
	 * game is showing.
	 */
	public boolean positionsReadable()
	{
		return groups.positionsKnown();
	}

	/** Reads pasted text. Nothing is changed until {@link #apply}. */
	public SharePayload read(String text) throws ShareException
	{
		final SharePayload payload = ShareCodec.decode(gson, text);
		ShareCodec.clean(payload, knownEffects::contains, APPEARANCE_KEYS::contains);
		leaveOutTurnedOff(payload);
		if (partsIn(payload).isEmpty())
		{
			throw new ShareException("That setup has nothing in it.");
		}
		return payload;
	}

	/**
	 * A single group shared by an older version can list effects that were turned off. Those are left
	 * out of it, rather than turned off in every group of whoever is using it.
	 */
	static void leaveOutTurnedOff(SharePayload p)
	{
		if (!p.one || p.groups == null || p.disabled == null)
		{
			return;
		}
		for (SharedGroup group : p.groups)
		{
			for (List<String> ids : Arrays.asList(group.members, group.effects, group.also))
			{
				if (ids != null)
				{
					ids.removeAll(p.disabled);
				}
			}
		}
		p.disabled = null;
	}

	public static Set<SharePart> partsIn(SharePayload p)
	{
		final Set<SharePart> parts = EnumSet.noneOf(SharePart.class);
		if (p.groups != null && !p.groups.isEmpty())
		{
			parts.add(SharePart.GROUPS);
		}
		if (p.positions != null && !p.positions.isEmpty())
		{
			parts.add(SharePart.POSITIONS);
		}
		if (p.disabled != null || p.alerts != null || p.barColors != null)
		{
			parts.add(SharePart.EFFECT_SETTINGS);
		}
		if (p.appearance != null)
		{
			parts.add(SharePart.APPEARANCE);
		}
		return parts;
	}

	/** Applies the chosen parts of a setup read with {@link #read}. Can be undone once. */
	public void apply(SharePayload payload, Set<SharePart> parts)
	{
		remember();
		applyParts(payload, parts);
	}

	/** Puts the chosen parts back to how the plugin starts out. Can be undone once. */
	public void reset(Set<SharePart> parts)
	{
		remember();
		final SharePayload defaults = new SharePayload();
		defaults.groups = new ArrayList<>();
		defaults.disabled = new ArrayList<>();
		defaults.alerts = new HashMap<>();
		defaults.barColors = new HashMap<>();
		defaults.appearance = new HashMap<>();
		if (parts.contains(SharePart.GROUPS))
		{
			groups.replaceGroups(defaults.groups);
		}
		if (parts.contains(SharePart.POSITIONS))
		{
			groups.resetPositions();
		}
		final Set<SharePart> rest = EnumSet.copyOf(parts);
		rest.remove(SharePart.GROUPS);
		rest.remove(SharePart.POSITIONS);
		applyParts(defaults, rest);
	}

	public boolean canUndo()
	{
		return undo != null;
	}

	/** Puts everything back to how it was before the last paste or reset. */
	public void undo()
	{
		final SharePayload before = undo;
		if (before != null)
		{
			undo = null;
			applyParts(before, EnumSet.allOf(SharePart.class));
			saved.setCurrent(undoCurrent);
		}
	}

	private void remember()
	{
		undo = build(EnumSet.allOf(SharePart.class), null);
		undoCurrent = saved.current();
	}

	// ---- saved setups ----

	/** Reads the saved setups again, after the RuneLite profile changes. */
	public void reloadSaved()
	{
		saved.load();
		undo = null;
	}

	public List<String> savedNames()
	{
		return saved.names();
	}

	/** The setup last saved or loaded, or null. It is a snapshot: later changes are not in it until it is saved again. */
	@Nullable
	public String currentSaved()
	{
		return saved.current();
	}

	public boolean hasSaved(String name)
	{
		return saved.has(name);
	}

	public boolean savedFull()
	{
		return saved.isFull();
	}

	/** Saves everything as it is now under a name, replacing a setup that already has that name. */
	public void saveAs(String name)
	{
		saved.put(name, ShareCodec.encode(gson, build(EnumSet.allOf(SharePart.class), null)));
		saved.setCurrent(name);
	}

	/** Keeps the chosen parts of a pasted setup under a name, without using it now. */
	public void keep(String name, SharePayload payload, Set<SharePart> parts)
	{
		final SharePayload p = new SharePayload();
		if (parts.contains(SharePart.GROUPS))
		{
			p.groups = payload.groups;
		}
		if (parts.contains(SharePart.POSITIONS))
		{
			p.positions = payload.positions;
		}
		if (parts.contains(SharePart.EFFECT_SETTINGS))
		{
			p.disabled = payload.disabled;
			p.alerts = payload.alerts;
			p.barColors = payload.barColors;
		}
		if (parts.contains(SharePart.APPEARANCE))
		{
			p.appearance = payload.appearance;
		}
		saved.put(name, ShareCodec.encode(gson, p));
	}

	/** The text to share for a saved setup, or null when there is none of that name. */
	@Nullable
	public String savedText(String name)
	{
		return saved.data(name);
	}

	/** Reads a saved setup. Nothing is changed until {@link #load}. */
	public SharePayload readSaved(String name) throws ShareException
	{
		final String data = saved.data(name);
		if (data == null)
		{
			throw new ShareException("That saved setup no longer exists.");
		}
		return read(data);
	}

	/** Switches to the chosen parts of a saved setup read with {@link #readSaved}. Can be undone once. */
	public void load(String name, SharePayload payload, Set<SharePart> parts)
	{
		remember();
		applyParts(payload, parts);
		saved.setCurrent(name);
	}

	public void renameSaved(String from, String to)
	{
		saved.rename(from, to);
	}

	public void deleteSaved(String name)
	{
		saved.remove(name);
	}

	private SharePayload build(Set<SharePart> parts, @Nullable EffectGroup only)
	{
		final SharePayload p = new SharePayload();
		p.one = only != null;

		Set<String> scope = null;
		if (only != null)
		{
			scope = new HashSet<>();
			for (CatalogEntry entry : groups.effectsIn(only))
			{
				scope.add(entry.getId());
			}
		}

		if (parts.contains(SharePart.GROUPS))
		{
			p.groups = groups.shareGroups(only);
		}
		if (parts.contains(SharePart.POSITIONS))
		{
			p.positions = groups.sharePositions(only, canvas.get());
		}
		if (parts.contains(SharePart.EFFECT_SETTINGS))
		{
			if (scope != null)
			{
				p.scope = new ArrayList<>(scope);
				Collections.sort(p.scope);
			}
			if (only == null)
			{
				// One group on its own carries only what it shows, so it has nothing to say about what is off
				p.disabled = new ArrayList<>(groups.getDisabled());
				Collections.sort(p.disabled);
			}
			p.alerts = new TreeMap<>();
			for (Map.Entry<String, AlertSettings> e : alerts.all().entrySet())
			{
				if (scope == null || scope.contains(e.getKey()))
				{
					p.alerts.put(e.getKey(), e.getValue());
				}
			}
			p.barColors = new TreeMap<>();
			for (Map.Entry<String, Color> e : barColors.colors().entrySet())
			{
				if (scope == null || scope.contains(e.getKey()))
				{
					p.barColors.put(e.getKey(), e.getValue().getRGB() & 0xFFFFFF);
				}
			}
		}
		// How things look belongs to the whole plugin, so it never goes with a single group
		if (parts.contains(SharePart.APPEARANCE) && only == null)
		{
			p.appearance = new TreeMap<>();
			for (String key : APPEARANCE_KEYS)
			{
				final String value = configManager.getConfiguration(ImprovedBuffsTimersConfig.GROUP, key);
				if (value != null)
				{
					p.appearance.put(key, value);
				}
			}
		}
		return p;
	}

	void applyParts(SharePayload p, Set<SharePart> parts)
	{
		// Groups first: positions and effect settings refer to them
		final Map<String, EffectGroup> added = new HashMap<>();
		if (parts.contains(SharePart.GROUPS) && p.groups != null)
		{
			if (p.one)
			{
				for (SharedGroup shared : p.groups)
				{
					added.put(shared.id, groups.importGroup(shared));
				}
			}
			else
			{
				groups.replaceGroups(p.groups);
			}
		}

		if (parts.contains(SharePart.EFFECT_SETTINGS))
		{
			final Set<String> scope = p.scope != null ? new HashSet<>(p.scope) : null;

			if (p.disabled != null)
			{
				final Set<String> next = kept(groups.getDisabled(), scope);
				next.addAll(p.disabled);
				groups.replaceDisabled(next);
			}
			if (p.alerts != null)
			{
				final Map<String, AlertSettings> next = new HashMap<>();
				for (Map.Entry<String, AlertSettings> e : alerts.all().entrySet())
				{
					if (scope != null && !scope.contains(e.getKey()))
					{
						next.put(e.getKey(), e.getValue());
					}
				}
				next.putAll(p.alerts);
				alerts.replaceAll(next);
				alertsChanged.run();
			}
			if (p.barColors != null)
			{
				final Map<String, Color> next = new HashMap<>();
				for (Map.Entry<String, Color> e : barColors.colors().entrySet())
				{
					if (scope != null && !scope.contains(e.getKey()))
					{
						next.put(e.getKey(), e.getValue());
					}
				}
				for (Map.Entry<String, Integer> e : p.barColors.entrySet())
				{
					next.put(e.getKey(), new Color(e.getValue() & 0xFFFFFF));
				}
				barColors.replaceAll(next);
				barColorsChanged.run();
			}
		}

		if (parts.contains(SharePart.APPEARANCE) && p.appearance != null)
		{
			for (String key : APPEARANCE_KEYS)
			{
				final String value = p.appearance.get(key);
				if (value != null)
				{
					configManager.setConfiguration(ImprovedBuffsTimersConfig.GROUP, key, value);
				}
				else
				{
					// Left out means the sharer never changed it from the default
					configManager.unsetConfiguration(ImprovedBuffsTimersConfig.GROUP, key);
				}
			}
		}

		if (parts.contains(SharePart.POSITIONS) && p.positions != null)
		{
			groups.applyPositions(p.positions, canvas.get(), added);
		}
	}

	/** The ids that a scoped paste leaves alone: everything when there is a scope, minus the scope. */
	private static Set<String> kept(Set<String> current, @Nullable Set<String> scope)
	{
		final Set<String> next = new HashSet<>();
		if (scope != null)
		{
			for (String id : current)
			{
				if (!scope.contains(id))
				{
					next.add(id);
				}
			}
		}
		return next;
	}
}
