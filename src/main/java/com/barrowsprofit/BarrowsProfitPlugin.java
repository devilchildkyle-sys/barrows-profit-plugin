package com.barrowsprofit;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.api.NPC;
import net.runelite.api.NpcID;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Barrows Profit Tracker",
	description = "Tracks profit and loss for Barrows runs",
	tags = {"barrows", "profit", "tracker", "pvm", "loss"},
	enabledByDefault = false
)
public class BarrowsProfitPlugin extends Plugin
{
	private static final int BARROWS_REGION = 14131;
	private static final int BARROWS_CRYPT_REGION = 14231;
	private static final String CONFIG_GROUP = "barrowsprofit";
	private static final String CONFIG_KEY_HISTORY = "tripHistory";
	private static final int MAX_TRIPS = 200;

	static final Map<Integer, int[]> DOSE_MAP = new HashMap<>();
	static final Map<Integer, String> GROUP_NAMES = new HashMap<>();

	static
	{
		registerGroup(0, "Prayer Potion", 4, ItemID.PRAYER_POTION4,
			ItemID.PRAYER_POTION4, ItemID.PRAYER_POTION3, ItemID.PRAYER_POTION2, ItemID.PRAYER_POTION1);
		registerGroup(1, "Super Restore", 4, ItemID.SUPER_RESTORE4,
			ItemID.SUPER_RESTORE4, ItemID.SUPER_RESTORE3, ItemID.SUPER_RESTORE2, ItemID.SUPER_RESTORE1);
		registerGroup(2, "Blighted Super Restore", 4, ItemID.BLIGHTED_SUPER_RESTORE4,
			ItemID.BLIGHTED_SUPER_RESTORE4, ItemID.BLIGHTED_SUPER_RESTORE3,
			ItemID.BLIGHTED_SUPER_RESTORE2, ItemID.BLIGHTED_SUPER_RESTORE1);
		registerGroup(3, "Ranging Potion", 4, ItemID.RANGING_POTION4,
			ItemID.RANGING_POTION4, ItemID.RANGING_POTION3, ItemID.RANGING_POTION2, ItemID.RANGING_POTION1);
		registerGroup(4, "Super Combat Potion", 4, ItemID.SUPER_COMBAT_POTION4,
			ItemID.SUPER_COMBAT_POTION4, ItemID.SUPER_COMBAT_POTION3,
			ItemID.SUPER_COMBAT_POTION2, ItemID.SUPER_COMBAT_POTION1);
		registerGroup(5, "Saradomin Brew", 4, ItemID.SARADOMIN_BREW4,
			ItemID.SARADOMIN_BREW4, ItemID.SARADOMIN_BREW3, ItemID.SARADOMIN_BREW2, ItemID.SARADOMIN_BREW1);
		registerGroup(6, "Divine Super Combat", 4, ItemID.DIVINE_SUPER_COMBAT_POTION4,
			ItemID.DIVINE_SUPER_COMBAT_POTION4, ItemID.DIVINE_SUPER_COMBAT_POTION3,
			ItemID.DIVINE_SUPER_COMBAT_POTION2, ItemID.DIVINE_SUPER_COMBAT_POTION1);
		registerGroup(7, "Divine Ranging Potion", 4, ItemID.DIVINE_RANGING_POTION4,
			ItemID.DIVINE_RANGING_POTION4, ItemID.DIVINE_RANGING_POTION3,
			ItemID.DIVINE_RANGING_POTION2, ItemID.DIVINE_RANGING_POTION1);
		registerGroup(8, "Forgotten Brew", 4, ItemID.FORGOTTEN_BREW4,
			ItemID.FORGOTTEN_BREW4, ItemID.FORGOTTEN_BREW3, ItemID.FORGOTTEN_BREW2, ItemID.FORGOTTEN_BREW1);
		registerGroup(10, "Ring of Dueling", 8, ItemID.RING_OF_DUELING8,
			ItemID.RING_OF_DUELING8, ItemID.RING_OF_DUELING7, ItemID.RING_OF_DUELING6,
			ItemID.RING_OF_DUELING5, ItemID.RING_OF_DUELING4, ItemID.RING_OF_DUELING3,
			ItemID.RING_OF_DUELING2, ItemID.RING_OF_DUELING1);
		registerGroup(11, "Amulet of Glory", 6, ItemID.AMULET_OF_GLORY6,
			ItemID.AMULET_OF_GLORY6, ItemID.AMULET_OF_GLORY5, ItemID.AMULET_OF_GLORY4,
			ItemID.AMULET_OF_GLORY3, ItemID.AMULET_OF_GLORY2, ItemID.AMULET_OF_GLORY1);
		registerGroup(12, "Combat Bracelet", 6, ItemID.COMBAT_BRACELET6,
			ItemID.COMBAT_BRACELET6, ItemID.COMBAT_BRACELET5, ItemID.COMBAT_BRACELET4,
			ItemID.COMBAT_BRACELET3, ItemID.COMBAT_BRACELET2, ItemID.COMBAT_BRACELET1);
	}

