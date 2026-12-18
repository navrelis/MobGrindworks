package com.navrelis.obscurasmobgrinder.client.screen;

import com.navrelis.obscurasmobgrinder.fan.MobFanBlockEntity;
import com.navrelis.obscurasmobgrinder.fan.MobFanMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FanScreen extends MachineScreen<MobFanMenu> {
	/** In slot order. */
	private static final String[] UPGRADES = {"width", "height", "range"};

	private Button areaButton;

	public FanScreen(MobFanMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "mob_fan", 166);
	}

	@Override
	protected void init() {
		super.init();
		areaButton = addRenderableWidget(Button.builder(areaText(false), button -> toggleArea())
				.bounds(leftPos + 108, topPos + 34, 60, 20)
				.build());
		updateWidgets();
	}

	private void toggleArea() {
		send(MobFanMenu.BUTTON_SHOW_AREA);
		MobFanBlockEntity fan = machine(MobFanBlockEntity.class);

		if (fan != null) {
			// Flips the box without waiting for the server.
			fan.pressButton(MobFanMenu.BUTTON_SHOW_AREA);
		}
	}

	@Override
	protected void updateWidgets() {
		MobFanBlockEntity fan = machine(MobFanBlockEntity.class);
		areaButton.visible = fan != null;

		if (fan != null) {
			areaButton.setMessage(areaText(fan.showArea()));
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		super.renderBg(graphics, partialTick, mouseX, mouseY);

		for (int i = 0; i < UPGRADES.length; i++) {
			ghost(graphics, i, "fan_" + UPGRADES[i] + "_upgrade");
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderLabels(graphics, mouseX, mouseY);

		for (int i = 0; i < UPGRADES.length; i++) {
			graphics.drawString(font, Component.translatable(KEY + "fan_" + UPGRADES[i]), 66, 22 + i * 18, TEXT_COLOR, false);
		}
	}
}
