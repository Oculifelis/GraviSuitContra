package com.oculifelis.gravisuitcontra.registry;

import com.mojang.serialization.Codec;
import com.oculifelis.gravisuitcontra.GearConfig;
import com.oculifelis.gravisuitcontra.GearConfig.Group;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import io.netty.buffer.ByteBuf;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Per-stack state. Stored energy uses FTB Industrial Contraptions' own energy component. */
public final class ModComponents {
    public static final DeferredRegister.DataComponents REGISTRY =
            DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, GraviSuitContra.MODID);

    /** Index into the item's mode list (drill, chainsaw, vajra). */
    public static final Supplier<DataComponentType<Integer>> MODE = component("mode",
            Codec.INT, ByteBufCodecs.VAR_INT, Group.MINING_TOOLS, Group.VAJRA);
    /** Experience a levelling tool has gathered. */
    public static final Supplier<DataComponentType<Integer>> XP = component("xp",
            Codec.INT, ByteBufCodecs.VAR_INT, Group.MINING_TOOLS, Group.VAJRA);
    /** Gravitation chestplate flight switch. */
    public static final Supplier<DataComponentType<Boolean>> FLIGHT = component("flight",
            Codec.BOOL, ByteBufCodecs.BOOL, Group.GRAVITATION_CHESTPLATE);
    /** Jetpack hover switch. */
    public static final Supplier<DataComponentType<Boolean>> HOVER = component("hover",
            Codec.BOOL, ByteBufCodecs.BOOL, Group.JETPACKS);
    /** Quantum Shield switch. */
    public static final Supplier<DataComponentType<Boolean>> SHIELD = component("shield",
            Codec.BOOL, ByteBufCodecs.BOOL, Group.GRAVITATION_CHESTPLATE);

    private ModComponents() {}

    /** Registers the component when one of its groups is on. Only items of those groups may ask for it. */
    private static <T> Supplier<DataComponentType<T>> component(String name, Codec<T> codec, StreamCodec<ByteBuf, T> stream, Group... groups) {
        if (!GearConfig.any(groups)) {
            return () -> {
                throw new IllegalStateException("Component " + name + " belongs to a gear group that is off");
            };
        }
        return REGISTRY.registerComponentType(name, b -> b.persistent(codec).networkSynchronized(stream));
    }
}
