package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import dev.ftb.mods.ftbic.item.ElectricItem;
import dev.ftb.mods.ftbic.util.EnergyTier;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An electric tool with modes. Sneak and use (or the mode key) cycles the mode. Mining costs
 * {@code use_cost} times the mode cost per block; without that much energy the tool digs at hand speed,
 * deals hand damage and drops nothing that needs it.
 */
public abstract class ElectricToolItem extends ElectricItem implements GearStats.HasGearStats {
    private final GearStats defaults;
    private final ItemAttributeModifiers poweredModifiers;

    protected ElectricToolItem(Properties props, EnergyTier tier, GearStats defaults, double attackDamage, double attackSpeed) {
        super(props, tier, () -> 0D);
        this.defaults = defaults;
        this.poweredModifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public GearStats defaultStats() {
        return defaults;
    }

    @Override
    public double getEnergyCapacity(ItemStack stack) {
        return GearStats.of(stack).capacity();
    }

    /** True when this tool is meant for the block at all. */
    public abstract boolean handles(BlockState state);

    public GearStats.Mode mode(ItemStack stack) {
        GearStats stats = GearStats.of(stack);
        GearStats.Mode selected = stats.mode(stack.getOrDefault(ModComponents.MODE.get(), 0));
        int lvl = level(stack);
        if (selected.level() <= lvl) return selected;
        for (GearStats.Mode m : stats.modes()) {
            if (m.level() <= lvl) return m;
        }
        return stats.mode(0);
    }

    public int level(ItemStack stack) {
        return GearStats.of(stack).level(stack.getOrDefault(ModComponents.XP.get(), 0));
    }

    public double blockCost(ItemStack stack) {
        return GearStats.of(stack).useCost() * mode(stack).cost();
    }

    public boolean powered(ItemStack stack) {
        return getEnergy(stack) >= blockCost(stack);
    }

    /** Takes the cost of one block. Returns false when there was not enough energy. */
    public boolean useBlock(ItemStack stack) {
        double cost = blockCost(stack);
        if (getEnergy(stack) < cost) return false;
        setEnergy(stack, getEnergy(stack) - cost);
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!handles(state) || !powered(stack)) return 1F;
        return GearStats.of(stack).digSpeed() * mode(stack).speed();
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return handles(state) && powered(stack);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        return powered(stack) ? poweredModifiers : ItemAttributeModifiers.EMPTY;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide() && !(attacker instanceof Player p && p.isCreative())) {
            useBlock(stack);
        }
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0F) {
            useBlock(stack);
        }
        return true;
    }

    /** Moves to the next mode the tool's level allows and returns it. */
    public GearStats.Mode cycleMode(ItemStack stack) {
        GearStats stats = GearStats.of(stack);
        int count = Math.max(1, stats.modes().size());
        int current = stack.getOrDefault(ModComponents.MODE.get(), 0);
        int lvl = level(stack);
        for (int step = 1; step <= count; step++) {
            int next = Math.floorMod(current + step, count);
            if (stats.mode(next).level() <= lvl) {
                stack.set(ModComponents.MODE.get(), next);
                onModeChanged(stack, stats.mode(next));
                return stats.mode(next);
            }
        }
        return stats.mode(current);
    }

    protected void onModeChanged(ItemStack stack, GearStats.Mode mode) {}

    public static Component modeName(GearStats.Mode mode) {
        return Component.translatable("mode.gravisuitcontra." + mode.name());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            GearStats.Mode mode = cycleMode(player.getItemInHand(hand));
            player.sendOverlayMessage(Component.translatable("message.gravisuitcontra.mode", modeName(mode)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        if (GearStats.of(stack).modes().size() > 1) {
            tooltip.accept(Component.translatable("tooltip.gravisuitcontra.mode", modeName(mode(stack)))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (GearStats.of(stack).xpFactor() > 0D) {
            tooltip.accept(Component.translatable("tooltip.gravisuitcontra.level", level(stack),
                            stack.getOrDefault(ModComponents.XP.get(), 0))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
