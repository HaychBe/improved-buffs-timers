package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.EffectCategory;
import java.util.List;
import static java.util.Arrays.asList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GroupModelTest
{
	private final Gson gson = new Gson();

	private static List<String> in(GroupModel model, String effectId, EffectCategory category)
	{
		return model.groupsOf(effectId, category);
	}

	private static GroupModel load(Gson gson, String json)
	{
		return GroupStore.fromJson(gson, json, c -> null);
	}

	@Test
	public void defaultsCoverEveryCategory()
	{
		final GroupModel model = GroupModel.defaults();
		assertEquals(4, model.getGroups().size());
		assertEquals(asList("buffs"), in(model, "STAMINA", EffectCategory.BUFF));
		assertEquals(asList("combat"), in(model, "TELEBLOCK", EffectCategory.COMBAT));
		assertEquals(asList("cooldowns"), in(model, "HOME_TELEPORT", EffectCategory.COOLDOWN));
		assertEquals(asList("boosts"), in(model, "BOOST_ATTACK", EffectCategory.BOOST));
	}

	@Test
	public void anEffectIsInExactlyTheGroupsItIsPutIn()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);

		model.put("STAMINA", EffectCategory.BUFF, asList(custom.getId()));
		assertEquals(asList(custom.getId()), in(model, "STAMINA", EffectCategory.BUFF));
		// Others in the category are unaffected
		assertEquals(asList("buffs"), in(model, "ANTIFIRE", EffectCategory.BUFF));

		model.put("STAMINA", EffectCategory.BUFF, asList(custom.getId(), "combat"));
		assertEquals(asList("combat", custom.getId()), in(model, "STAMINA", EffectCategory.BUFF));

		model.put("STAMINA", EffectCategory.BUFF, asList("buffs", "combat", custom.getId()));
		assertEquals(asList("buffs", "combat", custom.getId()), in(model, "STAMINA", EffectCategory.BUFF));
	}

	@Test
	public void puttingAnEffectBackWhereItStartedLeavesNothingToSave()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.put("STAMINA", EffectCategory.BUFF, asList(custom.getId(), "combat"));
		model.put("STAMINA", EffectCategory.BUFF, asList("buffs"));

		assertTrue(model.getMoved().isEmpty());
		assertTrue(model.getAlso().isEmpty());
	}

	@Test
	public void groupsThatDoNotExistAreIgnored()
	{
		final GroupModel model = GroupModel.defaults();
		model.put("STAMINA", EffectCategory.BUFF, asList("no such group"));
		assertEquals(asList("buffs"), in(model, "STAMINA", EffectCategory.BUFF));
		model.put("STAMINA", EffectCategory.BUFF, asList("combat", "no such group"));
		assertEquals(asList("combat"), in(model, "STAMINA", EffectCategory.BUFF));
	}

	@Test
	public void deletingAGroupKeepsItsEffectsInTheirOtherGroups()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.put("STAMINA", EffectCategory.BUFF, asList(custom.getId()));
		model.put("ANTIFIRE", EffectCategory.BUFF, asList(custom.getId(), "combat"));

		assertTrue(model.delete(custom.getId()));
		assertNull(model.find(custom.getId()));
		// In nothing else, so back where it started
		assertEquals(asList("buffs"), in(model, "STAMINA", EffectCategory.BUFF));
		assertEquals(asList("combat"), in(model, "ANTIFIRE", EffectCategory.BUFF));
	}

	@Test
	public void aStartingGroupCanBeDeletedAndStaysDeleted()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.put("STAMINA", EffectCategory.BUFF, asList("buffs", custom.getId()));
		assertTrue(model.delete("buffs"));

		for (GroupModel m : asList(model, load(gson, GroupStore.toJson(gson, model))))
		{
			assertNull(m.find("buffs"));
			assertEquals(4, m.getGroups().size());
			assertEquals(asList(custom.getId()), in(m, "STAMINA", EffectCategory.BUFF));
			assertTrue(in(m, "ANTIFIRE", EffectCategory.BUFF).isEmpty());
			assertEquals(asList("combat"), in(m, "TELEBLOCK", EffectCategory.COMBAT));

			// One that is in no group can still be put in one
			m.put("ANTIFIRE", EffectCategory.BUFF, asList("combat"));
			assertEquals(asList("combat"), in(m, "ANTIFIRE", EffectCategory.BUFF));
		}
	}

	@Test
	public void deletingAGroupAfterItsStartingGroupLeavesTheEffectInNone()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup custom = model.create("Mine", GroupStyle.BARS);
		model.put("STAMINA", EffectCategory.BUFF, asList(custom.getId()));
		model.delete("buffs");
		model.delete(custom.getId());

		assertTrue(in(model, "STAMINA", EffectCategory.BUFF).isEmpty());
	}

	@Test
	public void theLastGroupCannotBeDeleted()
	{
		final GroupModel model = GroupModel.defaults();
		assertTrue(model.delete("buffs"));
		assertTrue(model.delete("combat"));
		assertTrue(model.delete("cooldowns"));
		assertFalse(model.delete("boosts"));
		assertNotNull(load(gson, GroupStore.toJson(gson, model)).find("boosts"));
	}

	@Test
	public void aSaveWithOnlyDeletedGroupsGivesDefaults()
	{
		final GroupModel loaded = load(gson, "[{\"id\":\"buffs\",\"name\":\"Buffs\",\"style\":\"HIDDEN\",\"categories\":[\"BUFF\"],\"deleted\":true}]");
		assertEquals(4, loaded.getGroups().size());
		assertTrue(loaded.getDeleted().isEmpty());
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
		model.put("ICEBARRAGE", EffectCategory.COMBAT, asList(custom.getId()));
		model.find("buffs").setStyle(GroupStyle.BARS);
		model.find("buffs").setName("Potions");

		final GroupModel loaded = load(gson, GroupStore.toJson(gson, model));

		assertEquals(5, loaded.getGroups().size());
		assertEquals(GroupStyle.BARS, loaded.find("buffs").getStyle());
		assertEquals("Potions", loaded.find("buffs").getName());
		assertEquals("Frozen", loaded.find(custom.getId()).getName());
		assertFalse(loaded.find(custom.getId()).isBuiltIn());
		assertEquals(asList(custom.getId()), in(loaded, "ICEBARRAGE", EffectCategory.COMBAT));
		assertEquals(asList("combat"), in(loaded, "TELEBLOCK", EffectCategory.COMBAT));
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
		assertEquals(asList("boosts"), in(loaded, "BOOST_ATTACK", EffectCategory.BOOST));
	}

	@Test
	public void groupsSavedByOlderVersionsLoadAsTheyWere()
	{
		// Written out the way version 1.0.0 saves it: Stamina moved to a group of the user's, antifire shown there as well
		final GroupModel loaded = load(gson, "["
			+ "{\"id\":\"buffs\",\"name\":\"Buffs\",\"style\":\"TEXT_LIST\",\"categories\":[\"BUFF\"],\"effects\":[]},"
			+ "{\"id\":\"combat\",\"name\":\"Combat\",\"style\":\"TEXT_LIST\",\"categories\":[\"COMBAT\"],\"effects\":[]},"
			+ "{\"id\":\"cooldowns\",\"name\":\"Cooldowns\",\"style\":\"HIDDEN\",\"categories\":[\"COOLDOWN\"],\"effects\":[]},"
			+ "{\"id\":\"boosts\",\"name\":\"Stat boosts\",\"style\":\"TEXT_LIST\",\"categories\":[\"BOOST\"],\"effects\":[]},"
			+ "{\"id\":\"custom5\",\"name\":\"Boss\",\"style\":\"BARS\",\"categories\":[],\"effects\":[\"STAMINA\"],\"also\":[\"ANTIFIRE\"]}]");

		assertEquals(5, loaded.getGroups().size());
		assertEquals(asList("custom5"), in(loaded, "STAMINA", EffectCategory.BUFF));
		assertEquals(asList("buffs", "custom5"), in(loaded, "ANTIFIRE", EffectCategory.BUFF));
		assertEquals(GroupStyle.HIDDEN, loaded.find("cooldowns").getStyle());
		assertTrue(loaded.getDeleted().isEmpty());
	}
}
