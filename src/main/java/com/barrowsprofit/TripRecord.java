package com.barrowsprofit;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

class TripRecord
{
	long timestamp;
	long durationSeconds;
	long totalLoot;
	long totalCost;
	long netProfit;
	List<Entry> loot = new ArrayList<>();
	List<Entry> supplies = new ArrayList<>();

	static TripRecord from(TripResult result, long durationSeconds)
	{
		TripRecord r = new TripRecord();
		r.timestamp = System.currentTimeMillis();
		r.durationSeconds = durationSeconds;
		r.totalLoot = result.totalLoot;
		r.totalCost = result.totalCost;
		r.netProfit = result.netProfit;
		for (TripResult.LineItem item : result.loot)
		{
			r.loot.add(new Entry(item.name, item.quantity, item.value));
		}
		for (TripResult.LineItem item : result.supplies)
		{
			r.supplies.add(new Entry(item.name, item.quantity, item.value));
		}
		return r;
	}

	String formattedTime()
	{
		return new SimpleDateFormat("MM/dd HH:mm").format(new Date(timestamp));
	}

	String formattedDuration()
	{
		long m = durationSeconds / 60;
		long s = durationSeconds % 60;
		return String.format("%d:%02d", m, s);
	}

	static class Entry
	{
		String name;
		int quantity;
		long value;

		Entry(String name, int quantity, long value)
		{
			this.name = name;
			this.quantity = quantity;
			this.value = value;
		}
	}
}
