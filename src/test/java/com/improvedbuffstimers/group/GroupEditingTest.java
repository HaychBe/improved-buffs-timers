package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.overlay.RenderOptions;
import com.improvedbuffstimers.share.SharedGroup;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** What the side panel does to groups. */
public class GroupEditingTest
{
	private static final CatalogEntry STAMINA = entry("STAMINA");
	private static final CatalogEntry ANTIFIRE = entry("ANTIFIRE");

	private final Gson gson = new Gson();
	private final Map<String, String> saved = new HashMap<>();
	private final GroupManager manager = manager(saved);

	private GroupManager manager(Map<String, String> saved)
	{
		return new GroupManager(null, null, null, gson, new EffectFeed(null, null), null, new RenderOptions(), null, null)
		{
			@Override
			void save(String key, String json)
			{
				saved.put(key, json);
			}

			@Override
			void addOverlay(EffectGroup group)
			{
			}
		};
	}

	private static CatalogEntry entry(String id)
	{
		return EffectCatalog.all().stream().filter(e -> e.getId().equals(id)).findFirst().get();
	}

	private EffectGroup group(String id)
	{
		return manager.getGroups().stream().filter(g -> g.getId().equals(id)).findFirst().get();
	}

	private EffectGroup make(String name, CatalogEntry... effects)
	{
		return manager.createGroup(name, GroupPlaces.NONE, Arrays.asList(effects));
	}

	/** The names of the groups that show the effect. */
	private List<String> showing(CatalogEntry entry)
	{
		return manager.getGroups().stream().filter(g -> manager.isIn(g, entry)).map(EffectGroup::getName).collect(Collectors.toList());
	}

	@Test
	public void aNewGroupHasWhatWasChosenAndTakesNothingFromTheOthers()
	{
		final GroupPlaces places = GroupPlaces.NONE.withBuiltIn(BuiltInPlace.THEATRE_OF_BLOOD, true);
		final EffectGroup tob = manager.createGroup("Theatre", places, Arrays.asList(STAMINA, ANTIFIRE));

		assertEquals(new HashSet<>(Arrays.asList(STAMINA, ANTIFIRE)), new HashSet<>(manager.effectsIn(tob)));
		assertEquals(places.getBuiltIns(), tob.getPlaces().getBuiltIns());
		assertEquals(Arrays.asList("Buffs", "Theatre"), showing(STAMINA));
		assertTrue(manager.turnedOff().isEmpty());
	}

	@Test
	public void takingAnEffectOutOfOneGroupLeavesItInTheOthers()
	{
		final EffectGroup boss = make("Boss", STAMINA);

		manager.setIn(group("buffs"), STAMINA, false);
		assertEquals(Collections.singletonList("Boss"), showing(STAMINA));
		assertTrue(manager.isEnabled(STAMINA));

		manager.setIn(group("buffs"), STAMINA, true);
		manager.setIn(boss, STAMINA, false);
		assertEquals(Collections.singletonList("Buffs"), showing(STAMINA));
	}

	@Test
	public void outOfItsLastGroupItIsTurnedOffAndCanComeBack()
	{
		manager.setIn(group("buffs"), STAMINA, false);
		assertTrue(showing(STAMINA).isEmpty());
		assertEquals(Collections.singletonList(STAMINA), manager.turnedOff());
		assertTrue(manager.isTurnedOff(STAMINA.getId(), STAMINA.getCategory()));

		assertTrue(manager.turnOn(STAMINA));
		assertEquals(Collections.singletonList("Buffs"), showing(STAMINA));
		assertTrue(manager.turnedOff().isEmpty());
	}

	@Test
	public void turningOffEverywhereRemembersEveryGroup()
	{
		make("Boss", STAMINA);
		manager.turnOff(STAMINA);
		assertTrue(showing(STAMINA).isEmpty());
		manager.turnOn(STAMINA);
		assertEquals(Arrays.asList("Buffs", "Boss"), showing(STAMINA));
	}

