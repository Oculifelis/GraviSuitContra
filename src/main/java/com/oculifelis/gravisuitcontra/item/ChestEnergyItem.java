package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.registry.ModDataComponents;
import dev.ftb.mods.ftbic.util.EnergyDisplay;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A worn energy pack with no armor value (jetpack, lappacks). */
public class ChestEnergyItem extends Item implements EnergyItemHandler, GearStats.HasGearStats {
    private final GearStats defaults;

    public ChestEnergyItem(Properties props, GearStats defaults) {
        super(props.stacksTo(1));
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
    public boolean canExtractEnergy() {
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(ModDataComponents.ENERGY.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return GearTooltips.barWidth(this, stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFEE3030;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        GearTooltips.energy(this, stack, tooltip);
        double transfer = GearStats.of(stack).transfer();
        if (transfer > 0D) {
            tooltip.accept(Component.translatable("tooltip.gravisuitcontra.charges", EnergyDisplay.compactNumber(transfer))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
