package com.improvedbuffstimers.effect;

import java.awt.image.BufferedImage;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import org.junit.Test;

public class IconSignTest
{
	private static BufferedImage signed(int size, IconRef.Sign sign)
	{
		final BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		IconCache.sign(icon, sign);
		return icon;
	}

	private static int count(BufferedImage icon, int rgb)
	{
		int n = 0;
		for (int x = 0; x < icon.getWidth(); x++)
		{
			for (int y = 0; y < icon.getHeight(); y++)
			{
				n += icon.getRGB(x, y) == rgb ? 1 : 0;
			}
		}
		return n;
	}

	@Test
	public void theDrainIsAMinusAndTheRestoreAPlus()
	{
		for (CatalogEntry entry : BoostTracker.catalog())
		{
			final IconRef.Sign expected = entry.getId().equals(BoostTracker.NEXT_DRAIN_ID) ? IconRef.Sign.MINUS
				: entry.getId().equals(BoostTracker.NEXT_RESTORE_ID) ? IconRef.Sign.PLUS : IconRef.Sign.NONE;
			assertEquals(entry.getName(), expected, entry.getIcon().getSign());
		}
	}

	@Test
	public void theSignsAreDrawnInTheirOwnColoursAtEverySize()
	{
		for (int size = 8; size <= 64; size++)
		{
			final BufferedImage plus = signed(size, IconRef.Sign.PLUS);
			final BufferedImage minus = signed(size, IconRef.Sign.MINUS);
			assertNotEquals(0, count(plus, BoostTracker.BOOSTED.getRGB()));
			assertNotEquals(0, count(minus, BoostTracker.DRAINED.getRGB()));
			// The same on its side, so the plus is even
			for (int x = 0; x < size; x++)
			{
				for (int y = 0; y < size; y++)
				{
					assertEquals(plus.getRGB(x, y), plus.getRGB(size - 1 - y, size - 1 - x));
				}
			}
		}
		assertEquals(16 * 16, count(signed(16, IconRef.Sign.NONE), 0));
	}

	@Test
	public void theTwoIconsAreKeptApart()
	{
		assertNotEquals(IconRef.sprite(1, IconRef.Sign.PLUS), IconRef.sprite(1, IconRef.Sign.MINUS));
	}
}
