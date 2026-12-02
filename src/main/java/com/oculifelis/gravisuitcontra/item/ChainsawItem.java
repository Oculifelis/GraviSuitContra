package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyTier;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Cuts wood, leaves, wool and webs, and shears sheep and shearable blocks. The treecapitator mode fells a whole tree from one log. */
public class ChainsawItem extends ElectricToolItem {
    public static final String TREECAPITATOR = "treecapitator";

    public ChainsawItem(Properties props, EnergyTier tier, GearStats defaults, double attackDamage, double attackSpeed) {
        super(props, tier, defaults, attackDamage, attackSpeed);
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
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return stack instanceof ItemStack s && powered(s) && ItemAbilities.DEFAULT_SHEARS_ACTIONS.contains(ability);
    }

    /** Shears sheep and other shearable mobs for the cost of one block. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof IShearable target) || !powered(stack)) return InteractionResult.PASS;
        var level = entity.level();
        var pos = entity.blockPosition();
        if (!target.isShearable(player, stack, level, pos)) return InteractionResult.PASS;
        List<ItemStack> drops = target.onSheared(player, stack, level, pos);
        if (level instanceof ServerLevel server) {
            for (ItemStack drop : drops) target.spawnShearedDrop(server, pos, drop);
            if (!player.isCreative()) useBlock(stack);
        }
        entity.gameEvent(GameEvent.SHEAR, player);
        return InteractionResult.SUCCESS;
    }
}
