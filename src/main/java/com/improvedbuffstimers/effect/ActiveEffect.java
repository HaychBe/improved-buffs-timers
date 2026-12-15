package com.improvedbuffstimers.effect;

import java.awt.Color;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * One thing currently worth showing: a running timer, an active buff or a stat boost.
 * Immutable, so the overlays can read it every frame without locking.
 */
@Value
@AllArgsConstructor
public class ActiveEffect
{
	/** Stable id, used to assign the effect to a group. */
	String id;
	String name;
	EffectCategory category;
	@Nullable
	IconRef icon;
	/** Wall-clock time the effect ends, or 0 when it has no countdown. */
	long endMillis;
	/** Full length of the countdown, for drawing how much is left. 0 when there is no countdown. */
	long totalMillis;
	/** Fixed text shown in place of a countdown, such as "+5". */
	@Nullable
	String text;
	@Nullable
	Color textColor;
	/** Wall-clock time a count-up (elapsed time) started, or 0 when this is not a count-up. */
	long startMillis;

	public ActiveEffect(String id, String name, EffectCategory category, @Nullable IconRef icon,
		long endMillis, long totalMillis, @Nullable String text, @Nullable Color textColor)
	{
		this(id, name, category, icon, endMillis, totalMillis, text, textColor, 0);
	}

	public boolean isCountingUp()
	{
		return startMillis > 0;
	}

	public boolean isTimed()
	{
		return endMillis > 0;
	}

	public long remainingMillis(long now)
	{
		return endMillis - now;
	}

	/** True while the effect should still be drawn. */
	public boolean isVisible(long now)
	{
		return isVisible(now, 0);
	}

	/**
	 * True while the effect should still be drawn, when countdowns that have run out stay on
	 * show for a while.
	 *
	 * @param lingerMillis how long a countdown stays after it has run out
	 */
	public boolean isVisible(long now, long lingerMillis)
	{
		return endMillis == 0 || endMillis + lingerMillis > now;
	}

	/** True for a countdown that has run out. */
	public boolean isExpired(long now)
	{
		return endMillis > 0 && endMillis <= now;
	}

	/** Share of the countdown still left, from 1 (just started) down to 0. */
	public double fractionLeft(long now)
	{
		if (totalMillis <= 0)
		{
			return 1;
		}
		final double f = (double) (endMillis - now) / totalMillis;
		return f < 0 ? 0 : Math.min(f, 1);
	}
}
