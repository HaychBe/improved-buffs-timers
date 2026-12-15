package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.overlay.FontChoice;
import com.improvedbuffstimers.overlay.RenderOptions;
import java.awt.Color;
import java.awt.Font;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GroupLookTest
{
	private final Gson gson = new Gson();

	@Test
	public void aLookWithNothingSetIsEmpty()
	{
		assertTrue(GroupLook.NONE.isEmpty());
		assertFalse(GroupLook.NONE.withTextSize(14).isEmpty());
		assertTrue(GroupLook.NONE.withTextSize(14).withTextSize(null).isEmpty());
		assertSame(GroupLook.NONE, GroupLook.NONE.withBarWidth(120).withBarWidth(null).cleaned());
	}

	@Test
	public void changingOneThingLeavesTheRest()
	{
		final GroupLook look = GroupLook.NONE.withFont(FontChoice.MONOSPACED).withNameColor(0x112233).withIconSize(40);
		final GroupLook next = look.withIconSize(null);

		assertEquals(Integer.valueOf(40), look.getIconSize());
		assertNull(next.getIconSize());
		assertEquals(FontChoice.MONOSPACED, next.getFont());
		assertEquals(new Color(0x112233), next.nameColorValue());
		assertNull(next.timeColorValue());
	}

	@Test
	public void valuesAreBroughtIntoRange()
	{
		final GroupLook look = GroupLook.NONE.withTextSize(500).withIconSize(1).withBarWidth(-9).withBarHeight(41)
			.withCompactSize(20).withNameColor(0xFF123456).cleaned();

		assertEquals(Integer.valueOf(GroupLook.MAX_TEXT_SIZE), look.getTextSize());
		assertEquals(Integer.valueOf(GroupLook.MIN_ICON_SIZE), look.getIconSize());
		assertEquals(Integer.valueOf(GroupLook.MIN_BAR_WIDTH), look.getBarWidth());
		assertEquals(Integer.valueOf(GroupLook.MAX_BAR_HEIGHT), look.getBarHeight());
		assertEquals(Integer.valueOf(20), look.getCompactSize());
		assertEquals(Integer.valueOf(0x123456), look.getNameColor());
	}

	@Test
	public void aGroupsLookIsSavedWithIt()
	{
		final GroupModel model = GroupStore.fromJson(gson, null, category -> null);
		final EffectGroup first = model.getGroups().get(0);
		first.setLook(GroupLook.NONE.withFont(FontChoice.SANS_SERIF_BOLD).withTextSize(20).withTimeColor(0x00FF00).withBarWidth(999));

		final String json = GroupStore.toJson(gson, model);
		final GroupModel back = GroupStore.fromJson(gson, json, category -> null);

		final GroupLook look = back.getGroups().get(0).getLook();
		assertEquals(FontChoice.SANS_SERIF_BOLD, look.getFont());
		assertEquals(Integer.valueOf(20), look.getTextSize());
		assertEquals(Integer.valueOf(0x00FF00), look.getTimeColor());
		assertEquals(Integer.valueOf(GroupLook.MAX_BAR_WIDTH), look.getBarWidth());
		assertTrue(back.getGroups().get(1).getLook().isEmpty());
		// Groups with nothing of their own are saved exactly as before
		assertEquals(1, json.split("\"look\"").length - 1);
	}

	@Test
	public void aLookSavedByANewerVersionDoesNoHarm()
	{
		final GroupLook look = gson.fromJson("{\"font\":\"SOMETHING_NEW\",\"textSize\":12,\"extra\":true}", GroupLook.class).cleaned();

		assertNull(look.getFont());
		assertEquals(Integer.valueOf(12), look.getTextSize());
	}

	@Test
	public void aGroupsChoicesGoOverThePluginsSettings()
	{
		final RenderOptions base = new RenderOptions();
		base.nameColor = Color.YELLOW;
		base.timeColor = Color.WHITE;
		base.iconSize = 36;
		base.barWidth = 150;
		base.lingerMillis = 5000;
		base.setFont(null, 0);

		final RenderOptions own = new RenderOptions().copyFrom(base,
			GroupLook.NONE.withNameColor(0xFF0000).withBarWidth(220).withTextSize(20));

		assertEquals(Color.RED, own.nameColor);
		assertEquals(Color.WHITE, own.timeColor);
		assertEquals(220, own.barWidth);
		assertEquals(36, own.iconSize);
		assertEquals(5000, own.lingerMillis);
		final Font overlayFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
		assertEquals(20, own.fontFor(overlayFont).getSize());
		assertEquals(12, base.fontFor(overlayFont).getSize());

		// Going back to nothing of its own follows the settings again
		own.copyFrom(base, GroupLook.NONE);
		assertEquals(Color.YELLOW, own.nameColor);
		assertEquals(150, own.barWidth);
		assertEquals(12, own.fontFor(overlayFont).getSize());
	}
}
