package com.improvedbuffstimers.share;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class OldSharedGroupTest
{
	private static SharePayload payload(boolean one)
	{
		final SharedGroup group = new SharedGroup();
		group.members = new ArrayList<>(Arrays.asList("STAMINA", "ANTIFIRE"));
		group.also = new ArrayList<>(Collections.singletonList("VENGEANCE"));
		final SharePayload p = new SharePayload();
		p.one = one;
		p.groups = new ArrayList<>(Collections.singletonList(group));
		p.disabled = new ArrayList<>(Arrays.asList("ANTIFIRE", "VENGEANCE"));
		return p;
	}

	@Test
	public void whatWasTurnedOffInASingleGroupIsLeftOutOfIt()
	{
		final SharePayload p = payload(true);
		ShareManager.leaveOutTurnedOff(p);
		assertEquals(Collections.singletonList("STAMINA"), p.groups.get(0).members);
		assertEquals(Collections.emptyList(), p.groups.get(0).also);
		assertNull(p.disabled);
	}

	@Test
	public void aWholeSetupIsLeftAlone()
	{
		final SharePayload p = payload(false);
		ShareManager.leaveOutTurnedOff(p);
		assertEquals(2, p.groups.get(0).members.size());
		assertEquals(2, p.disabled.size());
	}
}
