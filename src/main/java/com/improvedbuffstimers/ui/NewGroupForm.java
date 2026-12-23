package com.improvedbuffstimers.ui;

import com.improvedbuffstimers.effect.CatalogEntry;
import com.improvedbuffstimers.group.BuiltInPlace;
import com.improvedbuffstimers.group.GroupPlaces;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.HashSet;
import java.util.Set;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/** Asks for everything a new group needs: its name, where it shows and what is in it. */
class NewGroupForm extends JPanel
{
	private final JTextField name = new JTextField("New group", 24);
	private final JRadioButton here = new JRadioButton("Only where I'm standing");
	private final JRadioButton raid = new JRadioButton("Only at a raid:");
	private final JComboBox<BuiltInPlace> raids = new JComboBox<>(BuiltInPlace.values());
	private final Set<CatalogEntry> chosen = new HashSet<>();
	private final int square;

	/** @param square the map square the player is in, or -1 when not in the game */
	NewGroupForm(int square)
	{
		this.square = square;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

		addRow(new JLabel("Name"));
		addRow(name);

		add(Box.createVerticalStrut(10));
		addRow(new JLabel("Where should it show?"));
		final JRadioButton everywhere = new JRadioButton("Everywhere", true);
		here.setEnabled(square >= 0);
		here.setToolTipText(square >= 0 ? "This part of the map, about 64 tiles across. You can add more places afterwards."
			: "Log in and stand at the place first");
		raids.addActionListener(e -> raid.setSelected(true));
		final ButtonGroup where = new ButtonGroup();
		where.add(everywhere);
		where.add(here);
		where.add(raid);
		addRow(everywhere);
		addRow(here);
		final JPanel raidRow = new JPanel(new BorderLayout(6, 0));
		raidRow.add(raid, BorderLayout.WEST);
		raidRow.add(raids, BorderLayout.CENTER);
		addRow(raidRow);

		add(Box.createVerticalStrut(10));
		addRow(new JLabel("What should it show?"));
		add(Box.createVerticalStrut(4));
		final EffectPicker picker = new EffectPicker(entry -> false, (entry, on) ->
		{
			if (on)
			{
				chosen.add(entry);
			}
			else
			{
				chosen.remove(entry);
			}
		});
		addRow(picker.searchBox());
		add(Box.createVerticalStrut(4));
		final JScrollPane scroll = new JScrollPane(picker);
		scroll.setPreferredSize(new Dimension(260, 240));
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		addRow(scroll);
	}

	/** The name as typed. */
	String typedName()
	{
		return name.getText();
	}

	GroupPlaces places()
	{
		if (raid.isSelected())
		{
			return GroupPlaces.NONE.withBuiltIn((BuiltInPlace) raids.getSelectedItem(), true);
		}
		return here.isSelected() ? GroupPlaces.NONE.withRegion(square, true) : GroupPlaces.NONE;
	}

	Set<CatalogEntry> effects()
	{
		return chosen;
	}

	private void addRow(JComponent c)
	{
		c.setAlignmentX(Component.LEFT_ALIGNMENT);
		c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
		add(c);
	}
}
