package com.example.chainbreak;

import com.example.chainbreak.config.ChainBreakConfig;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChainBreakMod implements ModInitializer {
	public static final String MOD_ID = "chainbreak";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ChainBreakConfig.load();
		LOGGER.info("ChainBreak initialized (enabled={}, maxBlocks={}).",
				ChainBreakConfig.getInstance().enabled,
				ChainBreakConfig.getInstance().maxBlocks);
	}
}
