package com.improvedbuffstimers;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Launches a development RuneLite client with this plugin loaded (the Gradle "run" task).
 */
public class ImprovedBuffsTimersPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(ImprovedBuffsTimersPlugin.class);
		RuneLite.main(args);
	}
}
