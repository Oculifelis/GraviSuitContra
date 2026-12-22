package com.oculifelis.gravisuitcontra.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A shaped crafting recipe for gear upgrades ({@code gravisuitcontra:upgrade_shaped}, same JSON as
 * {@code minecraft:crafting_shaped}). The result keeps what the gear going in had: the stored energy of
 * every energy item in the grid (added up, capped at the result's capacity), the enchantments the result
 * can hold, the first armor trim and the first custom name.
 */
public class UpgradeShapedRecipe extends ShapedRecipe {
    public static final MapCodec<ShapedRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(o -> ((UpgradeShapedRecipe) o).commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> ((UpgradeShapedRecipe) o).bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.pattern),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(o -> ((UpgradeShapedRecipe) o).template))
            .apply(i, UpgradeShapedRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, o -> ((UpgradeShapedRecipe) o).commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> ((UpgradeShapedRecipe) o).bookInfo,
            ShapedRecipePattern.STREAM_CODEC, o -> o.pattern,
            ItemStackTemplate.STREAM_CODEC, o -> ((UpgradeShapedRecipe) o).template,
            UpgradeShapedRecipe::new);
    public static final RecipeSerializer<ShapedRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, GraviSuitContra.MODID);
    public static final Supplier<RecipeSerializer<ShapedRecipe>> UPGRADE_SHAPED = SERIALIZERS.register("upgrade_shaped", () -> SERIALIZER);

    private final ItemStackTemplate template;

    public UpgradeShapedRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo,
                               ShapedRecipePattern pattern, ItemStackTemplate result) {
        super(commonInfo, bookInfo, pattern, result);
        this.template = result;
    }

    @Override
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return carryOver(input, super.assemble(input));
    }

    /** Moves energy, enchantments, an armor trim and a custom name from the grid onto the crafted gear. */
    public static ItemStack carryOver(CraftingInput input, ItemStack out) {
        double energy = 0D;
        ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(out.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        ArmorTrim trim = null;
        Component name = null;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack in = input.getItem(slot);
            if (in.isEmpty()) continue;
            if (in.getItem() instanceof EnergyItemHandler h && !h.isCreativeEnergyItem()) {
                energy += Math.max(0D, h.getEnergy(in));
            }
            for (Object2IntMap.Entry<Holder<Enchantment>> e : in.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
                Holder<Enchantment> ench = e.getKey();
                if (!out.supportsEnchantment(ench)) continue;
                boolean fits = enchants.keySet().stream().allMatch(have -> have.equals(ench) || Enchantment.areCompatible(have, ench));
                if (fits) enchants.upgrade(ench, e.getIntValue());
            }
            if (trim == null) trim = in.get(DataComponents.TRIM);
            if (name == null && in.has(DataComponents.CUSTOM_NAME)) name = in.get(DataComponents.CUSTOM_NAME);
        }
        if (energy > 0D && out.getItem() instanceof EnergyItemHandler h) {
            h.setEnergy(out, Math.min(energy, h.getEnergyCapacity(out)));
        }
        EnchantmentHelper.setEnchantments(out, enchants.toImmutable());
        if (trim != null && out.is(ItemTags.TRIMMABLE_ARMOR)) out.set(DataComponents.TRIM, trim);
        if (name != null) out.set(DataComponents.CUSTOM_NAME, name);
        return out;
    }
}