	// ── Bank checklist item sets ─────────────────────────────────────────────
	private static final Set<Integer> PRAYER_IDS = new HashSet<>(java.util.Arrays.asList(
		ItemID.PRAYER_POTION4, ItemID.PRAYER_POTION3, ItemID.PRAYER_POTION2, ItemID.PRAYER_POTION1
	));
	private static final Set<Integer> MAGIC_POT_IDS = new HashSet<>(java.util.Arrays.asList(
		ItemID.MAGIC_POTION4, ItemID.MAGIC_POTION3, ItemID.MAGIC_POTION2, ItemID.MAGIC_POTION1
	));
	private static final Set<Integer> FOOD_IDS = new HashSet<>(java.util.Arrays.asList(
		ItemID.SHARK, ItemID.LOBSTER, ItemID.COOKED_KARAMBWAN, ItemID.MONKFISH,
		ItemID.DARK_CRAB, ItemID.MANTA_RAY, ItemID.ANGLERFISH
	));
	private static final Set<Integer> RUNE_IDS = new HashSet<>(java.util.Arrays.asList(
		ItemID.DEATH_RUNE, ItemID.BLOOD_RUNE, ItemID.CHAOS_RUNE, ItemID.MIND_RUNE,
		ItemID.FIRE_RUNE, ItemID.WATER_RUNE, ItemID.AIR_RUNE, ItemID.EARTH_RUNE,
		ItemID.NATURE_RUNE, ItemID.LAW_RUNE, ItemID.COSMIC_RUNE
	));

	private static void registerGroup(int groupId, String name, int maxCharges, int priceItemId, int... itemIds)
	{
		GROUP_NAMES.put(groupId, name);
		for (int i = 0; i < itemIds.length; i++)
		{
			DOSE_MAP.put(itemIds[i], new int[]{groupId, maxCharges - i, maxCharges, priceItemId});
		}
	}

	@Inject private Client client;
	@Inject private ItemManager itemManager;
	@Inject private ClientToolbar clientToolbar;
	@Inject private OverlayManager overlayManager;
	@Inject private ChatMessageManager chatMessageManager;
	@Inject private ConfigManager configManager;
	@Inject private Gson gson;
	@Inject private BarrowsProfitOverlay overlay;

	private BarrowsProfitPanel panel;
	private NavigationButton navButton;

	private final List<TripRecord> tripHistory = new ArrayList<>();

	@Getter
	private boolean tripActive = false;
	private boolean arrivedAtBarrows = false;

	@Getter
	private long tripStartTime = 0;

	private static final Set<Integer> BARROWS_SKELETON_IDS = new HashSet<>(
		java.util.Arrays.asList(
			NpcID.SKELETON_1685, NpcID.SKELETON_1686, NpcID.SKELETON_1687, NpcID.SKELETON_1688
		)
	);

	@Getter
	private int skeletonKills = 0;
	@Getter
	private int bloodwormKills = 0;

	private final Set<Integer> attackedNpcIndices = new HashSet<>();

