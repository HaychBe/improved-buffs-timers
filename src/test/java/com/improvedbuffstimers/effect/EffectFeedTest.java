package com.improvedbuffstimers.effect;

import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class EffectFeedTest
{
	private static ActiveEffect timer(EffectType type, long end)
	{
		return new ActiveEffect(type.id(), type.getDisplayName(), type.getCategory(), type.getIcon(), end, 300_000, null, null);
	}

	private static ActiveEffect boost(String skill, int amount)
	{
		return new ActiveEffect("BOOST_" + skill, skill, EffectCategory.BOOST, null, 0, 0,
			amount > 0 ? "+" + amount : Integer.toString(amount), Color.GREEN);
	}

	private static ActiveEffect nextDrain()
	{
		return new ActiveEffect(BoostTracker.NEXT_DRAIN_ID, "Next drain", EffectCategory.BOOST, null, 50_000, 60_000, null, null);
	}

	private static ActiveEffect find(List<ActiveEffect> list, String id)
	{
		return list.stream().filter(e -> e.getId().equals(id)).findFirst().orElse(null);
	}

	private static List<ActiveEffect> merge(List<ActiveEffect> timers, List<ActiveEffect> boosts, boolean link)
	{
		return EffectFeed.merge(timers, boosts, link, (id, category) -> true);
	}

	@Test
	public void potionTimerMovesOntoItsStat()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.STAMINA, 9_000), timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("RANGED", 12), nextDrain()), true);

		final ActiveEffect ranged = find(out, "BOOST_RANGED");
		assertEquals("+12", ranged.getText());
		assertEquals(234_000, ranged.getEndMillis());
		assertEquals(300_000, ranged.getTotalMillis());
		// The potion's own row and the meaningless drain countdown are gone; unrelated timers stay
		assertNull(find(out, "DIVINE_RANGING"));
		assertNull(find(out, BoostTracker.NEXT_DRAIN_ID));
		assertNotNull(find(out, "STAMINA"));
	}

	@Test
	public void linkingOffLeavesEverythingSeparate()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("RANGED", 12), nextDrain()), false);

		assertEquals(3, out.size());
		assertFalse(find(out, "BOOST_RANGED").isTimed());
	}

	@Test
	public void multiStatPotionCoversEachStat()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_BASTION, 100_000)),
			Arrays.asList(boost("DEFENCE", 20), boost("RANGED", 12)), true);

		assertEquals(2, out.size());
		assertEquals(100_000, find(out, "BOOST_DEFENCE").getEndMillis());
		assertEquals(100_000, find(out, "BOOST_RANGED").getEndMillis());
	}

	@Test
	public void potionKeepsItsOwnRowWhenTheStatIsNotShown()
	{
		// No Ranged boost row (boosts switched off, or the stat is not actually raised)
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("ATTACK", 5), nextDrain()), true);

		assertNotNull(find(out, "DIVINE_RANGING"));
		assertFalse(find(out, "BOOST_ATTACK").isTimed());
		assertNotNull(find(out, BoostTracker.NEXT_DRAIN_ID));
	}

	@Test
	public void potionKeepsItsOwnRowWhenTheStatsGroupIsHidden()
	{
		final List<ActiveEffect> out = EffectFeed.merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("RANGED", 12)), true,
			(id, category) -> category != EffectCategory.BOOST);

		assertNotNull(find(out, "DIVINE_RANGING"));
		assertFalse(find(out, "BOOST_RANGED").isTimed());
	}

	@Test
	public void nextDrainStaysWhileAnotherBoostCanStillDrain()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("ATTACK", 5), boost("RANGED", 12), nextDrain()), true);

		assertTrue(find(out, "BOOST_RANGED").isTimed());
		assertNotNull(find(out, BoostTracker.NEXT_DRAIN_ID));
	}

	@Test
	public void drainedStatsAreNotLinked()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)),
			Arrays.asList(boost("RANGED", -3)), true);

		assertNotNull(find(out, "DIVINE_RANGING"));
		assertFalse(find(out, "BOOST_RANGED").isTimed());
	}

	@Test
	public void longerPotionWinsWhenTwoCoverAStat()
	{
		final List<ActiveEffect> out = merge(
			Arrays.asList(timer(EffectType.DIVINE_SUPER_DEFENCE, 50_000), timer(EffectType.DIVINE_BASTION, 100_000)),
			Arrays.asList(boost("DEFENCE", 20), boost("RANGED", 12)), true);

		assertEquals(100_000, find(out, "BOOST_DEFENCE").getEndMillis());
	}

	@Test
	public void switchedOffEffectsAreDropped()
	{
		final List<ActiveEffect> timers = Arrays.asList(timer(EffectType.STAMINA, 9_000), timer(EffectType.ANTIFIRE, 9_000));

		final List<ActiveEffect> out = EffectFeed.without(timers, Collections.singleton("STAMINA"));

		assertEquals(1, out.size());
		assertEquals("ANTIFIRE", out.get(0).getId());
		assertEquals(timers, EffectFeed.without(timers, Collections.emptySet()));
	}

	@Test
	public void switchedOffPotionDoesNotPutItsTimerOnTheStat()
	{
		final List<ActiveEffect> timers = EffectFeed.without(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 234_000)), Collections.singleton("DIVINE_RANGING"));

		final List<ActiveEffect> out = merge(timers, Arrays.asList(boost("RANGED", 12), nextDrain()), true);

		assertFalse(find(out, "BOOST_RANGED").isTimed());
		assertNotNull(find(out, BoostTracker.NEXT_DRAIN_ID));
	}

	@Test
	public void aPotionThatHasRunOutNoLongerHoldsUpItsBoost()
	{
		final List<ActiveEffect> out = EffectFeed.merge(
			Arrays.asList(timer(EffectType.DIVINE_RANGING, 100_000)), Arrays.asList(boost("RANGED", 12)),
			true, (id, category) -> true, 100_500, new HashMap<>());

		// It was never shown on the boost, so it stays its own (expired) line
		assertFalse(find(out, "BOOST_RANGED").isTimed());
		assertNotNull(find(out, EffectType.DIVINE_RANGING.id()));
	}

	/** One feed over time: remembers the lines potions were on, as the real one does. */
	private final Map<String, Map<String, ActiveEffect>> shownOn = new HashMap<>();

	private List<ActiveEffect> at(long now, List<ActiveEffect> timers, ActiveEffect... boosts)
	{
		return EffectFeed.merge(timers, Arrays.asList(boosts), true, (id, category) -> true, now, shownOn);
	}

	@Test
	public void anExpiredPotionStaysOnItsBoostAfterTheBoostHasGone()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_RANGING, 100_000));
		at(50_000, potion, boost("RANGED", 12));

		final List<ActiveEffect> out = at(100_500, potion);

		assertEquals(1, out.size());
		final ActiveEffect ranged = find(out, "BOOST_RANGED");
		assertTrue(ranged.isExpired(100_500));
		assertNull(ranged.getText());
		assertEquals(EffectCategory.BOOST, ranged.getCategory());
		// Gone again once the potion is
		assertTrue(at(106_000, Collections.emptyList()).isEmpty());
		assertTrue(shownOn.isEmpty());
	}

	@Test
	public void theBoostGoingJustBeforeTheTimerDoesNotMoveIt()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_RANGING, 100_000));
		at(50_000, potion, boost("RANGED", 12));

		final List<ActiveEffect> early = at(99_000, potion);
		assertNull(find(early, "DIVINE_RANGING"));
		assertFalse(find(early, "BOOST_RANGED").isExpired(99_000));
		assertNotNull(find(at(100_500, potion), "BOOST_RANGED"));
	}

	@Test
	public void anExpiredPotionShowsBesideABoostThatIsLeft()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_RANGING, 100_000));
		at(50_000, potion, boost("RANGED", 12), nextDrain());

		final List<ActiveEffect> out = at(100_500, potion, boost("RANGED", 12), nextDrain());

		assertNull(find(out, "DIVINE_RANGING"));
		assertEquals("+12", find(out, "BOOST_RANGED").getText());
		assertTrue(find(out, "BOOST_RANGED").isExpired(100_500));
		// Nothing holds the boost up any more, so the next drain matters again
		assertNotNull(find(out, BoostTracker.NEXT_DRAIN_ID));
	}

	@Test
	public void anExpiredPotionStaysWhereItWasWhenItHadLeftItsBoost()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_RANGING, 100_000));
		at(40_000, potion, boost("RANGED", 12));
		// Drained part-way through, so the potion has been a line of its own since
		at(60_000, potion, boost("RANGED", -3));

		final List<ActiveEffect> out = at(100_500, potion);

		assertNotNull(find(out, "DIVINE_RANGING"));
		assertNull(find(out, "BOOST_RANGED"));
	}

	@Test
	public void aRunningPotionOnTheSameStatIsShownOverAnExpiredOne()
	{
		final List<ActiveEffect> potions = Arrays.asList(
			timer(EffectType.DIVINE_BASTION, 100_000), timer(EffectType.DIVINE_SUPER_DEFENCE, 300_000));
		at(50_000, potions, boost("DEFENCE", 20), boost("RANGED", 12));

		final List<ActiveEffect> out = at(100_500, potions, boost("DEFENCE", 20));

		assertEquals(2, out.size());
		assertEquals(300_000, find(out, "BOOST_DEFENCE").getEndMillis());
		assertTrue(find(out, "BOOST_RANGED").isExpired(100_500));
	}

	@Test
	public void linesOfBoostsThatHaveGoneKeepTheirOrder()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_SUPER_COMBAT, 100_000));
		at(50_000, potion, boost("ATTACK", 19), boost("DEFENCE", 19), boost("STRENGTH", 19), boost("RANGED", 5));

		final List<ActiveEffect> out = at(100_500, potion, boost("RANGED", 5), nextDrain());

		assertEquals("BOOST_ATTACK", out.get(0).getId());
		assertEquals("BOOST_DEFENCE", out.get(1).getId());
		assertEquals("BOOST_STRENGTH", out.get(2).getId());
		assertEquals("BOOST_RANGED", out.get(3).getId());
		assertEquals(BoostTracker.NEXT_DRAIN_ID, out.get(4).getId());
	}

	@Test
	public void anExpiredPotionIsNotPutOnALineThatIsNoLongerShown()
	{
		final List<ActiveEffect> potion = Collections.singletonList(timer(EffectType.DIVINE_RANGING, 100_000));
		at(50_000, potion, boost("RANGED", 12));

		final List<ActiveEffect> out = EffectFeed.merge(potion, Collections.emptyList(), true,
			(id, category) -> category != EffectCategory.BOOST, 100_500, shownOn);

		assertEquals(1, out.size());
		assertNotNull(find(out, "DIVINE_RANGING"));
	}
}
