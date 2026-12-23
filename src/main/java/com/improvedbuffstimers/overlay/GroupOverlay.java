package com.improvedbuffstimers.overlay;

import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.GroupLook;
import com.improvedbuffstimers.group.GroupManager;
import com.improvedbuffstimers.group.GroupStyle;
import com.improvedbuffstimers.share.SharedPosition;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.MenuAction;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The movable overlay for one group. It draws nothing while the group has no active effects,
 * and RuneLite keeps its saved position in the meantime. In layout mode it always draws, with
 * stand-in effects if needed, plus an outline and the group's name.
 */
public class GroupOverlay extends Overlay
{
	private static final Stroke DASHED = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{4, 3}, 0);
	private static final Color LABEL_FILL = new Color(255, 255, 255, 215);
	private static final Color LABEL_TEXT = new Color(40, 34, 26);
	private static final int LABEL_PAD = 4;

	private final String name;
	private final EffectGroup group;
	private final GroupManager manager;
	private final EffectFeed feed;
	private final Map<GroupStyle, StyleRenderer> renderers;
	/** The plugin's settings, shared by every group. */
	private final RenderOptions base;
	/** The settings with this group's own look laid over them; only filled in when it has one. */
	private final RenderOptions own = new RenderOptions();
	/** Whichever of the two this group is drawing with. Only touched while drawing. */
	private RenderOptions options;
	private final List<ActiveEffect> visible = new ArrayList<>();
	private final Dimension layoutSize = new Dimension();
	/** How wide the effects came out last time in layout mode, to line them up with the right of a longer name. */
	private int layoutContentWidth;
	private final AnchorTracker anchorTracker = new AnchorTracker();
	private boolean cornerSaved;
	// Set from the Swing thread when the overlay is put somewhere new from outside; read while drawing
	private volatile boolean placed;
	/** Set once RuneLite has laid the overlay out, after which its bounds say where it is on screen. */
	private volatile boolean drawn;
	private volatile Point placedCorner;
	private volatile SharedPosition placedPin;
	private final WindowPin pin = new WindowPin();
	/** The place the group is being held at, for other threads to read; null once the user has moved it. */
	private volatile SharedPosition heldAt;
	/** The growth direction the held place was worked out for. */
	private GroupAnchor pinAnchor;

	public GroupOverlay(Plugin plugin, EffectGroup group, GroupManager manager, EffectFeed feed,
		Map<GroupStyle, StyleRenderer> renderers, RenderOptions options, Runnable openPanel)
	{
		super(plugin);
		this.name = "ImprovedBuffsTimers_" + group.getId();
		this.group = group;
		this.manager = manager;
		this.feed = feed;
		this.renderers = renderers;
		this.base = options;
		this.options = options;
		final Point corner = manager.loadCorner(group);
		anchorTracker.restore(group.getAnchor(), corner);
		cornerSaved = corner != null;
		pinAnchor = group.getAnchor();
		pin.set(manager.loadPin(group));
		heldAt = pin.get();
		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(PRIORITY_MED);
		// Shown when the overlay is Shift-right-clicked in the game
		addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Open panel", "Improved Buffs & Timers", e -> openPanel.run());
		// RuneLite opens the plugin's settings when this standard entry is clicked
		getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, OverlayManager.OPTION_CONFIGURE, "Improved Buffs & Timers"));
	}

	/** RuneLite saves each overlay's position under this name, so it must stay the same between sessions. */
	@Override
	public String getName()
	{
		return name;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		drawn = true;
		if (placed)
		{
			placed = false;
			final Point corner = placedCorner;
			anchorTracker.restore(group.getAnchor(), corner);
			cornerSaved = corner != null;
			// Saved from here, like the held place below, so that it cannot be undone by a frame drawn while the move was under way
			manager.saveCorner(group, corner);
			pinAnchor = group.getAnchor();
			final SharedPosition hold = placedPin;
			manager.savePin(group, hold);
			pin.set(hold);
		}
		followWindow();

		final StyleRenderer renderer = renderers.get(group.getStyle());
		if (renderer == null)
		{
			return null;
		}

		if (!manager.isLayoutMode() && !manager.isAtPlace(group))
		{
			// A group with places draws nothing away from them; layout mode still shows it, to be positioned
			return null;
		}

		final GroupLook look = group.getLook();
		options = look.isEmpty() ? base : own.copyFrom(base, look);
		graphics.setFont(options.fontFor(graphics.getFont()));

		final long now = System.currentTimeMillis();
		visible.clear();
		collect(feed.get(), now);

		if (!manager.isLayoutMode())
		{
			if (visible.isEmpty())
			{
				return null;
			}
			group.getSort().sort(visible);
			return anchored(renderer.render(graphics, visible, options, group.getColumns(), group.getAnchor(), now));
		}

		if (visible.isEmpty())
		{
			final List<ActiveEffect> samples = manager.samplesFor(group);
			for (int i = 0, n = samples.size(); i < n; i++)
			{
				// During a test countdown the stand-ins run out, and go just as real timers do
				if (samples.get(i).isVisible(now, options.lingerMillis))
				{
					visible.add(samples.get(i));
				}
			}
		}
		group.getSort().sort(visible);
		return anchored(renderLayout(graphics, renderer, now));
	}

	public boolean hasBeenDrawn()
	{
		return drawn;
	}

	/** The place this group is being held at as the window changes size, or null when the user has moved it since. */
	@Nullable
	public SharedPosition heldAt()
	{
		return heldAt;
	}

	/**
	 * Call after moving the overlay from outside (a pasted or reset layout), so that it starts
	 * again from its new place instead of carrying on from the old one.
	 *
	 * @param corner the group's fixed corner when it grows up or to the left, else null
	 * @param hold   the place to hold it at as the window changes size, or null for none
	 */
	public void placed(@Nullable Point corner, @Nullable SharedPosition hold)
	{
		placedCorner = corner;
		placedPin = hold;
		heldAt = hold;
		placed = true;
	}

	/** Moves a group the plugin placed when the window has a new size. The move shows from the next frame. */
	private void followWindow()
	{
		final Point from = getPreferredLocation();
		final Point corner = pin.update(from, manager.windowSize());
		if (corner != null)
		{
			if (pinAnchor == GroupAnchor.TOP_LEFT)
			{
				setPreferredLocation(corner);
				pin.moved(from, corner);
			}
			else
			{
				// The top left follows from the corner once the group is drawn and its size is known
				anchorTracker.restore(pinAnchor, corner);
			}
		}
		if (!placed)
		{
			heldAt = pin.get();
		}
		if (pin.shouldForget())
		{
			manager.savePin(group, null);
		}
	}

	/** After the growth direction changes, holds the group by its new fixed corner instead of the old one. */
	private void repin(int width, int height)
	{
		final GroupAnchor anchor = group.getAnchor();
		if (anchor == pinAnchor)
		{
			return;
		}
		final SharedPosition next = pin.regrow(pinAnchor, anchor, width, height);
		pinAnchor = anchor;
		if (next != null)
		{
			manager.savePin(group, next);
		}
	}

	/**
	 * Keeps the group's chosen corner in place now that it has been drawn at this size. The
	 * move takes effect on the next frame.
	 */
	private Dimension anchored(Dimension drawn)
	{
		if (drawn == null)
		{
			return null;
		}

		repin(drawn.width, drawn.height);
		final Point from = getPreferredLocation();
		final Point target = anchorTracker.update(group.getAnchor(), from, drawn.width, drawn.height);
		if (target != null)
		{
			setPreferredLocation(target);
			pin.moved(from, target);
		}

		if (anchorTracker.isUnanchored())
		{
			if (cornerSaved)
			{
				cornerSaved = false;
				manager.saveCorner(group, null);
			}
		}
		else
		{
			final Point corner = anchorTracker.cornerToSave();
			if (corner != null)
			{
				cornerSaved = true;
				manager.saveCorner(group, corner);
			}
		}
		return drawn;
	}

	private Dimension renderLayout(Graphics2D g, StyleRenderer renderer, long now)
	{
		final FontMetrics fm = g.getFontMetrics();
		final String label = group.getName();
		final int labelHeight = fm.getHeight() + 2;
		final int labelWidth = fm.stringWidth(label) + LABEL_PAD * 2;

		int width = labelWidth;
		int height = labelHeight;
		if (!visible.isEmpty())
		{
			final int shift = group.getAnchor().isRight() ? Math.max(0, labelWidth - layoutContentWidth) : 0;
			g.translate(shift, labelHeight);
			final Dimension drawn = renderer.render(g, visible, options, group.getColumns(), group.getAnchor(), now);
			g.translate(-shift, -labelHeight);
			if (drawn != null)
			{
				layoutContentWidth = drawn.width;
				width = Math.max(width, drawn.width);
				height += drawn.height;
			}
		}

		g.setColor(LABEL_FILL);
		g.fillRect(0, 0, labelWidth, labelHeight);
		g.setColor(LABEL_TEXT);
		g.drawString(label, LABEL_PAD, 1 + fm.getAscent());

		final Stroke stroke = g.getStroke();
		g.setStroke(DASHED);
		g.setColor(Color.WHITE);
		g.drawRect(0, 0, width - 1, height - 1);
		g.setStroke(stroke);

		layoutSize.setSize(width, height);
		return layoutSize;
	}

	private void collect(List<ActiveEffect> source, long now)
	{
		for (int i = 0, n = source.size(); i < n; i++)
		{
			final ActiveEffect e = source.get(i);
			if (e.isVisible(now, options.lingerMillis) && manager.owns(group, e))
			{
				visible.add(e);
			}
		}
	}
}