	@Test
	public void addingATurnedOffEffectToAGroupShowsItOnlyThere()
	{
		final EffectGroup boss = make("Boss");
		manager.turnOff(STAMINA);
		manager.setIn(boss, STAMINA, true);
		assertEquals(Collections.singletonList("Boss"), showing(STAMINA));

		manager.turnOff(ANTIFIRE);
		make("New", ANTIFIRE);
		assertEquals(Collections.singletonList("New"), showing(ANTIFIRE));
	}

	@Test
	public void addingOrRemovingTwiceIsHarmless()
	{
		final EffectGroup boss = make("Boss", STAMINA);
		manager.setIn(boss, STAMINA, true);
		assertEquals(Arrays.asList("Buffs", "Boss"), showing(STAMINA));
		manager.setIn(boss, ANTIFIRE, false);
		assertEquals(Collections.singletonList("Buffs"), showing(ANTIFIRE));
	}

	@Test
	public void deletingAStartingGroupTurnsItsEffectsOffUntilTheyAreAddedElsewhere()
	{
		final EffectGroup boss = make("Boss", STAMINA);
		manager.deleteGroup(group("buffs"));

		assertEquals(Collections.singletonList("Boss"), showing(STAMINA));
		assertTrue(manager.turnedOff().contains(ANTIFIRE));
		assertFalse(manager.turnedOff().contains(STAMINA));
		// It has no group to go back to, so the panel has to ask for one
		assertFalse(manager.turnOn(ANTIFIRE));
		manager.setIn(boss, ANTIFIRE, true);
		assertEquals(Collections.singletonList("Boss"), showing(ANTIFIRE));
	}

	@Test
	public void poppingOutMovesItFromThatGroupOnly()
	{
		make("Boss", STAMINA);
		final EffectGroup alone = manager.popOut(STAMINA, group("buffs"));
		assertEquals(Collections.singletonList(STAMINA), manager.effectsIn(alone));
		assertEquals(Arrays.asList("Boss", STAMINA.getName()), showing(STAMINA));
	}

	@Test
	public void aSharedGroupAddsItsEffectsWithoutTakingThemFromTheOthers()
	{
		final EffectGroup boss = make("Boss", STAMINA, ANTIFIRE);
		manager.turnOff(ANTIFIRE);
		final SharedGroup shared = manager.shareGroups(boss).get(0);
		// What is turned off is not in the group as far as the sharer can see
		assertEquals(Collections.singletonList("STAMINA"), shared.also);
		// An older version takes effects listed here out of the user's other groups
		assertTrue(shared.members.isEmpty());

		manager.deleteGroup(boss);
		final EffectGroup pasted = manager.importGroup(shared);
		assertNotSame(boss, pasted);
		assertEquals(Arrays.asList("Buffs", "Boss"), showing(STAMINA));
	}

	@Test
	public void aGroupSharedByAnOlderVersionIsAdded()
	{
		final SharedGroup shared = new SharedGroup();
		shared.name = "Theirs";
		shared.members = Collections.singletonList("STAMINA");
		shared.also = Collections.singletonList("ANTIFIRE");
		manager.importGroup(shared);

		assertEquals(Arrays.asList("Buffs", "Theirs"), showing(STAMINA));
		assertEquals(Arrays.asList("Buffs", "Theirs"), showing(ANTIFIRE));
	}

	@Test
	public void aWholeSetupKeepsWhichStartingGroupsWereDeleted()
	{
		make("Boss", STAMINA);
		manager.deleteGroup(group("buffs"));

		final GroupModel loaded = GroupStore.fromJson(gson, gson.toJson(manager.shareGroups(null)), c -> null);
		assertEquals(4, loaded.getGroups().size());
		assertEquals(1, loaded.getDeleted().size());
		assertEquals(1, loaded.groupsOf("STAMINA", STAMINA.getCategory()).size());
		assertTrue(loaded.groupsOf("ANTIFIRE", ANTIFIRE.getCategory()).isEmpty());

		// The same as what is saved in the settings
		final GroupModel fromSettings = GroupStore.fromJson(gson, saved.get("groups"), c -> null);
		assertEquals(4, fromSettings.getGroups().size());
	}
}
