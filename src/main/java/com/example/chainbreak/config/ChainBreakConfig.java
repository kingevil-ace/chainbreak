package com.example.chainbreak.config;

import com.example.chainbreak.ChainBreakMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ChainBreakConfig {
	public static final int MIN_MAX_BLOCKS = 128;
	public static final int MAX_MAX_BLOCKS = 512;
	public static final int DEFAULT_MAX_BLOCKS = 256;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static volatile ChainBreakConfig INSTANCE = new ChainBreakConfig();

	public enum ActivationMode {
		ALWAYS_EXCEPT_SNEAK,
		ALWAYS,
		ONLY_WHEN_SNEAKING
	}

	public volatile boolean enabled = true;
	public volatile int maxBlocks = DEFAULT_MAX_BLOCKS;
	public volatile ActivationMode activationMode = ActivationMode.ALWAYS_EXCEPT_SNEAK;
	public volatile boolean coalesceDrops = true;

	public volatile boolean autoToolEnabled = true;
	public volatile boolean autoToolSearchInventory = true;
	public volatile boolean autoToolPreferShears = true;
	public volatile boolean autoToolReturnSlot = false;

	public static ChainBreakConfig getInstance() {
		return INSTANCE;
	}

	public static int clampMaxBlocks(int value) {
		return Math.max(MIN_MAX_BLOCKS, Math.min(MAX_MAX_BLOCKS, value));
	}

	public static Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("chainbreak.json");
	}

	public static synchronized void load() {
		Path path = getConfigPath();
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				ChainBreakConfig loaded = GSON.fromJson(reader, ChainBreakConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					INSTANCE = loaded;
				} else {
					INSTANCE = new ChainBreakConfig();
					save();
				}
			} catch (Exception e) {
				ChainBreakMod.LOGGER.error("Failed to read chainbreak.json, resetting defaults.", e);
				INSTANCE = new ChainBreakConfig();
				save();
			}
		} else {
			INSTANCE = new ChainBreakConfig();
			save();
		}
	}

	public static synchronized void save() {
		INSTANCE.sanitize();
		Path path = getConfigPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(INSTANCE, writer);
			}
		} catch (IOException e) {
			ChainBreakMod.LOGGER.error("Failed to save chainbreak.json.", e);
		}
	}

	public synchronized void resetDefaults() {
		this.enabled = true;
		this.maxBlocks = DEFAULT_MAX_BLOCKS;
		this.activationMode = ActivationMode.ALWAYS_EXCEPT_SNEAK;
		this.coalesceDrops = true;
		this.autoToolEnabled = true;
		this.autoToolSearchInventory = true;
		this.autoToolPreferShears = true;
		this.autoToolReturnSlot = false;
		save();
	}

	private void sanitize() {
		this.maxBlocks = clampMaxBlocks(this.maxBlocks);
		if (this.activationMode == null) {
			this.activationMode = ActivationMode.ALWAYS_EXCEPT_SNEAK;
		}
	}
}
