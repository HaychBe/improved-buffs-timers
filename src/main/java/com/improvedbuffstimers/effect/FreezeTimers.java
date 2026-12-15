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

import static com.improvedbuffstimers.effect.EffectType.*;
import javax.annotation.Nullable;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.SpotanimID;

/**
 * Tracks freezes on the local player only (never on opponents). Detection is adapted from
 * RuneLite's Timers &amp; Buffs plugin. Must only be used on the client thread.
 */
public class FreezeTimers
{
	private static final String FROZEN_MESSAGE = "You have been frozen!</col>";

	private final Client client;
	private final EffectTracker tracker;

	@Nullable
	private EffectType freeze;
	private int freezeTick = -1;
	private WorldPoint lastPoint;

	public FreezeTimers(Client client, EffectTracker tracker)
	{
		this.client = client;
		this.tracker = tracker;
	}

	public void reset()
	{
		freeze = null;
		freezeTick = -1;
		lastPoint = null;
	}

	public void onGraphicChanged(Actor actor)
	{
		if (actor != client.getLocalPlayer())
		{
			return;
		}

		final int graphic = actor.getGraphic();
		switch (graphic)
		{
			case SpotanimID.BIND_IMPACT:
				start(BIND);
				freezeTick = client.getTickCount();
				break;
			case SpotanimID.SNARE_IMPACT:
				start(SNARE);
				freezeTick = client.getTickCount();
				break;
			case SpotanimID.ENTANGLE_IMPACT:
				start(ENTANGLE);
				freezeTick = client.getTickCount();
				break;
		}

		// The chat message cannot tell ice spells apart, so it assumes the longest one. If the
		// impact graphic arrives on the same tick, correct it to the spell that was really cast.
		if (freezeTick == client.getTickCount())
		{
			switch (graphic)
			{
				case SpotanimID.ICE_RUSH_IMPACT:
					start(ICERUSH);
					break;
				// These two graphic names are the opposite way round to the spells they belong to.
				case SpotanimID.ICE_BLITZ_IMPACT:
					start(ICEBURST);
					break;
				case SpotanimID.ICE_BURST_IMPACT:
					start(ICEBLITZ);
					break;
			}
		}
	}

	public void onGameMessage(String message)
	{
		if (message.endsWith(FROZEN_MESSAGE))
		{
			start(ICEBARRAGE);
			freezeTick = client.getTickCount();
		}
	}

	public void onGameTick()
	{
		final Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}

		final WorldPoint current = player.getWorldLocation();

		// Moving means the freeze has ended early.
		if (freeze != null && freezeTick != client.getTickCount() && !current.equals(lastPoint))
		{
			tracker.remove(freeze);
			freeze = null;
		}

		lastPoint = current;
	}

	private void start(EffectType type)
	{
		if (freeze != null && freeze != type)
		{
			tracker.remove(freeze);
		}
		freeze = type;
		tracker.start(type);
	}
}
