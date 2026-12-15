package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.EffectCategory;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GroupModelTest
{
	private final Gson gson = new Gson();

	private static GroupModel load(Gson gson, String json)
	{
		return GroupStore.fromJson(gson, json, c -> null);
	}

	@Test
	public void defaultsCoverEveryCategory()
	{
		final GroupModel model = GroupModel.defaults();
		assertEquals(4, model.getGroups().size());
		assertEquals("buffs", model.ownerOf("STAMINA", EffectCategory.BUFF).getId());
		assertEquals("combat", model.ownerOf("TELEBLOCK", EffectCategory.COMBAT).getId());
		assertEquals("cooldowns", model.ownerOf("HOME_TELEPORT", EffectCategory.COOLDOWN).getId());
		assertEquals("boosts", model.ownerOf("BOOST_ATTACK", EffectCategory.BOOST).getId());
	}

	@Test
	public void anEffectIsInExactlyOneGroup()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.move("STAMINA", EffectCategory.BUFF, custom.getId());

		int owners = 0;
		for (EffectGroup group : model.getGroups())
		{
			if (model.owns(group, "STAMINA", EffectCategory.BUFF))
			{
				owners++;
			}
		}
		assertEquals(1, owners);
		assertEquals(custom.getId(), model.ownerOf("STAMINA", EffectCategory.BUFF).getId());
		// Others in the category are unaffected
		assertEquals("buffs", model.ownerOf("ANTIFIRE", EffectCategory.BUFF).getId());
	}

	@Test
	public void movingBackHomeForgetsTheMove()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.move("STAMINA", EffectCategory.BUFF, custom.getId());
		model.move("STAMINA", EffectCategory.BUFF, "buffs");

		assertTrue(model.getMoved().isEmpty());
		assertEquals("buffs", model.ownerOf("STAMINA", EffectCategory.BUFF).getId());
	}

	@Test
	public void effectsCanMoveBetweenBuiltInGroups()
	{
		final GroupModel model = GroupModel.defaults();
		model.move("BOOST_ATTACK", EffectCategory.BOOST, "buffs");
		assertEquals("buffs", model.ownerOf("BOOST_ATTACK", EffectCategory.BOOST).getId());
	}

	@Test
	public void deletingAGroupSendsItsEffectsHome()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.move("STAMINA", EffectCategory.BUFF, custom.getId());

		assertTrue(model.delete(custom.getId()));
		assertNull(model.find(custom.getId()));
		assertEquals("buffs", model.ownerOf("STAMINA", EffectCategory.BUFF).getId());
	}

	@Test
	public void builtInGroupsCannotBeDeleted()
	{
		final GroupModel model = GroupModel.defaults();
		assertFalse(model.delete("buffs"));
		assertNotNull(model.find("buffs"));
	}

	@Test
	public void newGroupsGetUniqueIds()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup a = model.create("A", GroupStyle.BARS);
		final EffectGroup b = model.create("B", GroupStyle.BARS);
		model.delete(a.getId());
		final EffectGroup c = model.create("C", GroupStyle.BARS);
		assertFalse(b.getId().equals(c.getId()));
	}

	@Test
	public void savesAndLoads()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Frozen", GroupStyle.ICON_GRID);
		model.move("ICEBARRAGE", EffectCategory.COMBAT, custom.getId());
		model.find("buffs").setStyle(GroupStyle.BARS);
		model.find("buffs").setName("Potions");

		final GroupModel loaded = load(gson, GroupStore.toJson(gson, model));

		assertEquals(5, loaded.getGroups().size());
		assertEquals(GroupStyle.BARS, loaded.find("buffs").getStyle());
		assertEquals("Potions", loaded.find("buffs").getName());
		assertEquals("Frozen", loaded.find(custom.getId()).getName());
		assertFalse(loaded.find(custom.getId()).isBuiltIn());
		assertEquals(custom.getId(), loaded.ownerOf("ICEBARRAGE", EffectCategory.COMBAT).getId());
		assertEquals("combat", loaded.ownerOf("TELEBLOCK", EffectCategory.COMBAT).getId());
	}

	@Test
	public void nothingSavedGivesDefaults()
	{
		assertEquals(4, load(gson, null).getGroups().size());
		assertEquals(4, load(gson, "").getGroups().size());
	}

	@Test
	public void firstRunTakesStylesFromOldSettings()
	{
		final GroupModel model = GroupStore.fromJson(gson, null,
			c -> c == EffectCategory.COOLDOWN ? GroupStyle.HIDDEN : null);
		assertEquals(GroupStyle.HIDDEN, model.find("cooldowns").getStyle());
		assertEquals(GroupStyle.TEXT_LIST, model.find("buffs").getStyle());
	}

	@Test
	public void brokenSaveFallsBackToDefaults()
	{
		assertEquals(4, load(gson, "{not json").getGroups().size());
		assertEquals(4, load(gson, "[null, {\"name\":\"no id\"}]").getGroups().size());
	}

	@Test
	public void aSaveMissingACategoryGetsItBack()
	{
		final GroupModel loaded = load(gson, "[{\"id\":\"buffs\",\"name\":\"Buffs\",\"style\":\"BARS\",\"categories\":[\"BUFF\"],\"effects\":[]}]");
		assertEquals(4, loaded.getGroups().size());
		assertEquals(GroupStyle.BARS, loaded.find("buffs").getStyle());
		assertEquals("boosts", loaded.ownerOf("BOOST_ATTACK", EffectCategory.BOOST).getId());
	}
}
