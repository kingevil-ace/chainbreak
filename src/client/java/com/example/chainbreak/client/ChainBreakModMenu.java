package com.example.chainbreak.client;

import com.example.chainbreak.client.gui.ChainBreakConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ChainBreakModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ChainBreakConfigScreen::new;
	}
}
