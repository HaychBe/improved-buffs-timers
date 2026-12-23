package com.improvedbuffstimers.share;

import com.google.gson.Gson;
import com.improvedbuffstimers.alert.AlertSettings;
import com.improvedbuffstimers.alert.AlertSound;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.GroupSort;
import com.improvedbuffstimers.group.GroupStyle;
import java.awt.Dimension;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.function.Predicate;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;

public class ShareCodecTest
{
	private static final Predicate<String> KNOWN = id -> id.startsWith("OK_");
	private static final Predicate<String> SETTING = "barWidth"::equals;

	private final Gson gson = new Gson();

	private static SharedGroup group(String id, String name)
	{
		final SharedGroup g = new SharedGroup();
		g.id = id;
		g.name = name;
		g.style = GroupStyle.BARS;
		g.sort = GroupSort.TIME_LEFT;
		g.anchor = GroupAnchor.BOTTOM_RIGHT;
		g.columns = 4;
		g.categories = new ArrayList<>();
		g.effects = new ArrayList<>(Arrays.asList("OK_A", "OK_B"));
		return g;
	}

	private static SharePayload full()
	{
		final SharePayload p = new SharePayload();
		p.groups = new ArrayList<>(Arrays.asList(group("custom5", "Bossing")));
		p.positions = new HashMap<>();
		p.positions.put("custom5", SharedPosition.of("Bossing", new Point(700, 500), new Point(700, 500), new Dimension(800, 600)));
		p.disabled = new ArrayList<>(Arrays.asList("OK_C"));
		p.alerts = new HashMap<>();
		p.alerts.put("OK_A", AlertSettings.NONE.withSound(true).withSoundChoice(AlertSound.COINS).withFlashRgb(0x00FF80));
		p.barColors = new HashMap<>();
		p.barColors.put("OK_B", 0x123456);
		p.appearance = new HashMap<>();
		p.appearance.put("barWidth", "180");
		return p;
	}

	private void assertRejected(String text, String expectedInMessage)
	{
		try
		{
			ShareCodec.decode(gson, text);
			fail("accepted: " + text);
		}
		catch (ShareException e)
		{
			assertTrue(e.getMessage(), e.getMessage().contains(expectedInMessage));
		}
	}

	@Test
	public void aSetupSurvivesBeingSharedAndPasted() throws ShareException
	{
		final String text = ShareCodec.encode(gson, full());
		assertTrue(text.startsWith(ShareCodec.PREFIX));
		// Nothing a chat app would treat as formatting
		assertTrue(text.matches("[A-Za-z0-9:+/]+"));
		// Fits in one chat message
		assertTrue(text.length() < 1500);

		final SharePayload back = ShareCodec.decode(gson, text);
		ShareCodec.clean(back, KNOWN, SETTING);

		final SharedGroup g = back.groups.get(0);
		assertEquals("custom5", g.id);
		assertEquals("Bossing", g.name);
		assertEquals(GroupStyle.BARS, g.style);
		assertEquals(GroupSort.TIME_LEFT, g.sort);
		assertEquals(GroupAnchor.BOTTOM_RIGHT, g.anchor);
		assertEquals(Integer.valueOf(4), g.columns);
		assertEquals(Arrays.asList("OK_A", "OK_B"), g.effects);
		assertEquals(new Point(700, 500), back.positions.get("custom5").resolve(new Dimension(800, 600)));
		assertEquals(Arrays.asList("OK_C"), back.disabled);
		assertEquals(AlertSound.COINS, back.alerts.get("OK_A").soundOrDefault());
		assertEquals(0x00FF80, back.alerts.get("OK_A").getFlashRgb());
		assertEquals(Integer.valueOf(0x123456), back.barColors.get("OK_B"));
		assertEquals("180", back.appearance.get("barWidth"));
	}

	@Test
	public void textWrappedByAChatAppStillReads() throws ShareException
	{
		final String text = ShareCodec.encode(gson, full());
		final String wrapped = "  " + text.substring(0, 20) + "\n" + text.substring(20, 40) + " \r\n" + text.substring(40) + "\n";

		assertEquals("Bossing", ShareCodec.decode(gson, wrapped).groups.get(0).name);
	}

