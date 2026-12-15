package com.improvedbuffstimers.ui;

import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupManager;
import com.improvedbuffstimers.group.GroupSort;
import com.improvedbuffstimers.group.GroupStyle;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JToggleButton;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The side panel: lists the groups, lets the user restyle, rename, create and delete them,
 * move effects between them, and switch layout mode on to position them.
 */
public class ConfigPanel extends PluginPanel
{
	private static final int MAX_NAME_LENGTH = 30;

	private final GroupManager groups;
	private final BooleanSupplier coreTimersEnabled;
	private final JPanel content = new JPanel();
	private final Set<String> expanded = new HashSet<>();

	private final Runnable openSettings;

	public ConfigPanel(GroupManager groups, BooleanSupplier coreTimersEnabled, Runnable openSettings)
	{
		this.openSettings = openSettings;
		this.groups = groups;
		this.coreTimersEnabled = coreTimersEnabled;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(content, BorderLayout.NORTH);
		rebuild();
	}

	/** Redraws the whole panel from the current groups. Must run on the Swing thread. */
	public void rebuild()
	{
		content.removeAll();

		final JLabel title = new JLabel("Improved Buffs & Timers");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(java.awt.Color.WHITE);
		addRow(title);
		gap(6);

		if (coreTimersEnabled.getAsBoolean())
		{
			final JLabel note = new JLabel(wrap("RuneLite's own Timers &amp; Buffs plugin is also on, so timers show twice. "
				+ "Turn it off in the plugin list to use this one instead."));
			note.setForeground(ColorScheme.PROGRESS_INPROGRESS_COLOR);
			note.setFont(FontManager.getRunescapeSmallFont());
			addRow(note);
			gap(6);
		}

		final JButton settings = new JButton("Open settings");
		settings.setToolTipText("Colours, sizes, font, expiry warning and stat boost options");
		settings.setFocusPainted(false);
		settings.addActionListener(e -> openSettings.run());
		addRow(settings);

		final JToggleButton layout = new JToggleButton("Layout mode", groups.isLayoutMode());
		layout.setToolTipText("Show every group with its name, even when nothing is active, so you can Alt-drag each one into place");
		layout.setFocusPainted(false);
		layout.addActionListener(e -> groups.setLayoutMode(layout.isSelected()));
		addRow(layout);

		final JLabel hint = new JLabel(wrap("Hold Alt and drag a group in the game to move it."));
		hint.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		hint.setFont(FontManager.getRunescapeSmallFont());
		gap(3);
		addRow(hint);
		gap(8);

		for (EffectGroup group : groups.getGroups())
		{
			addRow(card(group));
			gap(6);
		}

		final JButton create = new JButton("New group");
		create.setFocusPainted(false);
		create.addActionListener(e ->
		{
			final String name = askName("Name for the new group", "New group");
			if (name != null)
			{
				expanded.add(groups.createGroup(name).getId());
				rebuild();
			}
		});
		addRow(create);

		content.revalidate();
		content.repaint();
	}

