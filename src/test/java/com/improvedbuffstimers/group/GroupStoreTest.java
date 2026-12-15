package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class GroupStoreTest
{
	private final Gson gson = new Gson();

	@Test
	public void sortAndIconsPerRowSurviveSaving()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup buffs = model.find("buffs");
		buffs.setSort(GroupSort.TIME_LEFT);
		buffs.setColumns(3);
		buffs.setAnchor(GroupAnchor.BOTTOM_RIGHT);

		final GroupModel loaded = GroupStore.fromJson(gson, GroupStore.toJson(gson, model), c -> null);

		assertEquals(GroupSort.TIME_LEFT, loaded.find("buffs").getSort());
		assertEquals(3, loaded.find("buffs").getColumns());
		assertEquals(GroupAnchor.BOTTOM_RIGHT, loaded.find("buffs").getAnchor());
		assertEquals(GroupAnchor.TOP_LEFT, loaded.find("combat").getAnchor());
		assertEquals(GroupSort.DEFAULT, loaded.find("combat").getSort());
	}

	@Test
	public void olderSavesWithoutTheNewFieldsGetDefaults()
	{
		final String json = "[{\"id\":\"buffs\",\"name\":\"Buffs\",\"style\":\"BARS\",\"categories\":[\"BUFF\"],\"effects\":[]}]";

		final EffectGroup buffs = GroupStore.fromJson(gson, json, c -> null).find("buffs");

		assertEquals(GroupStyle.BARS, buffs.getStyle());
		assertEquals(GroupSort.DEFAULT, buffs.getSort());
		assertEquals(EffectGroup.DEFAULT_COLUMNS, buffs.getColumns());
	}

	@Test
	public void iconsPerRowIsKeptWithinLimits()
	{
		final String json = "[{\"id\":\"buffs\",\"name\":\"Buffs\",\"style\":\"ICON_GRID\",\"columns\":99,\"categories\":[\"BUFF\"]}]";

		assertEquals(EffectGroup.MAX_COLUMNS, GroupStore.fromJson(gson, json, c -> null).find("buffs").getColumns());
	}
}
