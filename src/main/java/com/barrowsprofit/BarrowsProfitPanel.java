package com.barrowsprofit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class BarrowsProfitPanel extends PluginPanel
{
	private static final Color GREEN = new Color(0, 200, 83);
	private static final Color RED = new Color(220, 50, 50);
	private static final Color GOLD = new Color(255, 200, 0);
	private static final Color GRAY_TEXT = new Color(160, 160, 160);
	private static final int MAX_HISTORY = 200;

	private final JLabel statusLabel;
	private final JLabel statsLabel;
	private final JPanel tripsContainer;
	private final JPanel checklistPanel;

	private final List<TripRecord> records = new ArrayList<>();
	private Runnable clearCallback;

	BarrowsProfitPanel()
	{
		super(false);
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(8, 10, 8, 10));

		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		JLabel title = new JLabel("Barrows Profit Tracker");
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		titleRow.add(title, BorderLayout.WEST);

		JButton clearBtn = new JButton("Clear");
		clearBtn.setFont(FontManager.getRunescapeSmallFont());
		clearBtn.setForeground(Color.LIGHT_GRAY);
		clearBtn.setBackground(ColorScheme.MEDIUM_GRAY_COLOR);
		clearBtn.setBorder(new EmptyBorder(2, 6, 2, 6));
		clearBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		clearBtn.setFocusPainted(false);
		clearBtn.addActionListener(e ->
		{
			int confirm = JOptionPane.showConfirmDialog(
				this,
				"Clear all trip history?",
				"Confirm",
				JOptionPane.YES_NO_OPTION
			);
			if (confirm == JOptionPane.YES_OPTION && clearCallback != null)
			{
				clearCallback.run();
			}
		});
		titleRow.add(clearBtn, BorderLayout.EAST);
		header.add(titleRow, BorderLayout.NORTH);

		statusLabel = new JLabel("Status: Idle");
		statusLabel.setForeground(Color.GRAY);
		statusLabel.setFont(FontManager.getRunescapeSmallFont());
		header.add(statusLabel, BorderLayout.CENTER);

		statsLabel = new JLabel(" ");
		statsLabel.setForeground(GOLD);
		statsLabel.setFont(FontManager.getRunescapeSmallFont());
		header.add(statsLabel, BorderLayout.SOUTH);

		add(header, BorderLayout.NORTH);

		// ── Supplies checklist ───────────────────────────────
		checklistPanel = new JPanel(new BorderLayout());
		checklistPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		checklistPanel.add(buildChecklistPanel(new LinkedHashMap<>()), BorderLayout.CENTER);

		// ── Centre: checklist + trip history ────────────────
		JPanel centre = new JPanel(new BorderLayout());
		centre.setBackground(ColorScheme.DARK_GRAY_COLOR);
		centre.add(checklistPanel, BorderLayout.NORTH);

		tripsContainer = new JPanel();
		tripsContainer.setLayout(new BoxLayout(tripsContainer, BoxLayout.Y_AXIS));
		tripsContainer.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JScrollPane scroll = new JScrollPane(tripsContainer);
		scroll.setBackground(ColorScheme.DARK_GRAY_COLOR);
		scroll.setBorder(null);
		scroll.getViewport().setBackground(ColorScheme.DARK_GRAY_COLOR);
		centre.add(scroll, BorderLayout.CENTER);

		add(centre, BorderLayout.CENTER);

		showPlaceholder();
	}

	void updateChecklist(Map<String, Boolean> items)
	{
		SwingUtilities.invokeLater(() ->
		{
			checklistPanel.removeAll();
			checklistPanel.setLayout(new BorderLayout());
			checklistPanel.add(buildChecklistPanel(items), BorderLayout.CENTER);
			checklistPanel.revalidate();
			checklistPanel.repaint();
		});
	}

	private static JPanel buildChecklistPanel(Map<String, Boolean> items)
	{
		JPanel outer = new JPanel(new BorderLayout());
		outer.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		outer.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, ColorScheme.MEDIUM_GRAY_COLOR),
			new EmptyBorder(6, 10, 6, 10)
		));

		JLabel title = new JLabel("Supplies Checklist");
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeSmallFont().deriveFont(Font.BOLD));
		outer.add(title, BorderLayout.NORTH);

		JPanel grid = new JPanel();
		grid.setLayout(new BoxLayout(grid, BoxLayout.Y_AXIS));
		grid.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		grid.setBorder(new EmptyBorder(4, 0, 0, 0));

		if (items.isEmpty())
		{
			JLabel hint = new JLabel("Open your bank to check supplies");
			hint.setForeground(GRAY_TEXT);
			hint.setFont(FontManager.getRunescapeSmallFont());
			grid.add(hint);
		}
		else
		{
			for (Map.Entry<String, Boolean> entry : items.entrySet())
			{
				JPanel row = new JPanel(new BorderLayout());
				row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
				row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

				JLabel name = new JLabel(entry.getKey());
				name.setForeground(Color.LIGHT_GRAY);
				name.setFont(FontManager.getRunescapeSmallFont());

				boolean have = Boolean.TRUE.equals(entry.getValue());
				JLabel status = new JLabel(have ? "✔" : "✘");
				status.setForeground(have ? GREEN : RED);
				status.setFont(FontManager.getRunescapeSmallFont());

				row.add(name, BorderLayout.WEST);
				row.add(status, BorderLayout.EAST);
				grid.add(row);
			}
		}

		outer.add(grid, BorderLayout.CENTER);
		return outer;
	}

	void setClearCallback(Runnable callback)
	{
		this.clearCallback = callback;
	}

	void onTripStarted()
	{
		SwingUtilities.invokeLater(() ->
		{
			statusLabel.setForeground(GREEN);
			statusLabel.setText("Status: Trip Active");
		});
	}

	void loadRecords(List<TripRecord> incoming)
	{
		SwingUtilities.invokeLater(() ->
		{
			records.clear();
			records.addAll(incoming);
			rebuild();
		});
	}

	void addTrip(TripRecord record)
	{
		SwingUtilities.invokeLater(() ->
		{
			statusLabel.setForeground(Color.GRAY);
			statusLabel.setText("Status: Idle");
			records.add(0, record);
			if (records.size() > MAX_HISTORY)
			{
				records.subList(MAX_HISTORY, records.size()).clear();
			}
			rebuild();
		});
	}

	void clearAll()
	{
		SwingUtilities.invokeLater(() ->
		{
			records.clear();
			rebuild();
		});
	}

	private void rebuild()
	{
		tripsContainer.removeAll();

		if (records.isEmpty())
		{
			showPlaceholder();
			statsLabel.setText(" ");
			tripsContainer.revalidate();
			tripsContainer.repaint();
			return;
		}

		long allProfit = 0;
		for (TripRecord r : records)
		{
			allProfit += r.netProfit;
		}
		statsLabel.setText(records.size() + " runs  |  Net: "
			+ (allProfit >= 0 ? "+" : "") + formatGp(allProfit));

		for (int i = 0; i < records.size(); i++)
		{
			TripRecord rec = records.get(i);
			int tripNum = records.size() - i;
			tripsContainer.add(new TripEntryPanel(rec, tripNum));
			tripsContainer.add(Box.createVerticalStrut(4));
		}

		tripsContainer.revalidate();
		tripsContainer.repaint();
	}

	private void showPlaceholder()
	{
		tripsContainer.removeAll();
		JLabel msg = new JLabel("<html><center>No trips recorded yet.<br>Break a Barrows tab to start.</center></html>");
		msg.setForeground(Color.GRAY);
		msg.setFont(FontManager.getRunescapeSmallFont());
		msg.setAlignmentX(Component.CENTER_ALIGNMENT);
		msg.setBorder(new EmptyBorder(20, 10, 0, 10));
		tripsContainer.add(msg);
	}

	private class TripEntryPanel extends JPanel
	{
		private final JPanel detailPanel;
		private boolean expanded = false;

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
		}

		TripEntryPanel(TripRecord record, int tripNum)
		{
			setLayout(new BorderLayout());
			setBackground(ColorScheme.DARKER_GRAY_COLOR);
			setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR, 1),
				new EmptyBorder(0, 0, 0, 0)
			));
			setAlignmentX(Component.LEFT_ALIGNMENT);

			JPanel headerRow = new JPanel(new BorderLayout());
			headerRow.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			headerRow.setBorder(new EmptyBorder(5, 8, 5, 8));
			headerRow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

			JPanel leftSide = new JPanel();
			leftSide.setLayout(new BoxLayout(leftSide, BoxLayout.Y_AXIS));
			leftSide.setBackground(ColorScheme.DARKER_GRAY_COLOR);

			JLabel tripLabel = new JLabel("►  Trip #" + tripNum);
			tripLabel.setForeground(Color.WHITE);
			tripLabel.setFont(FontManager.getRunescapeBoldFont());

			String timeStr = record.durationSeconds > 0
				? record.formattedTime() + "  (" + record.formattedDuration() + ")"
				: record.formattedTime();
			JLabel timeLabel = new JLabel(timeStr);
			timeLabel.setForeground(Color.GRAY);
			timeLabel.setFont(FontManager.getRunescapeSmallFont());

			leftSide.add(tripLabel);
			leftSide.add(timeLabel);

			boolean profit = record.netProfit >= 0;
			JLabel profitLabel = new JLabel((profit ? "+" : "") + formatGp(record.netProfit));
			profitLabel.setForeground(profit ? GREEN : RED);
			profitLabel.setFont(FontManager.getRunescapeBoldFont());

			headerRow.add(leftSide, BorderLayout.WEST);
			headerRow.add(profitLabel, BorderLayout.EAST);

			detailPanel = new JPanel();
			detailPanel.setLayout(new BoxLayout(detailPanel, BoxLayout.Y_AXIS));
			detailPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
			detailPanel.setBorder(new EmptyBorder(4, 8, 8, 8));
			detailPanel.setVisible(false);
			buildDetail(detailPanel, record);

			add(headerRow, BorderLayout.NORTH);
			add(detailPanel, BorderLayout.CENTER);

			MouseAdapter toggle = new MouseAdapter()
			{
				@Override
				public void mouseClicked(MouseEvent e)
				{
					expanded = !expanded;
					detailPanel.setVisible(expanded);
					tripLabel.setText((expanded ? "▼" : "►") + "  Trip #" + tripNum);
					revalidate();
					repaint();
					SwingUtilities.invokeLater(() ->
					{
						JPanel parent = (JPanel) TripEntryPanel.this.getParent();
						if (parent != null)
						{
							parent.revalidate();
							parent.repaint();
						}
					});
				}
			};
			headerRow.addMouseListener(toggle);
			leftSide.addMouseListener(toggle);
		}

		private void buildDetail(JPanel panel, TripRecord record)
		{
			if (!record.loot.isEmpty())
			{
				panel.add(sectionLabel("Loot Received", GREEN));
				panel.add(Box.createVerticalStrut(2));
				for (TripRecord.Entry e : record.loot)
				{
					panel.add(detailRow(e.name + " x" + e.quantity, "+" + formatGp(e.value), GREEN));
				}
				panel.add(detailRow("Total Loot", "+" + formatGp(record.totalLoot), GREEN));
				panel.add(Box.createVerticalStrut(6));
			}

			if (!record.supplies.isEmpty())
			{
				panel.add(sectionLabel("Supplies Used", RED));
				panel.add(Box.createVerticalStrut(2));
				for (TripRecord.Entry e : record.supplies)
				{
					panel.add(detailRow(e.name + " x" + e.quantity, "-" + formatGp(e.value), RED));
				}
				panel.add(detailRow("Total Cost", "-" + formatGp(record.totalCost), RED));
				panel.add(Box.createVerticalStrut(6));
			}

			boolean profit = record.netProfit >= 0;
			Color netColor = profit ? GREEN : RED;
			String netStr = (profit ? "+" : "") + formatGp(record.netProfit);
			panel.add(detailRow("Net Profit", netStr, netColor));
		}

		private JLabel sectionLabel(String text, Color color)
		{
			JLabel lbl = new JLabel(text);
			lbl.setForeground(color);
			lbl.setFont(FontManager.getRunescapeSmallFont().deriveFont(Font.BOLD));
			lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
			return lbl;
		}

		private JPanel detailRow(String name, String value, Color valueColor)
		{
			JPanel row = new JPanel(new BorderLayout());
			row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			row.setBorder(new EmptyBorder(1, 4, 1, 4));
			row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
			row.setAlignmentX(Component.LEFT_ALIGNMENT);

			JLabel nameLabel = new JLabel(name);
			nameLabel.setForeground(Color.LIGHT_GRAY);
			nameLabel.setFont(FontManager.getRunescapeSmallFont());

			JLabel valueLabel = new JLabel(value);
			valueLabel.setForeground(valueColor);
			valueLabel.setFont(FontManager.getRunescapeSmallFont());

			row.add(nameLabel, BorderLayout.WEST);
			row.add(valueLabel, BorderLayout.EAST);
			return row;
		}
	}

	static String formatGp(long value)
	{
		if (value < 0)
		{
			return "-" + formatGp(-value);
		}
		if (value >= 1_000_000)
		{
			return String.format("%.2fM gp", value / 1_000_000.0);
		}
		if (value >= 1_000)
		{
			return String.format("%.1fK gp", value / 1_000.0);
		}
		return value + " gp";
	}
}
