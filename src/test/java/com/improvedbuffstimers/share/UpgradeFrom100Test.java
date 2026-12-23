package com.improvedbuffstimers.share;

import com.google.gson.Gson;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.GroupSort;
import com.improvedbuffstimers.group.GroupStyle;
import com.improvedbuffstimers.group.TestGroupManager;
import java.awt.Dimension;
import java.awt.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

/**
 * What someone coming from version 1.0.0 has must still work. The file these read was written by
 * the code of 1.0.0 itself, so it is not to be edited or made again with a later version.
 *
 * In it, Stamina and Overload were moved from Buffs (renamed Potions) to a group called Bossing, an
 * ice barrage to one called Freezes, and Attack from Stat boosts to Potions. Antifire also shows in
 * Bossing and Combat, Super antifire also in Bossing, and Stamina also in Freezes. Home teleport,
 * Overload and Super antifire are unticked, and Cooldowns is hidden.
 */
public class UpgradeFrom100Test
{
	private final Gson gson = new Gson();
	private final Map<String, String> old = new HashMap<>();

	@Before
	public void readOldData() throws IOException
	{
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
			UpgradeFrom100Test.class.getResourceAsStream("/com/improvedbuffstimers/saved-by-1.0.0.txt"), StandardCharsets.UTF_8)))
		{
			for (String line = in.readLine(); line != null; line = in.readLine())
			{
				final int split = line.indexOf('=');
				old.put(line.substring(0, split), line.substring(split + 1));
			}
		}
	}

	private TestGroupManager upgraded()
	{
		final TestGroupManager manager = new TestGroupManager();
		manager.saved.put("groups", old.get("groups"));
		manager.saved.put("disabledEffects", old.get("disabledEffects"));
		manager.start();
		return manager;
	}

	private ShareManager share(TestGroupManager manager)
	{
		return new ShareManager(manager, null, null, null, gson, () -> new Dimension(1000, 700), null, null, new SavedSetupStore(null, gson));
	}

	private static List<String> ids(List<CatalogEntry> entries)
	{
		return entries.stream().map(CatalogEntry::getId).sorted().collect(Collectors.toList());
	}

	private static CatalogEntry entry(String id)
	{
		return EffectCatalog.all().stream().filter(e -> e.getId().equals(id)).findFirst().get();
	}

	/** Checks that everything is as it was in 1.0.0. */
	private static void assertAsBefore(TestGroupManager manager)
	{
		assertEquals(Arrays.asList("Potions", "Combat", "Cooldowns", "Stat boosts", "Bossing", "Freezes"),
			manager.getGroups().stream().map(EffectGroup::getName).collect(Collectors.toList()));

		assertEquals(Arrays.asList("ANTIFIRE", "STAMINA"), manager.idsIn("Bossing"));
		assertEquals(Arrays.asList("ICEBARRAGE", "STAMINA"), manager.idsIn("Freezes"));
		assertTrue(manager.idsIn("Combat").contains("ANTIFIRE"));
		assertFalse(manager.idsIn("Combat").contains("ICEBARRAGE"));
		assertTrue(manager.idsIn("Potions").containsAll(Arrays.asList("ANTIFIRE", "BOOST_ATTACK")));
		assertFalse(manager.idsIn("Potions").contains("STAMINA"));
		assertFalse(manager.idsIn("Stat boosts").contains("BOOST_ATTACK"));
		// What was unticked is all that is turned off, and nothing has gone missing
		assertEquals(Arrays.asList("HOME_TELEPORT", "OVERLOAD", "SUPERANTIFIRE"), ids(manager.turnedOff()));

		final EffectGroup bossing = manager.named("Bossing");
		assertEquals(GroupStyle.ICON_GRID, bossing.getStyle());
		assertEquals(GroupSort.TIME_LEFT, bossing.getSort());
		assertEquals(GroupAnchor.BOTTOM_RIGHT, bossing.getAnchor());
		assertEquals(3, bossing.getColumns());
		assertEquals(Integer.valueOf(20), bossing.getLook().getTextSize());
		assertEquals(GroupStyle.HIDDEN, manager.named("Cooldowns").getStyle());
		for (EffectGroup group : manager.getGroups())
		{
			assertTrue(group.getPlaces().isEmpty());
		}
	}

	@Test
	public void groupsAndUntickedEffectsCarryOver()
	{
		assertAsBefore(upgraded());
	}

	@Test
	public void savingAgainChangesNothing()
	{
		final TestGroupManager manager = upgraded();
		manager.rename(manager.named("Potions"), "Potions");
		assertEquals(old.get("groups"), manager.saved.get("groups"));
		assertEquals(old.get("disabledEffects"), manager.saved.get("disabledEffects"));
	}

	@Test
	public void turningAnUntickedEffectOnPutsItBackInEveryGroupItWasIn()
	{
		final TestGroupManager manager = upgraded();
		assertTrue(manager.turnOn(entry("SUPERANTIFIRE")));
		assertTrue(manager.idsIn("Potions").contains("SUPERANTIFIRE"));
		assertTrue(manager.idsIn("Bossing").contains("SUPERANTIFIRE"));

		assertTrue(manager.turnOn(entry("OVERLOAD")));
		assertTrue(manager.idsIn("Bossing").contains("OVERLOAD"));
		assertFalse(manager.idsIn("Potions").contains("OVERLOAD"));
	}

	@Test
	public void takingAMovedEffectOutOfOneGroupKeepsItInTheOther()
	{
		final TestGroupManager manager = upgraded();
		manager.setIn(manager.named("Bossing"), entry("STAMINA"), false);
		assertEquals(Collections.singletonList("ANTIFIRE"), manager.idsIn("Bossing"));
		assertTrue(manager.idsIn("Freezes").contains("STAMINA"));
		assertFalse(manager.idsIn("Potions").contains("STAMINA"));
	}

	@Test
	public void aSavedSetupLoads() throws ShareException
	{
		final List<SavedSetupStore.Entry> setups = SavedSetupStore.parse(gson, old.get("savedSetups"));
		assertEquals(1, setups.size());
		assertEquals("Raids", setups.get(0).name);

		// Onto someone else's groups, so that it has to replace them
		final TestGroupManager manager = new TestGroupManager();
		manager.deleteGroup(manager.named("Buffs"));
		final ShareManager share = share(manager);
		final SharePayload payload = share.read(setups.get(0).data);
		assertEquals(EnumSet.of(SharePart.GROUPS, SharePart.POSITIONS, SharePart.EFFECT_SETTINGS), ShareManager.partsIn(payload));
		assertTrue(payload.alerts.get("ANTIFIRE").isNotify());
		assertTrue(payload.alerts.get("ANTIFIRE").isFlash());
		assertEquals(Integer.valueOf(0x123456), payload.barColors.get("STAMINA"));
		assertEquals(new Point(900, 600), payload.positions.get("custom5").resolve(new Dimension(1000, 700)));
		assertEquals(new Point(1900, 900), payload.positions.get("custom5").resolve(new Dimension(2000, 1000)));

		// Those two are saved in RuneLite's settings, which are not there in a test
		payload.alerts = null;
		payload.barColors = null;
		share.applyParts(payload, EnumSet.of(SharePart.GROUPS, SharePart.EFFECT_SETTINGS));
		assertAsBefore(manager);
	}

	@Test
	public void aSharedGroupIsAddedWithoutDisturbingTheOthers() throws ShareException
	{
		final TestGroupManager manager = new TestGroupManager();
		manager.turnOff(entry("ANTIFIRE"));
		final List<String> buffs = manager.idsIn("Buffs");
		final ShareManager share = share(manager);
		final SharePayload payload = share.read(old.get("sharedGroup"));
		assertTrue(payload.one);
		assertNull(payload.disabled);

		share.applyParts(payload, EnumSet.of(SharePart.GROUPS));
		// Without the two its owner had unticked, which stay on in the groups they were in here
		assertEquals(Arrays.asList("ANTIFIRE", "STAMINA"), manager.idsIn("Bossing"));
		assertEquals(buffs, manager.idsIn("Buffs"));
		assertTrue(buffs.containsAll(Arrays.asList("STAMINA", "OVERLOAD", "SUPERANTIFIRE")));
		assertTrue(manager.turnedOff().isEmpty());

		// Pasting it again updates it
		share.applyParts(share.read(old.get("sharedGroup")), EnumSet.of(SharePart.GROUPS));
		assertEquals(5, manager.getGroups().size());
	}
}
