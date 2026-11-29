package com.example.chainbreak.client;

import com.example.chainbreak.client.autotool.AutoToolHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class ChainBreakModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(AutoToolHandler::onClientTick);
	}
}
