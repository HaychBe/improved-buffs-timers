package com.improvedbuffstimers.share;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Turns a setup into a line of text that can be pasted into a chat, and back. The text is the
 * setup as JSON, compressed, written in letters, digits, + and / so that chat apps leave it alone.
 *
 * Text coming in was written by someone else, so nothing in it is trusted: it is size-limited
 * before and after unpacking, and {@link #clean} throws away anything that is not a plain,
 * expected value.
 */
public final class ShareCodec
{
	public static final String PREFIX = "IBT1:";

	private static final int MAX_TEXT_LENGTH = 200_000;
	private static final int MAX_JSON_BYTES = 1_000_000;
	private static final int MAX_GROUPS = 40;
	private static final int MAX_NAME_LENGTH = 40;
	private static final int MAX_DISTANCE = 20_000;
	/** Settings are plain values: numbers, true/false, names and colour codes. */
	private static final Pattern PLAIN_VALUE = Pattern.compile("[A-Za-z0-9_#.-]{1,40}");

	private ShareCodec()
	{
	}

	public static String encode(Gson gson, SharePayload payload)
	{
		final byte[] json = gson.toJson(payload).getBytes(StandardCharsets.UTF_8);
		final Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
		deflater.setInput(json);
		deflater.finish();
		final ByteArrayOutputStream out = new ByteArrayOutputStream(json.length / 2 + 16);
		final byte[] buffer = new byte[4096];
		while (!deflater.finished())
		{
			out.write(buffer, 0, deflater.deflate(buffer));
		}
		deflater.end();
		// The plain alphabet, not the URL one: chat apps such as Discord read _ and - as formatting
		// and would quietly drop them from a pasted setup
		return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(out.toByteArray());
	}

	/** True when the text looks like something {@link #encode} made, without unpacking it. */
	public static boolean looksShared(String text)
	{
		return text != null && text.trim().startsWith(PREFIX);
	}

	public static SharePayload decode(Gson gson, String text) throws ShareException
	{
		if (text == null || text.trim().isEmpty())
		{
			throw new ShareException("There is nothing to paste.");
		}
		// Chat apps like to wrap long lines
		final String packed = text.replaceAll("\\s", "");
		if (!packed.startsWith(PREFIX))
		{
			throw new ShareException("That is not a setup from this plugin. Shared setups start with " + PREFIX);
		}
		if (packed.length() > MAX_TEXT_LENGTH)
		{
			throw new ShareException("That text is too long to be a setup from this plugin.");
		}

		final byte[] json;
		try
		{
			json = inflate(Base64.getDecoder().decode(packed.substring(PREFIX.length())));
		}
		catch (IllegalArgumentException | DataFormatException e)
		{
			throw new ShareException("That setup is damaged. Check the whole text was copied.");
		}

		final SharePayload payload;
		try
		{
			payload = gson.fromJson(new String(json, StandardCharsets.UTF_8), SharePayload.class);
		}
		catch (JsonParseException e)
		{
			throw new ShareException("That setup is damaged. Check the whole text was copied.");
		}
		if (payload == null)
		{
			throw new ShareException("That setup is empty.");
		}
		if (payload.v > SharePayload.VERSION)
		{
			throw new ShareException("That setup was made by a newer version of the plugin. Update the plugin and try again.");
		}
		return payload;
	}

	private static byte[] inflate(byte[] packed) throws DataFormatException
	{
		final Inflater inflater = new Inflater();
		inflater.setInput(packed);
		final ByteArrayOutputStream out = new ByteArrayOutputStream(packed.length * 4);
		final byte[] buffer = new byte[4096];
		try
		{
			while (!inflater.finished())
			{
				final int n = inflater.inflate(buffer);
				if (n == 0 && (inflater.needsInput() || inflater.needsDictionary()))
				{
					throw new DataFormatException("cut short");
				}
				out.write(buffer, 0, n);
				if (out.size() > MAX_JSON_BYTES)
				{
					throw new DataFormatException("too large");
				}
			}
		}
		finally
		{
			inflater.end();
		}
		return out.toByteArray();
	}

	/**
	 * Strips a payload read from text down to values that are safe to apply.
	 *
	 * @param knownEffect   true for the id of an effect this version of the plugin has
	 * @param knownSetting  true for the key of a setting that may be shared
	 */
	public static void clean(SharePayload p, Predicate<String> knownEffect, Predicate<String> knownSetting)
	{
		if (p.groups != null)
		{
			final List<SharedGroup> kept = new ArrayList<>();
			for (SharedGroup g : p.groups)
			{
				if (g == null || g.id == null || !PLAIN_VALUE.matcher(g.id).matches() || kept.size() == MAX_GROUPS)
				{
					continue;
				}
				g.name = cleanName(g.name);
				g.look = g.look == null || g.look.isEmpty() ? null : g.look.cleaned();
				g.places = g.places == null || g.places.cleaned().isEmpty() ? null : g.places.cleaned();
				g.effects = knownOnly(g.effects, knownEffect);
				g.also = knownOnly(g.also, knownEffect);
				g.members = knownOnly(g.members, knownEffect);
				if (g.categories != null)
				{
					g.categories.removeIf(c -> c == null);
				}
				kept.add(g);
			}
			p.groups = kept;
			if (p.one && kept.size() != 1)
			{
				p.one = false;
			}
		}

		if (p.positions != null)
		{
			for (Iterator<Map.Entry<String, SharedPosition>> it = p.positions.entrySet().iterator(); it.hasNext(); )
			{
				final Map.Entry<String, SharedPosition> e = it.next();
				final SharedPosition pos = e.getValue();
				if (e.getKey() == null || pos == null || p.positions.size() > MAX_GROUPS * 2)
				{
					it.remove();
					continue;
				}
				pos.name = pos.name == null ? null : cleanName(pos.name);
				pos.x = Math.max(0, Math.min(MAX_DISTANCE, pos.x));
				pos.y = Math.max(0, Math.min(MAX_DISTANCE, pos.y));
				pos.centreX = pos.centreX == null ? null : Integer.valueOf(Math.max(-MAX_DISTANCE, Math.min(MAX_DISTANCE, pos.centreX)));
				pos.centreY = pos.centreY == null ? null : Integer.valueOf(Math.max(-MAX_DISTANCE, Math.min(MAX_DISTANCE, pos.centreY)));
				if (pos.snap != null && !PLAIN_VALUE.matcher(pos.snap).matches())
				{
					pos.snap = SharedPosition.DEFAULT;
				}
			}
		}

		p.scope = knownOnly(p.scope, knownEffect);
		p.disabled = knownOnly(p.disabled, knownEffect);
		if (p.alerts != null)
		{
			p.alerts.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !knownEffect.test(e.getKey()));
		}
		if (p.barColors != null)
		{
			p.barColors.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !knownEffect.test(e.getKey()));
		}
		if (p.appearance != null)
		{
			p.appearance.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null
				|| !knownSetting.test(e.getKey()) || !PLAIN_VALUE.matcher(e.getValue()).matches());
		}
	}

	private static String cleanName(String name)
	{
		if (name == null)
		{
			return "Group";
		}
		// Names are shown in Swing labels, which would treat a leading <html> as markup
		String cleaned = name.replaceAll("[<>\\p{Cntrl}]", "").trim();
		if (cleaned.length() > MAX_NAME_LENGTH)
		{
			cleaned = cleaned.substring(0, MAX_NAME_LENGTH).trim();
		}
		return cleaned.isEmpty() ? "Group" : cleaned;
	}

	private static List<String> knownOnly(List<String> ids, Predicate<String> known)
	{
		if (ids == null)
		{
			return null;
		}
		final List<String> kept = new ArrayList<>();
		for (String id : ids)
		{
			if (id != null && known.test(id) && !kept.contains(id))
			{
				kept.add(id);
			}
		}
		return kept;
	}
}
