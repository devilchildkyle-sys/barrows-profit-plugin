package com.barrowsprofit;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

class BarrowsProfitOverlay extends OverlayPanel
{
	private static final Color GREEN = new Color(0, 200, 83);
	private static final Color YELLOW = new Color(255, 200, 0);
	private static final Color RED = new Color(220, 50, 50);

	private final BarrowsProfitPlugin plugin;
	private final Client client;
	private final ItemManager itemManager;

	@Inject
	BarrowsProfitOverlay(BarrowsProfitPlugin plugin, Client client, ItemManager itemManager)
	{
		this.plugin = plugin;
		this.client = client;
		this.itemManager = itemManager;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		panelComponent.getChildren().clear();

		boolean active = plugin.isTripActive();

		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Barrows Tracker")
			.color(active ? GREEN : Color.GRAY)
			.build());

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Status")
			.right(active ? "ACTIVE" : "IDLE")
			.rightColor(active ? GREEN : Color.GRAY)
			.build());

		if (active)
		{
			long elapsed = (System.currentTimeMillis() - plugin.getTripStartTime()) / 1000;
			long m = elapsed / 60;
			long s = elapsed % 60;
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Time")
				.right(String.format("%d:%02d", m, s))
				.rightColor(Color.WHITE)
				.build());
		}

		if (!active)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Break a Barrows tab")
				.leftColor(Color.GRAY)
				.build());
			return super.render(graphics);
		}

		ItemContainer inv = client.getItemContainer(InventoryID.INVENTORY);
		if (inv == null)
		{
			return super.render(graphics);
		}

		int prayerDoses = 0;
		int superRestoreDoses = 0;
		int lobsters = 0;
		int sharks = 0;
		int karambwans = 0;
		int tabs = 0;

		for (Item item : inv.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			int id = item.getId();
			int qty = item.getQuantity();

			int[] doseInfo = BarrowsProfitPlugin.DOSE_MAP.get(id);
			if (doseInfo != null)
			{
				int group = doseInfo[0];
				int dosesPerItem = doseInfo[1];
				if (group == 0)
				{
					prayerDoses += dosesPerItem * qty;
				}
				else if (group == 1 || group == 2)
				{
					superRestoreDoses += dosesPerItem * qty;
				}
			}
			else if (id == ItemID.LOBSTER)
			{
				lobsters += qty;
			}
			else if (id == ItemID.SHARK)
			{
				sharks += qty;
			}
			else if (id == ItemID.COOKED_KARAMBWAN)
			{
				karambwans += qty;
			}
			else if (id == ItemID.BARROWS_TELEPORT)
			{
				tabs += qty;
			}
		}

		if (prayerDoses > 0 || superRestoreDoses > 0)
		{
			int totalPrayer = prayerDoses + superRestoreDoses;
			String label = prayerDoses > 0 ? "Prayer Doses" : "Restore Doses";
			if (prayerDoses > 0 && superRestoreDoses > 0)
			{
				label = "Prayer / Restore";
			}
			panelComponent.getChildren().add(LineComponent.builder()
				.left(label)
				.right(String.valueOf(totalPrayer))
				.rightColor(totalPrayer >= 12 ? GREEN : totalPrayer >= 6 ? YELLOW : RED)
				.build());
		}

		if (lobsters > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Lobsters")
				.right(String.valueOf(lobsters))
				.rightColor(lobsters >= 6 ? GREEN : lobsters >= 3 ? YELLOW : RED)
				.build());
		}
		if (sharks > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Sharks")
				.right(String.valueOf(sharks))
				.rightColor(sharks >= 6 ? GREEN : sharks >= 3 ? YELLOW : RED)
				.build());
		}
		if (karambwans > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Karambwans")
				.right(String.valueOf(karambwans))
				.rightColor(karambwans >= 4 ? GREEN : karambwans >= 2 ? YELLOW : RED)
				.build());
		}

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Barrows Tabs")
			.right(String.valueOf(tabs))
			.rightColor(tabs >= 2 ? GREEN : tabs == 1 ? YELLOW : RED)
			.build());

		addJewellery(inv, "Ring of Dueling", 10, 8);
		addJewellery(inv, "Amulet of Glory", 11, 6);
		addJewellery(inv, "Combat Bracelet", 12, 6);

		int skeletons = plugin.getSkeletonKills();
		int bloodworms = plugin.getBloodwormKills();
		if (skeletons > 0 || bloodworms > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Skeletons")
				.right(skeletons + " / 2")
				.rightColor(skeletons >= 2 ? GREEN : YELLOW)
				.build());
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Bloodworms")
				.right(bloodworms + " / 1")
				.rightColor(bloodworms >= 1 ? GREEN : YELLOW)
				.build());
		}

		long liveCost = estimateLiveCost(inv);
		if (liveCost > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Est. Supply Cost")
				.right("-" + BarrowsProfitPanel.formatGp(liveCost))
				.rightColor(RED)
				.build());
		}

		return super.render(graphics);
	}

	private void addJewellery(ItemContainer inv, String label, int groupId, int maxCharges)
	{
		int charges = 0;
		for (Item item : inv.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			int[] info = BarrowsProfitPlugin.DOSE_MAP.get(item.getId());
			if (info != null && info[0] == groupId)
			{
				charges += info[1] * item.getQuantity();
			}
		}
		if (charges > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left(label)
				.right(charges + " chg")
				.rightColor(charges >= maxCharges / 2 ? GREEN : YELLOW)
				.build());
		}
	}

	private long estimateLiveCost(ItemContainer inv)
	{
		Map<Integer, Integer> start = plugin.getStartInventory();
		if (start == null || start.isEmpty())
		{
			return 0;
		}
		Map<Integer, Integer> current = new HashMap<>();
		for (Item item : inv.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			current.merge(item.getId(), item.getQuantity(), Integer::sum);
		}

		long cost = 0;
		for (Map.Entry<Integer, Integer> entry : start.entrySet())
		{
			int itemId = entry.getKey();
			int startQty = entry.getValue();
			int currentQty = current.getOrDefault(itemId, 0);
			int consumed = startQty - currentQty;
			if (consumed <= 0)
			{
				continue;
			}

			int[] doseInfo = BarrowsProfitPlugin.DOSE_MAP.get(itemId);
			if (doseInfo != null)
			{
				long pricePerCharge = Math.max(1, (long) itemManager.getItemPrice(doseInfo[3]) / doseInfo[2]);
				cost += pricePerCharge * consumed * doseInfo[1];
			}
			else
			{
				int canonId = itemManager.canonicalize(itemId);
				cost += (long) itemManager.getItemPrice(canonId) * consumed;
			}
		}
		return cost;
	}
}
