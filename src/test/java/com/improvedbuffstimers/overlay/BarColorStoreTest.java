package com.improvedbuffstimers.overlay;

import com.google.gson.Gson;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BarColorStoreTest
{
	private final Gson gson = new Gson();

	@Test
	public void coloursSurviveSavingAndLoading()
	{
		final Map<String, Color> colors = new HashMap<>();
		colors.put("STAMINA", new Color(0x12, 0xAB, 0xEF));
		colors.put("VENGEANCE", Color.WHITE);

		final Map<String, Color> loaded = BarColorStore.parse(gson, BarColorStore.toJson(gson, colors));

		assertEquals(colors, loaded);
	}

	@Test
	public void nothingSavedMeansNoColours()
	{
		assertTrue(BarColorStore.parse(gson, null).isEmpty());
		assertTrue(BarColorStore.parse(gson, "").isEmpty());
	}

	@Test
	public void unreadableSavesAreIgnored()
	{
		assertTrue(BarColorStore.parse(gson, "not json").isEmpty());
		assertTrue(BarColorStore.parse(gson, "[1,2]").isEmpty());
	}
}
