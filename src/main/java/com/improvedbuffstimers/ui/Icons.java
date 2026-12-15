package com.improvedbuffstimers.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Draws the sidebar icon in code (a clock on a gold tile), so there is no image file to ship.
 */
public final class Icons
{
	private Icons()
	{
	}

	public static BufferedImage panelIcon()
	{
		final BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(new Color(0xB8, 0x8A, 0x1E));
			g.fillRoundRect(1, 1, 14, 14, 5, 5);
			g.setColor(Color.WHITE);
			g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawOval(4, 4, 8, 8);
			g.drawLine(8, 8, 8, 6);
			g.drawLine(8, 8, 10, 8);
		}
		finally
		{
			g.dispose();
		}
		return image;
	}
}
