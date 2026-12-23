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
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.AbstractButton;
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
import javax.swing.SwingConstants;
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
 * The side panel. The top holds layout mode and a shortcut to the settings screen. Below that is
 * one screen at a time: the list of groups, one group, the tick list for adding effects to a group,
 * or the effects that are turned off. A group shows exactly the effects listed in it.
 */
public class ConfigPanel extends PluginPanel
{
	private static final int MAX_NAME_LENGTH = 30;
	/** Shown in the list of setups while none has been saved or loaded. */
	private static final String NO_SETUP = "Not saved";
	private static final int EFFECT_ICON_SIZE = 16;
	private static final int LABEL_WIDTH = 52;
	/** Lists of effects longer than this scroll by themselves, so that what is under them stays in reach. */
	private static final int EFFECT_LIST_HEIGHT = 260;
	private static final int PICKER_HEIGHT = 380;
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

	private enum Screen
	{
		LIST, GROUP, ADD_EFFECTS, TURNED_OFF
	}

	private Screen screen = Screen.LIST;
	/** The id of the group that is open, on the screens that are about one group. */
	@Nullable
	private String openGroup;
	private boolean appearanceOpen;
	/** The open group's list of effects, when it is long enough to scroll by itself. */
	@Nullable
	private JScrollPane effectScroll;
	/** Updates each piece of text on show that depends on where the player is. */
	private final List<Runnable> placeTexts = new ArrayList<>();
	/** Stands for following the plugin's settings, in a list of choices. */
	private static final String USUAL = "Same as the others";
	private final JPanel noteRow;
	private final JToggleButton layoutButton = new JToggleButton();
	private final JPanel hintRow;
	private final IconTextField search = new IconTextField();
	/** What belongs to the list of groups only: the search box, the setups and the buttons for groups. */
	private final JPanel listTop = new JPanel();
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
		listTop.setLayout(new BoxLayout(listTop, BoxLayout.Y_AXIS));
		listTop.setOpaque(false);
		listTop.add(left(spaced(search, 10)));

		listTop.add(left(spaced(text("SETUP", ColorScheme.LIGHT_GRAY_COLOR), 4)));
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
		listTop.add(left(spaced(setupRow, 10)));

		final JPanel groupsHeader = new JPanel(new BorderLayout());
		groupsHeader.setOpaque(false);
		groupsHeader.add(text("GROUPS", ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.WEST);
		final JButton create = small("New group");
		create.setToolTipText("Choose where it shows and what is in it");
		create.addActionListener(e -> newGroup());
		final JButton shareButton = small("Share");
		shareButton.setToolTipText("Copy your setup for someone else, paste one in, or reset to the defaults");
		shareButton.addActionListener(e -> shareMenu().show(shareButton, 0, shareButton.getHeight()));
		final JPanel headerButtons = new JPanel(new GridLayout(1, 2, 4, 0));
		headerButtons.setOpaque(false);
		headerButtons.add(shareButton);
		headerButtons.add(create);
		groupsHeader.add(headerButtons, BorderLayout.EAST);
		listTop.add(left(spaced(groupsHeader, 6)));
		root.add(left(listTop));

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

		final EffectGroup group = findOpenGroup();
		if (group == null && screen != Screen.TURNED_OFF)
		{
			// Also when the open group has gone, such as after another setup was loaded
			screen = Screen.LIST;
		}
		listTop.setVisible(screen == Screen.LIST);
		switch (screen)
		{
			case GROUP:
				addGroupScreen(group);
				break;
			case ADD_EFFECTS:
				addEffectsScreen(group);
				break;
			case TURNED_OFF:
				addTurnedOffScreen();
				break;
			default:
				addGroupList();
				break;
		}

		list.revalidate();
		list.repaint();
		iconRepaint.restart();
	}

	@Nullable
	private EffectGroup findOpenGroup()
	{
		for (EffectGroup group : groups.getGroups())
		{
			if (group.getId().equals(openGroup))
			{
				return group;
			}
		}
		return null;
	}

