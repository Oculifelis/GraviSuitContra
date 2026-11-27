package com.oculifelis.gravisuitcontra.registry;

import com.mojang.serialization.Codec;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Per-stack state. Stored energy uses FTB Industrial Contraptions' own energy component. */
public final class ModComponents {
    public static final DeferredRegister.DataComponents REGISTRY =
            DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, GraviSuitContra.MODID);

    /** Index into the item's mode list (drill, chainsaw, vajra). */
    public static final Supplier<DataComponentType<Integer>> MODE = REGISTRY.registerComponentType("mode",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Experience a levelling tool has gathered. */
    public static final Supplier<DataComponentType<Integer>> XP = REGISTRY.registerComponentType("xp",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Gravitation chestplate flight switch. */
    public static final Supplier<DataComponentType<Boolean>> FLIGHT = REGISTRY.registerComponentType("flight",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    /** Jetpack hover switch. */
    public static final Supplier<DataComponentType<Boolean>> HOVER = REGISTRY.registerComponentType("hover",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    /** Quantum Shield switch. */
    public static final Supplier<DataComponentType<Boolean>> SHIELD = REGISTRY.registerComponentType("shield",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    private ModComponents() {}
}
