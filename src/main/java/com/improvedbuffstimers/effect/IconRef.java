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

	/** A sign drawn in the icon's top right corner. */
	public enum Sign
	{
		NONE,
		PLUS,
		MINUS
	}

	Kind kind;
	int id;
	Sign sign;

	public static IconRef item(int itemId)
	{
		return new IconRef(Kind.ITEM, itemId, Sign.NONE);
	}

	public static IconRef sprite(int spriteId)
	{
		return sprite(spriteId, Sign.NONE);
	}

	public static IconRef sprite(int spriteId, Sign sign)
	{
		return new IconRef(Kind.SPRITE, spriteId, sign);
	}

	public static IconRef skill(Skill skill)
	{
		return new IconRef(Kind.SKILL, skill.ordinal(), Sign.NONE);
	}
}
