package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import dev.ftb.mods.ftbic.item.EnergyArmorItem;
import dev.ftb.mods.ftbic.util.EnergyArmorMaterial;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Quantum-grade chestplate with free flight and the Quantum Shield. As an FTB Industrial Contraptions
 * energy armor piece it keeps that mod's damage absorption and quantum set bonus.
 */
public class GravitationChestplateItem extends EnergyArmorItem implements GearStats.HasGearStats, ChargingGear {
    private final GearStats defaults;

    public GravitationChestplateItem(Properties props, GearStats defaults) {
        super(props, EnergyArmorMaterial.QUANTUM);
        this.defaults = defaults;
    }

    @Override
    public GearStats defaultStats() {
        return defaults;
    }

    @Override
    public double getEnergyCapacity(ItemStack stack) {
        return GearStats.of(stack).capacity();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        GearTooltips.transfer(stack, tooltip);
        GearTooltips.toggle("tooltip.gravisuitcontra.flight", stack.getOrDefault(ModComponents.FLIGHT.get(), false), tooltip);
        GearTooltips.toggle("tooltip.gravisuitcontra.shield", stack.getOrDefault(ModComponents.SHIELD.get(), false), tooltip);
    }
}
