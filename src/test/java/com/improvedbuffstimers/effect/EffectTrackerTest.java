package com.improvedbuffstimers.effect;

import java.time.Duration;
import java.util.List;
import java.util.function.IntUnaryOperator;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

public class EffectTrackerTest
{
	private long now;
	private EffectTracker tracker;

	@Before
	public void setUp()
	{
		now = 1_000_000;
		tracker = new EffectTracker(() -> now);
	}

	private ActiveEffect only()
	{
		assertEquals(1, tracker.getActive().size());
		return tracker.getActive().get(0);
	}

	@Test
	public void varTimerConvertsTicksToTime()
	{
		// Stamina: the game reports units of 10 ticks
		tracker.updateVar(EffectType.STAMINA, 20, i -> i * 10);

		final ActiveEffect e = only();
		assertEquals("STAMINA", e.getId());
		assertEquals(200 * 600, e.remainingMillis(now));
		assertEquals(200 * 600, e.getTotalMillis());
		assertEquals(1.0, e.fractionLeft(now), 0.0001);
	}

	@Test
	public void varTimerCountsDownAgainstOriginalLength()
	{
		tracker.updateVar(EffectType.STAMINA, 20, i -> i * 10);
		now += 100 * 600;
		tracker.updateVar(EffectType.STAMINA, 10, i -> i * 10);

		final ActiveEffect e = only();
		assertEquals(100 * 600, e.remainingMillis(now));
		assertEquals(200 * 600, e.getTotalMillis());
		assertEquals(0.5, e.fractionLeft(now), 0.0001);
	}

	@Test
	public void refreshingAnEffectRestartsItsLength()
	{
		tracker.updateVar(EffectType.STAMINA, 4, i -> i * 10);
		now += 30 * 600;
		tracker.updateVar(EffectType.STAMINA, 1, i -> i * 10);
		// Another dose
		tracker.updateVar(EffectType.STAMINA, 20, i -> i * 10);

		final ActiveEffect e = only();
		assertEquals(200 * 600, e.getTotalMillis());
		assertEquals(1.0, e.fractionLeft(now), 0.0001);
	}

