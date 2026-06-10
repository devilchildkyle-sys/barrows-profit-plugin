package com.barrowsprofit;

import java.util.List;

class TripResult
{
	final List<LineItem> supplies;
	final List<LineItem> loot;
	final long totalCost;
	final long totalLoot;
	final long netProfit;

	TripResult(List<LineItem> supplies, List<LineItem> loot, long totalCost, long totalLoot)
	{
		this.supplies = supplies;
		this.loot = loot;
		this.totalCost = totalCost;
		this.totalLoot = totalLoot;
		this.netProfit = totalLoot - totalCost;
	}

	static class LineItem
	{
		final String name;
		final int quantity;
		final long value;

		LineItem(String name, int quantity, long value)
		{
			this.name = name;
			this.quantity = quantity;
			this.value = value;
		}
	}
}
