package com.improvedbuffstimers.effect;

import com.google.common.collect.ImmutableMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.runelite.api.Skill;

/**
 * The single list of effects the overlays draw: timers and stat boosts together. When linking
 * is on, a timed potion that boosts stats is folded into those stats' rows (the Ranged row
 * shows both "+12" and the divine ranging time), and the potion's own row is dropped. A potion
 * that runs out stays on those rows while it is still on show as expired.
 *
 * {@link #get()} is called every frame on the client thread and only rebuilds when something
 * actually changed.
 */
public class EffectFeed
{
	/** Timed potions and the stats they hold up while they last. */
	private static final Map<String, String[]> LINKS = ImmutableMap.<String, String[]>builder()
		.put(EffectType.DIVINE_SUPER_ATTACK.id(), boosts(Skill.ATTACK))
		.put(EffectType.DIVINE_SUPER_STRENGTH.id(), boosts(Skill.STRENGTH))
		.put(EffectType.DIVINE_SUPER_DEFENCE.id(), boosts(Skill.DEFENCE))
		.put(EffectType.DIVINE_SUPER_COMBAT.id(), boosts(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE))
		.put(EffectType.DIVINE_RANGING.id(), boosts(Skill.RANGED))
		.put(EffectType.DIVINE_MAGIC.id(), boosts(Skill.MAGIC))
		.put(EffectType.DIVINE_BASTION.id(), boosts(Skill.RANGED, Skill.DEFENCE))
		.put(EffectType.DIVINE_BATTLEMAGE.id(), boosts(Skill.MAGIC, Skill.DEFENCE))
		.put(EffectType.MOONLIGHT_POTION.id(), boosts(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE))
		.put(EffectType.OVERLOAD.id(), boosts(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC))
		.put(EffectType.OVERLOAD_RAID.id(), boosts(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC))
		.put(EffectType.BLIGHTED_OVERLOAD.id(), boosts(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC))
		.build();

	private static String[] boosts(Skill... skills)
	{
		final String[] ids = new String[skills.length];
		for (int i = 0; i < skills.length; i++)
		{
			ids[i] = BoostTracker.boostId(skills[i]);
		}
		return ids;
	}

	private static final String[] NO_LINKS = new String[0];

	/** Where each stat comes in the boosts, for putting back the line of a boost that has gone. */
	private static final Map<String, Integer> BOOST_ORDER = boostOrder();

	private static Map<String, Integer> boostOrder()
	{
		final Map<String, Integer> order = new HashMap<>();
		for (Skill skill : Skill.values())
		{
			order.put(BoostTracker.boostId(skill), skill.ordinal());
		}
		return order;
	}

	/** Ids of the stat boost lines a timed potion is shown on when linking is on; empty for anything else. */
	public static String[] linkedBoosts(String effectId)
	{
		final String[] ids = LINKS.get(effectId);
		return ids != null ? ids.clone() : NO_LINKS;
	}

	private final EffectTracker effects;
	private final BoostTracker boosts;

	private volatile boolean linkBoosts = true;
	private volatile BiPredicate<String, EffectCategory> shown = (id, category) -> true;
	private volatile Set<String> disabled = Collections.emptySet();
	private volatile boolean dirty = true;

	private List<ActiveEffect> lastEffects;
	private List<ActiveEffect> lastBoosts;
	private List<ActiveEffect> merged = Collections.emptyList();
	/** The boost lines each potion was last shown on, by potion and then boost id. */
	private final Map<String, Map<String, ActiveEffect>> shownOn = new HashMap<>();

	public EffectFeed(EffectTracker effects, BoostTracker boosts)
	{
		this.effects = effects;
		this.boosts = boosts;
	}

	public void setLinkBoosts(boolean linkBoosts)
	{
		this.linkBoosts = linkBoosts;
		dirty = true;
	}

	public boolean isLinkBoosts()
	{
		return linkBoosts;
	}

	/** Tells the feed which effects are in a group that is actually drawn. */
	public void setShown(BiPredicate<String, EffectCategory> shown)
	{
		this.shown = shown;
		dirty = true;
	}

	/** Effects the user has switched off; they are never shown. */
	public void setDisabled(Set<String> disabled)
	{
		this.disabled = disabled;
		dirty = true;
	}

	/** Call when groups or their styles change. */
	public void invalidate()
	{
		dirty = true;
	}

	/** The effects to draw. Client thread only. */
	public List<ActiveEffect> get()
	{
		final List<ActiveEffect> a = effects.getActive();
		final List<ActiveEffect> b = boosts.getActive();
		if (dirty || a != lastEffects || b != lastBoosts)
		{
			dirty = false;
			lastEffects = a;
			lastBoosts = b;
			final Set<String> off = disabled;
			final BiPredicate<String, EffectCategory> drawn = shown;
			merged = merge(without(a, off), without(b, off), linkBoosts,
				(id, category) -> !off.contains(id) && drawn.test(id, category), System.currentTimeMillis(), shownOn);
		}
		return merged;
	}

	static List<ActiveEffect> without(List<ActiveEffect> list, Set<String> disabled)
	{
		if (disabled.isEmpty())
		{
			return list;
		}
		final List<ActiveEffect> kept = new ArrayList<>(list.size());
		for (ActiveEffect e : list)
		{
			if (!disabled.contains(e.getId()))
			{
				kept.add(e);
			}
		}
		return kept;
	}

