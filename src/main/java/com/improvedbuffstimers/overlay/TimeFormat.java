package com.improvedbuffstimers.overlay;

/**
 * Formats remaining time as m:ss (or h:mm:ss). Strings for times under an hour are cached,
 * because overlays ask for them every frame.
 */
public final class TimeFormat
{
	private static final String[] UNDER_AN_HOUR = new String[3600];

	private TimeFormat()
	{
	}

	public static String format(long remainingMillis)
	{
		final long seconds = remainingMillis <= 0 ? 0 : remainingMillis / 1000;
		if (seconds < UNDER_AN_HOUR.length)
		{
			final int s = (int) seconds;
			String text = UNDER_AN_HOUR[s];
			if (text == null)
			{
				text = build(s);
				UNDER_AN_HOUR[s] = text;
			}
			return text;
		}
		return build(seconds);
	}

	private static String build(long seconds)
	{
		final long h = seconds / 3600;
		final long m = (seconds % 3600) / 60;
		final long s = seconds % 60;
		final StringBuilder sb = new StringBuilder(8);
		if (h > 0)
		{
			sb.append(h).append(':');
			if (m < 10)
			{
				sb.append('0');
			}
		}
		sb.append(m).append(':');
		if (s < 10)
		{
			sb.append('0');
		}
		return sb.append(s).toString();
	}
}
