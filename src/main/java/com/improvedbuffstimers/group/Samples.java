package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCategory;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Builds the stand-in effects a group shows in layout mode when nothing real is active, so
 * styles, positions, warnings and alerts can all be tried without using anything in the game.
 */
public final class Samples
{
	public static final int DEFAULT_COUNT = 3;
	public static final int MAX_COUNT = 12;
	/** How long a normal stand-in timer pretends to last. */
	static final long TOTAL_MILLIS = 10 * 60_000;
	/**
	 * Stand-ins start again after this long, well before the shortest (just over half of
	 * {@link #TOTAL_MILLIS}) gets near the warning time, so layout mode never shows them run out.
	 */
	public static final long RESTART_MILLIS = 4 * 60_000;
	/** A test countdown starts this far above the warning time, so the change is seen happening. */
	static final long TEST_LEAD_MILLIS = 5_000;
	/** Gap between one stand-in running out and the next, in a test countdown. */
	static final long TEST_STAGGER_MILLIS = 1_500;

	private Samples()
	{
	}

	/**
	 * @param members    every effect in the group
	 * @param count      how many stand-ins to make
	 * @param skip       effects that must not be used (switched off)
	 * @param first      effects to use before the others (those with an alert set, so it can be tried)
	 * @param linkBoosts whether potion timers are being shown on stat boosts
	 * @param since      when layout mode was switched on
	 * @param testStart  when a test countdown was started, or 0 for none
	 * @param warning    the warning time the test has to count down through
	 */
	public static List<ActiveEffect> build(List<CatalogEntry> members, int count, Predicate<String> skip,
		Predicate<String> first, boolean linkBoosts, long since, long testStart, long warning)
	{
		final List<CatalogEntry> chosen = new ArrayList<>();
		for (int pass = 0; pass < 2 && chosen.size() < count; pass++)
		{
			for (CatalogEntry entry : members)
			{
				if (chosen.size() == count)
				{
					break;
				}
				if (!skip.test(entry.getId()) && first.test(entry.getId()) == (pass == 0))
				{
					chosen.add(entry);
				}
			}
		}

		final List<ActiveEffect> list = new ArrayList<>(chosen.size());
		boolean shownTimedBoost = false;
		for (CatalogEntry entry : chosen)
		{
			final boolean boost = entry.getCategory() == EffectCategory.BOOST && entry.getIcon() != null;
			// With potion timers combined into boosts, the first stand-in boost shows what
			// that looks like (a boost held up by a timed potion); the rest are plain boosts.
			final boolean timed = !boost || (linkBoosts && !shownTimedBoost);
			shownTimedBoost |= boost && timed;

			long end = 0;
			long total = 0;
			if (timed && testStart > 0)
			{
				total = warning + TEST_LEAD_MILLIS + list.size() * TEST_STAGGER_MILLIS;
				end = testStart + total;
			}
			else if (timed)
			{
				// Staggered end times so each style shows a spread of "time left", from the full
				// time down to just over half of it
				total = TOTAL_MILLIS;
				end = since + TOTAL_MILLIS / 2 + TOTAL_MILLIS / 2 * (count - list.size()) / count;
			}
			list.add(new ActiveEffect(entry.getId(), entry.getName(), entry.getCategory(), entry.getIcon(),
				end, total, boost ? "+5" : null, boost ? Color.GREEN : null));
		}
		return Collections.unmodifiableList(list);
	}

	/** When a test countdown started at {@code testStart} has fully run out, with a short pause after. */
	public static long testEnd(long testStart, long warning, int count)
	{
		return testStart + warning + TEST_LEAD_MILLIS + count * TEST_STAGGER_MILLIS + 2_000;
	}
}
