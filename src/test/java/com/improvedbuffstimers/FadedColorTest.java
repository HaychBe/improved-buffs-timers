package com.improvedbuffstimers;

import java.awt.Color;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import org.junit.Test;

public class FadedColorTest
{
	private static final Color PANEL = new Color(70, 61, 50, 156);

	@Test
	public void fullStrengthLeavesTheColourAlone()
	{
		assertSame(PANEL, ImprovedBuffsTimersPlugin.faded(PANEL, 100));
	}

	@Test
	public void lowerStrengthScalesOnlyTheOpacity()
	{
		final Color half = ImprovedBuffsTimersPlugin.faded(PANEL, 50);

		assertEquals(78, half.getAlpha());
		assertEquals(70, half.getRed());
		assertEquals(61, half.getGreen());
		assertEquals(50, half.getBlue());
	}

	@Test
	public void zeroRemovesIt()
	{
		assertEquals(0, ImprovedBuffsTimersPlugin.faded(PANEL, 0).getAlpha());
	}
}
