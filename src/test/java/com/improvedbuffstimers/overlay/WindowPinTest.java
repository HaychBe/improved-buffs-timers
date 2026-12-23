package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.share.SharedPosition;
import java.awt.Dimension;
import java.awt.Point;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WindowPinTest
{
	private static final Dimension LAPTOP = new Dimension(1000, 700);
	private static final Dimension DESKTOP = new Dimension(1900, 1000);
	private static final Dimension TINY = new Dimension(300, 200);
	/** 100 from the right and 200 from the bottom on the laptop. */
	private static final Point CORNER = new Point(900, 500);

	private static WindowPin placed()
	{
		final WindowPin pin = new WindowPin();
		pin.set(SharedPosition.of("Buffs", CORNER, CORNER, LAPTOP));
		assertEquals(CORNER, pin.update(CORNER, LAPTOP));
		return pin;
	}

	@Test
	public void keepsItsDistanceFromTheEdgesWhenTheWindowChangesSize()
	{
		final WindowPin pin = placed();

		assertNull(pin.update(CORNER, LAPTOP));
		final Point moved = pin.update(CORNER, DESKTOP);
		assertEquals(new Point(1800, 800), moved);
		pin.moved(CORNER, moved);
		assertNull(pin.update(moved, DESKTOP));
	}

	@Test
	public void aWindowTooSmallForItDoesNotLoseThePlace()
	{
		final WindowPin pin = new WindowPin();
		final Point corner = new Point(400, 60);
		pin.set(SharedPosition.of("Buffs", corner, corner, LAPTOP));
		assertEquals(corner, pin.update(corner, LAPTOP));

		final Point squeezed = pin.update(corner, TINY);
		assertEquals(new Point(300, 60), squeezed);
		pin.moved(corner, squeezed);
		assertEquals(corner, pin.update(squeezed, LAPTOP));
	}

	@Test
	public void draggingHandsItOverToRuneLite()
	{
		final WindowPin pin = placed();

		assertNull(pin.update(new Point(20, 30), LAPTOP));
		assertNull(pin.get());
		assertNull(pin.update(new Point(20, 30), DESKTOP));
	}

	@Test
	public void droppingItIntoASnapPositionHandsItOverToo()
	{
		final WindowPin pin = placed();

		assertNull(pin.update(null, DESKTOP));
		assertNull(pin.get());
	}

	@Test
	public void theSavedPlaceIsForgottenOnceAndNotStraightAway()
	{
		final WindowPin pin = placed();
		assertFalse(pin.shouldForget());

		pin.update(new Point(20, 30), LAPTOP);
		assertFalse(pin.shouldForget());
		for (int i = 0; i < 40; i++)
		{
			pin.update(new Point(20, 30), LAPTOP);
		}
		assertTrue(pin.shouldForget());
		assertFalse(pin.shouldForget());
	}

	@Test
	public void thePluginsOwnMovesAreNotTakenForTheUsers()
	{
		final WindowPin pin = placed();
		// A group growing to the left has its top left moved as effects come and go
		pin.moved(CORNER, new Point(840, 500));

		assertNull(pin.update(new Point(840, 500), LAPTOP));
		assertNotNull(pin.get());
	}

	@Test
	public void aDragDuringAFrameIsStillNoticed()
	{
		final WindowPin pin = placed();
		// The user drags it while the group is being drawn, then the plugin adjusts it for a new size
		final Point dragged = new Point(-300, 40);
		final Point adjusted = new Point(-320, 40);
		pin.moved(dragged, adjusted);

		assertNull(pin.update(adjusted, LAPTOP));
		assertNull(pin.get());
	}

	@Test
	public void changingTheGrowthDirectionAfterAnUnseenResizeUsesTheHeldPlace()
	{
		// Its bottom right corner is held, and it draws nothing while the window grows, so the
		// overlay itself is still where it was in the old window
		final WindowPin pin = placed();
		assertEquals(new Point(1800, 800), pin.update(CORNER, DESKTOP));

		assertNotNull(pin.regrow(GroupAnchor.BOTTOM_RIGHT, GroupAnchor.TOP_LEFT, 80, 60));

		assertEquals(new Point(1720, 740), pin.update(CORNER, DESKTOP));
	}

	@Test
	public void changingTheGrowthDirectionInATinyWindowDoesNotLoseThePlace()
	{
		final WindowPin pin = new WindowPin();
		final Point corner = new Point(400, 60);
		pin.set(SharedPosition.of("Buffs", corner, corner, LAPTOP));
		assertEquals(new Point(300, 60), pin.update(corner, TINY));

		pin.regrow(GroupAnchor.TOP_LEFT, GroupAnchor.BOTTOM_RIGHT, 80, 60);

		assertEquals(new Point(480, 120), pin.update(corner, LAPTOP));
	}

	@Test
	public void changingTheGrowthDirectionOfAGroupTheUserMovedHoldsNothing()
	{
		final WindowPin pin = placed();
		pin.update(new Point(20, 30), LAPTOP);

		assertNull(pin.regrow(GroupAnchor.TOP_LEFT, GroupAnchor.BOTTOM_RIGHT, 80, 60));
	}

	@Test
	public void aSnapPositionIsNothingToHold()
	{
		final WindowPin pin = new WindowPin();
		pin.set(SharedPosition.snapped("Buffs", "TOP_RIGHT"));

		assertNull(pin.get());
		assertNull(pin.update(null, LAPTOP));
	}
}
