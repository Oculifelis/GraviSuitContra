package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Cuts wood, leaves, wool and webs. The treecapitator mode fells a whole tree from one log. */
public class ChainsawItem extends ElectricToolItem {
    public static final String TREECAPITATOR = "treecapitator";

    public ChainsawItem(Properties props, EnergyTier tier, GearStats defaults) {
        super(props, tier, defaults);
    }

    @Override
    public boolean handles(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL)
                || state.is(BlockTags.SWORD_EFFICIENT) || state.is(Blocks.COBWEB);
    }

    public boolean treecapitator(ItemStack stack) {
        return TREECAPITATOR.equals(mode(stack).name());
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide()) useBlock(stack);
    }
}