	@Test
	public void varTimerRemovedAtZero()
	{
		tracker.updateVar(EffectType.IMBUEDHEART, 5, i -> i * 10);
		tracker.updateVar(EffectType.IMBUEDHEART, 0, i -> i * 10);
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void customRemoveCheck()
	{
		// Teleblock: the value passed in is already "cycles - 100"
		tracker.updateVar(EffectType.TELEBLOCK, 400, i -> i <= 0, IntUnaryOperator.identity());
		assertEquals(400 * 600, only().remainingMillis(now));

		tracker.updateVar(EffectType.TELEBLOCK, -100, i -> i <= 0, IntUnaryOperator.identity());
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void fixedTimerUsesItsOwnLength()
	{
		tracker.start(EffectType.VENGEANCE);
		assertEquals(30_000, only().remainingMillis(now));
	}

	@Test(expected = IllegalArgumentException.class)
	public void startingAVariableTimerWithoutALengthFails()
	{
		tracker.start(EffectType.STAMINA);
	}

	@Test
	public void expiredTimersArePruned()
	{
		tracker.start(EffectType.VENGEANCE);
		tracker.start(EffectType.HOME_TELEPORT, Duration.ofMinutes(5));

		now += 30_000;
		assertFalse(tracker.getActive().get(0).isVisible(now) && tracker.getActive().get(1).isVisible(now));
		tracker.pruneExpired();

		assertEquals("HOME_TELEPORT", only().getId());
	}

	@Test
	public void untimedEffectStaysUntilTurnedOff()
	{
		tracker.setOn(EffectType.VENGEANCE_ACTIVE, true);
		now += 3_600_000;
		tracker.pruneExpired();

		final ActiveEffect e = only();
		assertFalse(e.isTimed());
		assertTrue(e.isVisible(now));

		tracker.setOn(EffectType.VENGEANCE_ACTIVE, false);
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void activeListIsASnapshot()
	{
		tracker.start(EffectType.VENGEANCE);
		final java.util.List<ActiveEffect> before = tracker.getActive();
		tracker.remove(EffectType.VENGEANCE);

		assertEquals(1, before.size());
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void counterShowsANumberAndNoCountdown()
	{
		tracker.setCount(EffectType.COLOSSEUM_DOOM, 3, true, null);

		final ActiveEffect e = only();
		assertEquals("3", e.getText());
		assertFalse(e.isTimed());

		// Counters have no end time, so they are never pruned
		now += 3_600_000;
		tracker.pruneExpired();
		assertEquals(1, tracker.getActive().size());

		tracker.setCount(EffectType.COLOSSEUM_DOOM, 0, true, null);
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void onOffCounterHasNoNumber()
	{
		tracker.setCount(EffectType.STONE_OF_JAS_EMPOWERMENT, 1, false, null);
		assertEquals(null, only().getText());
	}

	@Test
	public void elapsedTimerCountsUp()
	{
		tracker.startElapsed(EffectType.FIGHT_CAVES, now - 65_000);

		final ActiveEffect e = only();
		assertTrue(e.isCountingUp());
		assertFalse(e.isTimed());
		assertEquals(now - 65_000, e.getStartMillis());
		assertTrue(e.isVisible(now + 3_600_000));
	}

	@Test
	public void fixedTextReplacesAnElapsedTimer()
	{
		tracker.startElapsed(EffectType.INFERNO, now - 65_000);
		tracker.showText(EffectType.INFERNO, "1:05");

		final ActiveEffect e = only();
		assertEquals("1:05", e.getText());
		assertFalse(e.isCountingUp());
	}

	@Test
	public void withoutLingerARunOutTimerGoesAtOnce()
	{
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));
		now += 10_000;
		tracker.pruneExpired();

		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void aRunOutTimerLingersThenGoes()
	{
		tracker.setLingerMillis(5_000);
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));

		now += 10_000;
		tracker.pruneExpired();
		final ActiveEffect e = only();
		assertTrue(e.isExpired(now));
		assertTrue(e.isVisible(now, 5_000));

		now += 4_000;
		tracker.pruneExpired();
		assertEquals(1, tracker.getActive().size());

		now += 1_000;
		tracker.pruneExpired();
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void theListIsRebuiltOnceWhenATimerRunsOut()
	{
		tracker.setLingerMillis(5_000);
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));
		final List<ActiveEffect> before = tracker.getActive();

		now += 10_000;
		tracker.pruneExpired();
		final List<ActiveEffect> expired = tracker.getActive();
		assertNotSame(before, expired);

		now += 600;
		tracker.pruneExpired();
		assertSame(expired, tracker.getActive());
	}

	@Test
	public void aTimerTheGameEndsAtItsLastMomentLingers()
	{
		tracker.setLingerMillis(5_000);
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));

		now += 9_000;
		tracker.remove(EffectType.STAMINA);

		final ActiveEffect e = only();
		assertTrue(e.isExpired(now));
		// Removing it again changes nothing; it goes when its time is up
		tracker.remove(EffectType.STAMINA);
		assertEquals(1, tracker.getActive().size());
		now += 5_000;
		tracker.pruneExpired();
		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void aTimerEndedEarlyDoesNotLinger()
	{
		tracker.setLingerMillis(5_000);
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(60));

		now += 10_000;
		tracker.remove(EffectType.STAMINA);

		assertTrue(tracker.getActive().isEmpty());
	}

	@Test
	public void aLingeringTimerCanBeStartedAgain()
	{
		tracker.setLingerMillis(5_000);
		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));
		now += 10_000;
		tracker.pruneExpired();

		tracker.start(EffectType.STAMINA, Duration.ofSeconds(10));

		assertFalse(only().isExpired(now));
		assertEquals(10_000, only().remainingMillis(now));
	}
}
