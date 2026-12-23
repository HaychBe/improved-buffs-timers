package com.improvedbuffstimers.share;

import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.GroupLook;
import com.improvedbuffstimers.group.GroupPlaces;
import com.improvedbuffstimers.group.GroupSort;
import com.improvedbuffstimers.group.GroupStyle;
import java.util.List;

/**
 * One group as it is written into shared text. The first eight fields have the same names as
 * the groups saved in the plugin's own config, so a list of these loads the same way.
 */
public class SharedGroup
{
	public String id;
	public String name;
	public GroupStyle style;
	public GroupSort sort;
	public GroupAnchor anchor;
	public Integer columns;
	/** What the group sets for itself instead of following the plugin's settings; null for nothing. */
	public GroupLook look;
	/** Where the group shows; null for everywhere. */
	public GroupPlaces places;
	/** True for a starting group the sharer has deleted; null otherwise. */
	public Boolean deleted;
	/** Categories whose effects land in this group; empty for a group the user made. */
	public List<EffectCategory> categories;
	/** Effects moved into this group from elsewhere. */
	public List<String> effects;
	/** Effects shown in this group on top of the group they belong to. */
	public List<String> also;
	/** Every effect in the group. Only written when a single group is shared on its own. */
	public List<String> members;
}
