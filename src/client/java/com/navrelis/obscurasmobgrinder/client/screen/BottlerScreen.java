package com.navrelis.obscurasmobgrinder.client.screen;

import com.navrelis.obscurasmobgrinder.bottler.XpBottlerBlockEntity;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BottlerScreen extends MachineScreen<XpBottlerMenu> {
	public BottlerScreen(XpBottlerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "xp_bottler", 166);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		super.renderBg(graphics, partialTick, mouseX, mouseY);
		XpBottlerBlockEntity bottler = machine(XpBottlerBlockEntity.class);

		if (bottler != null) {
			renderGauge(graphics, bottler.tankVariant(), bottler.tankAmount(), XpBottlerBlockEntity.TANK_CAPACITY);
		}
	}

	@Override
	protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderTooltip(graphics, mouseX, mouseY);
		XpBottlerBlockEntity bottler = machine(XpBottlerBlockEntity.class);

		if (bottler != null) {
			renderGaugeTooltip(graphics, mouseX, mouseY, bottler.tankVariant(), bottler.tankAmount(),
					XpBottlerBlockEntity.TANK_CAPACITY);
		}
	}
}
