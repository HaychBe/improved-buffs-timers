package com.improvedbuffstimers.ui;

import com.improvedbuffstimers.alert.AlertSettings;
import com.improvedbuffstimers.alert.AlertSound;
import com.improvedbuffstimers.alert.AlertStore;
import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.effect.EffectCategory;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.effect.IconRef;
import com.improvedbuffstimers.group.EffectGroup;
import com.improvedbuffstimers.group.GroupAnchor;
import com.improvedbuffstimers.group.BuiltInPlace;
import com.improvedbuffstimers.group.GroupLook;
import com.improvedbuffstimers.group.GroupPlaces;
import com.improvedbuffstimers.group.GroupManager;
import com.improvedbuffstimers.group.GroupSort;
import com.improvedbuffstimers.group.GroupStyle;
import com.improvedbuffstimers.group.Samples;
import com.improvedbuffstimers.overlay.BarColorStore;
import com.improvedbuffstimers.overlay.BarRenderer;
import com.improvedbuffstimers.overlay.FontChoice;
import com.improvedbuffstimers.share.ShareCodec;
import com.improvedbuffstimers.share.ShareException;
import com.improvedbuffstimers.share.ShareManager;
import com.improvedbuffstimers.share.SharePart;
import com.improvedbuffstimers.share.SharePayload;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.HeadlessException;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;

/**
 * The side panel. The top holds layout mode, a shortcut to the settings screen and a search
 * box; below it each group is a card that opens to show its options and its effects.
 */
public class ConfigPanel extends PluginPanel
{
	private static final int MAX_NAME_LENGTH = 30;
	/** Shown in the list of setups while none has been saved or loaded. */
	private static final String NO_SETUP = "Not saved";
	private static final int EFFECT_ICON_SIZE = 16;
	private static final int LABEL_WIDTH = 52;
	private static final int ICON_REPAINT_DELAY_MILLIS = 800;

	private static final Color ACCENT_BUFF = new Color(190, 150, 45);
	private static final Color ACCENT_COMBAT = new Color(185, 65, 55);
	private static final Color ACCENT_COOLDOWN = new Color(60, 130, 185);
	private static final Color ACCENT_BOOST = new Color(80, 160, 60);
	private static final Color ACCENT_CUSTOM = ColorScheme.MEDIUM_GRAY_COLOR;

	private final GroupManager groups;
	private final AlertStore alerts;
	private final Runnable alertsChanged;
	private final Consumer<AlertSound> previewSound;
	private final BarColorStore barColors;
	private final ShareManager share;
	private final Runnable barColorsChanged;
	private final ColorPickerManager colorPickerManager;
	private final IconCache icons;
	private final BooleanSupplier coreTimersEnabled;
	private final Runnable openSettings;

	private final Set<String> expanded = new HashSet<>();
	/** Groups whose own-look options are showing. */
	private final Set<String> lookOpen = new HashSet<>();
	/** Groups whose places are showing. */
	private final Set<String> placesOpen = new HashSet<>();
	/** Updates each piece of text on show that depends on where the player is. */
	private final List<Runnable> placeTexts = new ArrayList<>();
	/** Stands for following the plugin's settings, in a list of choices. */
	private static final String USUAL = "Same as the others";
	private final JPanel noteRow;
	private final JToggleButton layoutButton = new JToggleButton();
	private final JPanel hintRow;
	private final IconTextField search = new IconTextField();
	private final JPanel list = new JPanel();
	private final JComboBox<String> setups = new JComboBox<>();
	/** Set while the list of setups is being filled in, so that doing so does not count as choosing one. */
	private boolean fillingSetups;
	/** Icons load in the background, so the list is painted once more shortly after it is built. */
	private final Timer iconRepaint;

