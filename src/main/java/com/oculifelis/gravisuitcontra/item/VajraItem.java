package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Breaks any block almost at once while it has energy. Silk mode puts Silk Touch on the tool. */
public class VajraItem extends ElectricToolItem {
    public static final String SILK = "silk";

    public VajraItem(Properties props, EnergyTier tier, GearStats defaults) {
        super(props, tier, defaults);
    }

    @Override
    public boolean handles(BlockState state) {
        return true;
    }

    public boolean silk(ItemStack stack) {
        return SILK.equals(mode(stack).name());
    }

    /** Puts Silk Touch on or takes it off to match the mode. Needs a level to look the enchantment up. */
    public void syncSilk(ItemStack stack, Level level) {
        Holder<Enchantment> silkTouch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH);
        boolean want = silk(stack);
        boolean has = EnchantmentHelper.getItemEnchantmentLevel(silkTouch, stack) > 0;
        if (want == has) return;
        EnchantmentHelper.updateEnchantments(stack, m -> {
            if (want) m.set(silkTouch, 1);
            else m.removeIf(h -> h.is(Enchantments.SILK_TOUCH));
        });
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        syncSilk(stack, level);
    }
}
