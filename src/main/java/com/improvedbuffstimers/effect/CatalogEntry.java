package com.improvedbuffstimers.effect;

import javax.annotation.Nullable;
import lombok.Value;

/**
 * One effect the plugin can show, whether or not it is active right now. Used by the
 * side panel to list effects and assign them to groups.
 */
@Value
public class CatalogEntry
{
	String id;
	String name;
	EffectCategory category;
	@Nullable
	IconRef icon;
}
