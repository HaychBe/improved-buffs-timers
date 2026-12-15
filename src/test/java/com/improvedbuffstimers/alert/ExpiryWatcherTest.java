package com.improvedbuffstimers.alert;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ExpiryWatcherTest
{
	private static final long THRESHOLD = 10_000;

	private final ExpiryWatcher watcher = new ExpiryWatcher();

	private static ActiveEffect timer(String id, long end)
	{
		return new ActiveEffect(id, id, EffectCategory.BUFF, null, end, 300_000, null, null);
	}

	private List<ActiveEffect> check(long now, ActiveEffect... active)
	{
		return watcher.check(Arrays.asList(active), now, THRESHOLD);
	}

	@Test
	public void firesOnceWhenATimerDropsUnderTheThreshold()
	{
		final ActiveEffect stamina = timer("STAMINA", 100_000);

		assertTrue(check(0, stamina).isEmpty());
		assertTrue(check(89_000, stamina).isEmpty());
		assertEquals(Collections.singletonList(stamina), check(90_000, stamina));
		assertTrue(check(95_000, stamina).isEmpty());
	}

	@Test
	public void shortTimersThatStartUnderTheThresholdStayQuiet()
	{
		assertTrue(check(0, timer("PICKPOCKET_STUN", 5_000)).isEmpty());
		assertTrue(check(3_000, timer("PICKPOCKET_STUN", 5_000)).isEmpty());
	}

	@Test
	public void toppingUpMakesItFireAgain()
	{
		check(0, timer("STAMINA", 100_000));
		assertEquals(1, check(95_000, timer("STAMINA", 100_000)).size());

		// Another dose
		assertTrue(check(96_000, timer("STAMINA", 216_000)).isEmpty());
		assertEquals(1, check(210_000, timer("STAMINA", 216_000)).size());
	}

	@Test
	public void aTimerRemovedEarlyNeverFires()
	{
		check(0, timer("ANTIFIRE", 100_000));
		// Removed (death, logging out), then a new one starts that is already nearly done
		assertTrue(check(50_000).isEmpty());
		assertTrue(check(60_000, timer("ANTIFIRE", 65_000)).isEmpty());
	}

	@Test
	public void effectsWithNoCountdownAreIgnored()
	{
		final ActiveEffect counter = new ActiveEffect("COLOSSEUM_DOOM", "Doom", EffectCategory.COMBAT, null, 0, 0, "3", null);
		assertTrue(check(0, counter).isEmpty());
		assertTrue(check(1_000_000, counter).isEmpty());
	}

	@Test
	public void aTimerThatRanOutWhileLoggedOutDoesNotFireLate()
	{
		final ActiveEffect stamina = timer("stamina", 100_000);
		check(0, stamina);

		// Logged out, then back in after it ended
		watcher.reset();

		assertTrue(check(150_000, stamina).isEmpty());
	}

	@Test
	public void aTimerStillRunningAfterLoggingBackInFiresAsNormal()
	{
		final ActiveEffect stamina = timer("stamina", 100_000);
		check(0, stamina);
		watcher.reset();

		assertTrue(check(50_000, stamina).isEmpty());
		assertEquals(1, check(95_000, stamina).size());
	}
}
