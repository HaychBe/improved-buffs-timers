package com.improvedbuffstimers.share;

/**
 * Shared text that cannot be used. The message is written for the user.
 */
public class ShareException extends Exception
{
	public ShareException(String message)
	{
		super(message);
	}
}
