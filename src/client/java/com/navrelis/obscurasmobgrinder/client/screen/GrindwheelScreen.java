package com.navrelis.obscurasmobgrinder.client.screen;

import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlockEntity;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

public class GrindwheelScreen extends MachineScreen<GrindwheelMenu> {
	/** In slot order. */
	private static final String[] UPGRADES = {"sharpness", "looting", "fire_aspect", "smite", "arthropods", "beheading"};

	private Button targetsButton;

	public GrindwheelScreen(GrindwheelMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "mob_grindwheel", 166);
	}

	@Override
	protected void init() {
		super.init();
		targetsButton = addButton(Component.empty(), 90, 66, 78, 14, GrindwheelMenu.BUTTON_TARGETS);
		updateWidgets();
	}

	@Override
	protected void updateWidgets() {
		GrindwheelBlockEntity grindwheel = machine(GrindwheelBlockEntity.class);
		targetsButton.visible = grindwheel != null;

		if (grindwheel != null) {
			String key = KEY + "targets_" + grindwheel.targetMode().name().toLowerCase(Locale.ROOT);
			targetsButton.setMessage(Component.translatable(key));
			targetsButton.setTooltip(Tooltip.create(Component.translatable(key + "_tooltip")));
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		super.renderBg(graphics, partialTick, mouseX, mouseY);

		for (int i = 0; i < UPGRADES.length; i++) {
			ghost(graphics, i, "grindwheel_" + UPGRADES[i] + "_upgrade");
		}
	}
}
