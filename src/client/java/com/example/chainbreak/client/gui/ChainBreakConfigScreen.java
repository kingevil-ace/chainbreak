package com.example.chainbreak.client.gui;

import com.example.chainbreak.config.ChainBreakConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ChainBreakConfigScreen extends Screen {
	private static final int[] PRESET_LIMITS = {128, 256, 384, 512};

	private final Screen parent;
	private Button enabledButton;
	private Button coalesceDropsButton;
	private MaxBlocksSlider maxBlocksSlider;
	private EditBox maxBlocksBox;
	private Button activationModeButton;
	private Button autoToolEnabledButton;
	private Button autoToolPreferShearsButton;
	private Button autoToolSearchInvButton;
	private Button autoToolReturnSlotButton;
	private boolean syncingInput = false;

	public ChainBreakConfigScreen(Screen parent) {
		super(Component.translatable("chainbreak.config.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();

		ChainBreakConfig config = ChainBreakConfig.getInstance();
		int centerX = this.width / 2;
		int panelW = Math.min(300, this.width - 20);
		int leftX = centerX - panelW / 2;
		int halfGap = 6;
		int halfW = (panelW - halfGap) / 2;
		int rightColX = leftX + halfW + halfGap;

		this.addRenderableWidget(new StringWidget(leftX, 12, panelW, 12, this.title, this.font));

		int y = 32;

		this.enabledButton = Button.builder(
				toggleText("chainbreak.config.enabled", config.enabled),
				btn -> {
					config.enabled = !config.enabled;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.enabled", config.enabled));
				}
		).bounds(leftX, y, halfW, 20).build();
		this.addRenderableWidget(this.enabledButton);

		this.coalesceDropsButton = Button.builder(
				toggleText("chainbreak.config.coalesce", config.coalesceDrops),
				btn -> {
					config.coalesceDrops = !config.coalesceDrops;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.coalesce", config.coalesceDrops));
				}
		).bounds(rightColX, y, halfW, 20).build();
		this.addRenderableWidget(this.coalesceDropsButton);

		y += 24;
		this.maxBlocksSlider = new MaxBlocksSlider(leftX, y, panelW, 20, config.maxBlocks);
		this.addRenderableWidget(this.maxBlocksSlider);

		y += 24;
		int labelW = 54;
		int boxW = 46;
		int gap = 4;
		this.addRenderableWidget(new StringWidget(
				leftX, y + 5, labelW, 12,
				Component.translatable("chainbreak.config.limit_label").withStyle(ChatFormatting.YELLOW),
				this.font
		));

		this.maxBlocksBox = new EditBox(
				this.font, leftX + labelW, y + 1, boxW, 18,
				Component.translatable("chainbreak.config.limit_label")
		);
		this.maxBlocksBox.setMaxLength(3);
		this.maxBlocksBox.setValue(String.valueOf(config.maxBlocks));
		this.maxBlocksBox.setResponder(val -> {
			if (this.syncingInput) {
				return;
			}
			String trimmed = val.trim();
			if (trimmed.isEmpty()) {
				return;
			}
			try {
				int parsed = Integer.parseInt(trimmed);
				if (parsed >= ChainBreakConfig.MIN_MAX_BLOCKS && parsed <= ChainBreakConfig.MAX_MAX_BLOCKS) {
					config.maxBlocks = parsed;
					ChainBreakConfig.save();
					if (this.maxBlocksSlider != null) {
						this.maxBlocksSlider.setBlocks(parsed);
					}
				}
			} catch (NumberFormatException ignored) {
			}
		});
		this.addRenderableWidget(this.maxBlocksBox);

		int presetStartX = leftX + labelW + boxW + gap;
		int presetTotalW = panelW - (labelW + boxW + gap);
		int presetW = (presetTotalW - gap * (PRESET_LIMITS.length - 1)) / PRESET_LIMITS.length;
		for (int i = 0; i < PRESET_LIMITS.length; i++) {
			int preset = PRESET_LIMITS[i];
			int px = presetStartX + i * (presetW + gap);
			this.addRenderableWidget(Button.builder(
					Component.literal(String.valueOf(preset)),
					btn -> applyMaxBlocks(preset)
			).bounds(px, y, presetW, 20).build());
		}

		y += 24;
		this.activationModeButton = Button.builder(
				activationModeText(config),
				btn -> {
					config.activationMode = nextActivationMode(config.activationMode);
					ChainBreakConfig.save();
					btn.setMessage(activationModeText(config));
				}
		).bounds(leftX, y, panelW, 20).build();
		this.addRenderableWidget(this.activationModeButton);

		y += 28;
		this.addRenderableWidget(new StringWidget(
				leftX, y, panelW, 12,
				Component.translatable("chainbreak.config.section.auto_tool")
						.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
				this.font
		));

		y += 14;
		this.autoToolEnabledButton = Button.builder(
				toggleText("chainbreak.config.auto_tool", config.autoToolEnabled),
				btn -> {
					config.autoToolEnabled = !config.autoToolEnabled;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.auto_tool", config.autoToolEnabled));
				}
		).bounds(leftX, y, halfW, 20).build();
		this.addRenderableWidget(this.autoToolEnabledButton);

		this.autoToolPreferShearsButton = Button.builder(
				toggleText("chainbreak.config.prefer_shears", config.autoToolPreferShears),
				btn -> {
					config.autoToolPreferShears = !config.autoToolPreferShears;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.prefer_shears", config.autoToolPreferShears));
				}
		).bounds(rightColX, y, halfW, 20).build();
		this.addRenderableWidget(this.autoToolPreferShearsButton);

		y += 24;
		this.autoToolSearchInvButton = Button.builder(
				toggleText("chainbreak.config.search_inv", config.autoToolSearchInventory),
				btn -> {
					config.autoToolSearchInventory = !config.autoToolSearchInventory;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.search_inv", config.autoToolSearchInventory));
				}
		).bounds(leftX, y, halfW, 20).build();
		this.addRenderableWidget(this.autoToolSearchInvButton);

		this.autoToolReturnSlotButton = Button.builder(
				toggleText("chainbreak.config.return_slot", config.autoToolReturnSlot),
				btn -> {
					config.autoToolReturnSlot = !config.autoToolReturnSlot;
					ChainBreakConfig.save();
					btn.setMessage(toggleText("chainbreak.config.return_slot", config.autoToolReturnSlot));
				}
		).bounds(rightColX, y, halfW, 20).build();
		this.addRenderableWidget(this.autoToolReturnSlotButton);

		int bottomY = Math.min(this.height - 24, y + 28);
		int resetW = 100;
		int doneW = 140;
		int bottomGap = 10;
		int bottomStartX = centerX - (resetW + doneW + bottomGap) / 2;

		this.addRenderableWidget(Button.builder(
				Component.translatable("chainbreak.config.reset").withStyle(ChatFormatting.YELLOW),
				btn -> {
					config.resetDefaults();
					refreshWidgets();
				}
		).bounds(bottomStartX, bottomY, resetW, 20).build());

		this.addRenderableWidget(Button.builder(
				CommonComponents.GUI_DONE,
				btn -> this.onClose()
		).bounds(bottomStartX + resetW + bottomGap, bottomY, doneW, 20).build());
	}

	private void applyMaxBlocks(int rawValue) {
		int clamped = ChainBreakConfig.clampMaxBlocks(rawValue);
		ChainBreakConfig config = ChainBreakConfig.getInstance();
		config.maxBlocks = clamped;
		ChainBreakConfig.save();

		if (this.maxBlocksSlider != null) {
			this.maxBlocksSlider.setBlocks(clamped);
		}
		if (this.maxBlocksBox != null) {
			this.syncingInput = true;
			this.maxBlocksBox.setValue(String.valueOf(clamped));
			this.syncingInput = false;
		}
	}

	private void commitEditBoxIfNeeded() {
		if (this.maxBlocksBox == null) {
			return;
		}
		try {
			int parsed = Integer.parseInt(this.maxBlocksBox.getValue().trim());
			applyMaxBlocks(parsed);
		} catch (NumberFormatException ignored) {
			applyMaxBlocks(ChainBreakConfig.getInstance().maxBlocks);
		}
	}

	private void refreshWidgets() {
		ChainBreakConfig config = ChainBreakConfig.getInstance();
		if (this.enabledButton != null) {
			this.enabledButton.setMessage(toggleText("chainbreak.config.enabled", config.enabled));
		}
		if (this.coalesceDropsButton != null) {
			this.coalesceDropsButton.setMessage(toggleText("chainbreak.config.coalesce", config.coalesceDrops));
		}
		if (this.maxBlocksSlider != null) {
			this.maxBlocksSlider.setBlocks(config.maxBlocks);
		}
		if (this.maxBlocksBox != null) {
			this.syncingInput = true;
			this.maxBlocksBox.setValue(String.valueOf(config.maxBlocks));
			this.syncingInput = false;
		}
		if (this.activationModeButton != null) {
			this.activationModeButton.setMessage(activationModeText(config));
		}
		if (this.autoToolEnabledButton != null) {
			this.autoToolEnabledButton.setMessage(toggleText("chainbreak.config.auto_tool", config.autoToolEnabled));
		}
		if (this.autoToolPreferShearsButton != null) {
			this.autoToolPreferShearsButton.setMessage(toggleText("chainbreak.config.prefer_shears", config.autoToolPreferShears));
		}
		if (this.autoToolSearchInvButton != null) {
			this.autoToolSearchInvButton.setMessage(toggleText("chainbreak.config.search_inv", config.autoToolSearchInventory));
		}
		if (this.autoToolReturnSlotButton != null) {
			this.autoToolReturnSlotButton.setMessage(toggleText("chainbreak.config.return_slot", config.autoToolReturnSlot));
		}
	}

	private static ChainBreakConfig.ActivationMode nextActivationMode(ChainBreakConfig.ActivationMode current) {
		if (current == null) {
			return ChainBreakConfig.ActivationMode.ALWAYS_EXCEPT_SNEAK;
		}
		return switch (current) {
			case ALWAYS_EXCEPT_SNEAK -> ChainBreakConfig.ActivationMode.ALWAYS;
			case ALWAYS -> ChainBreakConfig.ActivationMode.ONLY_WHEN_SNEAKING;
			case ONLY_WHEN_SNEAKING -> ChainBreakConfig.ActivationMode.ALWAYS_EXCEPT_SNEAK;
		};
	}

	private static Component toggleText(String key, boolean value) {
		Component state = Component.translatable(value ? "chainbreak.config.on" : "chainbreak.config.off")
				.withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
		return Component.translatable(key, state);
	}

	private static Component activationModeText(ChainBreakConfig config) {
		ChainBreakConfig.ActivationMode mode = config.activationMode != null
				? config.activationMode
				: ChainBreakConfig.ActivationMode.ALWAYS_EXCEPT_SNEAK;
		Component label = switch (mode) {
			case ALWAYS_EXCEPT_SNEAK -> Component.translatable("chainbreak.config.activation.always_except_sneak")
					.withStyle(ChatFormatting.GREEN);
			case ALWAYS -> Component.translatable("chainbreak.config.activation.always")
					.withStyle(ChatFormatting.AQUA);
			case ONLY_WHEN_SNEAKING -> Component.translatable("chainbreak.config.activation.only_when_sneaking")
					.withStyle(ChatFormatting.YELLOW);
		};
		return Component.translatable("chainbreak.config.activation", label);
	}

	@Override
	public void onClose() {
		commitEditBoxIfNeeded();
		if (this.minecraft != null && this.minecraft.gui != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}

	private final class MaxBlocksSlider extends AbstractSliderButton {
		MaxBlocksSlider(int x, int y, int width, int height, int initialBlocks) {
			super(x, y, width, height, Component.empty(), toSliderValue(initialBlocks));
			this.updateMessage();
		}

		private static double toSliderValue(int blocks) {
			int clamped = ChainBreakConfig.clampMaxBlocks(blocks);
			return (double) (clamped - ChainBreakConfig.MIN_MAX_BLOCKS)
					/ (double) (ChainBreakConfig.MAX_MAX_BLOCKS - ChainBreakConfig.MIN_MAX_BLOCKS);
		}

		int getBlocks() {
			int range = ChainBreakConfig.MAX_MAX_BLOCKS - ChainBreakConfig.MIN_MAX_BLOCKS;
			return ChainBreakConfig.clampMaxBlocks(
					ChainBreakConfig.MIN_MAX_BLOCKS + (int) Math.round(this.value * range)
			);
		}

		void setBlocks(int blocks) {
			this.value = toSliderValue(blocks);
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			Component count = Component.literal(String.valueOf(getBlocks()))
					.withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
			this.setMessage(Component.translatable("chainbreak.config.max_blocks", count)
					.withStyle(ChatFormatting.YELLOW));
		}

		@Override
		protected void applyValue() {
			int blocks = getBlocks();
			ChainBreakConfig config = ChainBreakConfig.getInstance();
			config.maxBlocks = blocks;
			ChainBreakConfig.save();

			if (ChainBreakConfigScreen.this.maxBlocksBox != null) {
				ChainBreakConfigScreen.this.syncingInput = true;
				ChainBreakConfigScreen.this.maxBlocksBox.setValue(String.valueOf(blocks));
				ChainBreakConfigScreen.this.syncingInput = false;
			}
		}
	}
}
