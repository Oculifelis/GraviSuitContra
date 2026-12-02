package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;

/** Breaks any block almost at once while it has energy. Silk mode grants dynamic Silk Touch while powered. */
public class VajraItem extends ElectricToolItem {
    public static final String SILK = "silk";

    public VajraItem(Properties props, EnergyTier tier, GearStats defaults, double attackDamage, double attackSpeed) {
        super(props, tier, defaults, attackDamage, attackSpeed);
    }

    @Override
    public boolean handles(BlockState state) {
        return true;
    }

    public boolean silk(ItemStack stack) {
        return SILK.equals(mode(stack).name());
    }

    @Override
    public int getEnchantmentLevel(ItemInstance stack, Holder<Enchantment> enchantment) {
        if (stack instanceof ItemStack s && silk(s) && powered(s)) {
            if (enchantment.is(Enchantments.SILK_TOUCH)) {
                return Math.max(super.getEnchantmentLevel(stack, enchantment), 1);
            }
            if (enchantment.is(Enchantments.FORTUNE)) {
                return 0;
            }
        }
        return super.getEnchantmentLevel(stack, enchantment);
    }

    @Override
    public ItemEnchantments getAllEnchantments(ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup) {
        ItemEnchantments base = super.getAllEnchantments(stack, lookup);
        if (!silk(stack) || !powered(stack)) return base;
        Holder<Enchantment> silkTouch = lookup.get(Enchantments.SILK_TOUCH).orElse(null);
        if (silkTouch == null) return base;
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(base);
        if (mutable.getLevel(silkTouch) < 1) mutable.set(silkTouch, 1);
        mutable.removeIf(h -> h.is(Enchantments.FORTUNE));
        return mutable.toImmutable();
    }
}