	/**
	 * @param alertsChanged run after an effect's alert settings change, so the overlays pick them up
	 * @param previewSound  plays a sound once, when one is chosen
	 * @param barColorsChanged run after an effect's bar colour changes, so the overlays pick it up
	 */
	public ConfigPanel(GroupManager groups, ShareManager share, AlertStore alerts, Runnable alertsChanged, Consumer<AlertSound> previewSound,
		BarColorStore barColors, Runnable barColorsChanged,
		ColorPickerManager colorPickerManager,
		IconCache icons, BooleanSupplier coreTimersEnabled, Runnable openSettings)
	{
		this.groups = groups;
		this.alerts = alerts;
		this.alertsChanged = alertsChanged;
		this.previewSound = previewSound;
		this.barColors = barColors;
		this.share = share;
		this.barColorsChanged = barColorsChanged;
		this.colorPickerManager = colorPickerManager;
		this.icons = icons;
		this.coreTimersEnabled = coreTimersEnabled;
		this.openSettings = openSettings;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		final JPanel root = new JPanel();
		root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
		root.setOpaque(false);
		add(root, BorderLayout.NORTH);

		final JLabel title = new JLabel("Improved Buffs & Timers");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		root.add(left(spaced(title, 8)));

		// Shown only while RuneLite's own plugin is also running
		final JLabel note = text(wrap("RuneLite's own Timers &amp; Buffs plugin is also on, so timers show twice. "
			+ "Turn it off in the plugin list.", 165), ColorScheme.PROGRESS_INPROGRESS_COLOR);
		final JPanel noteCard = new JPanel(new BorderLayout());
		noteCard.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		noteCard.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, ColorScheme.PROGRESS_INPROGRESS_COLOR),
			BorderFactory.createEmptyBorder(6, 8, 6, 6)));
		noteCard.add(note, BorderLayout.CENTER);
		noteRow = left(spaced(noteCard, 8));
		root.add(noteRow);

		final JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
		actions.setOpaque(false);
		layoutButton.setFocusPainted(false);
		layoutButton.setToolTipText("Show every group, even with nothing active, so each one can be dragged into place");
		layoutButton.addActionListener(e ->
		{
			groups.setLayoutMode(layoutButton.isSelected());
			refreshLayoutMode();
		});
		actions.add(layoutButton);
		final JButton settings = new JButton("Settings");
		settings.setFocusPainted(false);
		settings.setToolTipText("Colours, sizes, font, expiry warning and stat boost options");
		settings.addActionListener(e -> openSettings.run());
		actions.add(settings);
		root.add(left(spaced(actions, 6)));

		// Tools for trying things out, shown only while layout mode is on
		final JPanel tools = new JPanel();
		tools.setLayout(new BoxLayout(tools, BoxLayout.Y_AXIS));
		tools.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		tools.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 6));
		tools.add(left(text(wrap("Hold Alt and drag a group in the game to move it. "
			+ "Groups with nothing active show stand-in effects.", 160), ColorScheme.LIGHT_GRAY_COLOR)));
		tools.add(Box.createVerticalStrut(6));
		final JSpinner standIns = new JSpinner(new SpinnerNumberModel(groups.getSampleCount(), 1, Samples.MAX_COUNT, 1));
		standIns.setToolTipText("How many stand-in effects each group shows. Change it to see how a group grows, wraps and sorts.");
		standIns.addChangeListener(e -> groups.setSampleCount((Integer) standIns.getValue()));
		tools.add(left(labelled("Stand-ins", standIns)));
		tools.add(Box.createVerticalStrut(4));
		final JButton test = small("Test expiry");
		test.setToolTipText("<html>Counts every stand-in down through the warning time until it runs out,<br>"
			+ "so you can see the colour change and flashing, and get any alerts you have set.<br>"
			+ "Effects with an alert set are used as stand-ins first.</html>");
		test.addActionListener(e -> groups.startTestCountdown());
		tools.add(left(test));
		hintRow = left(spaced(tools, 8));
		root.add(hintRow);

		search.setIcon(IconTextField.Icon.SEARCH);
		search.setPreferredSize(new Dimension(PANEL_WIDTH - 20, 28));
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		search.setToolTipText("Find an effect by name");
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				rebuildList();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				rebuildList();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				rebuildList();
			}
		});
		root.add(left(spaced(search, 10)));

		root.add(left(spaced(text("SETUP", ColorScheme.LIGHT_GRAY_COLOR), 4)));
		final JPanel setupRow = new JPanel(new BorderLayout(4, 0));
		setupRow.setOpaque(false);
		setups.setPrototypeDisplayValue(NO_SETUP);
		setups.setToolTipText("Switch to a setup you saved. Changes you make afterwards are not saved into it until you choose to.");
		setups.addActionListener(e ->
		{
			final Object choice = setups.getSelectedItem();
			if (!fillingSetups && choice != null && !NO_SETUP.equals(choice) && !choice.equals(share.currentSaved()))
			{
				loadSetup((String) choice, false);
				refreshSetups();
			}
		});
		setupRow.add(setups, BorderLayout.CENTER);
		final JButton setupMenu = iconButton(new DotsIcon());
		setupMenu.setToolTipText("Save, rename, delete or share setups");
		setupMenu.addActionListener(e -> setupMenu().show(setupMenu, 0, setupMenu.getHeight()));
		setupRow.add(setupMenu, BorderLayout.EAST);
		root.add(left(spaced(setupRow, 10)));

		final JPanel groupsHeader = new JPanel(new BorderLayout());
		groupsHeader.setOpaque(false);
		groupsHeader.add(text("GROUPS", ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.WEST);
		final JButton create = small("New group");
		create.setToolTipText("Make an empty group, then move effects into it");
		create.addActionListener(e ->
		{
			final String name = askName("Name for the new group", "New group");
			if (name != null)
			{
				expanded.add(groups.createGroup(name).getId());
				rebuildList();
			}
		});
		final JButton shareButton = small("Share");
		shareButton.setToolTipText("Copy your setup for someone else, paste one in, or reset to the defaults");
		shareButton.addActionListener(e -> shareMenu().show(shareButton, 0, shareButton.getHeight()));
		final JPanel headerButtons = new JPanel(new GridLayout(1, 2, 4, 0));
		headerButtons.setOpaque(false);
		headerButtons.add(shareButton);
		headerButtons.add(create);
		groupsHeader.add(headerButtons, BorderLayout.EAST);
		root.add(left(spaced(groupsHeader, 6)));

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		list.setAlignmentX(Component.LEFT_ALIGNMENT);
		root.add(list);

		iconRepaint = new Timer(ICON_REPAINT_DELAY_MILLIS, e -> list.repaint());
		iconRepaint.setRepeats(false);

		rebuild();
	}

	/** Stops what the panel has waiting to run. Call when the plugin is switched off. */
	public void shutDown()
	{
		iconRepaint.stop();
	}

	/** Brings the whole panel up to date with the current groups. Must run on the Swing thread. */
	public void rebuild()
	{
		noteRow.setVisible(coreTimersEnabled.getAsBoolean());
		refreshLayoutMode();
		refreshSetups();
		rebuildList();
	}

	private void refreshLayoutMode()
	{
		final boolean on = groups.isLayoutMode();
		layoutButton.setSelected(on);
		layoutButton.setText(on ? "Layout: on" : "Layout mode");
		layoutButton.setForeground(on ? ColorScheme.BRAND_ORANGE : null);
		hintRow.setVisible(on);
		revalidate();
	}

	/** Call when the player has moved to another part of the map, or in or out of a raid. Must run on the Swing thread. */
	public void locationChanged()
	{
		placeTexts.forEach(Runnable::run);
	}

	private void rebuildList()
	{
		list.removeAll();
		placeTexts.clear();

		final String query = search.getText().trim().toLowerCase(Locale.ROOT);
		final boolean searching = !query.isEmpty();
		boolean any = false;

		for (EffectGroup group : groups.getGroups())
		{
			final List<CatalogEntry> members = groups.membersOf(group);
			List<CatalogEntry> shown = members;
			if (searching)
			{
				shown = new ArrayList<>();
				for (CatalogEntry entry : members)
				{
					if (entry.getName().toLowerCase(Locale.ROOT).contains(query))
					{
						shown.add(entry);
					}
				}
				if (shown.isEmpty())
				{
					continue;
				}
			}
			any = true;
			list.add(left(card(group, shown, members.size(), searching)));
			list.add(Box.createVerticalStrut(6));
		}

		if (!any)
		{
			list.add(left(text(searching ? "No effects match." : "No groups.", ColorScheme.LIGHT_GRAY_COLOR)));
		}

		list.revalidate();
		list.repaint();
		iconRepaint.restart();
	}

	// ---- group card ----

	private JPanel card(EffectGroup group, List<CatalogEntry> shown, int total, boolean searching)
	{
		final boolean open = searching || expanded.contains(group.getId());
		final boolean hidden = group.getStyle() == GroupStyle.HIDDEN;

		final JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, accent(group)),
			BorderFactory.createEmptyBorder(6, 7, 6, 6)));

		// Header: click anywhere on it to open or close the card
		final JPanel header = new JPanel(new BorderLayout(6, 0));
		header.setOpaque(false);
		header.add(new JLabel(new ChevronIcon(open)), BorderLayout.WEST);

		final JPanel titles = new JPanel();
		titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
		titles.setOpaque(false);
		final JLabel name = new JLabel(group.getName());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(hidden ? ColorScheme.LIGHT_GRAY_COLOR : Color.WHITE);
		titles.add(name);
		final String summary = searching
			? shown.size() + (shown.size() == 1 ? " match" : " matches")
			: group.getStyle() + ", " + total + (total == 1 ? " effect" : " effects");
		titles.add(text(summary, ColorScheme.LIGHT_GRAY_COLOR));
		header.add(titles, BorderLayout.CENTER);

		final JButton menu = iconButton(new DotsIcon());
		menu.setToolTipText("Rename or delete this group");
		menu.addActionListener(e -> groupMenu(group).show(menu, 0, menu.getHeight()));
		final JPanel menuHolder = new JPanel(new BorderLayout());
		menuHolder.setOpaque(false);
		menuHolder.add(menu, BorderLayout.NORTH);
		header.add(menuHolder, BorderLayout.EAST);

		if (!searching)
		{
			header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			header.addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					if (!expanded.remove(group.getId()))
					{
						expanded.add(group.getId());
					}
					rebuildList();
				}
			});
		}
		card.add(left(header));

		if (!open)
		{
			return card;
		}

		if (!searching)
		{
			card.add(Box.createVerticalStrut(8));
			final JComboBox<GroupStyle> style = new JComboBox<>(GroupStyle.values());
			style.setSelectedItem(group.getStyle());
			style.setFocusable(false);
			style.addActionListener(e ->
			{
				groups.setStyle(group, (GroupStyle) style.getSelectedItem());
				// Some options only apply to one style
				rebuildList();
			});
			card.add(left(labelled("Style", style)));

			if (!hidden)
			{
				addTakenNote(card, group);
				card.add(Box.createVerticalStrut(4));
				final JComboBox<GroupSort> sort = new JComboBox<>(GroupSort.values());
				sort.setSelectedItem(group.getSort());
				sort.setFocusable(false);
				sort.setToolTipText("The order effects are listed in");
				sort.addActionListener(e -> groups.setSort(group, (GroupSort) sort.getSelectedItem()));
				card.add(left(labelled("Order", sort)));

				card.add(Box.createVerticalStrut(4));
				final JComboBox<GroupAnchor> anchor = new JComboBox<>(GroupAnchor.values());
				anchor.setSelectedItem(group.getAnchor());
				anchor.setFocusable(false);
				anchor.setToolTipText("Which way the group grows as effects are added. The opposite corner stays where you put it.");
				anchor.addActionListener(e -> groups.setAnchor(group, (GroupAnchor) anchor.getSelectedItem()));
				card.add(left(labelled("Grows", anchor)));
			}

			if (group.getStyle() == GroupStyle.ICON_GRID)
			{
				card.add(Box.createVerticalStrut(4));
				final JSpinner columns = new JSpinner(new SpinnerNumberModel(group.getColumns(), 1, EffectGroup.MAX_COLUMNS, 1));
				columns.setToolTipText("Icons per row");
				columns.addChangeListener(e -> groups.setColumns(group, (Integer) columns.getValue()));
				card.add(left(labelled("Per row", columns)));
			}

			card.add(Box.createVerticalStrut(4));
			final JButton lookButton = small(lookSummary(group));
			lookButton.setToolTipText("Give this group its own font, colours and sizes, instead of the ones in the plugin's settings");
			lookButton.addActionListener(e ->
			{
				if (!lookOpen.remove(group.getId()))
				{
					lookOpen.add(group.getId());
				}
				rebuildList();
			});
			card.add(left(labelled("Look", lookButton)));
			if (lookOpen.contains(group.getId()))
			{
				addLookRows(card, group, () -> lookButton.setText(lookSummary(group)));
			}

			if (!hidden)
			{
				card.add(Box.createVerticalStrut(4));
				final int placeCount = group.getPlaces().size();
				final JButton placesButton = small(placeCount == 0 ? "Everywhere" : placeCount == 1 ? "At 1 place" : "At " + placeCount + " places");
				placesButton.setToolTipText("Make this group show only at places you choose, such as one boss");
				placesButton.addActionListener(e ->
				{
					if (!placesOpen.remove(group.getId()))
					{
						placesOpen.add(group.getId());
					}
					rebuildList();
				});
				card.add(left(labelled("Shows", placesButton)));
				if (placesOpen.contains(group.getId()))
				{
					addPlaceRows(card, group);
				}
			}

			card.add(Box.createVerticalStrut(8));
			final JPanel divider = new JPanel();
			divider.setBackground(ColorScheme.DARK_GRAY_COLOR);
			divider.setPreferredSize(new Dimension(1, 1));
			card.add(left(divider));
		}

		card.add(Box.createVerticalStrut(6));
		if (shown.isEmpty())
		{
			card.add(left(text(wrap("Nothing here yet. Use Move on an effect in another group.", 150), ColorScheme.LIGHT_GRAY_COLOR)));
		}
		for (CatalogEntry entry : shown)
		{
			card.add(left(effectRow(entry, group)));
		}
		return card;
	}

	private JPopupMenu groupMenu(EffectGroup group)
	{
		final JPopupMenu menu = new JPopupMenu();
		final JMenuItem rename = new JMenuItem("Rename");
		rename.addActionListener(e ->
		{
			final String newName = askName("New name for this group", group.getName());
			if (newName != null)
			{
				groups.rename(group, newName);
				rebuildList();
			}
		});
		menu.add(rename);

		final JMenuItem copy = new JMenuItem("Copy this group...");
		copy.setToolTipText("Copy just this group as text, for someone else to paste in");
		copy.addActionListener(e -> copySetup(group));
		menu.add(copy);

		final JMenuItem delete = new JMenuItem("Delete group");
		if (group.isBuiltIn())
		{
			delete.setEnabled(false);
			delete.setToolTipText("The four starting groups cannot be deleted. Set the style to Hidden instead.");
		}
		else
		{
			delete.setToolTipText("Its effects go back to their usual groups");
			delete.addActionListener(e ->
			{
				groups.deleteGroup(group);
				expanded.remove(group.getId());
				rebuildList();
			});
		}
		menu.add(delete);
		return menu;
	}

	// ---- sharing, pasting and resetting ----

	private JPopupMenu shareMenu()
	{
		final JPopupMenu menu = new JPopupMenu();
		final JMenuItem copy = new JMenuItem("Copy my setup...");
		copy.setToolTipText("Copy your groups, layout and settings as text, for someone else to paste in");
		copy.addActionListener(e -> copySetup(null));
		menu.add(copy);

		final JMenuItem paste = new JMenuItem("Paste a setup...");
		paste.setToolTipText("Use a setup or a single group that someone shared with you");
		paste.addActionListener(e -> pasteSetup());
		menu.add(paste);

		menu.addSeparator();
		final JMenuItem reset = new JMenuItem("Reset to defaults...");
		reset.addActionListener(e -> resetSetup());
		menu.add(reset);

		final JMenuItem undo = new JMenuItem("Undo last paste, load or reset");
		undo.setEnabled(share.canUndo());
		undo.setToolTipText("Puts everything back as it was. Available until you close RuneLite.");
		undo.addActionListener(e ->
		{
			share.undo();
			rebuild();
		});
		menu.add(undo);
		return menu;
	}

	/**
	 * A column of tick boxes, one per part, under a line of explanation.
	 *
	 * @param offered the parts to list
	 * @param ticked  the parts ticked to begin with
	 */
	private static JPanel partChooser(String explanation, Set<SharePart> offered, Set<SharePart> ticked, Map<SharePart, JCheckBox> boxes)
	{
		final JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		final JLabel label = new JLabel(wrap(explanation, 300));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		panel.add(label);
		panel.add(Box.createVerticalStrut(8));
		for (SharePart part : offered)
		{
			final JCheckBox box = new JCheckBox(part.toString(), ticked.contains(part));
			box.setAlignmentX(Component.LEFT_ALIGNMENT);
			boxes.put(part, box);
			panel.add(box);
		}
		return panel;
	}

	private static Set<SharePart> chosen(Map<SharePart, JCheckBox> boxes)
	{
		final Set<SharePart> parts = EnumSet.noneOf(SharePart.class);
		for (Map.Entry<SharePart, JCheckBox> e : boxes.entrySet())
		{
			if (e.getValue().isSelected())
			{
				parts.add(e.getKey());
			}
		}
		return parts;
	}

	/** @param only one group to copy on its own, or null for the whole setup */
	private void copySetup(@Nullable EffectGroup only)
	{
		final Set<SharePart> offered = EnumSet.allOf(SharePart.class);
		final Set<SharePart> ticked = EnumSet.of(SharePart.GROUPS, SharePart.POSITIONS, SharePart.EFFECT_SETTINGS);
		if (only != null)
		{
			// How things look belongs to the whole plugin, not to one group
			offered.remove(SharePart.APPEARANCE);
		}
		final Map<SharePart, JCheckBox> boxes = new EnumMap<>(SharePart.class);
		final JPanel chooser = partChooser(only != null
				? "Choose what to copy for the group <b>" + escape(only.getName()) + "</b>. Whoever pastes it gets this group added to their own."
				: "Choose what to copy. Whoever pastes it chooses which of these parts to use.",
			offered, ticked, boxes);
		if (JOptionPane.showConfirmDialog(this, chooser, only != null ? "Copy this group" : "Copy my setup",
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
		{
			return;
		}
		final Set<SharePart> parts = chosen(boxes);
		if (parts.isEmpty() || !positionsUsable(parts))
		{
			return;
		}

		offerText(share.export(parts, only));
	}

	/** Puts shared text on the clipboard and says so, or shows it to copy by hand. */
	private void offerText(String text)
	{
		try
		{
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
		}
		catch (IllegalStateException | HeadlessException e)
		{
			// The clipboard is busy or missing: let the user copy it by hand
			showText("Copy this text and send it to whoever you are sharing with.", text, false);
			return;
		}
		JOptionPane.showMessageDialog(this, wrap("Copied to the clipboard (" + text.length() + " characters). "
			+ "Send it to whoever you are sharing with; they use <b>Share</b>, then <b>Paste a setup</b>.", 300),
			"Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
	}

	// ---- saved setups ----

	private void refreshSetups()
	{
		fillingSetups = true;
		setups.removeAllItems();
		final String current = share.currentSaved();
		if (current == null)
		{
			setups.addItem(NO_SETUP);
		}
		for (String name : share.savedNames())
		{
			setups.addItem(name);
		}
		setups.setSelectedItem(current != null ? current : NO_SETUP);
		fillingSetups = false;
	}

	private JPopupMenu setupMenu()
	{
		final String current = share.currentSaved();
		final JPopupMenu menu = new JPopupMenu();

		final JMenuItem saveNew = new JMenuItem("Save as a new setup...");
		saveNew.setToolTipText("Keep your groups, positions and settings as they are now, under a name");
		saveNew.addActionListener(e -> saveSetupAs());
		menu.add(saveNew);

		final JMenuItem update = new JMenuItem(current != null ? "Save changes to \"" + current + "\"" : "Save changes");
		update.setToolTipText("Replace the saved setup with how things are now");
		update.setEnabled(current != null);
		update.addActionListener(e ->
		{
			if (canSavePositions())
			{
				share.saveAs(current);
			}
		});
		menu.add(update);

		final JMenuItem reload = new JMenuItem("Go back to the saved version");
		reload.setToolTipText("Drop the changes made since this setup was saved or loaded");
		reload.setEnabled(current != null);
		reload.addActionListener(e -> loadSetup(current, false));
		menu.add(reload);

		final JMenuItem some = new JMenuItem("Load only some parts...");
		some.setToolTipText("Take just the groups, positions or settings from a saved setup");
		some.setEnabled(!share.savedNames().isEmpty());
		some.addActionListener(e ->
		{
			final String name = pickSetup("Which setup do you want parts of?");
			if (name != null)
			{
				loadSetup(name, true);
			}
		});
		menu.add(some);

		menu.addSeparator();
		final JMenuItem copy = new JMenuItem("Copy to share");
		copy.setToolTipText("Copy the saved setup as text, for someone else to paste in");
		copy.setEnabled(current != null);
		copy.addActionListener(e ->
		{
			final String text = share.savedText(current);
			if (text != null)
			{
				offerText(text);
			}
		});
		menu.add(copy);

		final JMenuItem rename = new JMenuItem("Rename...");
		rename.setEnabled(current != null);
		rename.addActionListener(e ->
		{
			final String name = askName("New name for this setup", current);
			if (name == null || name.equals(current))
			{
				return;
			}
			if (share.hasSaved(name) && !name.equalsIgnoreCase(current))
			{
				JOptionPane.showMessageDialog(this, "You already have a setup with that name.", "Improved Buffs & Timers", JOptionPane.WARNING_MESSAGE);
				return;
			}
			share.renameSaved(current, name);
			refreshSetups();
		});
		menu.add(rename);

		final JMenuItem delete = new JMenuItem("Delete");
		delete.setToolTipText("Remove the saved setup. What is on screen stays as it is.");
		delete.setEnabled(current != null);
		delete.addActionListener(e ->
		{
			if (JOptionPane.showConfirmDialog(this, wrap("Delete the saved setup <b>" + escape(current) + "</b>? "
				+ "Your groups stay as they are on screen. This cannot be undone.", 280), "Delete setup",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION)
			{
				share.deleteSaved(current);
				refreshSetups();
			}
		});
		menu.add(delete);
		return menu;
	}

	/** Asks for a name for a setup, and for a yes before replacing one. Returns null when the user backs out. */
	@Nullable
	private String askSetupName(String prompt, String initial)
	{
		final String name = askName(prompt, initial);
		if (name == null)
		{
			return null;
		}
		if (share.hasSaved(name))
		{
			return JOptionPane.showConfirmDialog(this, wrap("You already have a setup called <b>" + escape(name) + "</b>. Replace it?", 280),
				"Improved Buffs & Timers", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION ? name : null;
		}
		if (share.savedFull())
		{
			JOptionPane.showMessageDialog(this, wrap("You have as many saved setups as the plugin keeps. Delete one first.", 280),
				"Improved Buffs & Timers", JOptionPane.WARNING_MESSAGE);
			return null;
		}
		return name;
	}

	private void saveSetupAs()
	{
		if (!canSavePositions())
		{
			return;
		}
		final String name = askSetupName("Name for this setup", "My setup");
		if (name != null)
		{
			share.saveAs(name);
			refreshSetups();
		}
	}

	/** Saving includes where the groups are, which can only be read while the game is showing. */
	private boolean canSavePositions()
	{
		if (share.positionsReadable())
		{
			return true;
		}
		JOptionPane.showMessageDialog(this, wrap("Log in first, so that where your groups are on screen can be saved too.", 280),
			"Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
		return false;
	}

	@Nullable
	private String pickSetup(String prompt)
	{
		final Object[] names = share.savedNames().toArray();
		final Object choice = JOptionPane.showInputDialog(this, prompt, "Improved Buffs & Timers",
			JOptionPane.PLAIN_MESSAGE, null, names, share.currentSaved());
		return choice != null ? choice.toString() : null;
	}

	/**
	 * Switches to a saved setup.
	 *
	 * @param choose true to ask which parts to load; false to load all of it
	 */
	private void loadSetup(String name, boolean choose)
	{
		final SharePayload payload;
		try
		{
			payload = share.readSaved(name);
		}
		catch (ShareException e)
		{
			JOptionPane.showMessageDialog(this, wrap(e.getMessage(), 300), "Improved Buffs & Timers", JOptionPane.WARNING_MESSAGE);
			return;
		}

		Set<SharePart> parts = ShareManager.partsIn(payload);
		if (choose)
		{
			final Map<SharePart, JCheckBox> boxes = new EnumMap<>(SharePart.class);
			final JPanel chooser = partChooser("Choose which parts of <b>" + escape(name) + "</b> to load. Each ticked part "
				+ "<b>replaces</b> what you have now.<br><br>You can undo this from the Share menu until you close RuneLite.", parts, parts, boxes);
			if (JOptionPane.showConfirmDialog(this, chooser, "Load a setup",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
			{
				return;
			}
			parts = chosen(boxes);
			if (parts.isEmpty() || !positionsUsable(parts))
			{
				return;
			}
		}
		else if (parts.contains(SharePart.POSITIONS) && !share.positionsReadable())
		{
			JOptionPane.showMessageDialog(this, wrap("Positions are measured against the game view, so switching setups needs you to be "
				+ "logged in. Log in and try again, or use <b>Load only some parts</b> from the menu beside the list.", 300),
				"Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		share.load(name, payload, parts);
		rebuild();
	}

	private void pasteSetup()
	{
		String clipboard = "";
		try
		{
			final Object data = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
			if (data instanceof String && ShareCodec.looksShared((String) data))
			{
				clipboard = (String) data;
			}
		}
		catch (UnsupportedFlavorException | IOException | IllegalStateException | HeadlessException e)
		{
			// Nothing usable on the clipboard: the user pastes by hand
		}

		final String text = showText(clipboard.isEmpty()
			? "Paste the text someone shared with you."
			: "This setup was found on your clipboard. Press OK to look at what is in it.", clipboard, true);
		if (text == null)
		{
			return;
		}

		final SharePayload payload;
		try
		{
			payload = share.read(text);
		}
		catch (ShareException e)
		{
			JOptionPane.showMessageDialog(this, wrap(e.getMessage(), 300), "Improved Buffs & Timers", JOptionPane.WARNING_MESSAGE);
			return;
		}

		final Set<SharePart> offered = ShareManager.partsIn(payload);
		final Map<SharePart, JCheckBox> boxes = new EnumMap<>(SharePart.class);
		final String explanation;
		if (payload.one)
		{
			explanation = "This is the group <b>" + escape(payload.groups.get(0).name) + "</b>. It is added to your groups, "
				+ "or updates your group of the same name, and takes its effects from the groups they are in now.";
		}
		else
		{
			explanation = "Choose which parts to use. Each ticked part <b>replaces</b> what you have now.";
		}
		final JPanel chooser = partChooser(explanation + "<br><br>You can undo this from the Share menu until you close RuneLite.",
			offered, offered, boxes);
		// A whole setup can be kept for later instead; a single group only makes sense added to what is here
		final Object[] options = payload.one ? new Object[]{"Use it now", "Cancel"} : new Object[]{"Use it now", "Save for later", "Cancel"};
		final int answer = JOptionPane.showOptionDialog(this, chooser, "Paste a setup",
			JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
		final Set<SharePart> parts = chosen(boxes);
		if (answer == 1 && !payload.one)
		{
			if (!parts.isEmpty())
			{
				final String name = askSetupName("Name for this setup", "Shared setup");
				if (name != null)
				{
					share.keep(name, payload, parts);
					refreshSetups();
				}
			}
			return;
		}
		if (answer != 0)
		{
			return;
		}
		if (!parts.isEmpty() && positionsUsable(parts))
		{
			share.apply(payload, parts);
			rebuild();
		}
	}

	private void resetSetup()
	{
		final Map<SharePart, JCheckBox> boxes = new EnumMap<>(SharePart.class);
		final JPanel chooser = partChooser("Choose what to put back to how the plugin starts out. Resetting groups removes "
			+ "the groups you made.<br><br>You can undo this from the Share menu until you close RuneLite.",
			EnumSet.allOf(SharePart.class), EnumSet.noneOf(SharePart.class), boxes);
		if (JOptionPane.showConfirmDialog(this, chooser, "Reset to defaults",
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION)
		{
			return;
		}
		final Set<SharePart> parts = chosen(boxes);
		if (!parts.isEmpty() && positionsUsable(parts))
		{
			share.reset(parts);
			rebuild();
		}
	}

	/**
	 * Shows a box of text to copy from or paste into.
	 *
	 * @return the text in the box when OK is pressed (trimmed, never empty), else null
	 */
	@Nullable
	private String showText(String prompt, String text, boolean editable)
	{
		final JTextArea area = new JTextArea(text, 6, 36);
		area.setLineWrap(true);
		area.setEditable(editable);
		area.setCaretPosition(0);
		final JPanel panel = new JPanel(new BorderLayout(0, 6));
		panel.add(new JLabel(wrap(prompt, 300)), BorderLayout.NORTH);
		panel.add(new JScrollPane(area), BorderLayout.CENTER);
		if (JOptionPane.showConfirmDialog(this, panel, "Improved Buffs & Timers",
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
		{
			return null;
		}
		final String entered = area.getText().trim();
		return entered.isEmpty() ? null : entered;
	}

	/** Says why, and returns false, when positions are wanted but the game is not showing to measure them against. */
	private boolean positionsUsable(Set<SharePart> parts)
	{
		if (!parts.contains(SharePart.POSITIONS) || share.positionsReadable())
		{
			return true;
		}
		JOptionPane.showMessageDialog(this, wrap("Positions are measured against the game view, so this needs you to be logged in. "
			+ "Log in and try again, or leave <b>Positions on screen</b> unticked.", 300),
			"Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
		return false;
	}

	/** Makes a name safe to put inside the HTML of a label. */
	private static String escape(String name)
	{
		return name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private JPanel effectRow(CatalogEntry entry, EffectGroup current)
	{
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));

		row.add(new JLabel(new EffectIcon(entry.getIcon())), BorderLayout.WEST);

		final boolean copy = groups.isCopy(current, entry);
		final JCheckBox shown = new JCheckBox(copy ? entry.getName() + " (also here)" : entry.getName(), groups.isEnabled(entry));
		shown.setOpaque(false);
		shown.setFocusPainted(false);
		shown.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		shown.setFont(FontManager.getRunescapeSmallFont());
		shown.setToolTipText(entry.getName() + (copy ? ": also shown here, on top of the group it belongs to. " : ": ") + "Untick to never show it"
			+ (copy ? " in any group" : ""));
		// Lets a long name be cut short instead of pushing the Move button off the card
		shown.setMinimumSize(new Dimension(0, shown.getPreferredSize().height));
		shown.setPreferredSize(new Dimension(0, shown.getPreferredSize().height));
		shown.addActionListener(e -> groups.setEnabled(entry, shown.isSelected()));
		row.add(shown, BorderLayout.CENTER);

		final boolean canAlert = AlertStore.supports(entry);
		final JPanel right = new JPanel(new BorderLayout(3, 0));
		right.setOpaque(false);
		if (canAlert && alerts.get(entry.getId()).isAny())
		{
			right.add(new JLabel(new BellIcon()), BorderLayout.WEST);
		}
		final JButton more = iconButton(new DotsIcon());
		more.setToolTipText(canAlert ? "Move this effect, or set an alert for when it is about to run out" : "Move this effect");
		more.addActionListener(e -> effectMenu(entry, current, canAlert).show(more, 0, more.getHeight()));
		right.add(more, BorderLayout.EAST);
		row.add(right, BorderLayout.EAST);
		return row;
	}

	private JPopupMenu effectMenu(CatalogEntry entry, EffectGroup current, boolean canAlert)
	{
		final JPopupMenu menu = new JPopupMenu();
		if (groups.isCopy(current, entry))
		{
			// It only visits this group, so the one thing to do with its place here is to end the visit
			final JMenuItem remove = new JMenuItem("Stop showing it here");
			remove.setToolTipText("It stays in the group it belongs to");
			remove.addActionListener(a ->
			{
				groups.setAlsoShown(entry, current, false);
				rebuildList();
			});
			menu.add(remove);
		}
		else
		{
			final JMenu also = new JMenu("Also show in");
			also.setToolTipText("Show this effect in other groups as well, without moving it");
			for (EffectGroup target : groups.getGroups())
			{
				if (target != current)
				{
					final JMenuItem item = new JMenuItem("Move to " + target.getName());
					item.addActionListener(a ->
					{
						groups.move(entry, target);
						rebuildList();
					});
					menu.add(item);

					final JCheckBoxMenuItem extra = new JCheckBoxMenuItem(target.getName(), groups.isCopy(target, entry));
					extra.addActionListener(a ->
					{
						groups.setAlsoShown(entry, target, extra.isSelected());
						rebuildList();
					});
					also.add(extra);
				}
			}
			final JMenuItem popOut = new JMenuItem("Pop out on its own");
			popOut.addActionListener(a ->
			{
				expanded.add(groups.popOut(entry).getId());
				rebuildList();
			});
			menu.add(popOut);
			menu.add(also);
		}

		menu.addSeparator();
		final Color chosenBar = barColors.get(entry.getId());
		final Color shownBar = chosenBar != null ? chosenBar : BarRenderer.defaultColor(entry.getCategory());
		final JMenuItem bar = new JMenuItem("Bar colour...", new SwatchIcon(shownBar));
		bar.setToolTipText("The colour of its bar, in groups drawn as bars");
		bar.addActionListener(a ->
		{
			final RuneliteColorPicker picker = colorPickerManager.create(
				SwingUtilities.windowForComponent(this), shownBar, "Bar colour for " + entry.getName(), true);
			picker.setLocationRelativeTo(this);
			picker.setOnClose(chosen -> setBarColor(entry, new Color(chosen.getRGB() & 0xFFFFFF)));
			picker.setVisible(true);
		});
		menu.add(bar);
		if (chosenBar != null)
		{
			final JMenuItem usual = new JMenuItem("Use the usual bar colour");
			usual.addActionListener(a -> setBarColor(entry, null));
			menu.add(usual);
		}

		if (!canAlert)
		{
			return menu;
		}

		menu.addSeparator();
		final JMenuItem heading = new JMenuItem("When about to run out:");
		heading.setEnabled(false);
		menu.add(heading);

		final AlertSettings settings = alerts.get(entry.getId());
		final JCheckBoxMenuItem notify = new JCheckBoxMenuItem("Send a notification", settings.isNotify());
		notify.setToolTipText("Uses your RuneLite notification settings");
		notify.addActionListener(a -> setAlert(entry, settings.withNotify(notify.isSelected())));
		menu.add(notify);

		final JCheckBoxMenuItem sound = new JCheckBoxMenuItem("Play a sound", settings.isSound());
		sound.setToolTipText("How loud it is can be changed with Alert sound volume, in Settings");
		sound.addActionListener(a -> setAlert(entry, settings.withSound(sound.isSelected())));
		menu.add(sound);

		final JMenu which = new JMenu("Sound: " + settings.soundOrDefault());
		for (AlertSound option : AlertSound.values())
		{
			final JRadioButtonMenuItem item = new JRadioButtonMenuItem(option.toString(), option == settings.soundOrDefault());
			item.addActionListener(a ->
			{
				// Choosing a sound means the user wants one, so it is switched on and played once
				previewSound.accept(option);
				setAlert(entry, alerts.get(entry.getId()).withSound(true).withSoundChoice(option));
			});
			which.add(item);
		}
		menu.add(which);

		final JCheckBoxMenuItem flash = new JCheckBoxMenuItem("Flash its line", settings.isFlash());
		flash.addActionListener(a -> setAlert(entry, settings.withFlash(flash.isSelected())));
		menu.add(flash);

		final JMenuItem colour = new JMenuItem("Flash colour...", new SwatchIcon(settings.flashColor()));
		colour.addActionListener(a ->
		{
			final RuneliteColorPicker picker = colorPickerManager.create(
				SwingUtilities.windowForComponent(this), settings.flashColor(), "Flash colour for " + entry.getName(), true);
			picker.setLocationRelativeTo(this);
			// Choosing a colour means the user wants the flash, so it is switched on with it
			picker.setOnClose(chosen -> setAlert(entry, alerts.get(entry.getId()).withFlash(true).withFlashRgb(chosen.getRGB() & 0xFFFFFF)));
			picker.setVisible(true);
		});
		menu.add(colour);
		return menu;
	}

	// ---- where a group shows ----

	/** Says why effects are missing from a group while a group showing at its place has taken them. */
	private void addTakenNote(JPanel card, EffectGroup group)
	{
		final JLabel note = text("", ColorScheme.PROGRESS_INPROGRESS_COLOR);
		note.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
		final Runnable update = () ->
		{
			final List<String> effects = new ArrayList<>();
			final Set<String> by = new LinkedHashSet<>();
			groups.takenFrom(group).forEach((entry, taker) ->
			{
				effects.add(entry.getName());
				by.add(taker.getName());
			});
			note.setText(effects.isEmpty() ? "" : wrap(escape(takenText(effects, by)), 150));
			note.setVisible(!effects.isEmpty());
			// Again each time, as it holds the note to the height of the text it has now
			left(note);
		};
		update.run();
		placeTexts.add(update);
		card.add(note);
	}

	static String takenText(List<String> effects, Set<String> by)
	{
		final int n = effects.size();
		final String what = n == 1 ? effects.get(0) + " shows" : n == 2 ? effects.get(0) + " and " + effects.get(1) + " show" : n + " effects show";
		return "While you're here, " + what + " in " + (by.size() == 1 ? by.iterator().next() : "other groups") + " instead.";
	}

	private void addPlaceRows(JPanel card, EffectGroup group)
	{
		final GroupPlaces places = group.getPlaces();

		card.add(Box.createVerticalStrut(4));
		if (places.isEmpty())
		{
			card.add(left(text(wrap("Shows everywhere. Add a place and it only shows there.", 150), ColorScheme.LIGHT_GRAY_COLOR)));
		}
		for (BuiltInPlace place : places.getBuiltIns())
		{
			card.add(left(placeRow(text(place.toString(), ColorScheme.LIGHT_GRAY_COLOR), () -> groups.setPlaces(group, group.getPlaces().withBuiltIn(place, false)))));
		}
		int n = 0;
		for (int square : places.getRegions())
		{
			n++;
			// The number is only there to tell areas apart; it is the game's own number for that piece of the map
			final String area = "Area " + n;
			final JLabel name = text(area, ColorScheme.LIGHT_GRAY_COLOR);
			final Runnable update = () -> name.setText(area + (groups.currentRegion() == square ? " (you are here)" : ""));
			update.run();
			placeTexts.add(update);
			final JPanel row = placeRow(name, () -> groups.setPlaces(group, group.getPlaces().withRegion(square, false)));
			row.setToolTipText("Map square " + square);
			card.add(left(row));
		}

		card.add(Box.createVerticalStrut(4));
		final JButton addHere = small("Add where I'm standing");
		addHere.setToolTipText("Remembers this part of the map, about 64 tiles across. Inside an instance it holds for every visit.");
		addHere.addActionListener(e ->
		{
			final int square = groups.currentRegion();
			if (square < 0)
			{
				JOptionPane.showMessageDialog(this, "Log in and stand at the place first.", "Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			if (group.getPlaces().getRegions().contains(square))
			{
				JOptionPane.showMessageDialog(this, wrap("This area is already one of the group's places. "
					+ "For a larger place, walk to another part of it and add that too.", 260), "Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			if (group.getPlaces().getRegions().size() >= GroupPlaces.MAX_REGIONS)
			{
				JOptionPane.showMessageDialog(this, "This group has as many areas as it can hold.", "Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			groups.setPlaces(group, group.getPlaces().withRegion(square, true));
			rebuildList();
		});
		card.add(left(addHere));

		card.add(Box.createVerticalStrut(4));
		final JButton addRaid = small("Add a raid");
		addRaid.setToolTipText("Raids are recognised as a whole, whichever room you are in, along with the lobby and bank outside");
		addRaid.addActionListener(e ->
		{
			final JPopupMenu menu = new JPopupMenu();
			for (BuiltInPlace place : BuiltInPlace.values())
			{
				final JCheckBoxMenuItem item = new JCheckBoxMenuItem(place.toString(), group.getPlaces().getBuiltIns().contains(place));
				item.addActionListener(a ->
				{
					groups.setPlaces(group, group.getPlaces().withBuiltIn(place, item.isSelected()));
					rebuildList();
				});
				menu.add(item);
			}
			menu.show(addRaid, 0, addRaid.getHeight());
		});
		card.add(left(addRaid));

		if (!places.isEmpty())
		{
			card.add(Box.createVerticalStrut(4));
			final JCheckBox exclusive = new JCheckBox(wrap("While it shows, take its effects out of my other groups", 140), places.isExclusive());
			exclusive.setOpaque(false);
			exclusive.setFocusPainted(false);
			exclusive.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			exclusive.setFont(FontManager.getRunescapeSmallFont());
			exclusive.setToolTipText("Stops an effect showing twice. Groups that have places of their own are left alone.");
			exclusive.addActionListener(e ->
			{
				groups.setPlaces(group, group.getPlaces().withExclusive(exclusive.isSelected()));
				// The notes on the other groups' cards depend on this
				locationChanged();
			});
			card.add(left(exclusive));
		}
	}

	private JPanel placeRow(JLabel name, Runnable remove)
	{
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.add(name, BorderLayout.CENTER);
		final JButton button = small("Remove");
		button.addActionListener(e ->
		{
			remove.run();
			rebuildList();
		});
		row.add(button, BorderLayout.EAST);
		return row;
	}

	// ---- a group's own look ----

	private static String lookSummary(EffectGroup group)
	{
		return group.getLook().isEmpty() ? USUAL : "Its own";
	}

	/**
	 * The controls for what a group sets for itself. Each starts out following the plugin's settings.
	 *
	 * @param changed run after a change that does not redraw the list
	 */
	private void addLookRows(JPanel card, EffectGroup group, Runnable changed)
	{
		final GroupLook look = group.getLook();

		card.add(Box.createVerticalStrut(4));
		final JComboBox<Object> font = new JComboBox<>();
		font.addItem(USUAL);
		for (FontChoice choice : FontChoice.values())
		{
			font.addItem(choice);
		}
		font.setSelectedItem(look.getFont() != null ? look.getFont() : USUAL);
		font.setFocusable(false);
		font.addActionListener(e ->
		{
			final Object chosen = font.getSelectedItem();
			groups.setLook(group, group.getLook().withFont(chosen instanceof FontChoice ? (FontChoice) chosen : null));
			changed.run();
		});
		card.add(left(labelled("Font", font)));

		card.add(Box.createVerticalStrut(4));
		card.add(left(labelled("Text size", ownNumber(look.getTextSize(), GroupLook.MIN_TEXT_SIZE, GroupLook.MAX_TEXT_SIZE, value ->
		{
			groups.setLook(group, group.getLook().withTextSize(value));
			changed.run();
		}))));

		card.add(Box.createVerticalStrut(4));
		card.add(left(labelled("Names", ownColour(look.nameColorValue(), "Name colour for " + group.getName(),
			rgb -> groups.setLook(group, group.getLook().withNameColor(rgb))))));
		card.add(Box.createVerticalStrut(4));
		card.add(left(labelled("Times", ownColour(look.timeColorValue(), "Time colour for " + group.getName(),
			rgb -> groups.setLook(group, group.getLook().withTimeColor(rgb))))));

		// Only the sizes that the group's style draws with
		switch (group.getStyle())
		{
			case ICON_GRID:
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Icon size", ownNumber(look.getIconSize(), GroupLook.MIN_ICON_SIZE, GroupLook.MAX_ICON_SIZE, value ->
				{
					groups.setLook(group, group.getLook().withIconSize(value));
					changed.run();
				}))));
				break;
			case BARS:
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Bar width", ownNumber(look.getBarWidth(), GroupLook.MIN_BAR_WIDTH, GroupLook.MAX_BAR_WIDTH, value ->
				{
					groups.setLook(group, group.getLook().withBarWidth(value));
					changed.run();
				}))));
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Bar height", ownNumber(look.getBarHeight(), GroupLook.MIN_BAR_HEIGHT, GroupLook.MAX_BAR_HEIGHT, value ->
				{
					groups.setLook(group, group.getLook().withBarHeight(value));
					changed.run();
				}))));
				break;
			case COMPACT:
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Icon size", ownNumber(look.getCompactSize(), GroupLook.MIN_COMPACT_SIZE, GroupLook.MAX_COMPACT_SIZE, value ->
				{
					groups.setLook(group, group.getLook().withCompactSize(value));
					changed.run();
				}))));
				break;
			default:
				break;
		}

		if (!look.isEmpty())
		{
			card.add(Box.createVerticalStrut(4));
			final JButton clear = small("Use the usual look");
			clear.setToolTipText("Drop everything this group sets for itself, including sizes for its other styles");
			clear.addActionListener(e ->
			{
				groups.setLook(group, GroupLook.NONE);
				rebuildList();
			});
			card.add(left(labelled("", clear)));
		}
	}

	/**
	 * A number box where 0 means following the plugin's settings. Stepping up from 0 goes straight
	 * to the smallest size that can be drawn, and stepping below that goes back to 0.
	 *
	 * @param onChange given the new size, or null for following the settings
	 */
	private static JSpinner ownNumber(@Nullable Integer value, int min, int max, Consumer<Integer> onChange)
	{
		final int start = value != null ? value : 0;
		final JSpinner spinner = new JSpinner(new SpinnerNumberModel(start, 0, max, 1));
		spinner.setToolTipText("0 uses the size from the plugin's settings. Otherwise " + min + " to " + max + ".");
		final int[] last = {start};
		spinner.addChangeListener(e ->
		{
			final int v = (Integer) spinner.getValue();
			if (v > 0 && v < min)
			{
				// Setting the value comes straight back here with one that can be used
				spinner.setValue(last[0] == 0 ? min : 0);
				return;
			}
			last[0] = v;
			onChange.accept(v == 0 ? null : Integer.valueOf(v));
		});
		return spinner;
	}

	/**
	 * A button showing a group's own colour, or that it follows the plugin's settings.
	 *
	 * @param onChange given the new colour as 0xRRGGBB, or null for following the settings
	 */
	private JButton ownColour(@Nullable Color current, String title, Consumer<Integer> onChange)
	{
		final JButton button = current != null ? small("Its own") : small(USUAL);
		if (current != null)
		{
			button.setIcon(new SwatchIcon(current));
		}
		button.addActionListener(e ->
		{
			final JPopupMenu menu = new JPopupMenu();
			final JMenuItem choose = new JMenuItem("Choose a colour...");
			choose.addActionListener(a ->
			{
				final RuneliteColorPicker picker = colorPickerManager.create(
					SwingUtilities.windowForComponent(this), current != null ? current : Color.WHITE, title, true);
				picker.setLocationRelativeTo(this);
				picker.setOnClose(chosen ->
				{
					onChange.accept(chosen.getRGB() & 0xFFFFFF);
					rebuildList();
				});
				picker.setVisible(true);
			});
			menu.add(choose);
			final JMenuItem usual = new JMenuItem("Use the usual colour");
			usual.setEnabled(current != null);
			usual.addActionListener(a ->
			{
				onChange.accept(null);
				rebuildList();
			});
			menu.add(usual);
			menu.show(button, 0, button.getHeight());
		});
		return button;
	}

	private void setBarColor(CatalogEntry entry, Color color)
	{
		barColors.set(entry.getId(), color);
		barColorsChanged.run();
	}

	private void setAlert(CatalogEntry entry, AlertSettings settings)
	{
		alerts.set(entry.getId(), settings);
		alertsChanged.run();
		rebuildList();
	}

	private static Color accent(EffectGroup group)
	{
		for (EffectCategory category : group.getCategories())
		{
			switch (category)
			{
				case BUFF:
					return ACCENT_BUFF;
				case COMBAT:
					return ACCENT_COMBAT;
				case COOLDOWN:
					return ACCENT_COOLDOWN;
				case BOOST:
					return ACCENT_BOOST;
			}
		}
		return ACCENT_CUSTOM;
	}

	// ---- small pieces ----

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
	private static String wrap(String html, int width)
	{
		return "<html><div style=\"width:" + width + "px\">" + html + "</div></html>";
	}

	private static JLabel text(String text, Color color)
	{
		final JLabel label = new JLabel(text);
		label.setForeground(color);
		label.setFont(FontManager.getRunescapeSmallFont());
		return label;
	}

	/** A control with its name to the left, all names lined up in one column. */
	private static JPanel labelled(String name, JComponent control)
	{
		final JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		final JLabel label = text(name, ColorScheme.LIGHT_GRAY_COLOR);
		label.setPreferredSize(new Dimension(LABEL_WIDTH, label.getPreferredSize().height));
		row.add(label, BorderLayout.WEST);
		row.add(control, BorderLayout.CENTER);
		return row;
	}

	private static JButton small(String text)
	{
		final JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setFocusPainted(false);
		button.setMargin(new Insets(2, 6, 2, 6));
		return button;
	}

	private static JButton iconButton(Icon icon)
	{
		final JButton button = new JButton(icon);
		button.setFocusPainted(false);
		button.setMargin(new Insets(3, 4, 3, 4));
		return button;
	}

	/** Wraps a component with empty space underneath, so hiding the wrapper hides the gap too. */
	private static JPanel spaced(Component c, int gapBelow)
	{
		final JPanel holder = new JPanel(new BorderLayout());
		holder.setOpaque(false);
		holder.setBorder(BorderFactory.createEmptyBorder(0, 0, gapBelow, 0));
		holder.add(c, BorderLayout.CENTER);
		return holder;
	}

	/** Makes a component fill the panel's width and line up on the left inside a vertical box. */
	private static <T extends Component> T left(T c)
	{
		if (c instanceof JComponent)
		{
			((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
		return c;
	}

	/** A small arrow: pointing right when the card is closed, down when it is open. */
	private static final class ChevronIcon implements Icon
	{
		private static final int SIZE = 10;
		private final boolean open;

		private ChevronIcon(boolean open)
		{
			this.open = open;
		}

		@Override
		public void paintIcon(Component c, Graphics graphics, int x, int y)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
			if (open)
			{
				g.fillPolygon(new int[]{x + 1, x + 9, x + 5}, new int[]{y + 3, y + 3, y + 8}, 3);
			}
			else
			{
				g.fillPolygon(new int[]{x + 3, x + 8, x + 3}, new int[]{y + 1, y + 5, y + 9}, 3);
			}
			g.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return SIZE;
		}

		@Override
		public int getIconHeight()
		{
			return SIZE;
		}
	}

	/** Three dots, for a "more options" button. */
	private static final class DotsIcon implements Icon
	{
		@Override
		public void paintIcon(Component c, Graphics graphics, int x, int y)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
			for (int i = 0; i < 3; i++)
			{
				g.fillOval(x + i * 5, y + 3, 3, 3);
			}
			g.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return 13;
		}

		@Override
		public int getIconHeight()
		{
			return 9;
		}
	}

	/** A small bell, shown beside effects that have an alert set. */
	private static final class BellIcon implements Icon
	{
		@Override
		public void paintIcon(Component c, Graphics graphics, int x, int y)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(ColorScheme.BRAND_ORANGE);
			g.fillArc(x + 2, y + 1, 7, 12, 0, 180);
			g.fillRect(x + 1, y + 7, 9, 2);
			g.fillOval(x + 4, y + 9, 3, 3);
			g.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return 11;
		}

		@Override
		public int getIconHeight()
		{
			return 12;
		}
	}

	/** A square of one colour, for the flash colour menu item. */
	private static final class SwatchIcon implements Icon
	{
		private final Color color;

		private SwatchIcon(Color color)
		{
			this.color = color;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			g.setColor(color);
			g.fillRect(x, y, 12, 12);
			g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
			g.drawRect(x, y, 11, 11);
		}

		@Override
		public int getIconWidth()
		{
			return 12;
		}

		@Override
		public int getIconHeight()
		{
			return 12;
		}
	}

	/** An effect's game icon. It is looked up when painted, because icons load in the background. */
	private final class EffectIcon implements Icon
	{
		@Nullable
		private final IconRef ref;

		private EffectIcon(@Nullable IconRef ref)
		{
			this.ref = ref;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			final BufferedImage image = icons.get(ref, EFFECT_ICON_SIZE);
			if (image != null)
			{
				g.drawImage(image, x, y, null);
			}
		}

		@Override
		public int getIconWidth()
		{
			return EFFECT_ICON_SIZE;
		}

		@Override
		public int getIconHeight()
		{
			return EFFECT_ICON_SIZE;
		}
	}
}
