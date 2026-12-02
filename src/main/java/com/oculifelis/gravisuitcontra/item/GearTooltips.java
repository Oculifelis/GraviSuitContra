package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyDisplay;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Energy bar and tooltip lines shared by gear that is not an FTB Industrial Contraptions base class. */
public final class GearTooltips {
    private GearTooltips() {}

    public static int barWidth(EnergyItemHandler h, ItemStack stack) {
        double cap = h.getEnergyCapacity(stack);
        if (cap <= 0D) return 0;
        return (int) Math.round(Mth.clamp(h.getEnergy(stack) / cap * 13D, 0D, 13D));
    }

    public static void energy(EnergyItemHandler h, ItemStack stack, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable("item.ftbic.tooltip.energy",
                        EnergyDisplay.compactNumber(h.getEnergy(stack)),
                        EnergyDisplay.compactAmount(h.getEnergyCapacity(stack)))
                .withStyle(ChatFormatting.GRAY));
    }

    public static void transfer(ItemStack stack, Consumer<Component> tooltip) {
        double transfer = GearStats.of(stack).transfer();
        if (transfer > 0D) {
            tooltip.accept(Component.translatable("tooltip.gravisuitcontra.charges", EnergyDisplay.compactPerTick(transfer))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static void toggle(String key, boolean on, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable(key,
                        Component.translatable(on ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off"))
                .withStyle(on ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
    }
}
