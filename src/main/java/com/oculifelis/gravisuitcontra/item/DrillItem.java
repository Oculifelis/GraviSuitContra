package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/** Diamond-level pickaxe and shovel. Area modes unlock as the drill gains levels from area mining. */
public class DrillItem extends ElectricToolItem {
    public DrillItem(Properties props, EnergyTier tier, GearStats defaults, double attackDamage, double attackSpeed) {
        super(props, tier, defaults, attackDamage, attackSpeed);
    }

    @Override
    public boolean handles(BlockState state) {
        return (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL))
                && !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
    }
}
