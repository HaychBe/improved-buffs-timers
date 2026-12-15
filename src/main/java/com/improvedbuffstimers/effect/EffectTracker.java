package com.improvedbuffstimers.effect;

import java.awt.Color;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * The live set of timers and buffs. Plain Java with an injectable clock so it can be unit tested.
 * All changes happen on the client thread; overlays read the immutable {@link #getActive()} list.
 */
public class EffectTracker
{
	public static final long TICK_MILLIS = 600;

	private static final class Entry
	{
		long endMillis;
		long totalMillis;
		/** Ticks left as last reported by the game, or -1 for effects not driven by a game variable. */
		int ticks = -1;
		long startMillis;
		String text;
		Color textColor;
	}

	private final LongSupplier clock;
	private final Map<EffectType, Entry> entries = new EnumMap<>(EffectType.class);
	private volatile List<ActiveEffect> active = Collections.emptyList();

	public EffectTracker()
	{
		this(System::currentTimeMillis);
	}

	public EffectTracker(LongSupplier clock)
	{
		this.clock = clock;
	}

	/** Currently active effects, in a stable order. Never modified after it is returned. */
	public List<ActiveEffect> getActive()
	{
		return active;
	}

	public boolean isActive(EffectType type)
	{
		return entries.containsKey(type);
	}

	/** Starts (or restarts) an effect with its fixed length. */
	public void start(EffectType type)
	{
		if (type.getDuration() == null)
		{
			throw new IllegalArgumentException(type + " has no fixed duration");
		}
		start(type, type.getDuration());
	}

	/** Starts (or restarts) an effect that lasts the given time from now. */
	public void start(EffectType type, Duration duration)
	{
		final Entry e = new Entry();
		e.totalMillis = duration.toMillis();
		e.endMillis = clock.getAsLong() + e.totalMillis;
		entries.put(type, e);
		rebuild();
	}

	/** Shows or hides an effect that has no countdown. */
	public void setOn(EffectType type, boolean on)
	{
		if (!on)
		{
			remove(type);
		}
		else if (!entries.containsKey(type))
		{
			entries.put(type, new Entry());
			rebuild();
		}
	}

	/**
	 * Shows a number (stacks, damage and so on) for an effect with no countdown. A value of 0 removes it.
	 *
	 * @param showValue false to show the effect with no number, for on/off states
	 * @param color     colour for the number, or null for the default
	 */
	public void setCount(EffectType type, int value, boolean showValue, Color color)
	{
		if (value == 0)
		{
			remove(type);
			return;
		}
		final Entry e = new Entry();
		e.text = showValue ? Integer.toString(value) : null;
		e.textColor = color;
		entries.put(type, e);
		rebuild();
	}

	/** Shows time counting up from the given moment. */
	public void startElapsed(EffectType type, long startMillis)
	{
		final Entry e = new Entry();
		e.startMillis = startMillis;
		entries.put(type, e);
		rebuild();
	}

	/** Shows fixed text for an effect, such as a paused time. */
	public void showText(EffectType type, String text)
	{
		final Entry e = new Entry();
		e.text = text;
		entries.put(type, e);
		rebuild();
	}

	/** Updates an effect whose remaining time comes from a game variable; removed when the value is 0. */
	public void updateVar(EffectType type, int varValue, IntUnaryOperator tickDuration)
	{
		updateVar(type, varValue, i -> i == 0, tickDuration);
	}

	/**
	 * Updates an effect whose remaining time comes from a game variable.
	 *
	 * @param removeCheck  when true for the value, the effect is removed
	 * @param tickDuration converts the value into game ticks remaining
	 */
	public void updateVar(EffectType type, int varValue, IntPredicate removeCheck, IntUnaryOperator tickDuration)
	{
		if (removeCheck.test(varValue))
		{
			remove(type);
			return;
		}

		final int ticks = tickDuration.applyAsInt(varValue);
		final long millis = ticks * TICK_MILLIS;
		final long now = clock.getAsLong();
		Entry e = entries.get(type);

		// A longer time than last reported means the effect was refreshed: restart the countdown
		// so "how much is left" is measured against the new full length.
		if (e == null || e.ticks < 0 || ticks > e.ticks)
		{
			e = new Entry();
			e.totalMillis = millis;
			entries.put(type, e);
		}
		e.ticks = ticks;
		e.endMillis = now + millis;
		rebuild();
	}

	public void remove(EffectType type)
	{
		if (entries.remove(type) != null)
		{
			rebuild();
		}
	}

	public void removeOnDeath()
	{
		if (entries.keySet().removeIf(EffectType::isRemovedOnDeath))
		{
			rebuild();
		}
	}

	/** Drops countdowns that have run out. Call once per game tick. */
	public void pruneExpired()
	{
		final long now = clock.getAsLong();
		boolean changed = false;
		for (Iterator<Entry> it = entries.values().iterator(); it.hasNext(); )
		{
			final Entry e = it.next();
			if (e.endMillis > 0 && e.endMillis <= now)
			{
				it.remove();
				changed = true;
			}
		}
		if (changed)
		{
			rebuild();
		}
	}

	public void clear()
	{
		entries.clear();
		active = Collections.emptyList();
	}

	private void rebuild()
	{
		final List<ActiveEffect> list = new ArrayList<>(entries.size());
		for (Map.Entry<EffectType, Entry> me : entries.entrySet())
		{
			final EffectType type = me.getKey();
			final Entry e = me.getValue();
			list.add(new ActiveEffect(type.id(), type.getDisplayName(), type.getCategory(), type.getIcon(),
				e.endMillis, e.totalMillis, e.text, e.textColor, e.startMillis));
		}
		active = Collections.unmodifiableList(list);
	}
}
