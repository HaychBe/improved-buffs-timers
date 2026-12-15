package com.improvedbuffstimers.share;

import com.google.gson.Gson;
import com.improvedbuffstimers.share.SavedSetupStore.Entry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class SavedSetupStoreTest
{
	private static final String DATA = ShareCodec.PREFIX + "abc";
	private static final String OTHER = ShareCodec.PREFIX + "def";

	private final Gson gson = new Gson();

	private static List<Entry> two()
	{
		final List<Entry> list = SavedSetupStore.put(Collections.emptyList(), "Bossing", DATA);
		return SavedSetupStore.put(list, "Skilling", OTHER);
	}

	@Test
	public void setupsSurviveBeingSavedAndRead()
	{
		final List<Entry> back = SavedSetupStore.parse(gson, SavedSetupStore.toJson(gson, two()));

		assertEquals(2, back.size());
		assertEquals("Bossing", back.get(0).name);
		assertEquals(DATA, back.get(0).data);
		assertEquals("Skilling", back.get(1).name);
	}

	@Test
	public void savingUnderAnExistingNameReplacesItInPlace()
	{
		final List<Entry> list = SavedSetupStore.put(two(), " bossing ", OTHER);

		assertEquals(2, list.size());
		assertEquals("Bossing", list.get(0).name);
		assertEquals(OTHER, list.get(0).data);
	}

	@Test
	public void renamingKeepsTheSetupAndRefusesATakenName()
	{
		final List<Entry> renamed = SavedSetupStore.rename(two(), "Bossing", "Raids");
		assertEquals("Raids", renamed.get(0).name);
		assertEquals(DATA, renamed.get(0).data);

		final List<Entry> list = two();
		assertSame(list, SavedSetupStore.rename(list, "Bossing", "skilling"));
		assertEquals("BOSSING", SavedSetupStore.rename(list, "Bossing", "BOSSING").get(0).name);
	}

	@Test
	public void removingTakesOnlyThatSetup()
	{
		final List<Entry> list = SavedSetupStore.remove(two(), "bossing");

		assertEquals(1, list.size());
		assertEquals("Skilling", list.get(0).name);
		assertEquals(1, SavedSetupStore.remove(list, "Nothing").size());
	}

	@Test
	public void thereIsALimitOnHowManyAreKept()
	{
		List<Entry> list = new ArrayList<>();
		for (int i = 0; i < SavedSetupStore.MAX_SETUPS + 5; i++)
		{
			list = SavedSetupStore.put(list, "Setup " + i, DATA);
		}

		assertEquals(SavedSetupStore.MAX_SETUPS, list.size());
	}

	@Test
	public void namesAreTidied()
	{
		assertEquals("bBad/b", SavedSetupStore.cleanName(" <b>Bad</b> "));
		assertEquals("Setup", SavedSetupStore.cleanName("  "));
		assertTrue(SavedSetupStore.cleanName("A very long name for a setup that keeps on going").length() <= SavedSetupStore.MAX_NAME_LENGTH);
	}

	@Test
	public void damagedSavedSetupsAreLeftOut()
	{
		assertTrue(SavedSetupStore.parse(gson, null).isEmpty());
		assertTrue(SavedSetupStore.parse(gson, "not json at all {").isEmpty());

		final List<Entry> back = SavedSetupStore.parse(gson, "[{\"name\":\"Good\",\"data\":\"" + DATA + "\"},null,"
			+ "{\"name\":\"good\",\"data\":\"" + OTHER + "\"},{\"name\":\"No data\"},{\"name\":\"Odd\",\"data\":\"hello\"}]");

		assertEquals(1, back.size());
		assertNotNull(SavedSetupStore.find(back, "GOOD"));
		assertNull(SavedSetupStore.find(back, "Odd"));
		assertNull(SavedSetupStore.find(back, null));
	}
}
