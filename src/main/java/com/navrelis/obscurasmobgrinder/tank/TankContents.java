package com.navrelis.obscurasmobgrinder.tank;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Fluid carried by a tank item. The amount is in droplets. */
public record TankContents(FluidVariant fluid, long amount) {
	public static final TankContents EMPTY = new TankContents(FluidVariant.blank(), 0L);

	public static final Codec<TankContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FluidVariant.CODEC.optionalFieldOf("fluid", FluidVariant.blank()).forGetter(TankContents::fluid),
			Codec.LONG.optionalFieldOf("amount", 0L).forGetter(TankContents::amount)
	).apply(instance, TankContents::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, TankContents> STREAM_CODEC = StreamCodec.composite(
			FluidVariant.PACKET_CODEC, TankContents::fluid,
			ByteBufCodecs.VAR_LONG, TankContents::amount,
			TankContents::new
	);

	public TankContents {
		if (fluid == null || fluid.isBlank() || amount <= 0L) {
			// Normalise so that "empty" always compares equal.
			fluid = FluidVariant.blank();
			amount = 0L;
		}
	}

	public boolean isEmpty() {
		return fluid.isBlank();
	}
}
