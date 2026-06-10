package com.barrowsprofit;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("barrowsprofit")
public interface BarrowsProfitConfig extends Config
{
	@ConfigItem(
		keyName = "tripHistory",
		name = "",
		description = "",
		hidden = true
	)
	default String tripHistory()
	{
		return "[]";
	}
}
