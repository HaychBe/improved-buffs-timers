package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.Arrays;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class EffectCopiesTest
{
	private static final EffectCategory BUFF = EffectCategory.BUFF;

	private final Gson gson = new Gson();

	@Test
	public void anEffectCanShowInSeveralGroups()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.put("STAMINA", BUFF, Arrays.asList("buffs", boss.getId()));

		assertTrue(model.owns(model.find("buffs"), "STAMINA", BUFF));
		assertTrue(model.owns(boss, "STAMINA", BUFF));
		assertFalse(model.owns(boss, "ANTIFIRE", BUFF));
	}

	@Test
	public void anEffectShowsWhileAnyOfItsGroupsDraws()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.find("buffs").setStyle(GroupStyle.HIDDEN);
		assertFalse(model.isShown("STAMINA", BUFF, g -> true));

		model.put("STAMINA", BUFF, Arrays.asList("buffs", boss.getId()));
		assertTrue(model.isShown("STAMINA", BUFF, g -> true));
		assertFalse(model.isShown("ANTIFIRE", BUFF, g -> true));
	}

	@Test
	public void severalGroupsAreSavedAndLoaded()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		assertFalse(GroupStore.toJson(gson, model).contains("\"also\""));
		assertFalse(GroupStore.toJson(gson, model).contains("\"deleted\""));
		model.put("STAMINA", BUFF, Arrays.asList("buffs", boss.getId()));
		model.put("VENGEANCE", EffectCategory.COOLDOWN, Arrays.asList("buffs", boss.getId()));

		final GroupModel loaded = GroupStore.fromJson(gson, GroupStore.toJson(gson, model), c -> null);

		assertEquals(Arrays.asList("buffs", boss.getId()), loaded.groupsOf("STAMINA", BUFF));
		assertEquals(Arrays.asList("buffs", boss.getId()), loaded.groupsOf("VENGEANCE", EffectCategory.COOLDOWN));
		assertFalse(loaded.owns(loaded.find(boss.getId()), "ANTIFIRE", BUFF));
	}
}
