package com.improvedbuffstimers.effect;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * Loads effect icons once and keeps a scaled copy per requested size, so drawing an icon each
 * frame is a plain image blit. Only used from the client thread (overlays render there).
 */
@Singleton
public class IconCache
{
	private static final Skill[] SKILLS = Skill.values();

	private static final class Entry
	{
		volatile BufferedImage source;
		volatile boolean ready;
		final Map<Integer, BufferedImage> scaled = new HashMap<>();
	}

	private final ItemManager itemManager;
	private final SpriteManager spriteManager;
	private final SkillIconManager skillIconManager;
	private final Map<IconRef, Entry> entries = new HashMap<>();

	@Inject
	private IconCache(ItemManager itemManager, SpriteManager spriteManager, SkillIconManager skillIconManager)
	{
		this.itemManager = itemManager;
		this.spriteManager = spriteManager;
		this.skillIconManager = skillIconManager;
	}

	/**
	 * Safe to call from both the game's drawing thread and the side panel.
	 *
	 * @return the icon fitted inside a square of the given size, or null while it is still loading
	 */
	@Nullable
	public synchronized BufferedImage get(@Nullable IconRef ref, int size)
	{
		if (ref == null || size <= 0)
		{
			return null;
		}

		Entry e = entries.get(ref);
		if (e == null)
		{
			e = load(ref);
			entries.put(ref, e);
		}
		if (!e.ready || e.source == null)
		{
			return null;
		}

		BufferedImage img = e.scaled.get(size);
		if (img == null)
		{
			img = fit(e.source, size);
			sign(img, ref.getSign());
			e.scaled.put(size, img);
		}
		return img;
	}

	public synchronized void clear()
	{
		entries.clear();
	}

	private Entry load(IconRef ref)
	{
		final Entry e = new Entry();
		switch (ref.getKind())
		{
			case ITEM:
				final AsyncBufferedImage img = itemManager.getImage(ref.getId());
				e.source = img;
				img.onLoaded(() -> e.ready = true);
				break;
			case SPRITE:
				spriteManager.getSpriteAsync(ref.getId(), 0, sprite ->
				{
					e.source = sprite;
					e.ready = true;
				});
				break;
			case SKILL:
				e.source = skillIconManager.getSkillImage(SKILLS[ref.getId()], true);
				e.ready = true;
				break;
		}
		return e;
	}

	/**
	 * Draws a plus or minus with a dark edge in the top right corner. Drawn at the size it is shown
	 * rather than scaled with the icon, so it stays sharp on small ones.
	 */
	static void sign(BufferedImage icon, IconRef.Sign sign)
	{
		if (sign == IconRef.Sign.NONE)
		{
			return;
		}
		final int size = icon.getWidth();
		final int thick = Math.max(2, size / 8);
		// Room for the same length on both sides of the middle, so the plus is even
		final int arm = Math.max(2, (int) Math.round(size * 0.45 - thick) / 2);
		final int length = arm * 2 + thick;
		final int left = size - length - 2;

		final Graphics2D g = icon.createGraphics();
		final boolean plus = sign == IconRef.Sign.PLUS;
		g.setColor(Color.BLACK);
		g.fillRect(left, arm, length + 2, thick + 2);
		if (plus)
		{
			g.fillRect(left + arm, 0, thick + 2, length + 2);
		}
		g.setColor(plus ? BoostTracker.BOOSTED : BoostTracker.DRAINED);
		g.fillRect(left + 1, arm + 1, length, thick);
		if (plus)
		{
			g.fillRect(left + arm + 1, 1, thick, length);
		}
		g.dispose();
	}

	/** Scales the image to fit a size x size square, keeping its shape and centring it. */
	private static BufferedImage fit(BufferedImage src, int size)
	{
		final int w = src.getWidth();
		final int h = src.getHeight();
		final double scale = Math.min((double) size / w, (double) size / h);
		final int dw = Math.max(1, (int) Math.round(w * scale));
		final int dh = Math.max(1, (int) Math.round(h * scale));

		final BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(src, (size - dw) / 2, (size - dh) / 2, dw, dh, null);
		g.dispose();
		return out;
	}
}
