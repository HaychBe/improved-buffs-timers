package com.improvedbuffstimers.ui;

import com.google.common.collect.ImmutableSet;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class TakenTextTest
{
	@Test
	public void saysWhatIsShowingWhere()
	{
		assertEquals("While you're here, Stamina shows in Boss instead.",
			ConfigPanel.takenText(Collections.singletonList("Stamina"), Collections.singleton("Boss")));
		assertEquals("While you're here, Stamina and Antifire show in Boss instead.",
			ConfigPanel.takenText(Arrays.asList("Stamina", "Antifire"), Collections.singleton("Boss")));
		assertEquals("While you're here, 3 effects show in other groups instead.",
			ConfigPanel.takenText(Arrays.asList("Stamina", "Antifire", "Charge"), ImmutableSet.of("Boss", "Raid")));
	}
}
