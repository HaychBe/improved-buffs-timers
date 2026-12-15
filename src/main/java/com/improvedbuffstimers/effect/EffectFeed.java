package com.improvedbuffstimers.effect;

import com.google.common.collect.ImmutableMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.runelite.api.Skill;

/**
 * The single list of effects the overlays draw: timers and stat boosts together. When linking
 * is on, a timed potion that boosts stats is folded into those stats' rows (the Ranged row
 * shows both "+12" and the divine ranging time), and the potion's own row is dropped.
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
			merged = merge(without(a, disabled), without(b, disabled), linkBoosts, shown, System.currentTimeMillis());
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
		return merge(timers, boostRows, link, shown, 0);
	}

	/**
	 * @param now timers that ended before this are not combined with boosts: one that has run out
	 *            and is only still on show as expired no longer holds anything up
	 */
	static List<ActiveEffect> merge(List<ActiveEffect> timers, List<ActiveEffect> boostRows, boolean link,
		BiPredicate<String, EffectCategory> shown, long now)
	{
		final List<ActiveEffect> out = new ArrayList<>(timers.size() + boostRows.size());
		if (!link)
		{
			out.addAll(timers);
			out.addAll(boostRows);
			return out;
		}

		final ActiveEffect[] rows = boostRows.toArray(new ActiveEffect[0]);
		final boolean[] linked = new boolean[rows.length];
		boolean anyLinked = false;

		for (ActiveEffect timer : timers)
		{
			final String[] targets = LINKS.get(timer.getId());
			boolean absorbed = false;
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
							rows[i] = new ActiveEffect(row.getId(), row.getName(), row.getCategory(), row.getIcon(),
								timer.getEndMillis(), timer.getTotalMillis(), row.getText(), row.getTextColor());
							linked[i] = true;
						}
						absorbed = true;
						anyLinked = true;
					}
				}
			}
			if (!absorbed)
			{
				out.add(timer);
			}
		}

		// "Next drain" only means something for boosts that are not being held up by a potion
		boolean anyFreeBoost = false;
		for (int i = 0; i < rows.length; i++)
		{
			anyFreeBoost |= !linked[i] && isRaised(rows[i]);
		}

		for (ActiveEffect row : rows)
		{
			if (anyLinked && !anyFreeBoost && BoostTracker.NEXT_DRAIN_ID.equals(row.getId()))
			{
				continue;
			}
			out.add(row);
		}
		return out;
	}

	private static boolean isRaised(ActiveEffect boostRow)
	{
		return boostRow.getText() != null && boostRow.getText().startsWith("+");
	}
}
