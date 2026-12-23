package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.overlay.RenderOptions;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GroupPlacesTest
{
	private static final Set<BuiltInPlace> NO_SIGNALS = Collections.emptySet();
	private static final int VORKATH = 9023;

	private final Gson gson = new Gson();

	@Test
	public void aGroupWithNoPlacesShowsEverywhere()
	{
		assertTrue(GroupPlaces.NONE.isEmpty());
		assertEquals(0, GroupPlaces.NONE.size());
		assertSame(GroupPlaces.NONE, GroupPlaces.NONE.withRegion(VORKATH, true).withRegion(VORKATH, false));
	}

	@Test
	public void aPointedOutPlaceMatchesOnlyItsOwnSquare()
	{
		final GroupPlaces places = GroupPlaces.NONE.withRegion(VORKATH, true).withRegion(9007, true);

		assertTrue(places.matches(VORKATH, NO_SIGNALS));
		assertTrue(places.matches(9007, NO_SIGNALS));
		assertFalse(places.matches(12850, NO_SIGNALS));
		// Not in the game
		assertFalse(places.matches(-1, NO_SIGNALS));
	}

	@Test
	public void aRaidMatchesByTheGamesOwnSignal()
	{
		final GroupPlaces places = GroupPlaces.NONE.withBuiltIn(BuiltInPlace.CHAMBERS_OF_XERIC, true);

		assertFalse(places.matches(12850, NO_SIGNALS));
		assertTrue(places.matches(12850, EnumSet.of(BuiltInPlace.CHAMBERS_OF_XERIC)));
		assertFalse(places.matches(12850, EnumSet.of(BuiltInPlace.THEATRE_OF_BLOOD)));
	}

	@Test
	public void aRaidKnownByItsRoomsMatchesInThem()
	{
		final GroupPlaces places = GroupPlaces.NONE.withBuiltIn(BuiltInPlace.TOMBS_OF_AMASCUT, true);

		// Nexus, the four paths, both Wardens rooms and the chest room
		for (int room : new int[]{14160, 15698, 15700, 14162, 14164, 15186, 15188, 14674, 14676, 15184, 15696, 14672})
		{
			assertTrue(places.matches(room, NO_SIGNALS));
		}
	}

	@Test
	public void aRaidTakesInItsLobbyAndBank()
	{
		// Mount Quidamortem, Ver Sinhaza and the Tombs' entrance hall
		assertTrue(GroupPlaces.NONE.withBuiltIn(BuiltInPlace.CHAMBERS_OF_XERIC, true).matches(4919, NO_SIGNALS));
		assertTrue(GroupPlaces.NONE.withBuiltIn(BuiltInPlace.THEATRE_OF_BLOOD, true).matches(14642, NO_SIGNALS));
		assertTrue(GroupPlaces.NONE.withBuiltIn(BuiltInPlace.TOMBS_OF_AMASCUT, true).matches(13454, NO_SIGNALS));
		// Only its own
		assertFalse(GroupPlaces.NONE.withBuiltIn(BuiltInPlace.TOMBS_OF_AMASCUT, true).matches(14642, NO_SIGNALS));
	}

	@Test
	public void theGamesValuesSayWhichRaidThePlayerIsIn()
	{
		assertTrue(BuiltInPlace.signalled(0, 0, false).isEmpty());
		assertEquals(EnumSet.of(BuiltInPlace.CHAMBERS_OF_XERIC), BuiltInPlace.signalled(1, 0, true));
		// In a party that has not started
		assertTrue(BuiltInPlace.signalled(0, 1, false).isEmpty());
		// The party has started, but this player is not in there with them
		assertTrue(BuiltInPlace.signalled(0, 2, false).isEmpty());
		assertEquals(EnumSet.of(BuiltInPlace.THEATRE_OF_BLOOD), BuiltInPlace.signalled(0, 2, true));
		// Died and watching
		assertEquals(EnumSet.of(BuiltInPlace.THEATRE_OF_BLOOD), BuiltInPlace.signalled(0, 3, true));
	}

	private static GroupManager manager()
	{
		return new GroupManager(null, null, null, null, new EffectFeed(null, null), null, new RenderOptions(), null, null);
	}

	private static EffectGroup group(GroupManager manager, String id)
	{
		return manager.getGroups().stream().filter(g -> g.getId().equals(id)).findFirst().get();
	}

	@Test
	public void aGroupShowsOnlyWhileThePlayerIsAtItsPlace()
	{
		final GroupManager manager = manager();
		final EffectGroup boosts = group(manager, "boosts");
		boosts.setPlaces(GroupPlaces.NONE.withRegion(VORKATH, true));

		assertTrue(manager.setLocation(VORKATH, NO_SIGNALS));
		assertFalse(manager.setLocation(VORKATH, NO_SIGNALS));
		assertTrue(manager.isAtPlace(boosts));
		assertTrue(manager.setLocation(12850, NO_SIGNALS));
		assertFalse(manager.isAtPlace(boosts));
		assertTrue(manager.isAtPlace(group(manager, "buffs")));
	}

	@Test
	public void aStatRowInAGroupAwayFromItsPlaceDoesNotCountAsShown()
	{
		// Otherwise a potion would be shown on that row, which nothing draws, and so nowhere at all
		final GroupManager manager = manager();
		group(manager, "boosts").setPlaces(GroupPlaces.NONE.withRegion(VORKATH, true));

		manager.setLocation(VORKATH, NO_SIGNALS);
		assertTrue(manager.isShown("BOOST_RANGED", EffectCategory.BOOST));
		manager.setLocation(12850, NO_SIGNALS);
		assertFalse(manager.isShown("BOOST_RANGED", EffectCategory.BOOST));
		// Layout mode draws every group wherever the player is
		manager.setLayoutMode(true);
		assertTrue(manager.isShown("BOOST_RANGED", EffectCategory.BOOST));
	}

	@Test
	public void aGroupCanSayWhichOfItsEffectsHaveBeenTaken()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Boss", GroupStyle.BARS);
		model.put("STAMINA", EffectCategory.BUFF, Arrays.asList("buffs", boss.getId()));
		boss.setPlaces(GroupPlaces.NONE.withRegion(VORKATH, true).withExclusive(true));
		final GroupManager manager = manager();
		manager.setModel(model);
		final EffectGroup buffs = group(manager, "buffs");

		manager.setLocation(12850, NO_SIGNALS);
		assertTrue(manager.takenFrom(buffs).isEmpty());

		manager.setLocation(VORKATH, NO_SIGNALS);
		final Map<CatalogEntry, EffectGroup> taken = manager.takenFrom(buffs);
		assertEquals(1, taken.size());
		assertEquals("STAMINA", taken.keySet().iterator().next().getId());
		assertSame(boss, taken.values().iterator().next());
		// Nothing of theirs was taken
		assertTrue(manager.takenFrom(group(manager, "cooldowns")).isEmpty());
		assertTrue(manager.takenFrom(boss).isEmpty());

		// Without the tick box both groups show it
		boss.setPlaces(boss.getPlaces().withExclusive(false));
		manager.setModel(model);
		assertTrue(manager.takenFrom(buffs).isEmpty());
	}

	@Test
	public void addingTwiceKeepsOneAndThereIsALimit()
	{
		GroupPlaces places = GroupPlaces.NONE.withRegion(VORKATH, true).withRegion(VORKATH, true)
			.withBuiltIn(BuiltInPlace.THEATRE_OF_BLOOD, true).withBuiltIn(BuiltInPlace.THEATRE_OF_BLOOD, true);
		assertEquals(2, places.size());

		for (int i = 0; i < GroupPlaces.MAX_REGIONS + 10; i++)
		{
			places = places.withRegion(1000 + i, true);
		}
		assertEquals(GroupPlaces.MAX_REGIONS, places.getRegions().size());
	}

	@Test
	public void takingEffectsFromOtherGroupsOnlyAppliesWhileThereIsAPlace()
	{
		final GroupPlaces places = GroupPlaces.NONE.withRegion(VORKATH, true).withExclusive(true);
		assertTrue(places.isExclusive());
		assertFalse(places.withExclusive(false).isExclusive());
		assertFalse(GroupPlaces.NONE.withExclusive(true).isExclusive());
		assertFalse(places.withRegion(VORKATH, false).isExclusive());
	}

	@Test
	public void placesAreSavedWithTheGroup()
	{
		final GroupModel model = GroupModel.defaults();
		final EffectGroup boss = model.create("Vorkath", GroupStyle.BARS);
		assertFalse(GroupStore.toJson(gson, model).contains("\"places\""));
		boss.setPlaces(GroupPlaces.NONE.withRegion(VORKATH, true).withBuiltIn(BuiltInPlace.CHAMBERS_OF_XERIC, true).withExclusive(true));

		final GroupModel loaded = GroupStore.fromJson(gson, GroupStore.toJson(gson, model), c -> null);
		final GroupPlaces places = loaded.find(boss.getId()).getPlaces();

		assertEquals(Collections.singletonList(VORKATH), places.getRegions());
		assertEquals(Collections.singletonList(BuiltInPlace.CHAMBERS_OF_XERIC), places.getBuiltIns());
		assertTrue(places.isExclusive());
		assertTrue(loaded.find("buffs").getPlaces().isEmpty());
	}

	@Test
	public void damagedSavedPlacesDoNoHarm()
	{
		final GroupPlaces places = gson.fromJson(
			"{\"regions\":[9023,null,-5,9023,99999999],\"builtIns\":[\"SOMETHING_NEW\",\"THEATRE_OF_BLOOD\"],\"extra\":1}", GroupPlaces.class).cleaned();

		assertEquals(Collections.singletonList(VORKATH), places.getRegions());
		assertEquals(Collections.singletonList(BuiltInPlace.THEATRE_OF_BLOOD), places.getBuiltIns());
		assertTrue(gson.fromJson("{\"regions\":null,\"builtIns\":null}", GroupPlaces.class).cleaned().isEmpty());
	}
}
