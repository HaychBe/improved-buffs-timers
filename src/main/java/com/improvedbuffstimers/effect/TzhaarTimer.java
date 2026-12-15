/*
 * Copyright (c) 2017, Seth <Sethtroll3@gmail.com>
 * Copyright (c) 2018, Jordan Atwood <jordan.atwood423@gmail.com>
 * Copyright (c) 2019, winterdaze
 * Copyright (c) 2026, Hayche
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.improvedbuffstimers.effect;

import com.improvedbuffstimers.ImprovedBuffsTimersConfig;
import com.improvedbuffstimers.overlay.TimeFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;

/**
 * Time spent so far in the Fight Caves or the Inferno, counting up, and holding while the run
 * is paused. The start and pause times are saved so the timer survives logging out mid-run.
 * Adapted from RuneLite's Timers &amp; Buffs plugin. Must only be used on the client thread.
 */
@Slf4j
public class TzhaarTimer
{
	private static final int FIGHT_CAVES_REGION_ID = 9551;
	private static final int INFERNO_REGION_ID = 9043;
	private static final Pattern WAVE_MESSAGE = Pattern.compile("Wave: (\\d+)");
	private static final Pattern PAUSED_MESSAGE = Pattern.compile("The (?:Inferno|Fight Cave) has been paused. You may now log out.");

	private final Client client;
	private final EffectTracker tracker;
	private final ImprovedBuffsTimersConfig config;

	public TzhaarTimer(Client client, EffectTracker tracker, ImprovedBuffsTimersConfig config)
	{
		this.client = client;
		this.tracker = tracker;
		this.config = config;
	}

	public void onGameMessage(String message)
	{
		if (PAUSED_MESSAGE.matcher(message).find())
		{
			log.debug("Pausing tzhaar timer");
			config.tzhaarLastTime(Instant.now());
			show();
			return;
		}

		final Matcher matcher = WAVE_MESSAGE.matcher(message);
		if (!matcher.find())
		{
			return;
		}

		final int wave = Integer.parseInt(matcher.group(1));
		if (wave == 1)
		{
			log.debug("Starting tzhaar timer");
			final Instant now = Instant.now();
			// The Inferno's first wave message comes six seconds after its own timer starts
			config.tzhaarStartTime(isIn(INFERNO_REGION_ID) ? now.minus(Duration.ofSeconds(6)) : now);
			config.tzhaarLastTime(null);
			show();
		}
		else if (config.tzhaarStartTime() != null && config.tzhaarLastTime() != null)
		{
			log.debug("Unpausing tzhaar timer");
			// Move the start forward by however long the run was paused
			final Instant start = config.tzhaarStartTime().plus(Duration.between(config.tzhaarLastTime(), Instant.now()));
			config.tzhaarStartTime(start);
			config.tzhaarLastTime(null);
			show();
		}
	}

	public void onGameStateChanged(GameState state)
	{
		switch (state)
		{
			case LOADING:
				if (isShown() && type() == null)
				{
					// Left the caves
					hide();
					config.tzhaarStartTime(null);
					config.tzhaarLastTime(null);
				}
				break;
			case LOGIN_SCREEN:
			case HOPPING:
				// Logged out without pausing: hold the time until the next wave message
				if (config.tzhaarStartTime() != null && config.tzhaarLastTime() == null)
				{
					config.tzhaarLastTime(Instant.now());
					log.debug("Pausing tzhaar timer");
				}
				hide();
				break;
		}
	}

	private void show()
	{
		hide();

		final EffectType type = type();
		final Instant start = config.tzhaarStartTime();
		if (type == null || start == null)
		{
			return;
		}

		final Instant paused = config.tzhaarLastTime();
		if (paused != null)
		{
			tracker.showText(type, TimeFormat.format(Duration.between(start, paused).toMillis()));
		}
		else
		{
			tracker.startElapsed(type, start.toEpochMilli());
		}
	}

	private void hide()
	{
		tracker.remove(EffectType.FIGHT_CAVES);
		tracker.remove(EffectType.INFERNO);
	}

	private boolean isShown()
	{
		return tracker.isActive(EffectType.FIGHT_CAVES) || tracker.isActive(EffectType.INFERNO);
	}

	@Nullable
	private EffectType type()
	{
		if (isIn(FIGHT_CAVES_REGION_ID))
		{
			return EffectType.FIGHT_CAVES;
		}
		return isIn(INFERNO_REGION_ID) ? EffectType.INFERNO : null;
	}

	private boolean isIn(int regionId)
	{
		final int[] regions = client.getMapRegions();
		if (regions != null)
		{
			for (int region : regions)
			{
				if (region == regionId)
				{
					return true;
				}
			}
		}
		return false;
	}
}