	@Getter
	private Map<Integer, Integer> startInventory = new HashMap<>();
	private Map<Integer, Integer> lastKnownInventory = new HashMap<>();
	private int lastKnownTabCount = 0;

	@Provides
	BarrowsProfitConfig provideConfig(ConfigManager cm)
	{
		return cm.getConfig(BarrowsProfitConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new BarrowsProfitPanel();
		panel.setClearCallback(this::clearHistory);

		navButton = NavigationButton.builder()
			.tooltip("Barrows Profit Tracker")
			.icon(buildIcon())
			.priority(5)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(overlay);

		loadHistory();
		panel.loadRecords(tripHistory);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
		tripActive = false;
		arrivedAtBarrows = false;
		startInventory.clear();
		lastKnownInventory.clear();
		lastKnownTabCount = 0;
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!tripActive
			&& event.getMenuOption().equalsIgnoreCase("break")
			&& event.getItemId() == ItemID.BARROWS_TELEPORT)
		{
			startTrip(snapshotInventory());
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (!tripActive)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		if (player == null || player.getWorldLocation().getRegionID() != BARROWS_CRYPT_REGION)
		{
			return;
		}
		NPC npc = event.getNpc();
		if (!npc.isDead())
		{
			return;
		}
		if (!attackedNpcIndices.remove(npc.getIndex()))
		{
			return;
		}
		int id = npc.getId();
		if (id == NpcID.BLOODWORM)
		{
			bloodwormKills++;
		}
		else if (BARROWS_SKELETON_IDS.contains(id))
		{
			skeletonKills++;
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int id = event.getContainerId();

		if (id == InventoryID.INVENTORY.getId())
		{
			if (!tripActive)
			{
				ItemContainer container = event.getItemContainer();
				int currentTabCount = countItem(container, ItemID.BARROWS_TELEPORT);
				if (lastKnownTabCount > 0 && currentTabCount < lastKnownTabCount && !lastKnownInventory.isEmpty())
				{
					startTrip(new HashMap<>(lastKnownInventory));
				}
			}
		}
		else if (id == InventoryID.BANK.getId())
		{
			refreshBankChecklist(event.getItemContainer());
		}
	}

	private void refreshBankChecklist(ItemContainer bank)
	{
		boolean hasPrayer = false;
		boolean hasMagicPot = false;
		boolean hasBarrowsTab = false;
		boolean hasFood = false;
		boolean hasSpade = false;
		boolean hasRod = false;
		boolean hasRunes = false;

		for (Item item : bank.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			int itemId = item.getId();
			if (PRAYER_IDS.contains(itemId))
			{
				hasPrayer = true;
			}
			if (MAGIC_POT_IDS.contains(itemId))
			{
				hasMagicPot = true;
			}
			if (itemId == ItemID.BARROWS_TELEPORT)
			{
				hasBarrowsTab = true;
			}
			if (FOOD_IDS.contains(itemId))
			{
				hasFood = true;
			}
			if (itemId == ItemID.SPADE)
			{
				hasSpade = true;
			}
			int[] doseInfo = DOSE_MAP.get(itemId);
			if (doseInfo != null && doseInfo[0] == 10)
			{
				hasRod = true;
			}
			if (RUNE_IDS.contains(itemId))
			{
				hasRunes = true;
			}
		}

		Map<String, Boolean> checklist = new LinkedHashMap<>();
		checklist.put("Prayer Potion", hasPrayer);
		checklist.put("Magic Potion", hasMagicPot);
		checklist.put("Barrows Teleport", hasBarrowsTab);
		checklist.put("Food", hasFood);
		checklist.put("Spade", hasSpade);
		checklist.put("Ring of Dueling", hasRod);
		checklist.put("Runes", hasRunes);

		panel.updateChecklist(checklist);
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		Map<Integer, Integer> snap = snapshotInventory();
		lastKnownInventory = snap;
		lastKnownTabCount = snap.getOrDefault(ItemID.BARROWS_TELEPORT, 0);

		if (!tripActive)
		{
			return;
		}

		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}

		if (player.getWorldLocation().getRegionID() == BARROWS_CRYPT_REGION)
		{
			Actor target = player.getInteracting();
			if (target instanceof NPC)
			{
				NPC npc = (NPC) target;
				int id = npc.getId();
				if (id == NpcID.BLOODWORM || BARROWS_SKELETON_IDS.contains(id))
				{
					attackedNpcIndices.add(npc.getIndex());
				}
			}
		}

		int region = player.getWorldLocation().getRegionID();
		boolean inBarrows = region == BARROWS_REGION || region == BARROWS_CRYPT_REGION;

		if (!arrivedAtBarrows && inBarrows)
		{
			arrivedAtBarrows = true;
		}
		else if (arrivedAtBarrows && !inBarrows)
		{
			endTrip();
		}
	}

	private void startTrip(Map<Integer, Integer> inventorySnapshot)
	{
		tripActive = true;
		arrivedAtBarrows = false;
		tripStartTime = System.currentTimeMillis();
		skeletonKills = 0;
		bloodwormKills = 0;
		attackedNpcIndices.clear();
		startInventory = inventorySnapshot;
		panel.onTripStarted();
		sendChatMessage("<col=00c853>Barrows Profit Tracker:</col> Trip started! Inventory recorded.");
		log.debug("Barrows trip started, {} item types in snapshot", startInventory.size());
	}

	private void endTrip()
	{
		tripActive = false;
		arrivedAtBarrows = false;

		Map<Integer, Integer> endInventory = snapshotInventory();
		TripResult result = calculateResult(startInventory, endInventory);
		long durationSeconds = (System.currentTimeMillis() - tripStartTime) / 1000;
		TripRecord record = TripRecord.from(result, durationSeconds);

		tripHistory.add(0, record);
		if (tripHistory.size() > MAX_TRIPS)
		{
			tripHistory.subList(MAX_TRIPS, tripHistory.size()).clear();
		}
		saveHistory();
		panel.addTrip(record);

		String color = result.netProfit >= 0 ? "00c853" : "ff1744";
		String profitStr = (result.netProfit >= 0 ? "+" : "") + BarrowsProfitPanel.formatGp(result.netProfit);
		sendChatMessage("<col=00c853>Barrows Profit Tracker:</col> Trip ended!"
			+ " Net: <col=" + color + ">" + profitStr + "</col>"
			+ "  Loot: <col=00c853>+" + BarrowsProfitPanel.formatGp(result.totalLoot) + "</col>"
			+ "  Cost: <col=ff1744>-" + BarrowsProfitPanel.formatGp(result.totalCost) + "</col>");

		log.debug("Trip ended. Loot={} gp, Cost={} gp, Net={} gp",
			result.totalLoot, result.totalCost, result.netProfit);
		startInventory.clear();
	}

	private void clearHistory()
	{
		tripHistory.clear();
		configManager.setConfiguration(CONFIG_GROUP, CONFIG_KEY_HISTORY, "[]");
		panel.clearAll();
	}

	private void loadHistory()
	{
		try
		{
			String json = configManager.getConfiguration(CONFIG_GROUP, CONFIG_KEY_HISTORY);
			if (json == null || json.isEmpty() || json.equals("[]"))
			{
				return;
			}
			Type listType = new TypeToken<List<TripRecord>>()
			{
			}.getType();
			List<TripRecord> loaded = gson.fromJson(json, listType);
			if (loaded != null)
			{
				tripHistory.addAll(loaded);
			}
		}
		catch (Exception e)
		{
			log.warn("Failed to load barrows trip history", e);
		}
	}

	private void saveHistory()
	{
		try
		{
			String json = gson.toJson(tripHistory);
			configManager.setConfiguration(CONFIG_GROUP, CONFIG_KEY_HISTORY, json);
		}
		catch (Exception e)
		{
			log.warn("Failed to save barrows trip history", e);
		}
	}

	private void sendChatMessage(String message)
	{
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.GAMEMESSAGE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	private Map<Integer, Integer> snapshotInventory()
	{
		ItemContainer inv = client.getItemContainer(InventoryID.INVENTORY);
		if (inv == null)
		{
			return new HashMap<>();
		}
		return snapshotFromContainer(inv);
	}

	private Map<Integer, Integer> snapshotFromContainer(ItemContainer container)
	{
		Map<Integer, Integer> snapshot = new HashMap<>();
		for (Item item : container.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			snapshot.merge(item.getId(), item.getQuantity(), Integer::sum);
		}
		return snapshot;
	}

	private int countItem(ItemContainer container, int targetId)
	{
		int count = 0;
		for (Item item : container.getItems())
		{
			if (item != null && item.getId() == targetId)
			{
				count += item.getQuantity();
			}
		}
		return count;
	}

	TripResult calculateResult(Map<Integer, Integer> start, Map<Integer, Integer> end)
	{
		Set<Integer> allIds = new HashSet<>();
		allIds.addAll(start.keySet());
		allIds.addAll(end.keySet());

		Set<Integer> processedGroups = new HashSet<>();
		List<TripResult.LineItem> supplies = new ArrayList<>();
		List<TripResult.LineItem> loot = new ArrayList<>();
		long totalCost = 0;
		long totalLoot = 0;

		for (int itemId : allIds)
		{
			int[] doseInfo = DOSE_MAP.get(itemId);

			if (doseInfo != null)
			{
				int groupId = doseInfo[0];
				if (processedGroups.contains(groupId))
				{
					continue;
				}
				processedGroups.add(groupId);

				int maxCharges = doseInfo[2];
				int priceItemId = doseInfo[3];

				int startCharges = 0;
				int endCharges = 0;
				for (Map.Entry<Integer, int[]> entry : DOSE_MAP.entrySet())
				{
					if (entry.getValue()[0] == groupId)
					{
						int vid = entry.getKey();
						int chargesPerItem = entry.getValue()[1];
						startCharges += start.getOrDefault(vid, 0) * chargesPerItem;
						endCharges += end.getOrDefault(vid, 0) * chargesPerItem;
					}
				}

				int diff = startCharges - endCharges;
				if (diff == 0)
				{
					continue;
				}

				long pricePerCharge = Math.max(1, (long) itemManager.getItemPrice(priceItemId) / maxCharges);
				String groupName = GROUP_NAMES.getOrDefault(groupId, "Unknown");
				String unit = maxCharges <= 6 ? "charge" : "dose";

				if (diff > 0)
				{
					long cost = pricePerCharge * diff;
					totalCost += cost;
					supplies.add(new TripResult.LineItem(groupName + " (" + diff + " " + unit + "s)", diff, cost));
				}
				else
				{
					long value = pricePerCharge * (-diff);
					totalLoot += value;
					loot.add(new TripResult.LineItem(groupName + " (" + (-diff) + " " + unit + "s)", -diff, value));
				}
			}
			else
			{
				int startQty = start.getOrDefault(itemId, 0);
				int endQty = end.getOrDefault(itemId, 0);
				int diff = endQty - startQty;
				if (diff == 0)
				{
					continue;
				}

				int canonId = itemManager.canonicalize(itemId);
				long price = itemManager.getItemPrice(canonId);
				String name = itemManager.getItemComposition(canonId).getName();

				if (diff < 0)
				{
					long cost = price * (-diff);
					totalCost += cost;
					supplies.add(new TripResult.LineItem(name, -diff, cost));
				}
				else
				{
					long value = price * diff;
					totalLoot += value;
					loot.add(new TripResult.LineItem(name, diff, value));
				}
			}
		}

		supplies.sort((a, b) -> Long.compare(b.value, a.value));
		loot.sort((a, b) -> Long.compare(b.value, a.value));

		return new TripResult(supplies, loot, totalCost, totalLoot);
	}

	private static BufferedImage buildIcon()
	{
		int size = 16;
		BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setColor(new Color(120, 70, 40));
		g.fillRoundRect(1, 1, 14, 14, 4, 4);
		g.setColor(new Color(220, 180, 140));
		g.fillRect(7, 3, 2, 10);
		g.fillRect(4, 6, 8, 2);
		g.dispose();
		return img;
	}
}
