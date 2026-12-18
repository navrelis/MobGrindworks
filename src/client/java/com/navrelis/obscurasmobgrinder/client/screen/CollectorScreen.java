package com.navrelis.obscurasmobgrinder.client.screen;

import com.navrelis.obscurasmobgrinder.collector.SideMode;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlockEntity;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CollectorScreen extends MachineScreen<VacuumCollectorMenu> {
	private static final int VALUE_COLOR = 0x50A7E1;

	/** Offset rows from top to bottom: lang key and the button lowering that axis. */
	private static final String[] ROW_KEYS = {"offset_y", "offset_z", "offset_x"};
	private static final int[] ROW_DOWN = {
			VacuumCollectorMenu.BUTTON_Y_DOWN, VacuumCollectorMenu.BUTTON_Z_DOWN, VacuumCollectorMenu.BUTTON_X_DOWN};
	private static final int[] ROW_UP = {
			VacuumCollectorMenu.BUTTON_Y_UP, VacuumCollectorMenu.BUTTON_Z_UP, VacuumCollectorMenu.BUTTON_X_UP};

	private final Button[] sideButtons = new Button[6];
	private final Button[] offsetButtons = new Button[6];
	private Button areaButton;
	private Button filterButton;

	public CollectorScreen(VacuumCollectorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "vacuum_collector", 222);
		// The main panel plus the filter panel beside it.
		imageWidth = 242;
	}

	@Override
	protected void init() {
		super.init();
		titleLabelX = 8;

		for (int row = 0; row < 3; row++) {
			int y = 19 + row * 18;
			offsetButtons[row * 2] = addButton(Component.literal("-"), 123, y, 12, 14, ROW_DOWN[row]);
			offsetButtons[row * 2 + 1] = addButton(Component.literal("+"), 157, y, 12, 14, ROW_UP[row]);
		}

		areaButton = addRenderableWidget(Button.builder(areaText(false), button -> toggleArea())
				.bounds(leftPos + 106, topPos + 73, 63, 16)
				.build());

		for (int i = 0; i < sideButtons.length; i++) {
			sideButtons[i] = addButton(Component.empty(), 8 + i % 3 * 54, 92 + i / 3 * 18, 52, 16,
					VacuumCollectorMenu.BUTTON_SIDE_DOWN + i);
		}

		filterButton = addButton(Component.empty(), 183, 76, 54, 16, VacuumCollectorMenu.BUTTON_FILTER_MODE);
		updateWidgets();
	}

	/** Below the filter panel is outside the screen, as beside any other. */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
		return super.hasClickedOutside(mouseX, mouseY, left, top, button)
				|| mouseX >= left + 176 && mouseY >= top + 98;
	}

	private void toggleArea() {
		send(VacuumCollectorMenu.BUTTON_SHOW_AREA);
		VacuumCollectorBlockEntity collector = machine(VacuumCollectorBlockEntity.class);

		if (collector != null) {
			// Flips the box without waiting for the server.
			collector.pressButton(VacuumCollectorMenu.BUTTON_SHOW_AREA);
		}
	}

	@Override
	protected void updateWidgets() {
		VacuumCollectorBlockEntity collector = machine(VacuumCollectorBlockEntity.class);
		boolean present = collector != null;
		areaButton.visible = present;
		filterButton.visible = present;

		for (Button button : offsetButtons) {
			button.visible = present;
		}

		for (Button button : sideButtons) {
			button.visible = present;
		}

		if (!present) {
			return;
		}

		areaButton.setMessage(areaText(collector.showArea()));
		String filterKey = KEY + (collector.filterAllow() ? "filter_allow" : "filter_block");
		filterButton.setMessage(Component.translatable(filterKey));
		filterButton.setTooltip(Tooltip.create(Component.translatable(filterKey + "_tooltip")
				.append("\n")
				.append(Component.translatable(KEY + "filter_empty_tooltip"))));

		for (Direction side : Direction.values()) {
			String name = side.getName();
			SideMode mode = collector.sideMode(side);
			String modeKey = KEY + "mode." + mode.name().toLowerCase(Locale.ROOT);
			int color = switch (mode) {
				case NONE -> 0xFF0000;
				case ITEM -> 0x50A7E1;
				case FLUID -> 0xFFFF00;
			};
			Button button = sideButtons[side.ordinal()];
			button.setMessage(Component.translatable(KEY + "side_button",
					Component.translatable(KEY + "side_short." + name),
					Component.translatable(modeKey).withColor(color)));
			button.setTooltip(Tooltip.create(Component.translatable(KEY + "side_tooltip",
					Component.translatable(KEY + "side." + name), Component.translatable(modeKey))));
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		super.renderBg(graphics, partialTick, mouseX, mouseY);
		ghost(graphics, 0, "collector_range_upgrade");
		VacuumCollectorBlockEntity collector = machine(VacuumCollectorBlockEntity.class);

		if (collector == null) {
			return;
		}

		renderGauge(graphics, collector.tankVariant(), collector.tankAmount(),
				VacuumCollectorBlockEntity.TANK_CAPACITY);
		Vec3i offset = collector.offset();
		int[] values = {offset.getY(), offset.getZ(), offset.getX()};

		for (int row = 0; row < values.length; row++) {
			String value = Integer.toString(values[row]);
			graphics.drawString(font, value, leftPos + 146 - font.width(value) / 2, topPos + 22 + row * 18, VALUE_COLOR, false);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderLabels(graphics, mouseX, mouseY);
		graphics.drawString(font, Component.translatable(KEY + "filter"), 184, 6, TEXT_COLOR, false);

		for (int row = 0; row < ROW_KEYS.length; row++) {
			graphics.drawString(font, Component.translatable(KEY + ROW_KEYS[row]), 104, 22 + row * 18, TEXT_COLOR, false);
		}
	}

	@Override
	protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderTooltip(graphics, mouseX, mouseY);
		VacuumCollectorBlockEntity collector = machine(VacuumCollectorBlockEntity.class);

		if (collector != null) {
			renderGaugeTooltip(graphics, mouseX, mouseY, collector.tankVariant(), collector.tankAmount(),
					VacuumCollectorBlockEntity.TANK_CAPACITY);
		}
	}
}
