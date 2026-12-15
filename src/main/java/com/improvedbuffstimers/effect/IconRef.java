package com.improvedbuffstimers.effect;

import lombok.Value;
import net.runelite.api.Skill;

/**
 * Where an effect's icon comes from: an item image, a game sprite or a skill icon.
 */
@Value
public class IconRef
{
	public enum Kind
	{
		ITEM,
		SPRITE,
		SKILL
	}

	Kind kind;
	int id;

	public static IconRef item(int itemId)
	{
		return new IconRef(Kind.ITEM, itemId);
	}

	public static IconRef sprite(int spriteId)
	{
		return new IconRef(Kind.SPRITE, spriteId);
	}

	public static IconRef skill(Skill skill)
	{
		return new IconRef(Kind.SKILL, skill.ordinal());
	}
}