	static List<ActiveEffect> merge(List<ActiveEffect> timers, List<ActiveEffect> boostRows, boolean link,
		BiPredicate<String, EffectCategory> shown)
	{
		return merge(timers, boostRows, link, shown, 0, new HashMap<>());
	}

	/**
	 * @param now timers that ended before this no longer hold up a boost, and are only still on
	 *            show as expired
	 * @param shownOn the boost lines each potion was last shown on, kept from one call to the next.
	 *            A potion that has run out stays on them, although the game has usually taken the
	 *            boost away by then, instead of turning up as a line of its own somewhere else.
	 */
	static List<ActiveEffect> merge(List<ActiveEffect> timers, List<ActiveEffect> boostRows, boolean link,
		BiPredicate<String, EffectCategory> shown, long now, Map<String, Map<String, ActiveEffect>> shownOn)
	{
		final List<ActiveEffect> out = new ArrayList<>(timers.size() + boostRows.size());
		if (!link)
		{
			out.addAll(timers);
			out.addAll(boostRows);
			shownOn.clear();
			return out;
		}

		final ActiveEffect[] rows = boostRows.toArray(new ActiveEffect[0]);
		final boolean[] linked = new boolean[rows.length];
		boolean anyLinked = false;
		// Lines of boosts that have gone, still needed to show a potion as expired
		final Map<String, ActiveEffect> gone = new LinkedHashMap<>();
		final Set<String> timerIds = new HashSet<>();

		for (ActiveEffect timer : timers)
		{
			final String[] targets = LINKS.get(timer.getId());
			boolean absorbed = false;
			timerIds.add(timer.getId());
			final Map<String, ActiveEffect> on = new LinkedHashMap<>();
			if (targets != null && timer.isTimed() && timer.getEndMillis() > now)
			{
				for (String target : targets)
				{
					for (int i = 0; i < rows.length; i++)
					{
						final ActiveEffect row = rows[i];
						if (!row.getId().equals(target) || !isRaised(row) || !shown.test(row.getId(), row.getCategory()))
						{
							continue;
						}
						// If two potions cover the same stat, the longer-lasting one is shown
						if (!linked[i] || timer.getEndMillis() > row.getEndMillis())
						{
							rows[i] = withTime(row, timer, row.getText());
							linked[i] = true;
						}
						on.put(target, row);
						absorbed = true;
						anyLinked = true;
					}
				}
			}
			if (targets != null && timer.isTimed())
			{
				if (timer.getEndMillis() - now > EffectTracker.RAN_OUT_MILLIS)
				{
					shownOn.put(timer.getId(), on);
				}
				else
				{
					// Running out: the boost can go a moment before the timer does, so nothing is forgotten now
					final Map<String, ActiveEffect> before = shownOn.computeIfAbsent(timer.getId(), id -> new LinkedHashMap<>());
					before.putAll(on);
					for (ActiveEffect line : before.values())
					{
						if (!on.containsKey(line.getId()) && shown.test(line.getId(), line.getCategory()))
						{
							keepOnLine(timer, line, rows, linked, gone);
							absorbed = true;
						}
					}
				}
			}
			if (!absorbed)
			{
				out.add(timer);
			}
		}

		shownOn.keySet().retainAll(timerIds);

		// "Next drain" only means something for boosts that are not being held up by a potion
		boolean anyFreeBoost = false;
		for (int i = 0; i < rows.length; i++)
		{
			anyFreeBoost |= !linked[i] && isRaised(rows[i]);
		}

		final List<ActiveEffect> lines = new ArrayList<>(Arrays.asList(rows));
		if (!gone.isEmpty())
		{
			lines.addAll(gone.values());
			lines.sort(Comparator.comparingInt(line -> BOOST_ORDER.getOrDefault(line.getId(), Integer.MAX_VALUE)));
		}
		for (ActiveEffect row : lines)
		{
			if (anyLinked && !anyFreeBoost && BoostTracker.NEXT_DRAIN_ID.equals(row.getId()))
			{
				continue;
			}
			out.add(row);
		}
		return out;
	}

	/** Shows a potion that is running out on a line it was on before, bringing the line back if its boost has gone. */
	private static void keepOnLine(ActiveEffect timer, ActiveEffect line, ActiveEffect[] rows, boolean[] linked,
		Map<String, ActiveEffect> gone)
	{
		for (int i = 0; i < rows.length; i++)
		{
			if (rows[i].getId().equals(line.getId()))
			{
				// Another potion that is still holding the stat up matters more than one that has run out
				if (!linked[i] && timer.getEndMillis() > rows[i].getEndMillis())
				{
					rows[i] = withTime(rows[i], timer, rows[i].getText());
				}
				return;
			}
		}
		final ActiveEffect other = gone.get(line.getId());
		if (other == null || timer.getEndMillis() > other.getEndMillis())
		{
			gone.put(line.getId(), withTime(line, timer, null));
		}
	}

	private static ActiveEffect withTime(ActiveEffect row, ActiveEffect timer, String text)
	{
		return new ActiveEffect(row.getId(), row.getName(), row.getCategory(), row.getIcon(),
			timer.getEndMillis(), timer.getTotalMillis(), text, text != null ? row.getTextColor() : null);
	}

	private static boolean isRaised(ActiveEffect boostRow)
	{
		return boostRow.getText() != null && boostRow.getText().startsWith("+");
	}
}
