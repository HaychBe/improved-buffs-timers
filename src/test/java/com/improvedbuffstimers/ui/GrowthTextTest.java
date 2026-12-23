package com.improvedbuffstimers.ui;

import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.GroupStyle;
import java.util.Collections;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class GrowthTextTest
{
	private static String textFor(GroupStyle style, int columns, GroupAnchor anchor)
	{
		final EffectGroup group = new EffectGroup("a", "A", style, Collections.emptySet());
		group.setColumns(columns);
		group.setAnchor(anchor);
		return ConfigPanel.fixedPartText(group);
	}

	@Test
	public void namesTheCornerThatStays()
	{
		assertEquals("The top left corner stays where you put it.", textFor(GroupStyle.TEXT_LIST, 6, GroupAnchor.TOP_LEFT));
		assertEquals("The bottom right corner stays where you put it.", textFor(GroupStyle.ICON_GRID, 6, GroupAnchor.BOTTOM_RIGHT));
	}

	@Test
	public void leavesTheSideOutWhenTheWidthNeverChanges()
	{
		assertEquals("The bottom stays where you put it.", textFor(GroupStyle.BARS, 6, GroupAnchor.BOTTOM_RIGHT));
		assertEquals("The top stays where you put it.", textFor(GroupStyle.ICON_GRID, 1, GroupAnchor.TOP_RIGHT));
	}

	@Test
	public void theTwoChoicesMakeUpEveryCorner()
	{
		for (final GroupAnchor anchor : GroupAnchor.values())
		{
			assertEquals(anchor, GroupAnchor.of(anchor.isRight(), anchor.isBottom()));
		}
	}
}
