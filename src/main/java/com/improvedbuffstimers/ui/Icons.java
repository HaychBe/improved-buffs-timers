package com.improvedbuffstimers.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Draws the sidebar icon in code (a potion flask with a small clock in the liquid), so there
 * is no image file to ship.
 */
public final class Icons
{
	/** The icon is designed on a 16 x 16 grid. RuneLite shows sidebar icons at their own size, and expects 16 x 16. */
	private static final int GRID = 16;

	private static final Color GLASS = new Color(0xC9, 0xC9, 0xC9);
	private static final Color GLASS_FILL = new Color(0x2B, 0x26, 0x20);
	private static final Color LIQUID = new Color(0x3F, 0xA7, 0xE0);
	private static final Color CLOCK_FACE = new Color(0x12, 0x22, 0x2C);

	private Icons()
	{
	}

	public static BufferedImage panelIcon()
	{
		return icon(GRID);
	}

	/** The icon drawn at any size, in pixels. */
	public static BufferedImage icon(int size)
	{
		final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.scale((double) size / GRID, (double) size / GRID);

			// Flask body
			final Path2D flask = new Path2D.Double();
			flask.moveTo(6.6, 1.6);
			flask.lineTo(6.6, 4.8);
			flask.lineTo(3, 11.6);
			flask.quadTo(2.2, 14.6, 4.8, 14.6);
			flask.lineTo(11.2, 14.6);
			flask.quadTo(13.8, 14.6, 13, 11.6);
			flask.lineTo(9.4, 4.8);
			flask.lineTo(9.4, 1.6);
			flask.closePath();
			g.setColor(GLASS_FILL);
			g.fill(flask);

			// Liquid
			final Path2D liquid = new Path2D.Double();
			liquid.moveTo(5.2, 9);
			liquid.lineTo(10.8, 9);
			liquid.lineTo(12.4, 12);
			liquid.quadTo(12.9, 13.9, 11.2, 13.9);
			liquid.lineTo(4.8, 13.9);
			liquid.quadTo(3.1, 13.9, 3.6, 12);
			liquid.closePath();
			g.setColor(LIQUID);
			g.fill(liquid);

			// Glass outline and rim
			g.setColor(GLASS);
			g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(flask);
			g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(new Line2D.Double(6, 1.3, 10, 1.3));

			// Clock in the liquid
			g.setColor(CLOCK_FACE);
			g.fill(new Ellipse2D.Double(6.1, 9.4, 3.8, 3.8));
			g.setColor(Color.WHITE);
			g.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			final Path2D hands = new Path2D.Double();
			hands.moveTo(8, 10.2);
			hands.lineTo(8, 11.4);
			hands.lineTo(8.8, 11.9);
			g.draw(hands);
		}
		finally
		{
			g.dispose();
		}
		return image;
	}
}
