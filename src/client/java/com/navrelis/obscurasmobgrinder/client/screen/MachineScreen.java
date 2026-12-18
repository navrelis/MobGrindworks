package com.navrelis.obscurasmobgrinder.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import com.navrelis.obscurasmobgrinder.network.ButtonPayload;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Common part of the machine screens: background, ghost symbols, buttons and tooltips. */
abstract class MachineScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
	protected static final int TEXT_COLOR = 0x404040;
	protected static final String KEY = "gui.obscuras_mob_grinder.";

	private static final int GAUGE_X = 10;
	private static final int GAUGE_Y = 19;
	private static final int GAUGE_WIDTH = 12;
	private static final int GAUGE_HEIGHT = 52;

	private final ResourceLocation background;

	protected MachineScreen(T menu, Inventory inventory, Component title, String texture, int height) {
		super(menu, inventory, title);
		background = MobGrindworks.id("textures/gui/" + texture + ".png");
		imageHeight = height;
		inventoryLabelY = height - 94;
	}

	@Override
	protected void init() {
		super.init();
		titleLabelX = (imageWidth - font.width(title)) / 2;
	}

	/** The menu's block entity, or null while the client level has none of that type there. */
	@Nullable
	protected <B extends BlockEntity> B machine(Class<B> type) {
		BlockEntity entity = minecraft.level == null ? null : minecraft.level.getBlockEntity(menu.pos());
		return type.isInstance(entity) ? type.cast(entity) : null;
	}

	/** A button at panel coordinates that only tells the server; its text follows the synced data. */
	protected Button addButton(Component text, int x, int y, int width, int height, int id) {
		return addRenderableWidget(Button.builder(text, button -> send(id))
				.bounds(leftPos + x, topPos + y, width, height)
				.build());
	}

	protected void send(int id) {
		ClientPlayNetworking.send(new ButtonPayload(menu.pos(), id));
	}

	protected static Component areaText(boolean shown) {
		return Component.translatable(KEY + (shown ? "hide_area" : "show_area"));
	}

	/** Called every frame before drawing, to make the widgets follow the block entity. */
	protected void updateWidgets() {
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		updateWidgets();
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
	}

	/** The faded picture of an upgrade item in its slot while that is empty. */
	protected void ghost(GuiGraphics graphics, int index, String item) {
		Slot slot = menu.slots.get(index);

		if (slot.hasItem()) {
			return;
		}

		RenderSystem.enableBlend();
		graphics.setColor(1.0F, 1.0F, 1.0F, 0.3F);
		graphics.blit(MobGrindworks.id("textures/item/" + item + ".png"),
				leftPos + slot.x, topPos + slot.y, 16, 16, 0.0F, 0.0F, 32, 32, 32, 32);
		graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}

	/** The XP gauge: the fluid's still sprite, tiled upward from the bottom and cropped at the fill height. */
	protected void renderGauge(GuiGraphics graphics, FluidVariant variant, long amount, long capacity) {
		if (variant.isBlank() || amount <= 0) {
			return;
		}

		TextureAtlasSprite sprite = FluidVariantRendering.getSprite(variant);

		if (sprite == null) {
			return;
		}

		int color = FluidVariantRendering.getColor(variant);
		float red = (color >> 16 & 0xFF) / 255.0F;
		float green = (color >> 8 & 0xFF) / 255.0F;
		float blue = (color & 0xFF) / 255.0F;
		int height = (int) Math.clamp(GAUGE_HEIGHT * amount / capacity, 1, GAUGE_HEIGHT);
		int x = leftPos + GAUGE_X;
		int bottom = topPos + GAUGE_Y + GAUGE_HEIGHT;

		graphics.enableScissor(x, bottom - height, x + GAUGE_WIDTH, bottom);

		for (int y = bottom - 16; y > bottom - height - 16; y -= 16) {
			graphics.blit(x, y, 0, 16, 16, sprite, red, green, blue, 1.0F);
		}

		graphics.disableScissor();
	}

	protected void renderGaugeTooltip(GuiGraphics graphics, int mouseX, int mouseY, FluidVariant variant,
			long amount, long capacity) {
		if (!isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
			return;
		}

		long max = XpConstants.toMillibuckets(capacity);
		List<Component> lines = variant.isBlank() || amount <= 0
				? List.of(Component.translatable(KEY + "gauge_empty", max))
				: List.of(FluidVariantAttributes.getName(variant),
						Component.translatable(KEY + "gauge_amount", XpConstants.toMillibuckets(amount), max));
		graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
	}
}
