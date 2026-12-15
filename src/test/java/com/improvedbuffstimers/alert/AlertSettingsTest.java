package com.improvedbuffstimers.alert;

import com.google.gson.Gson;
import java.awt.Color;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AlertSettingsTest
{
	@Test
	public void survivesSavingAsJson()
	{
		final Gson gson = new Gson();
		final AlertSettings saved = AlertSettings.NONE.withSound(true).withFlash(true).withFlashRgb(0x00FF80);

		final AlertSettings loaded = gson.fromJson(gson.toJson(saved), AlertSettings.class);

		assertEquals(saved, loaded);
		assertEquals(new Color(0, 255, 128), loaded.flashColor());
	}

	@Test
	public void nothingIsOnByDefault()
	{
		assertFalse(AlertSettings.NONE.isAny());
		assertTrue(AlertSettings.NONE.withNotify(true).isAny());
	}
}
