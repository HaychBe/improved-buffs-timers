package com.improvedbuffstimers.share;

import com.improvedbuffstimers.alert.AlertSettings;
import java.util.List;
import java.util.Map;

/**
 * Everything one piece of shared text can carry. A part that was left out is null.
 */
public class SharePayload
{
	public static final int VERSION = 1;

	public int v = VERSION;
	/** True when this is a single group shared on its own, to be added alongside the reader's groups. */
	public boolean one;
	public List<SharedGroup> groups;
	/** By group id. */
	public Map<String, SharedPosition> positions;
	/**
	 * The effects that {@link #disabled}, {@link #alerts} and {@link #barColors} speak for, or
	 * null when they speak for every effect.
	 */
	public List<String> scope;
	public List<String> disabled;
	public Map<String, AlertSettings> alerts;
	/** Effect id to 0xRRGGBB. */
	public Map<String, Integer> barColors;
	/** The plugin's own settings, by key, as RuneLite stores them. */
	public Map<String, String> appearance;
}
