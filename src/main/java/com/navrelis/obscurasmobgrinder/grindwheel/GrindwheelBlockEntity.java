package com.navrelis.obscurasmobgrinder.grindwheel;

import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.machine.MachineBlockEntity;
import com.navrelis.obscurasmobgrinder.machine.MachineButtons;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class GrindwheelBlockEntity extends MachineBlockEntity implements MachineButtons {
	public static final int SLOTS = 6;
	private static final int ATTACK_INTERVAL = 10;

	private boolean running;
	/** For a newly placed block; a saved one without the key loads as everything. */
	private TargetMode targetMode = TargetMode.SPARE_PETS;
	@Nullable
	private UUID owner;

	public GrindwheelBlockEntity(BlockPos pos, BlockState state) {
		super(GrindworksBlockEntities.MOB_GRINDWHEEL, pos, state, SLOTS);
	}

	/** Synced to clients; drives the spinning blades. */
	public boolean isRunning() {
		return running;
	}

	public TargetMode targetMode() {
		return targetMode;
	}

	@Override
	public void pressButton(int button) {
		if (button == GrindwheelMenu.BUTTON_TARGETS) {
			targetMode = targetMode.next();
			setChanged();
			sync();
		}
	}

	/** The player who placed the block, if known. */
	@Nullable
	public UUID owner() {
		return owner;
	}

	void setOwner(UUID owner) {
		this.owner = owner;
		setChanged();
	}

	void serverTick(ServerLevel level, BlockState state) {
		boolean powered = state.getValue(GrindwheelBlock.POWERED);

		if (running != powered) {
			running = powered;
			setChanged();
			sync();
		}

		if (running && level.getGameTime() % ATTACK_INTERVAL == 0) {
			attack(level);
		}
	}

	private void attack(ServerLevel level) {
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
				new AABB(worldPosition).inflate(1.0 / 16),
				EntitySelector.NO_SPECTATORS.and(entity -> targetMode.attacks((LivingEntity) entity)));

		if (targets.isEmpty()) {
			return;
		}

		GrindwheelFakePlayer attacker = GrindwheelFakePlayer.of(level, owner);
		attacker.setPos(worldPosition.getX(), -100, worldPosition.getZ());

		for (LivingEntity target : targets) {
			if (!target.isDeadOrDying()) {
				attacker.swing(createBlade(level), target);
			}
		}
	}

	private ItemStack createBlade(ServerLevel level) {
		ItemStack blade = new ItemStack(GrindworksItems.GRINDWHEEL_BLADE);
		HolderLookup<Enchantment> enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		enchant(blade, enchantments, Enchantments.SHARPNESS, 10 * upgrades(0));
		enchant(blade, enchantments, Enchantments.LOOTING, upgrades(1));
		enchant(blade, enchantments, Enchantments.FIRE_ASPECT, upgrades(2));
		enchant(blade, enchantments, Enchantments.SMITE, 10 * upgrades(3));
		enchant(blade, enchantments, Enchantments.BANE_OF_ARTHROPODS, 10 * upgrades(4));
		blade.set(GrindworksComponents.BEHEADING_LEVEL, upgrades(5));
		return blade;
	}

	private static void enchant(ItemStack blade, HolderLookup<Enchantment> enchantments, ResourceKey<Enchantment> key, int level) {
		if (level > 0) {
			blade.enchant(enchantments.getOrThrow(key), level);
		}
	}

	/** Upgrades of a slot that count: the matching item, up to the configured maximum. */
	private int upgrades(int slot) {
		ItemStack stack = getItem(slot);
		return isUpgradeFor(slot, stack) ? Math.min(stack.getCount(), ServerConfig.grindwheelMaxUpgrades()) : 0;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putBoolean("running", running);
		tag.putByte("targets", targetMode.id());

		if (owner != null) {
			tag.putUUID("owner", owner);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		running = tag.getBoolean("running");
		owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
		targetMode = tag.contains("targets", Tag.TAG_BYTE) ? TargetMode.byId(tag.getByte("targets")) : TargetMode.SPARE_PETS;
	}

	@Override
	protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putBoolean("running", running);
		tag.putByte("targets", targetMode.id());
	}

	/** Slot order: sharpness, looting, fire aspect, smite, arthropods, beheading. */
	public static boolean isUpgradeFor(int slot, ItemStack stack) {
		return stack.is(switch (slot) {
			case 0 -> GrindworksItems.GRINDWHEEL_SHARPNESS_UPGRADE;
			case 1 -> GrindworksItems.GRINDWHEEL_LOOTING_UPGRADE;
			case 2 -> GrindworksItems.GRINDWHEEL_FIRE_ASPECT_UPGRADE;
			case 3 -> GrindworksItems.GRINDWHEEL_SMITE_UPGRADE;
			case 4 -> GrindworksItems.GRINDWHEEL_ARTHROPODS_UPGRADE;
			default -> GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE;
		});
	}

	@Override
	public boolean accepts(int slot, ItemStack stack) {
		return isUpgradeFor(slot, stack);
	}

	@Override
	public int slotLimit(int slot) {
		return ServerConfig.grindwheelMaxUpgrades();
	}

	@Override
	public int getMaxStackSize() {
		return ServerConfig.grindwheelMaxUpgrades();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return new GrindwheelMenu(id, inventory, worldPosition);
	}
}