	/** Goes to another screen, starting at its top. */
	private void go(Screen to, @Nullable EffectGroup group)
	{
		screen = to;
		openGroup = group != null ? group.getId() : null;
		effectScroll = null;
		rebuildList();
		final JScrollPane scroll = getScrollPane();
		if (scroll != null)
		{
			scroll.getVerticalScrollBar().setValue(0);
		}
	}

	private void addGroupList()
	{
		final String query = search.getText().trim().toLowerCase(Locale.ROOT);
		final boolean searching = !query.isEmpty();

		final List<Component> everywhere = new ArrayList<>();
		final List<Component> atPlaces = new ArrayList<>();
		for (EffectGroup group : groups.getGroups())
		{
			final List<CatalogEntry> effects = groups.effectsIn(group);
			final int total = effects.size();
			if (searching)
			{
				effects.removeIf(entry -> !EffectPicker.matches(entry.getName(), query));
				if (effects.isEmpty())
				{
					continue;
				}
			}
			(group.getPlaces().isEmpty() ? everywhere : atPlaces).add(groupCard(group, effects, total, searching));
		}
		final List<CatalogEntry> off = groups.turnedOff();
		if (searching)
		{
			off.removeIf(entry -> !EffectPicker.matches(entry.getName(), query));
		}

		addCards("Show everywhere", everywhere);
		addCards("Show at a place", atPlaces);
		if (!off.isEmpty())
		{
			final JPanel card = card(null);
			if (searching)
			{
				addTurnedOffRows(card, off);
			}
			else
			{
				final JPanel header = new JPanel(new BorderLayout(6, 0));
				header.setOpaque(false);
				header.add(text(effectCount(off.size()) + ", not in any group", ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
				header.add(new JLabel(new ChevronIcon(false)), BorderLayout.EAST);
				card.add(left(header));
				opens(card, () -> go(Screen.TURNED_OFF, null));
			}
			addCards("Turned off", Collections.singletonList(card));
		}
		if (searching && everywhere.isEmpty() && atPlaces.isEmpty() && off.isEmpty())
		{
			list.add(left(text("No effects match.", ColorScheme.LIGHT_GRAY_COLOR)));
		}
	}

	private void addCards(String heading, List<Component> cards)
	{
		if (cards.isEmpty())
		{
			return;
		}
		list.add(left(spaced(text(heading, ColorScheme.LIGHT_GRAY_COLOR), 4)));
		for (Component card : cards)
		{
			list.add(left(card));
			list.add(Box.createVerticalStrut(6));
		}
		list.add(Box.createVerticalStrut(4));
	}

	/** A group in the list. Clicking it opens the group; while searching, the effects that match are listed on it. */
	private JPanel groupCard(EffectGroup group, List<CatalogEntry> effects, int total, boolean searching)
	{
		final boolean hidden = group.getStyle() == GroupStyle.HIDDEN;
		final JPanel card = card(accent(group));

		final JPanel titles = new JPanel();
		titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
		titles.setOpaque(false);
		final JLabel name = new JLabel(group.getName());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(hidden ? ColorScheme.LIGHT_GRAY_COLOR : Color.WHITE);
		titles.add(name);
		final String summary = (hidden ? "Hidden, " : "")
			+ (group.getPlaces().isEmpty() ? "" : placesSummary(group.getPlaces()) + ", ") + effectCount(total);
		titles.add(text(summary, ColorScheme.LIGHT_GRAY_COLOR));
		final JPanel header = new JPanel(new BorderLayout(6, 0));
		header.setOpaque(false);
		header.add(titles, BorderLayout.CENTER);
		header.add(new JLabel(new ChevronIcon(false)), BorderLayout.EAST);
		card.add(left(header));

		if (searching)
		{
			card.add(Box.createVerticalStrut(4));
			for (CatalogEntry entry : effects)
			{
				card.add(left(effectRow(entry, group)));
			}
		}
		opens(card, () -> go(Screen.GROUP, group));
		return card;
	}

	/** @param accent the colour down the left edge, or null for none */
	private static JPanel card(@Nullable Color accent)
	{
		final JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(accent == null ? BorderFactory.createEmptyBorder(6, 10, 6, 6) : BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
			BorderFactory.createEmptyBorder(6, 7, 6, 6)));
		return card;
	}

	/** Makes a whole card a way to somewhere else. */
	private static void opens(JPanel card, Runnable action)
	{
		card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		card.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					action.run();
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				card.setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		});
	}

	/** The top of every screen but the list: a way back, and what the screen is about. */
	private void addScreenTop(String backTo, Runnable back, String title, @Nullable JComponent end)
	{
		final JButton button = small("Back to " + backTo);
		button.setHorizontalAlignment(SwingConstants.LEFT);
		button.setIcon(new BackIcon());
		button.addActionListener(e -> back.run());
		list.add(left(spaced(button, 10)));

		final JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		final JLabel name = new JLabel(title);
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		name.setMinimumSize(new Dimension(0, name.getPreferredSize().height));
		row.add(name, BorderLayout.CENTER);
		if (end != null)
		{
			row.add(end, BorderLayout.EAST);
		}
		list.add(left(spaced(row, 10)));
	}

	private void addHeading(String heading)
	{
		list.add(left(spaced(text(heading, ColorScheme.LIGHT_GRAY_COLOR), 4)));
	}

	// ---- turned off effects ----

	private void addTurnedOffScreen()
	{
		addScreenTop("your groups", () -> go(Screen.LIST, null), "Turned off", null);
		final List<CatalogEntry> off = groups.turnedOff();
		if (off.isEmpty())
		{
			list.add(left(text(wrap("Nothing is turned off. Every effect is in at least one of your groups.", 165), ColorScheme.LIGHT_GRAY_COLOR)));
			return;
		}
		addHeading("Not in any of your groups");
		final JPanel card = card(null);
		addTurnedOffRows(card, off);
		list.add(left(card));
	}

	private void addTurnedOffRows(JPanel card, List<CatalogEntry> off)
	{
		for (CatalogEntry entry : off)
		{
			final JButton on = small("Turn on");
			on.setToolTipText("Put it back in the groups it was in");
			on.addActionListener(e ->
			{
				if (groups.turnOn(entry))
				{
					rebuildList();
				}
				else
				{
					// The group it was in has been deleted, so ask for another
					addToMenu(entry).show(on, 0, on.getHeight());
				}
			});
			card.add(left(row(entry, on)));
		}
	}

	private JPopupMenu addToMenu(CatalogEntry entry)
	{
		final JPopupMenu menu = new JPopupMenu();
		for (EffectGroup group : groups.getGroups())
		{
			final JMenuItem item = new JMenuItem("Add to " + group.getName());
			item.addActionListener(e ->
			{
				groups.setIn(group, entry, true);
				rebuildList();
			});
			menu.add(item);
		}
		return menu;
	}

	private static String effectCount(int n)
	{
		return n + (n == 1 ? " effect" : " effects");
	}

	// ---- making a group ----

	private void newGroup()
	{
		final NewGroupForm form = new NewGroupForm(groups.currentRegion());
		final Object[] options = {"Create", "Cancel"};
		if (JOptionPane.showOptionDialog(this, form, "New group", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
			null, options, options[0]) != 0)
		{
			return;
		}
		final String name = cleanName(form.typedName());
		go(Screen.GROUP, groups.createGroup(name != null ? name : "New group", form.places(), form.effects()));
	}

	private void notInGame()
	{
		JOptionPane.showMessageDialog(this, "Log in and stand at the place first.", "Improved Buffs & Timers", JOptionPane.INFORMATION_MESSAGE);
	}

	// ---- one group ----

	private void addGroupScreen(EffectGroup group)
	{
		final JButton menu = iconButton(new DotsIcon());
		menu.setToolTipText("Rename, copy or delete this group");
		menu.addActionListener(e -> groupMenu(group).show(menu, 0, menu.getHeight()));
		addScreenTop("your groups", () -> go(Screen.LIST, null), group.getName(), menu);

		addHeading("Shows at");
		addPlaceRows(group);
		if (group.getStyle() == GroupStyle.HIDDEN)
		{
			list.add(left(spaced(text(wrap("This group is hidden. To see it, choose another style under Appearance.", 165),
				ColorScheme.PROGRESS_INPROGRESS_COLOR), 6)));
		}
		else
		{
			addTakenNote(group);
		}
		list.add(Box.createVerticalStrut(10));

		final List<CatalogEntry> effects = groups.effectsIn(group);
		addHeading("Effects in this group" + (effects.isEmpty() ? "" : " (" + effects.size() + ")"));
		addEffectList(group, effects);
		list.add(Box.createVerticalStrut(4));
		final JButton add = wide("Add effects", new PlusIcon());
		add.setToolTipText("Choose what this group shows. Your other groups are not changed.");
		add.addActionListener(e -> go(Screen.ADD_EFFECTS, group));
		list.add(left(add));
		list.add(Box.createVerticalStrut(14));

		final JButton appearance = wide("Appearance: " + group.getStyle(), new ChevronIcon(appearanceOpen));
		appearance.setToolTipText("Its style, the order of its effects, which way it grows, and a font, colours and sizes of its own");
		appearance.addActionListener(e ->
		{
			appearanceOpen = !appearanceOpen;
			rebuildList();
		});
		list.add(left(appearance));
		if (appearanceOpen)
		{
			final JPanel card = card(null);
			addAppearanceRows(card, group);
			list.add(left(card));
		}
	}

	private void addEffectList(EffectGroup group, List<CatalogEntry> effects)
	{
		final JPanel card = card(null);
		card.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 4));
		if (effects.isEmpty())
		{
			card.add(left(text("Nothing here yet.", ColorScheme.LIGHT_GRAY_COLOR)));
		}
		boolean first = true;
		for (CatalogEntry entry : effects)
		{
			final JPanel row = effectRow(entry, group);
			row.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(first ? 0 : 1, 0, 0, 0, ColorScheme.DARK_GRAY_COLOR),
				BorderFactory.createEmptyBorder(3, 0, 3, 0)));
			card.add(left(row));
			first = false;
		}
		if (card.getPreferredSize().height <= EFFECT_LIST_HEIGHT)
		{
			effectScroll = null;
			list.add(left(card));
			return;
		}
		// Taking an effect out draws the list again, which must not send the user back to its top
		final int at = effectScroll != null ? effectScroll.getVerticalScrollBar().getValue() : 0;
		final JScrollPane scroll = scrolling(card, EFFECT_LIST_HEIGHT);
		effectScroll = scroll;
		list.add(left(scroll));
		SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(at));
	}

	private void addEffectsScreen(EffectGroup group)
	{
		final Runnable done = () -> go(Screen.GROUP, group);
		addScreenTop(group.getName(), done, "What should it show?", null);
		// The list is not redrawn as boxes are ticked, so that it stays where the user has scrolled to
		final EffectPicker picker = new EffectPicker(entry -> groups.isIn(group, entry), (entry, on) -> groups.setIn(group, entry, on));
		list.add(left(picker.searchBox()));
		list.add(Box.createVerticalStrut(4));
		picker.setBorder(BorderFactory.createEmptyBorder(0, 6, 4, 4));
		list.add(left(scrolling(picker, PICKER_HEIGHT)));
		list.add(Box.createVerticalStrut(4));
		final JButton button = wide("Done", null);
		button.addActionListener(e -> done.run());
		list.add(left(button));
	}

	private static JScrollPane scrolling(JComponent content, int height)
	{
		final JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getViewport().setBackground(ColorScheme.DARKER_GRAY_COLOR);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		// Without a width of its own, as the longest name would otherwise decide how wide the panel is
		scroll.setPreferredSize(new Dimension(0, height));
		return scroll;
	}

	private void addAppearanceRows(JPanel card, EffectGroup group)
	{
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
		if (group.getStyle() == GroupStyle.HIDDEN)
		{
			return;
		}

		card.add(Box.createVerticalStrut(4));
		final JComboBox<GroupSort> sort = new JComboBox<>(GroupSort.values());
		sort.setSelectedItem(group.getSort());
		sort.setFocusable(false);
		sort.setToolTipText("The order effects are listed in");
		sort.addActionListener(e -> groups.setSort(group, (GroupSort) sort.getSelectedItem()));
		card.add(left(labelled("Order", sort)));

		card.add(Box.createVerticalStrut(4));
		final JComboBox<String> grows = new JComboBox<>(new String[]{"Down", "Up"});
		grows.setSelectedIndex(group.getAnchor().isBottom() ? 1 : 0);
		grows.setFocusable(false);
		grows.setToolTipText("Whether the first effect is at the top with the rest below it, or at the bottom with the rest above it");
		card.add(left(labelled("Grows", grows)));

		final JComboBox<String> sideways = new JComboBox<>(new String[]{"To the right", "To the left"});
		sideways.setSelectedIndex(group.getAnchor().isRight() ? 1 : 0);
		sideways.setFocusable(false);
		sideways.setToolTipText(group.getStyle() == GroupStyle.ICON_GRID
			? "Which end of each row the first icon is at. The other icons run away from it."
			: "Which way the group widens when it needs more room");
		final JPanel sidewaysRow = labelled("Sideways", sideways);
		sidewaysRow.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
		card.add(left(sidewaysRow));

		final JLabel fixed = text("", ColorScheme.LIGHT_GRAY_COLOR);
		fixed.setBorder(BorderFactory.createEmptyBorder(4, 0, 2, 0));
		final Runnable showGrowth = () ->
		{
			sidewaysRow.setVisible(widthChanges(group));
			fixed.setText(wrap(fixedPartText(group), 150));
			left(fixed);
		};
		showGrowth.run();
		card.add(fixed);
		final ActionListener setGrowth = e ->
		{
			groups.setAnchor(group, GroupAnchor.of(sideways.getSelectedIndex() == 1, grows.getSelectedIndex() == 1));
			showGrowth.run();
		};
		grows.addActionListener(setGrowth);
		sideways.addActionListener(setGrowth);

		if (group.getStyle() == GroupStyle.ICON_GRID)
		{
			card.add(Box.createVerticalStrut(4));
			final JSpinner columns = new JSpinner(new SpinnerNumberModel(group.getColumns(), 1, EffectGroup.MAX_COLUMNS, 1));
			columns.setToolTipText("Icons per row");
			columns.addChangeListener(e ->
			{
				groups.setColumns(group, (Integer) columns.getValue());
				showGrowth.run();
			});
			card.add(left(labelled("Per row", columns)));
		}
		addLookRows(card, group);
	}

	/** Whether the group can get wider and narrower, without which growing sideways means nothing. */
	static boolean widthChanges(EffectGroup group)
	{
		return group.getStyle() != GroupStyle.BARS && (group.getStyle() != GroupStyle.ICON_GRID || group.getColumns() > 1);
	}

	static String fixedPartText(EffectGroup group)
	{
		final GroupAnchor anchor = group.getAnchor();
		final String edge = anchor.isBottom() ? "bottom" : "top";
		return "The " + (widthChanges(group) ? edge + (anchor.isRight() ? " right corner" : " left corner") : edge)
			+ " stays where you put it.";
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
		delete.setEnabled(groups.getGroups().size() > 1);
		delete.setToolTipText(delete.isEnabled() ? null : "There has to be at least one group. Set its style to Hidden instead.");
		delete.addActionListener(e ->
		{
			if (JOptionPane.showConfirmDialog(this, wrap("Delete the group <b>" + escape(group.getName()) + "</b>?<br><br>"
				+ (group.isBuiltIn() ? "Effects that started here and are in no other group will be turned off. <b>Reset to defaults</b>, in the Share menu, brings this group back."
				: "Effects that are in no other group go back to the group they started in, or are turned off if you have deleted that."), 300),
				"Delete group", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION)
			{
				groups.deleteGroup(group);
				go(Screen.LIST, null);
			}
		});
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
				+ "or updates your group of the same name. Nothing is taken out of your other groups.";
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

	/** An effect's icon and name, with something at the end of the row. */
	private JPanel row(CatalogEntry entry, JComponent end)
	{
		final JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
		row.add(new JLabel(new EffectIcon(entry.getIcon())), BorderLayout.WEST);
		final JLabel name = text(entry.getName(), ColorScheme.LIGHT_GRAY_COLOR);
		name.setToolTipText(entry.getName());
		// Lets a long name be cut short instead of pushing the buttons off the card
		name.setMinimumSize(new Dimension(0, name.getPreferredSize().height));
		name.setPreferredSize(new Dimension(0, name.getPreferredSize().height));
		row.add(name, BorderLayout.CENTER);
		row.add(end, BorderLayout.EAST);
		return row;
	}

	private JPanel effectRow(CatalogEntry entry, EffectGroup current)
	{
		final boolean canAlert = AlertStore.supports(entry);
		final JPanel right = new JPanel(new BorderLayout(3, 0));
		right.setOpaque(false);
		if (canAlert && alerts.get(entry.getId()).isAny())
		{
			right.add(new JLabel(new BellIcon()), BorderLayout.WEST);
		}
		final JButton more = flatButton(new DotsIcon());
		more.setToolTipText(canAlert ? "Its groups, its colour, and alerts for when it is about to run out" : "Its groups and its colour");
		more.addActionListener(e -> effectMenu(entry, current, canAlert).show(more, 0, more.getHeight()));
		right.add(more, BorderLayout.CENTER);
		final JButton remove = flatButton(new CrossIcon());
		remove.setToolTipText("Take it out of this group. Your other groups are not changed.");
		remove.addActionListener(e ->
		{
			groups.setIn(current, entry, false);
			rebuildList();
		});
		right.add(remove, BorderLayout.EAST);
		return row(entry, right);
	}

	private JPopupMenu effectMenu(CatalogEntry entry, EffectGroup current, boolean canAlert)
	{
		final JPopupMenu menu = new JPopupMenu();
		final JMenu in = new JMenu("Show in");
		in.setToolTipText("Tick every group that should show this effect");
		for (EffectGroup group : groups.getGroups())
		{
			final JCheckBoxMenuItem item = new JCheckBoxMenuItem(group.getName(), groups.isIn(group, entry));
			item.addActionListener(a ->
			{
				groups.setIn(group, entry, item.isSelected());
				rebuildList();
			});
			in.add(item);
		}
		menu.add(in);
		final JMenuItem popOut = new JMenuItem("Pop out on its own");
		popOut.setToolTipText("Move it from this group into a new one, to place by itself");
		popOut.addActionListener(a ->
		{
			go(Screen.GROUP, groups.popOut(entry, current));
		});
		menu.add(popOut);
		final JMenuItem off = new JMenuItem("Turn off everywhere");
		off.setToolTipText("Take it out of every group. It is listed under Turned off, at the end of the panel.");
		off.addActionListener(a ->
		{
			groups.turnOff(entry);
			rebuildList();
		});
		menu.add(off);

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
	private void addTakenNote(EffectGroup group)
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
			note.setText(effects.isEmpty() ? "" : wrap(escape(takenText(effects, by)), 165));
			note.setVisible(!effects.isEmpty());
			// Again each time, as it holds the note to the height of the text it has now
			left(note);
		};
		update.run();
		placeTexts.add(update);
		list.add(note);
	}

	static String takenText(List<String> effects, Set<String> by)
	{
		final int n = effects.size();
		final String what = n == 1 ? effects.get(0) + " shows" : n == 2 ? effects.get(0) + " and " + effects.get(1) + " show" : n + " effects show";
		return "While you're here, " + what + " in " + (by.size() == 1 ? by.iterator().next() : "other groups") + " instead.";
	}

	private static String placesSummary(GroupPlaces places)
	{
		if (places.size() == 1)
		{
			return places.getBuiltIns().isEmpty() ? "1 area" : places.getBuiltIns().get(0).toString();
		}
		return places.size() + " places";
	}

	private void addPlaceRows(EffectGroup group)
	{
		final GroupPlaces places = group.getPlaces();
		if (places.isEmpty())
		{
			addPlace(text("Everywhere", Color.WHITE), null);
		}
		for (BuiltInPlace place : places.getBuiltIns())
		{
			addPlace(text(place + " and its bank", Color.WHITE), () -> groups.setPlaces(group, group.getPlaces().withBuiltIn(place, false)));
		}
		int n = 0;
		for (int square : places.getRegions())
		{
			n++;
			// The number is only there to tell areas apart; it is the game's own number for that piece of the map
			final String area = "Area " + n;
			final JLabel name = text(area, Color.WHITE);
			name.setToolTipText("Map square " + square);
			final Runnable update = () -> name.setText(area + (groups.currentRegion() == square ? " (you are here)" : ""));
			update.run();
			placeTexts.add(update);
			addPlace(name, () -> groups.setPlaces(group, group.getPlaces().withRegion(square, false)));
		}

		final JButton button = wide(places.isEmpty() ? "Only show at a place" : "Add another place", new PlusIcon());
		button.setToolTipText(places.isEmpty() ? "Make this group show only at places you choose, such as one boss" : "Add another place, or show it everywhere again");
		button.addActionListener(e -> placeMenu(group).show(button, 0, button.getHeight()));
		list.add(left(button));
		if (places.isEmpty())
		{
			return;
		}

		list.add(Box.createVerticalStrut(6));
		final JCheckBox exclusive = new JCheckBox(wrap("Hide these from my other groups while I'm there", 145), places.isExclusive());
		exclusive.setOpaque(false);
		exclusive.setFocusPainted(false);
		exclusive.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		exclusive.setFont(FontManager.getRunescapeSmallFont());
		exclusive.setToolTipText("Stops an effect showing twice. Groups that have places of their own are left alone.");
		exclusive.addActionListener(e -> groups.setPlaces(group, group.getPlaces().withExclusive(exclusive.isSelected())));
		list.add(left(exclusive));
	}

	private JPopupMenu placeMenu(EffectGroup group)
	{
		final JPopupMenu menu = new JPopupMenu();
		final JMenuItem here = new JMenuItem("Add where I'm standing");
		here.setToolTipText("Remembers this part of the map, about 64 tiles across. Inside an instance it holds for every visit.");
		here.addActionListener(e -> addHere(group));
		menu.add(here);
		menu.addSeparator();
		for (BuiltInPlace place : BuiltInPlace.values())
		{
			final JCheckBoxMenuItem item = new JCheckBoxMenuItem(place.toString(), group.getPlaces().getBuiltIns().contains(place));
			item.setToolTipText("Every room of the raid, along with the lobby and bank outside");
			item.addActionListener(e ->
			{
				groups.setPlaces(group, group.getPlaces().withBuiltIn(place, item.isSelected()));
				rebuildList();
			});
			menu.add(item);
		}
		if (!group.getPlaces().isEmpty())
		{
			menu.addSeparator();
			final JMenuItem everywhere = new JMenuItem("Show everywhere");
			everywhere.setToolTipText("Forget this group's places");
			everywhere.addActionListener(e ->
			{
				groups.setPlaces(group, GroupPlaces.NONE);
				rebuildList();
			});
			menu.add(everywhere);
		}
		return menu;
	}

	private void addHere(EffectGroup group)
	{
		final int square = groups.currentRegion();
		if (square < 0)
		{
			notInGame();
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
	}

	/** @param remove takes the place off the group, or null when there is nothing to take off */
	private void addPlace(JLabel name, @Nullable Runnable remove)
	{
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 4));
		row.add(name, BorderLayout.CENTER);
		if (remove != null)
		{
			final JButton button = flatButton(new CrossIcon());
			button.setToolTipText("Remove this place");
			button.addActionListener(e ->
			{
				remove.run();
				rebuildList();
			});
			row.add(button, BorderLayout.EAST);
		}
		list.add(left(row));
		list.add(Box.createVerticalStrut(2));
	}

	// ---- a group's own look ----

	/** The controls for what a group sets for itself. Each starts out following the plugin's settings. */
	private void addLookRows(JPanel card, EffectGroup group)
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
		});
		card.add(left(labelled("Font", font)));

		card.add(Box.createVerticalStrut(4));
		card.add(left(labelled("Text size", ownNumber(look.getTextSize(), GroupLook.MIN_TEXT_SIZE, GroupLook.MAX_TEXT_SIZE, value -> groups.setLook(group, group.getLook().withTextSize(value))))));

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
				card.add(left(labelled("Icon size", ownNumber(look.getIconSize(), GroupLook.MIN_ICON_SIZE, GroupLook.MAX_ICON_SIZE, value -> groups.setLook(group, group.getLook().withIconSize(value))))));
				break;
			case BARS:
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Bar width", ownNumber(look.getBarWidth(), GroupLook.MIN_BAR_WIDTH, GroupLook.MAX_BAR_WIDTH, value -> groups.setLook(group, group.getLook().withBarWidth(value))))));
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Bar height", ownNumber(look.getBarHeight(), GroupLook.MIN_BAR_HEIGHT, GroupLook.MAX_BAR_HEIGHT, value -> groups.setLook(group, group.getLook().withBarHeight(value))))));
				break;
			case COMPACT:
				card.add(Box.createVerticalStrut(4));
				card.add(left(labelled("Icon size", ownNumber(look.getCompactSize(), GroupLook.MIN_COMPACT_SIZE, GroupLook.MAX_COMPACT_SIZE, value -> groups.setLook(group, group.getLook().withCompactSize(value))))));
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
	@Nullable
	private String askName(String prompt, String initial)
	{
		final Object answer = JOptionPane.showInputDialog(this, prompt, "Improved Buffs & Timers",
			JOptionPane.PLAIN_MESSAGE, null, null, initial);
		return answer != null ? cleanName(answer.toString()) : null;
	}

	/** A typed name without spaces around it and no longer than names can be, or null for a blank one. */
	@Nullable
	private static String cleanName(String typed)
	{
		final String name = typed.trim();
		if (name.isEmpty())
		{
			return null;
		}
		return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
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

	/** A button as wide as the panel. */
	private static JButton wide(String text, @Nullable Icon icon)
	{
		final JButton button = small(text);
		button.setIcon(icon);
		button.setMargin(new Insets(5, 6, 5, 6));
		return button;
	}

	/** An icon to click with no button drawn around it, for the ends of rows. */
	private static JButton flatButton(Icon icon)
	{
		final JButton button = new JButton(icon);
		button.setFocusPainted(false);
		button.setContentAreaFilled(false);
		button.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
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

	/** The colour of a small icon: brighter while the mouse is over the button it is on. */
	private static Color iconColor(Component c)
	{
		return c instanceof AbstractButton && ((AbstractButton) c).getModel().isRollover() ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR;
	}

	/** An arrow pointing left, for going back. */
	private static final class BackIcon implements Icon
	{
		@Override
		public void paintIcon(Component c, Graphics graphics, int x, int y)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(iconColor(c));
			g.fillPolygon(new int[]{x + 7, x + 2, x + 7}, new int[]{y + 1, y + 5, y + 9}, 3);
			g.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return 10;
		}

		@Override
		public int getIconHeight()
		{
			return 10;
		}
	}

	/** A plus sign, for adding something. */
	private static final class PlusIcon implements Icon
	{
		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			g.setColor(iconColor(c));
			g.fillRect(x + 4, y, 1, 9);
			g.fillRect(x, y + 4, 9, 1);
		}

		@Override
		public int getIconWidth()
		{
			return 9;
		}

		@Override
		public int getIconHeight()
		{
			return 9;
		}
	}

	/** A small arrow: pointing right when what it is for is closed, down when it is open. */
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

	/** A small cross, for a button that takes something out of a list. */
	private static final class CrossIcon implements Icon
	{
		private static final int SIZE = 9;

		@Override
		public void paintIcon(Component c, Graphics graphics, int x, int y)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(iconColor(c));
			g.drawLine(x + 1, y + 1, x + SIZE - 2, y + SIZE - 2);
			g.drawLine(x + SIZE - 2, y + 1, x + 1, y + SIZE - 2);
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
			g.setColor(iconColor(c));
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
