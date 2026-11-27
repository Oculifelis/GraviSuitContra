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

/** Carbon chestplate with a built-in advanced jetpack. */
public class AdvancedCarbonChestplateItem extends EnergyArmorItem implements GearStats.HasGearStats, JetpackGear {
    private final GearStats defaults;

    public AdvancedCarbonChestplateItem(Properties props, GearStats defaults) {
        super(props, EnergyArmorMaterial.CARBON);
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
        GearTooltips.toggle("tooltip.gravisuitcontra.hover", stack.getOrDefault(ModComponents.HOVER.get(), false), tooltip);
    }
}
