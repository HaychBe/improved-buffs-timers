package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.EffectCategory;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class EffectCopiesTest
{
	private static final EffectCategory BUFF = EffectCategory.BUFF;

	private final Gson gson = new Gson();

	@Test
	public void anEffectCanShowInAnotherGroupAsWellAsItsOwn()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.setAlso("STAMINA", BUFF, boss.getId(), true);

		assertTrue(model.owns(model.find("buffs"), "STAMINA", BUFF));
		assertTrue(model.owns(boss, "STAMINA", BUFF));
		assertTrue(model.isCopy(boss, "STAMINA", BUFF));
		assertFalse(model.isCopy(model.find("buffs"), "STAMINA", BUFF));
		assertEquals("buffs", model.ownerOf("STAMINA", BUFF).getId());
		assertFalse(model.owns(boss, "ANTIFIRE", BUFF));

		model.setAlso("STAMINA", BUFF, boss.getId(), false);
		assertFalse(model.owns(boss, "STAMINA", BUFF));
		assertTrue(model.getAlso().isEmpty());
	}

	@Test
	public void itCannotBeAnExtraInTheGroupItBelongsTo()
	{
		final GroupModel model = GroupModel.defaults();
		model.setAlso("STAMINA", BUFF, "buffs", true);
		model.setAlso("STAMINA", BUFF, "no such group", true);

		assertTrue(model.getAlso().isEmpty());
	}

	@Test
	public void movingItIntoAGroupItVisitsMakesItBelongThere()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.setAlso("STAMINA", BUFF, boss.getId(), true);
		model.move("STAMINA", BUFF, boss.getId());

		assertFalse(model.isCopy(boss, "STAMINA", BUFF));
		assertTrue(model.owns(boss, "STAMINA", BUFF));
		assertFalse(model.owns(model.find("buffs"), "STAMINA", BUFF));
		assertTrue(model.getAlso().isEmpty());
	}

	@Test
	public void deletingAGroupEndsTheVisitsToIt()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.setAlso("STAMINA", BUFF, boss.getId(), true);
		model.setAlso("STAMINA", BUFF, "combat", true);
		model.delete(boss.getId());

		assertEquals(1, model.getAlso().get("STAMINA").size());
		assertTrue(model.owns(model.find("combat"), "STAMINA", BUFF));
	}

	@Test
	public void anEffectShowsWhileAnyOfItsGroupsDraws()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.find("buffs").setStyle(GroupStyle.HIDDEN);
		assertFalse(model.isShown("STAMINA", BUFF, g -> true));

		model.setAlso("STAMINA", BUFF, boss.getId(), true);
		assertTrue(model.isShown("STAMINA", BUFF, g -> true));
		assertFalse(model.isShown("ANTIFIRE", BUFF, g -> true));
	}

	@Test
	public void extrasAreSavedAndLoaded()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		assertFalse(GroupStore.toJson(gson, model).contains("\"also\""));
		model.setAlso("STAMINA", BUFF, boss.getId(), true);
		model.setAlso("VENGEANCE", EffectCategory.COOLDOWN, boss.getId(), true);

		final GroupModel loaded = GroupStore.fromJson(gson, GroupStore.toJson(gson, model), c -> null);
		final EffectGroup loadedBoss = loaded.find(boss.getId());

		assertTrue(loaded.isCopy(loadedBoss, "STAMINA", BUFF));
		assertTrue(loaded.isCopy(loadedBoss, "VENGEANCE", EffectCategory.COOLDOWN));
		assertEquals("buffs", loaded.ownerOf("STAMINA", BUFF).getId());
		assertFalse(loaded.owns(loadedBoss, "ANTIFIRE", BUFF));
	}
}
