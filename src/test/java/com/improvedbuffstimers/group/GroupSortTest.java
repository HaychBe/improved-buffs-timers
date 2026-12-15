package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class GroupSortTest
{
	private static ActiveEffect effect(String name, long end)
	{
		return new ActiveEffect(name, name, EffectCategory.BUFF, null, end, end == 0 ? 0 : 60_000, null, null);
	}

	private static List<String> sorted(GroupSort sort, ActiveEffect... effects)
	{
		final List<ActiveEffect> list = new ArrayList<>(Arrays.asList(effects));
		sort.sort(list);
		return list.stream().map(ActiveEffect::getName).collect(Collectors.toList());
	}

	@Test
	public void defaultOrderIsLeftAlone()
	{
		assertEquals(Arrays.asList("b", "a", "c"),
			sorted(GroupSort.DEFAULT, effect("b", 300), effect("a", 100), effect("c", 200)));
	}

	@Test
	public void leastTimeLeftComesFirstAndUntimedLast()
	{
		assertEquals(Arrays.asList("soon", "later", "untimed"),
			sorted(GroupSort.TIME_LEFT, effect("untimed", 0), effect("later", 900), effect("soon", 100)));
	}

	@Test
	public void equalEffectsKeepTheirOrder()
	{
		assertEquals(Arrays.asList("x", "first", "second"),
			sorted(GroupSort.TIME_LEFT, effect("first", 0), effect("second", 0), effect("x", 5)));
	}

	@Test
	public void nameOrderIgnoresCase()
	{
		assertEquals(Arrays.asList("antifire", "Charge", "stamina"),
			sorted(GroupSort.NAME, effect("stamina", 1), effect("Charge", 2), effect("antifire", 3)));
	}
}
