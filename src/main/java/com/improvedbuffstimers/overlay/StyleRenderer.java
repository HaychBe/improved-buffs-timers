package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.group.GroupAnchor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Draws a list of effects in one visual style. Runs every frame, so implementations keep
 * work and allocation to a minimum.
 */
public interface StyleRenderer
{
	/**
	 * @param effects effects to draw, already filtered to the ones still visible at {@code now}
	 * @param columns icons per row, for styles that lay effects out in a grid
	 * @param anchor  the corner the first effect goes in, with the rest running away from it
	 * @return the size drawn, with the top left at the graphics origin
	 */
	Dimension render(Graphics2D graphics, List<ActiveEffect> effects, RenderOptions options, int columns, GroupAnchor anchor, long now);
}
