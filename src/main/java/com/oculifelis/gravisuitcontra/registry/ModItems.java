package com.oculifelis.gravisuitcontra.registry;

import com.oculifelis.gravisuitcontra.GearConfig;
import com.oculifelis.gravisuitcontra.GearConfig.Group;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.item.AdvancedCarbonChestplateItem;
import com.oculifelis.gravisuitcontra.item.ChainsawItem;
import com.oculifelis.gravisuitcontra.item.ChestEnergyItem;
import com.oculifelis.gravisuitcontra.item.DrillItem;
import com.oculifelis.gravisuitcontra.item.GravitationChestplateItem;
import com.oculifelis.gravisuitcontra.item.JetpackItem;
import com.oculifelis.gravisuitcontra.item.VajraItem;
import dev.ftb.mods.ftbic.util.EnergyItemFEHandler;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import dev.ftb.mods.ftbic.util.EnergyTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(GraviSuitContra.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GraviSuitContra.MODID);

    /** Every item with stored energy, for the FE capability and the creative tab's charged copies. */
    public static final List<DeferredItem<? extends Item>> ENERGY_ITEMS = new ArrayList<>();
    /** Every item that is registered, in creative tab order. */
    public static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();
    /** Every item, registered or not, with the groups that keep it in the game. */
    public static final Map<Identifier, Set<Group>> GROUPS = new LinkedHashMap<>();

    // Code defaults. The shipped data map (data/gravisuitcontra/data_maps/item/gear.json) holds the same numbers.
    public static final GearStats GRAVITATION_STATS = GearStats.simple(30_000_000D, 2_048D)
            .withFlight(new GearStats.Flight(25D, 0D, 0D, 0.4D, 0.1D, 0.1F))
            .withShield(new GearStats.Shield(40D, 20_000D, 2_000_000D));
    public static final GearStats JETPACK_STATS = GearStats.simple(3_000_000D, 0D)
            .withFlight(new GearStats.Flight(10D, 3D, 0.15D, 0.45D, 0.12D, 0.05F));
    public static final GearStats CARBON_JETPACK_STATS = GearStats.simple(3_000_000D, 0D)
            .withFlight(new GearStats.Flight(10D, 3D, 0.15D, 0.45D, 0.12D, 0.05F));
    public static final GearStats ADVANCED_LAPPACK_STATS = GearStats.simple(3_000_000D, 512D);
    public static final GearStats ULTIMATE_LAPPACK_STATS = GearStats.simple(60_000_000D, 2_048D);
    public static final GearStats EPIC_LAPPACK_STATS = GearStats.simple(600_000_000D, 8_192D);
    public static final GearStats DRILL_STATS = GearStats.tool(400_000D, 80D, 16F, List.of(
            new GearStats.Mode("normal", 0, 1F, 1F, 0),
            new GearStats.Mode("low_power", 0, 0.5F, 0.4F, 0),
            new GearStats.Mode("fine", 0, 0.15F, 1F, 0),
            new GearStats.Mode("big_holes", 1, 0.4F, 1F, 0),
            new GearStats.Mode("are_you_serious", 2, 0.25F, 1F, 1),
            new GearStats.Mode("world_shatterer", 3, 0.15F, 1F, 2)), 200D, 0);
    public static final GearStats CHAINSAW_STATS = GearStats.tool(400_000D, 80D, 14F, List.of(
            new GearStats.Mode("normal", 0, 1F, 1F, 0),
            new GearStats.Mode(ChainsawItem.TREECAPITATOR, 0, 1F, 1F, 0)), 0D, 256);
    public static final GearStats VAJRA_STATS = GearStats.tool(3_000_000D, 3_000D, 2_000F, List.of(
            new GearStats.Mode("normal", 0, 1F, 1F, 0),
            new GearStats.Mode(VajraItem.SILK, 0, 1F, 1F, 0)), 0D, 0);

    public static final DeferredItem<GravitationChestplateItem> GRAVITATION_CHESTPLATE = energy(Group.GRAVITATION_CHESTPLATE, "gravitation_chestplate",
            id -> new GravitationChestplateItem(chest(id, "gravitation").enchantable(15).rarity(Rarity.EPIC).fireResistant(), GRAVITATION_STATS));
    public static final DeferredItem<JetpackItem> ADVANCED_JETPACK = energy(Group.JETPACKS, "advanced_jetpack",
            id -> new JetpackItem(chest(id, "advanced_jetpack").rarity(Rarity.UNCOMMON), JETPACK_STATS));
    public static final DeferredItem<AdvancedCarbonChestplateItem> ADVANCED_CARBON_CHESTPLATE = energy(Group.JETPACKS, "advanced_carbon_chestplate",
            id -> new AdvancedCarbonChestplateItem(chest(id, "advanced_carbon").enchantable(10).rarity(Rarity.RARE), CARBON_JETPACK_STATS));
    public static final DeferredItem<ChestEnergyItem> ADVANCED_LAPPACK = energy(Group.LAPPACKS, "advanced_lappack",
            id -> new ChestEnergyItem(chest(id, "advanced_lappack").rarity(Rarity.UNCOMMON), ADVANCED_LAPPACK_STATS));
    public static final DeferredItem<ChestEnergyItem> ULTIMATE_LAPPACK = energy(Group.LAPPACKS, "ultimate_lappack",
            id -> new ChestEnergyItem(chest(id, "ultimate_lappack").rarity(Rarity.RARE), ULTIMATE_LAPPACK_STATS));
    public static final DeferredItem<ChestEnergyItem> EPIC_LAPPACK = energy(Group.LAPPACKS, "epic_lappack",
            id -> new ChestEnergyItem(chest(id, "epic_lappack").rarity(Rarity.EPIC).fireResistant(), EPIC_LAPPACK_STATS));
    public static final DeferredItem<DrillItem> ADVANCED_DRILL = energy(Group.MINING_TOOLS, "advanced_drill",
            id -> new DrillItem(props(id).enchantable(10).rarity(Rarity.UNCOMMON), EnergyTier.HV, DRILL_STATS, 7D, -2.8D));
    public static final DeferredItem<ChainsawItem> ADVANCED_CHAINSAW = energy(Group.MINING_TOOLS, "advanced_chainsaw",
            id -> new ChainsawItem(props(id).enchantable(10).rarity(Rarity.UNCOMMON), EnergyTier.HV, CHAINSAW_STATS, 11D, -2.6D));
    public static final DeferredItem<VajraItem> VAJRA = energy(Group.VAJRA, "vajra",
            id -> new VajraItem(props(id).enchantable(15).rarity(Rarity.EPIC).fireResistant(), EnergyTier.EV, VAJRA_STATS, 3D, -2.4D));

    // Parts stay while any group whose recipes use them is on.
    public static final DeferredItem<Item> SUPERCONDUCTOR_COVER = part("superconductor_cover", Group.GRAVITATION_CHESTPLATE, Group.LAPPACKS, Group.VAJRA);
    public static final DeferredItem<Item> SUPERCONDUCTOR = part("superconductor", Group.GRAVITATION_CHESTPLATE, Group.LAPPACKS, Group.VAJRA);
    public static final DeferredItem<Item> COOLING_CORE = part("cooling_core", Group.GRAVITATION_CHESTPLATE);
    public static final DeferredItem<Item> MAGNETRON = part("magnetron", Group.GRAVITATION_CHESTPLATE, Group.VAJRA);
    public static final DeferredItem<Item> GRAVITATION_ENGINE = part("gravitation_engine", Group.GRAVITATION_CHESTPLATE);
    public static final DeferredItem<Item> VAJRA_CORE = part("vajra_core", Group.VAJRA);
    public static final DeferredItem<Item> ENGINE_BOOSTER = part("engine_booster", Group.JETPACKS);

    static {
        if (!ALL.isEmpty()) {
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.gravisuitcontra"))
                    .icon(() -> new ItemStack(ALL.getFirst().get()))
                    .displayItems((params, out) -> {
                        for (DeferredItem<? extends Item> item : ALL) {
                            out.accept(item.get());
                            if (ENERGY_ITEMS.contains(item) && item.get() instanceof EnergyItemHandler h) {
                                ItemStack full = new ItemStack(item.get());
                                h.setEnergy(full, h.getEnergyCapacity(full));
                                out.accept(full);
                            }
                        }
                    })
                    .build());
        }
    }

    private ModItems() {}

    /** Registers the item when one of its groups is on. Otherwise the holder stays unbound and the item class is never touched. */
    private static <I extends Item> DeferredItem<I> item(String name, Function<Identifier, I> factory, Group... groups) {
        GROUPS.put(GraviSuitContra.id(name), Set.of(groups));
        if (!GearConfig.any(groups)) return DeferredItem.createItem(GraviSuitContra.id(name));
        DeferredItem<I> item = REGISTRY.register(name, factory);
        ALL.add(item);
        return item;
    }

    private static <I extends Item> DeferredItem<I> energy(Group group, String name, Function<Identifier, I> factory) {
        DeferredItem<I> item = item(name, factory, group);
        if (group.on()) ENERGY_ITEMS.add(item);
        return item;
    }

    private static DeferredItem<Item> part(String name, Group... groups) {
        return item(name, id -> new Item(props(id)), groups);
    }

    public static Item.Properties props(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    /** Worn in the chest slot, drawn with this mod's equipment asset of the given name. */
    private static Item.Properties chest(Identifier id, String asset) {
        ResourceKey<EquipmentAsset> key = ResourceKey.create(EquipmentAssets.ROOT_ID, GraviSuitContra.id(asset));
        return props(id).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE)
                .setAsset(key)
                .setDamageOnHurt(false)
                .build());
    }

    /**
     * FE access for every energy item, in either energy mode. FTB Industrial Contraptions only registers
     * this for its own items.
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (DeferredItem<? extends Item> item : ENERGY_ITEMS) {
            event.registerItem(Capabilities.Energy.ITEM,
                    (stack, access) -> stack.getItem() instanceof EnergyItemHandler h ? EnergyItemFEHandler.create(access, h) : null,
                    item.get());
        }
    }
}
