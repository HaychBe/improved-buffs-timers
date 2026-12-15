package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.ActiveEffect;
import java.util.List;

/**
 * The order a group lists its effects in.
 */
public enum GroupSort
{
	DEFAULT("Default order"),
	TIME_LEFT("Least time left first"),
	NAME("Name (A to Z)");

	private final String label;

	GroupSort(String label)
	{
		this.label = label;
	}

	/**
	 * Sorts in place, keeping the existing order between equal effects. Runs every frame on a
	 * handful of effects, so it is a plain insertion sort that allocates nothing.
	 */
	public void sort(List<ActiveEffect> effects)
	{
		if (this == DEFAULT)
		{
			return;
		}
		for (int i = 1, n = effects.size(); i < n; i++)
		{
			final ActiveEffect e = effects.get(i);
			int j = i - 1;
			while (j >= 0 && isAfter(effects.get(j), e))
			{
				effects.set(j + 1, effects.get(j));
				j--;
			}
			effects.set(j + 1, e);
		}
	}

	private boolean isAfter(ActiveEffect a, ActiveEffect b)
	{
		if (this == NAME)
		{
			return a.getName().compareToIgnoreCase(b.getName()) > 0;
		}
		// Effects with no countdown go last
		final long endA = a.isTimed() ? a.getEndMillis() : Long.MAX_VALUE;
		final long endB = b.isTimed() ? b.getEndMillis() : Long.MAX_VALUE;
		return endA > endB;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