	@Test
	public void partsLeftOutStayLeftOut() throws ShareException
	{
		final SharePayload p = new SharePayload();
		p.positions = new HashMap<>();
		p.positions.put("buffs", SharedPosition.snapped("Buffs", "TOP_RIGHT"));

		final SharePayload back = ShareCodec.decode(gson, ShareCodec.encode(gson, p));

		assertNull(back.groups);
		assertNull(back.alerts);
		assertNull(back.appearance);
		assertEquals("TOP_RIGHT", back.positions.get("buffs").snap);
	}

	@Test
	public void textThatIsNotASetupIsRefused()
	{
		assertRejected(null, "nothing to paste");
		assertRejected("   ", "nothing to paste");
		assertRejected("hello there", "not a setup");
		assertRejected(ShareCodec.PREFIX + "!!!not base64!!!", "damaged");
		assertRejected(ShareCodec.PREFIX + "aGVsbG8", "damaged");
		final String text = ShareCodec.encode(gson, full());
		assertRejected(text.substring(0, text.length() / 2), "damaged");
	}

	@Test
	public void aSetupFromANewerVersionIsRefused()
	{
		final SharePayload p = full();
		p.v = SharePayload.VERSION + 1;

		assertRejected(ShareCodec.encode(gson, p), "newer version");
	}

	@Test
	public void oversizedTextIsRefused()
	{
		final StringBuilder sb = new StringBuilder(ShareCodec.PREFIX);
		for (int i = 0; i < 210_000; i++)
		{
			sb.append('A');
		}
		assertRejected(sb.toString(), "too long");
	}

	@Test
	public void textThatUnpacksToSomethingHugeIsRefused()
	{
		// A million-character name squeezes down to very little
		final SharePayload p = new SharePayload();
		final char[] big = new char[1_500_000];
		Arrays.fill(big, 'a');
		p.groups = new ArrayList<>(Arrays.asList(group("custom1", new String(big))));

		assertRejected(ShareCodec.encode(gson, p), "damaged");
	}

	@Test
	public void anythingUnexpectedIsStrippedOut()
	{
		final SharePayload p = full();
		p.groups.get(0).name = "<html><b>Bad</b>  ";
		p.groups.get(0).effects.add("UNKNOWN");
		p.groups.get(0).effects.add(null);
		p.groups.add(group("bad id!", "x"));
		p.groups.add(null);
		p.disabled.add("UNKNOWN");
		p.alerts.put("UNKNOWN", AlertSettings.NONE.withNotify(true));
		p.barColors.put("UNKNOWN", 1);
		p.appearance.put("alertVolume", "100");
		p.appearance.put("barWidth", "180; rm -rf");
		p.positions.get("custom5").x = -50;
		p.positions.get("custom5").snap = "weird value!";

		ShareCodec.clean(p, KNOWN, SETTING);

		assertEquals(1, p.groups.size());
		assertEquals("htmlbBad/b", p.groups.get(0).name);
		assertEquals(Arrays.asList("OK_A", "OK_B"), p.groups.get(0).effects);
		assertEquals(Arrays.asList("OK_C"), p.disabled);
		assertEquals(1, p.alerts.size());
		assertEquals(1, p.barColors.size());
		assertTrue(p.appearance.isEmpty());
		assertEquals(0, p.positions.get("custom5").x);
		assertEquals(SharedPosition.DEFAULT, p.positions.get("custom5").snap);
	}

	@Test
	public void longNamesAreCutAndEmptyOnesReplaced()
	{
		final SharePayload p = new SharePayload();
		p.groups = new ArrayList<>(Arrays.asList(
			group("a", "An extremely long group name that goes on and on and on"), group("b", "   "), group("c", null)));

		ShareCodec.clean(p, KNOWN, SETTING);

		assertTrue(p.groups.get(0).name.length() <= 40);
		assertEquals("Group", p.groups.get(1).name);
		assertEquals("Group", p.groups.get(2).name);
	}

	@Test
	public void aSingleGroupShareMustHoldExactlyOneGroup()
	{
		final SharePayload p = full();
		p.one = true;
		p.groups.add(group("custom6", "Second"));

		ShareCodec.clean(p, KNOWN, SETTING);

		assertFalse(p.one);
	}
}
