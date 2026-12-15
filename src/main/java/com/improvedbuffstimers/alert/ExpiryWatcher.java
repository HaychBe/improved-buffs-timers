package com.improvedbuffstimers.alert;

import com.improvedbuffstimers.effect.ActiveEffect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Spots the moment a timer drops under the warning time, once per run of that timer.
 *
 * A timer only counts once it has been seen with more than the warning time left, so short
 * timers that start under it, and timers already nearly finished at login, stay quiet.
 * Topping a timer back up above the warning time makes it count again.
 */
public class ExpiryWatcher
{
	private final Set<String> armed = new HashSet<>();
	private final Set<String> seen = new HashSet<>();

	/**
	 * @return the effects that have just dropped to or under the threshold since the last call
	 */
	public List<ActiveEffect> check(List<ActiveEffect> active, long now, long thresholdMillis)
	{
		List<ActiveEffect> fired = Collections.emptyList();
		seen.clear();
		for (int i = 0, n = active.size(); i < n; i++)
		{
			final ActiveEffect e = active.get(i);
			if (!e.isTimed())
			{
				continue;
			}
			seen.add(e.getId());
			if (e.remainingMillis(now) > thresholdMillis)
			{
				armed.add(e.getId());
			}
			else if (armed.remove(e.getId()))
			{
				if (fired.isEmpty())
				{
					fired = new ArrayList<>();
				}
				fired.add(e);
			}
		}
		// A timer that was removed early (death, logging out) never fires
		armed.retainAll(seen);
		return fired;
	}

	public void reset()
	{
		armed.clear();
	}
}
