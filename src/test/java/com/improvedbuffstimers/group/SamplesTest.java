package com.improvedbuffstimers.group;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.IconRef;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class SamplesTest
{
	private static final long NOW = 1_000_000;
	private static final long WARNING = 10_000;

	private static CatalogEntry buff(String id)
	{
		return new CatalogEntry(id, id, EffectCategory.BUFF, null);
	}

	private static CatalogEntry boost(String id)
	{
		return new CatalogEntry(id, id, EffectCategory.BOOST, IconRef.item(1));
	}

	private static List<String> ids(List<ActiveEffect> list)
	{
		return list.stream().map(ActiveEffect::getId).collect(Collectors.toList());
	}

	private final List<CatalogEntry> buffs = Arrays.asList(buff("a"), buff("b"), buff("c"), buff("d"), buff("e"));

	@Test
	public void makesAsManyAsAskedFor()
	{
		assertEquals(Arrays.asList("a", "b"), ids(Samples.build(buffs, 2, id -> false, id -> false, true, NOW, 0, WARNING)));
		assertEquals(5, Samples.build(buffs, 12, id -> false, id -> false, true, NOW, 0, WARNING).size());
	}

	@Test
	public void switchedOffEffectsAreNotUsed()
	{
		assertEquals(Arrays.asList("a", "c"), ids(Samples.build(buffs, 2, "b"::equals, id -> false, true, NOW, 0, WARNING)));
	}

	@Test
	public void effectsWithAnAlertComeFirst()
	{
		assertEquals(Arrays.asList("d", "a", "b"), ids(Samples.build(buffs, 3, id -> false, "d"::equals, true, NOW, 0, WARNING)));
	}

	@Test
	public void normalStandInsHaveLongSpreadOutTimers()
	{
		final List<ActiveEffect> list = Samples.build(buffs, 3, id -> false, id -> false, true, NOW, 0, WARNING);
		for (ActiveEffect e : list)
		{
			assertTrue(e.remainingMillis(NOW) > 60_000);
		}
		assertTrue(list.get(0).getEndMillis() > list.get(1).getEndMillis());
	}

	@Test
	public void standInsStillHaveTimeLeftWhenTheyRestart()
	{
		for (ActiveEffect e : Samples.build(buffs, Samples.MAX_COUNT, id -> false, id -> false, true, NOW, 0, WARNING))
		{
			assertTrue(e.remainingMillis(NOW + Samples.RESTART_MILLIS) > 60_000);
		}
	}

	@Test
	public void testCountdownStartsAboveTheWarningAndRunsOutInTurn()
	{
		final List<ActiveEffect> list = Samples.build(buffs, 3, id -> false, id -> false, true, NOW, NOW, WARNING);

		assertEquals(15_000, list.get(0).remainingMillis(NOW));
		assertEquals(16_500, list.get(1).remainingMillis(NOW));
		assertEquals(1.0, list.get(2).fractionLeft(NOW), 0.0001);
		// All gone, plus the pause, by the reported end
		final long end = Samples.testEnd(NOW, WARNING, 3);
		for (ActiveEffect e : list)
		{
			assertFalse(e.isVisible(end));
		}
	}

	@Test
	public void onlyTheFirstBoostGetsAPotionTimer()
	{
		final List<CatalogEntry> boosts = Arrays.asList(boost("x"), boost("y"));

		final List<ActiveEffect> linked = Samples.build(boosts, 2, id -> false, id -> false, true, NOW, 0, WARNING);
		assertTrue(linked.get(0).isTimed());
		assertFalse(linked.get(1).isTimed());
		assertEquals("+5", linked.get(1).getText());

		final List<ActiveEffect> separate = Samples.build(boosts, 2, id -> false, id -> false, false, NOW, 0, WARNING);
		assertFalse(separate.get(0).isTimed());
	}
}