	private JPanel card(EffectGroup group)
	{
		final JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

		final JLabel name = new JLabel(group.getName());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(java.awt.Color.WHITE);
		card.add(left(name));
		card.add(Box.createVerticalStrut(4));

		final JComboBox<GroupStyle> style = new JComboBox<>(GroupStyle.values());
		style.setSelectedItem(group.getStyle());
		style.setFocusable(false);
		style.addActionListener(e ->
		{
			groups.setStyle(group, (GroupStyle) style.getSelectedItem());
			// Some options only apply to one style
			rebuild();
		});
		card.add(left(style));
		card.add(Box.createVerticalStrut(4));

		if (group.getStyle() != GroupStyle.HIDDEN)
		{
			final JComboBox<GroupSort> sort = new JComboBox<>(GroupSort.values());
			sort.setSelectedItem(group.getSort());
			sort.setFocusable(false);
			sort.setToolTipText("The order effects are listed in");
			sort.addActionListener(e -> groups.setSort(group, (GroupSort) sort.getSelectedItem()));
			card.add(left(sort));
			card.add(Box.createVerticalStrut(4));
		}

		if (group.getStyle() == GroupStyle.ICON_GRID)
		{
			final JSpinner columns = new JSpinner(new SpinnerNumberModel(group.getColumns(), 1, EffectGroup.MAX_COLUMNS, 1));
			columns.addChangeListener(e -> groups.setColumns(group, (Integer) columns.getValue()));
			card.add(left(labelled("Icons per row", columns)));
			card.add(Box.createVerticalStrut(4));
		}

		final JPanel buttons = new JPanel(new GridLayout(1, 0, 4, 0));
		buttons.setOpaque(false);
		final JButton rename = small("Rename");
		rename.addActionListener(e ->
		{
			final String newName = askName("New name for this group", group.getName());
			if (newName != null)
			{
				groups.rename(group, newName);
				rebuild();
			}
		});
		buttons.add(rename);
		if (!group.isBuiltIn())
		{
			final JButton delete = small("Delete");
			delete.setToolTipText("Delete this group. Its effects go back to their usual groups.");
			delete.addActionListener(e ->
			{
				groups.deleteGroup(group);
				expanded.remove(group.getId());
				rebuild();
			});
			buttons.add(delete);
		}
		card.add(left(buttons));
		card.add(Box.createVerticalStrut(4));

		final List<CatalogEntry> members = groups.membersOf(group);
		final boolean open = expanded.contains(group.getId());
		final JButton toggle = small((open ? "Hide" : "Show") + " effects (" + members.size() + ")");
		toggle.addActionListener(e ->
		{
			if (!expanded.remove(group.getId()))
			{
				expanded.add(group.getId());
			}
			rebuild();
		});
		card.add(left(toggle));

		if (open)
		{
			card.add(Box.createVerticalStrut(4));
			if (members.isEmpty())
			{
				final JLabel empty = new JLabel(wrap("Nothing here yet. Use Move on an effect in another group."));
				empty.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
				empty.setFont(FontManager.getRunescapeSmallFont());
				card.add(left(empty));
			}
			for (CatalogEntry entry : members)
			{
				card.add(left(effectRow(entry, group)));
			}
		}
		return card;
	}

	private static JPanel labelled(String text, JComponent control)
	{
		final JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		final JLabel label = new JLabel(text);
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		label.setFont(FontManager.getRunescapeSmallFont());
		row.add(label, BorderLayout.CENTER);
		row.add(control, BorderLayout.EAST);
		return row;
	}

	private JPanel effectRow(CatalogEntry entry, EffectGroup current)
	{
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));

		final JCheckBox shown = new JCheckBox(entry.getName(), groups.isEnabled(entry));
		shown.setOpaque(false);
		shown.setFocusPainted(false);
		shown.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		shown.setFont(FontManager.getRunescapeSmallFont());
		shown.setToolTipText("Untick to never show " + entry.getName());
		shown.addActionListener(e -> groups.setEnabled(entry, shown.isSelected()));
		row.add(shown, BorderLayout.CENTER);

		final JButton move = small("Move");
		move.addActionListener(e ->
		{
			final JPopupMenu menu = new JPopupMenu();
			for (EffectGroup target : groups.getGroups())
			{
				if (target != current)
				{
					final JMenuItem item = new JMenuItem("To " + target.getName());
					item.addActionListener(a ->
					{
						groups.move(entry, target);
						rebuild();
					});
					menu.add(item);
				}
			}
			menu.addSeparator();
			final JMenuItem popOut = new JMenuItem("Pop out on its own");
			popOut.addActionListener(a ->
			{
				expanded.add(groups.popOut(entry).getId());
				rebuild();
			});
			menu.add(popOut);
			menu.show(move, 0, move.getHeight());
		});
		row.add(move, BorderLayout.EAST);
		return row;
	}

	/** Asks for a group name. Returns null when cancelled or left blank. */
	private String askName(String prompt, String initial)
	{
		final Object answer = JOptionPane.showInputDialog(this, prompt, "Improved Buffs & Timers",
			JOptionPane.PLAIN_MESSAGE, null, null, initial);
		if (answer == null)
		{
			return null;
		}
		String name = answer.toString().trim();
		if (name.isEmpty())
		{
			return null;
		}
		if (name.length() > MAX_NAME_LENGTH)
		{
			name = name.substring(0, MAX_NAME_LENGTH);
		}
		return name;
	}

	/** HTML with a fixed width, so the label knows its wrapped height up front. */
	private static String wrap(String html)
	{
		return "<html><div style=\"width:150px\">" + html + "</div></html>";
	}

	private static JButton small(String text)
	{
		final JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setFocusPainted(false);
		button.setMargin(new java.awt.Insets(2, 4, 2, 4));
		return button;
	}

	private void addRow(Component c)
	{
		content.add(left(c));
	}

	private void gap(int height)
	{
		content.add(Box.createVerticalStrut(height));
	}

	/** Makes a component fill the panel's width and line up on the left inside a vertical box. */
	private static <T extends Component> T left(T c)
	{
		if (c instanceof javax.swing.JComponent)
		{
			((javax.swing.JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
		return c;
	}
}
