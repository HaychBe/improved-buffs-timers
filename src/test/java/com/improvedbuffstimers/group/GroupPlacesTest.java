package com.improvedbuffstimers.group;

import com.google.gson.Gson;
import java.util.Collections;
import java.util.EnumSet;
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

		assertTrue(places.matches(14160, NO_SIGNALS));
		assertTrue(places.matches(15696, NO_SIGNALS));
		// The lobby outside is not the raid
		assertFalse(places.matches(13454, NO_SIGNALS));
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
