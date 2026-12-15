package com.improvedbuffstimers.overlay;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class TimeFormatTest
{
	@Test
	public void formatsMinutesAndSeconds()
	{
		assertEquals("0:00", TimeFormat.format(0));
		assertEquals("0:00", TimeFormat.format(-500));
		assertEquals("0:00", TimeFormat.format(999));
		assertEquals("0:08", TimeFormat.format(8_400));
		assertEquals("1:42", TimeFormat.format(102_000));
		assertEquals("59:59", TimeFormat.format(3_599_999));
	}

	@Test
	public void formatsHours()
	{
		assertEquals("1:00:00", TimeFormat.format(3_600_000));
		assertEquals("2:05:09", TimeFormat.format((2 * 3600 + 5 * 60 + 9) * 1000L));
	}
}
