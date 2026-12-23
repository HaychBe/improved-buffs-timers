package com.improvedbuffstimers.ui;

import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCatalog;
import com.improvedbuffstimers.effect.EffectCategory;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.IconTextField;

/** Every effect the plugin has as a list of tick boxes, with a search box above it. */
class EffectPicker extends JPanel
{
	private static final class Section
	{
		private final JLabel heading;
		private final List<JCheckBox> boxes = new ArrayList<>();

		private Section(JLabel heading)
		{
			this.heading = heading;
		}
	}

	private final List<Section> sections = new ArrayList<>();
	private final IconTextField search = new IconTextField();
	private final JPanel list = new JPanel();

	/**
	 * @param ticked  which effects start out ticked
	 * @param changed told each time one is ticked or unticked
	 */
	EffectPicker(Predicate<CatalogEntry> ticked, BiConsumer<CatalogEntry, Boolean> changed)
	{
		super(new BorderLayout(0, 4));
		setOpaque(false);

		search.setIcon(IconTextField.Icon.SEARCH);
		search.setPreferredSize(new Dimension(0, 26));
		search.setBackground(ColorScheme.DARK_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		search.setToolTipText("Find an effect by name");
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				filter();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				filter();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				filter();
			}
		});

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		for (EffectCategory category : EffectCategory.values())
		{
			final JLabel heading = new JLabel(headingFor(category));
			heading.setFont(FontManager.getRunescapeSmallFont());
			heading.setForeground(ColorScheme.BRAND_ORANGE);
			heading.setBorder(BorderFactory.createEmptyBorder(6, 0, 2, 0));
			final Section section = new Section(heading);
			list.add(left(heading));
			for (CatalogEntry entry : EffectCatalog.all())
			{
				if (entry.getCategory() != category)
				{
					continue;
				}
				final JCheckBox box = new JCheckBox(entry.getName(), ticked.test(entry));
				box.setOpaque(false);
				box.setFocusPainted(false);
				box.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
				box.setFont(FontManager.getRunescapeSmallFont());
				box.addActionListener(e -> changed.accept(entry, box.isSelected()));
				section.boxes.add(box);
				list.add(left(box));
			}
			sections.add(section);
		}
		add(list, BorderLayout.CENTER);
	}

	/** The search box, for whoever is showing this to put above the list, where it stays when the list scrolls. */
	JComponent searchBox()
	{
		return search;
	}

	private void filter()
	{
		final String query = search.getText().trim().toLowerCase(Locale.ROOT);
		for (Section section : sections)
		{
			boolean any = false;
			for (JCheckBox box : section.boxes)
			{
				final boolean match = matches(box.getText(), query);
				box.setVisible(match);
				any |= match;
			}
			section.heading.setVisible(any);
		}
		revalidate();
		repaint();
	}

	/** @param query in lower case; an empty one matches everything */
	static boolean matches(String name, String query)
	{
		return name.toLowerCase(Locale.ROOT).contains(query);
	}

	static String headingFor(EffectCategory category)
	{
		switch (category)
		{
			case COMBAT:
				return "Combat";
			case COOLDOWN:
				return "Cooldowns";
			case BOOST:
				return "Stat boosts";
			default:
				return "Buffs";
		}
	}

	private static <T extends JComponent> T left(T c)
	{
		c.setAlignmentX(Component.LEFT_ALIGNMENT);
		return c;
	}
}
