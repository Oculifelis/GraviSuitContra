package com.oculifelis.gravisuitcontra.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.oculifelis.gravisuitcontra.GearConfig;
import com.oculifelis.gravisuitcontra.GearConfig.Group;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.item.ElectricToolItem;
import com.oculifelis.gravisuitcontra.item.VajraItem;
import com.oculifelis.gravisuitcontra.logic.GearEvents;
import com.oculifelis.gravisuitcontra.logic.JetpackLogic;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import com.oculifelis.gravisuitcontra.registry.ModItems;
import dev.ftb.mods.ftbic.events.QuantumFlightHandler;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = GraviSuitContra.MODID)
public final class GraviSuitContraGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        test("data_loaded", GraviSuitContraGameTests::dataLoaded);
        test("data_limits", GraviSuitContraGameTests::dataLimits);
        test("recipes_present", GraviSuitContraGameTests::recipesPresent);
        test("energy_charge_drain", GraviSuitContraGameTests::energyChargeDrain, Group.MINING_TOOLS);
        test("flight_toggle", GraviSuitContraGameTests::flightToggle, Group.GRAVITATION_CHESTPLATE);
        test("jetpack_thrust_hover", GraviSuitContraGameTests::jetpackThrustHover, Group.JETPACKS);
        test("quantum_shield", GraviSuitContraGameTests::quantumShield, Group.GRAVITATION_CHESTPLATE);
        test("drill_levels", GraviSuitContraGameTests::drillLevels, Group.MINING_TOOLS);
        test("drill_area", GraviSuitContraGameTests::drillArea, Group.MINING_TOOLS);
        test("treecapitator", GraviSuitContraGameTests::treecapitator, Group.MINING_TOOLS);
        test("treecapitator_unbreakable", GraviSuitContraGameTests::treecapitatorUnbreakable, Group.MINING_TOOLS);
        test("chainsaw_shears", GraviSuitContraGameTests::chainsawShears, Group.MINING_TOOLS);
        test("lappack_charging", GraviSuitContraGameTests::lappackCharging, Group.LAPPACKS, Group.MINING_TOOLS);
        test("vajra_silk", GraviSuitContraGameTests::vajraSilk, Group.VAJRA);
        test("jetpack_server_hover", GraviSuitContraGameTests::jetpackServerHover, Group.JETPACKS);
        test("flight_creative_speed_reset", GraviSuitContraGameTests::flightCreativeSpeedReset, Group.GRAVITATION_CHESTPLATE);
        test("flight_quantum_swap", GraviSuitContraGameTests::flightQuantumSwap, Group.GRAVITATION_CHESTPLATE);
        test("shield_iframes", GraviSuitContraGameTests::shieldIframes, Group.GRAVITATION_CHESTPLATE);
        test("drill_area_reserve", GraviSuitContraGameTests::drillAreaReserve, Group.MINING_TOOLS);
        test("unpowered_melee_and_shear", GraviSuitContraGameTests::unpoweredMeleeAndShear, Group.MINING_TOOLS);
        test("upgrade_recipes_keep_gear", GraviSuitContraGameTests::upgradeRecipesKeepGear, Group.GRAVITATION_CHESTPLATE, Group.JETPACKS, Group.LAPPACKS);
        test("config_matches_registry", GraviSuitContraGameTests::configMatchesRegistry);
        test("config_data_guarded", GraviSuitContraGameTests::configDataGuarded);
        test("config_every_combination", GraviSuitContraGameTests::configEveryCombination);
    }

    /** Adds a test, unless a gear group it needs is switched off in this run's config. */
    private static void test(String name, Consumer<GameTestHelper> body, Group... needs) {
        for (Group group : needs) {
            if (!group.on()) return;
        }
        TESTS.put(name, body);
    }

    private GraviSuitContraGameTests() {}

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach((name, body) -> helper.register(GraviSuitContra.id(name), body)));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        TESTS.forEach((name, body) -> {
            Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(GraviSuitContra.id("env_" + name),
                    new TestEnvironmentDefinition.AllOf(List.of()));
            event.registerTest(GraviSuitContra.id(name), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, GraviSuitContra.id(name)),
                    new TestData<>(env, GraviSuitContra.id("platform"), 60, 0, true)));
        });
    }

    // ---------------------------------------------------------------- helpers

    private static ServerPlayer player(GameTestHelper h, String tag) {
        String name = "gsc_" + tag;
        ServerPlayer sp = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        sp.setGameMode(GameType.SURVIVAL);
        for (EquipmentSlot slot : EquipmentSlot.values()) sp.setItemSlot(slot, ItemStack.EMPTY);
        sp.getInventory().clearContent();
        sp.getAbilities().mayfly = false;
        sp.getAbilities().flying = false;
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        sp.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0F, 0F);
        return sp;
    }

    private static ItemStack charged(Item item, double energy) {
        ItemStack stack = new ItemStack(item);
        ((EnergyItemHandler) item).setEnergy(stack, energy);
        return stack;
    }

    private static double energy(ItemStack stack) {
        return ((EnergyItemHandler) stack.getItem()).getEnergy(stack);
    }

    private static Item ftbic(String path) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("ftbic", path))
                .orElseThrow(() -> new IllegalStateException("missing ftbic:" + path));
    }

    private static void near(GameTestHelper h, double actual, double expected, String what) {
        h.assertTrue(Math.abs(actual - expected) < 1e-6, what + ": expected " + expected + " got " + actual);
    }

    // ---------------------------------------------------------------- tests

    private static void dataLoaded(GameTestHelper h) {
        List<Item> energyItems = ModItems.ENERGY_ITEMS.stream().<Item>map(d -> d.get()).toList();
        for (Item item : energyItems) {
            h.assertTrue(GearStats.lookup(item).isPresent(), "data map entry for " + BuiltInRegistries.ITEM.getKey(item));
        }
        if (Group.MINING_TOOLS.on()) {
            GearStats drill = GearStats.lookup(ModItems.ADVANCED_DRILL.get()).orElseThrow();
            near(h, drill.capacity(), 400_000D, "drill capacity");
            h.assertValueEqual(drill.modes().size(), 6, "drill modes");
            h.assertValueEqual(GearStats.lookup(ModItems.ADVANCED_CHAINSAW.get()).orElseThrow().maxBlocks(), 256, "chainsaw max blocks");
        }
        if (Group.GRAVITATION_CHESTPLATE.on()) {
            h.assertTrue(GearStats.lookup(ModItems.GRAVITATION_CHESTPLATE.get()).orElseThrow().shield().isPresent(), "chestplate shield");
        }
        h.succeed();
    }

    /** Numbers a data pack may and may not give. The shipped file passing is what data_loaded checks. */
    private static void dataLimits(GameTestHelper h) {
        for (String good : List.of(
                "{'capacity': 0}",
                "{'capacity': 1e15, 'transfer': 1e9, 'use_cost': 0, 'dig_speed': 2000, 'xp_factor': 200, 'max_blocks': 4096}",
                "{'capacity': 1, 'flight': {'flight_cost': 0, 'thrust': 2, 'max_climb': 3, 'fly_speed': 1}, 'shield': {'idle_cost': 0}}",
                "{'capacity': 1, 'modes': [{'name': 'normal', 'radius': 8, 'speed': 5, 'cost': 0, 'level': 9}]}")) {
            h.assertTrue(gear(good).isSuccess(), "accepted: " + good);
        }
        for (String bad : List.of(
                "{'capacity': -1}",
                "{'capacity': 1, 'transfer': -1}",
                "{'capacity': 1, 'use_cost': -1}",
                "{'capacity': 1, 'max_blocks': 100000}",
                "{'capacity': 1, 'flight': {'flight_cost': -1}}",
                "{'capacity': 1, 'flight': {'hover_cost': -1}}",
                "{'capacity': 1, 'shield': {'idle_cost': -1}}",
                "{'capacity': 1, 'shield': {'damage_cost': -1}}",
                "{'capacity': 1, 'shield': {'death_cost': -1}}",
                "{'capacity': 1, 'modes': [{'name': 'normal', 'radius': 300}]}",
                "{'capacity': 1, 'modes': [{'name': 'normal', 'radius': -1}]}",
                "{'capacity': 1, 'modes': [{'name': 'normal', 'cost': -1}]}")) {
            h.assertTrue(gear(bad).isError(), "refused: " + bad);
        }
        h.succeed();
    }

    private static DataResult<GearStats> gear(String json) {
        return GearStats.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json.replace('\'', '"')));
    }

    private static void recipesPresent(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        for (var item : ModItems.ALL) {
            Identifier id = item.getId();
            if (item == ModItems.GRAVITATION_CHESTPLATE && !Group.LAPPACKS.on()) continue; // both recipes use a lappack
            h.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent(), "recipe " + id);
        }
        h.succeed();
    }

    private static void energyChargeDrain(GameTestHelper h) {
        ItemStack drill = new ItemStack(ModItems.ADVANCED_DRILL.get());
        ElectricToolItem tool = (ElectricToolItem) drill.getItem();
        near(h, tool.getEnergyCapacity(drill), 400_000D, "capacity from data map");
        near(h, tool.insertEnergy(drill, 1_000D, false), 1_000D, "inserted");
        near(h, energy(drill), 1_000D, "stored");
        h.assertTrue(tool.useBlock(drill), "use with energy");
        near(h, energy(drill), 920D, "normal mode drain");
        tool.cycleMode(drill); // low power
        h.assertValueEqual(tool.mode(drill).name(), "low_power", "second mode");
        h.assertTrue(tool.useBlock(drill), "use in low power");
        near(h, energy(drill), 888D, "low power drain");
        tool.setEnergy(drill, 10D);
        h.assertTrue(!tool.powered(drill), "empty tool is unpowered");
        h.assertTrue(tool.getDestroySpeed(drill, Blocks.STONE.defaultBlockState()) == 1F, "unpowered digs at hand speed");
        h.assertTrue(!tool.isCorrectToolForDrops(drill, Blocks.STONE.defaultBlockState()), "unpowered drops nothing");
        tool.insertEnergy(drill, 1_000_000D, false);
        near(h, energy(drill), 400_000D, "charging stops at capacity");
        h.succeed();
    }

    private static void flightToggle(GameTestHelper h) {
        ServerPlayer sp = player(h, "flight");
        sp.setItemSlot(EquipmentSlot.CHEST, charged(ModItems.GRAVITATION_CHESTPLATE.get(), 1_000D));
        GearEvents.tickFlight(sp);
        h.assertTrue(!sp.getAbilities().mayfly, "no flight while off");
        GearEvents.handleKey(sp, 0);
        ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
        h.assertTrue(chest.getOrDefault(ModComponents.FLIGHT.get(), false), "key turns flight on");
        GearEvents.tickFlight(sp);
        h.assertTrue(sp.getAbilities().mayfly, "flight granted");
        h.assertTrue(sp.getAbilities().getFlyingSpeed() == 0.1F, "fly speed from data");
        near(h, energy(chest), 1_000D, "no drain on the ground");
        sp.getAbilities().flying = true;
        GearEvents.tickFlight(sp);
        near(h, energy(chest), 975D, "drain while flying");
        ((EnergyItemHandler) chest.getItem()).setEnergy(chest, 10D);
        GearEvents.tickFlight(sp);
        h.assertTrue(!sp.getAbilities().mayfly && !sp.getAbilities().flying, "flight taken when empty");
        h.assertTrue(sp.getAbilities().getFlyingSpeed() == GearEvents.DEFAULT_FLY_SPEED, "fly speed restored");
        h.assertTrue(!sp.getPersistentData().getBooleanOr(GearEvents.FLIGHT_FLAG, false), "flag cleared");
        h.succeed();
    }

    private static void jetpackThrustHover(GameTestHelper h) {
        ServerPlayer sp = player(h, "jetpack");
        sp.setItemSlot(EquipmentSlot.CHEST, charged(ModItems.ADVANCED_JETPACK.get(), 1_000D));
        ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
        sp.setDeltaMovement(0D, 0D, 0D);
        sp.fallDistance = 5D;
        h.assertTrue(JetpackLogic.tick(sp, true, true), "thrust");
        near(h, sp.getDeltaMovement().y, 0.15D, "thrust speed");
        near(h, energy(chest), 990D, "thrust drain");
        h.assertTrue(sp.fallDistance == 0D, "fall distance cleared");
        sp.setOnGround(false);
        sp.setDeltaMovement(0D, -1D, 0D);
        h.assertTrue(!JetpackLogic.tick(sp, false, true), "no hover while off");
        GearEvents.handleKey(sp, 0);
        h.assertTrue(chest.getOrDefault(ModComponents.HOVER.get(), false), "key turns hover on");
        h.assertTrue(JetpackLogic.tick(sp, false, true), "hover");
        near(h, sp.getDeltaMovement().y, -0.12D, "hover fall speed");
        near(h, energy(chest), 987D, "hover drain");
        ItemStack carbon = charged(ModItems.ADVANCED_CARBON_CHESTPLATE.get(), 5D);
        sp.setItemSlot(EquipmentSlot.CHEST, carbon);
        h.assertTrue(!JetpackLogic.tick(sp, true, true), "no thrust without energy");
        h.succeed();
    }

    private static void quantumShield(GameTestHelper h) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ftbic("quantum_helmet")));
        zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ftbic("quantum_leggings")));
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(ftbic("quantum_boots")));
        ItemStack chest = charged(ModItems.GRAVITATION_CHESTPLATE.get(), 2_500_000D);
        chest.set(ModComponents.SHIELD.get(), true);
        zombie.setItemSlot(EquipmentSlot.CHEST, chest);
        h.assertTrue(GearEvents.wearsShieldSet(zombie), "full set");
        float health = zombie.getHealth();
        zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 5F);
        h.assertTrue(zombie.getHealth() == health, "damage stopped");
        near(h, energy(zombie.getItemBySlot(EquipmentSlot.CHEST)), 2_400_000D, "damage drain");
        // 200 damage costs more than is stored, so it lands, and the death save pays instead.
        zombie.invulnerableTime = 0;
        zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 200F);
        h.assertTrue(zombie.isAlive(), "death prevented");
        near(h, energy(zombie.getItemBySlot(EquipmentSlot.CHEST)), 400_000D, "death drain");
        h.succeed();
    }

    private static void drillLevels(GameTestHelper h) {
        ItemStack drill = charged(ModItems.ADVANCED_DRILL.get(), 1_000D);
        ElectricToolItem tool = (ElectricToolItem) drill.getItem();
        h.assertValueEqual(tool.level(drill), 0, "starts at level 0");
        for (int i = 0; i < 6; i++) {
            h.assertTrue(tool.cycleMode(drill).level() == 0, "level 0 skips locked modes");
        }
        drill.set(ModComponents.XP.get(), 200);
        h.assertValueEqual(tool.level(drill), 1, "200 xp is level 1");
        drill.set(ModComponents.MODE.get(), 3);
        h.assertValueEqual(tool.cycleMode(drill).name(), "are_you_serious", "level 1 unlocks are you serious");
        h.assertValueEqual(tool.cycleMode(drill).name(), "normal", "world shatterer still locked");
        drill.set(ModComponents.XP.get(), 800);
        h.assertValueEqual(tool.level(drill), 2, "800 xp is level 2");
        drill.set(ModComponents.MODE.get(), 4);
        h.assertValueEqual(tool.cycleMode(drill).name(), "world_shatterer", "level 2 unlocks world shatterer");
        h.succeed();
    }

    private static void drillArea(GameTestHelper h) {
        ServerPlayer sp = player(h, "drill");
        ItemStack drill = charged(ModItems.ADVANCED_DRILL.get(), 100_000D);
        drill.set(ModComponents.MODE.get(), 3); // big holes, radius 1
        sp.setItemInHand(InteractionHand.MAIN_HAND, drill);
        for (int x = 3; x <= 5; x++) for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        h.setBlock(new BlockPos(5, 4, 5), Blocks.BEDROCK);
        BlockPos center = h.absolutePos(new BlockPos(4, 3, 5));
        int broken = GearEvents.breakArea(sp, center, Direction.NORTH);
        h.assertValueEqual(broken, 7, "extra blocks broken");
        h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 3, 5));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 5));
        h.assertBlockPresent(Blocks.BEDROCK, new BlockPos(5, 4, 5));
        ItemStack held = sp.getMainHandItem();
        h.assertValueEqual(held.getOrDefault(ModComponents.XP.get(), 0), 7, "experience per extra block");
        near(h, energy(held), 100_000D - 7 * 80D, "energy per extra block");
        h.succeed();
    }

    private static void treecapitator(GameTestHelper h) {
        ServerPlayer sp = player(h, "saw");
        ItemStack saw = charged(ModItems.ADVANCED_CHAINSAW.get(), 100_000D);
        saw.set(ModComponents.MODE.get(), 1);
        sp.setItemInHand(InteractionHand.MAIN_HAND, saw);
        for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(6, y, 6), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(7, 5, 6), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(6, 6, 6), Blocks.OAK_LEAVES);
        h.setBlock(new BlockPos(2, 2, 6), Blocks.OAK_LOG);
        sp.gameMode.destroyBlock(h.absolutePos(new BlockPos(6, 2, 6)));
        for (int y = 2; y <= 5; y++) h.assertBlockPresent(Blocks.AIR, new BlockPos(6, y, 6));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(7, 5, 6));
        h.assertBlockPresent(Blocks.OAK_LEAVES, new BlockPos(6, 6, 6));
        h.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(2, 2, 6));
        near(h, energy(sp.getMainHandItem()), 100_000D - 5 * 80D, "energy per log");
        h.succeed();
    }

    /** The test data tags bedrock as a log, to stand in for an unbreakable log from another mod. */
    private static void treecapitatorUnbreakable(GameTestHelper h) {
        h.assertTrue(Blocks.BEDROCK.defaultBlockState().is(BlockTags.LOGS), "bedrock is a log in the test data");
        ServerPlayer sp = player(h, "saw_unbreakable");
        ItemStack saw = charged(ModItems.ADVANCED_CHAINSAW.get(), 100_000D);
        saw.set(ModComponents.MODE.get(), 1);
        sp.setItemInHand(InteractionHand.MAIN_HAND, saw);
        h.setBlock(new BlockPos(6, 2, 6), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(6, 3, 6), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(6, 4, 6), Blocks.BEDROCK);
        sp.gameMode.destroyBlock(h.absolutePos(new BlockPos(6, 2, 6)));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(6, 3, 6));
        h.assertBlockPresent(Blocks.BEDROCK, new BlockPos(6, 4, 6));
        h.succeed();
    }

    private static void chainsawShears(GameTestHelper h) {
        ServerPlayer sp = player(h, "shears");
        ItemStack saw = charged(ModItems.ADVANCED_CHAINSAW.get(), 1_000D);
        sp.setItemInHand(InteractionHand.MAIN_HAND, saw);
        Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 2, 3));
        h.assertTrue(!sheep.isSheared(), "sheep starts woolly");
        h.assertTrue(saw.getItem().interactLivingEntity(saw, sp, sheep, InteractionHand.MAIN_HAND).consumesAction(), "shear accepted");
        h.assertTrue(sheep.isSheared(), "sheep sheared");
        near(h, energy(saw), 920D, "energy per shear");
        h.assertTrue(!saw.getItem().interactLivingEntity(saw, sp, sheep, InteractionHand.MAIN_HAND).consumesAction(), "bare sheep refused");
        Sheep second = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(5, 2, 3));
        ((EnergyItemHandler) saw.getItem()).setEnergy(saw, 10D);
        h.assertTrue(!saw.getItem().interactLivingEntity(saw, sp, second, InteractionHand.MAIN_HAND).consumesAction(), "empty saw refused");
        h.assertTrue(!second.isSheared(), "second sheep keeps wool");
        h.succeed();
    }

    private static void lappackCharging(GameTestHelper h) {
        ServerPlayer sp = player(h, "lappack");
        sp.setItemSlot(EquipmentSlot.CHEST, charged(ModItems.ADVANCED_LAPPACK.get(), 10_000D));
        ItemStack drill = charged(ModItems.ADVANCED_DRILL.get(), 0D);
        ItemStack battery = new ItemStack(ftbic("lv_battery"));
        ItemStack spare = charged(ModItems.ULTIMATE_LAPPACK.get(), 0D);
        sp.getInventory().setItem(0, drill);
        sp.getInventory().setItem(1, battery);
        sp.getInventory().setItem(2, spare);
        near(h, GearEvents.tickCharging(sp), 512D, "moved per tick");
        near(h, energy(sp.getInventory().getItem(0)), 512D, "drill charged");
        near(h, energy(sp.getItemBySlot(EquipmentSlot.CHEST)), 10_000D - 512D, "lappack drained");
        near(h, energy(sp.getInventory().getItem(1)), 0D, "batteries left alone");
        near(h, energy(sp.getInventory().getItem(2)), 0D, "other packs left alone");
        h.succeed();
    }

    private static void vajraSilk(GameTestHelper h) {
        ItemStack vajra = charged(ModItems.VAJRA.get(), 1_000_000D);
        VajraItem item = (VajraItem) vajra.getItem();
        var lookup = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var silk = lookup.getOrThrow(Enchantments.SILK_TOUCH);
        var fortune = lookup.getOrThrow(Enchantments.FORTUNE);
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(silk, vajra), 0, "no silk in normal mode");
        h.assertValueEqual(item.cycleMode(vajra).name(), VajraItem.SILK, "silk mode");
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(silk, vajra), 1, "silk touch active immediately");
        h.assertValueEqual(vajra.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(silk), 0, "no synthetic stored silk touch");
        // Fortune is suppressed while Silk mode is active, and restored in normal mode.
        EnchantmentHelper.updateEnchantments(vajra, m -> m.set(fortune, 3));
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(fortune, vajra), 0, "fortune suppressed in silk mode");
        h.assertValueEqual(item.getAllEnchantments(vajra, lookup).getLevel(silk), 1, "loot enchantments include silk");
        h.assertValueEqual(item.getAllEnchantments(vajra, lookup).getLevel(fortune), 0, "loot enchantments exclude fortune");
        // Unpowered Vajra gets no free Silk Touch.
        item.setEnergy(vajra, 0D);
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(silk, vajra), 0, "unpowered vajra has no silk");
        item.setEnergy(vajra, 1_000_000D);
        item.cycleMode(vajra);
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(silk, vajra), 0, "silk touch off");
        h.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(fortune, vajra), 3, "fortune restored in normal mode");
        h.assertTrue(item.getDestroySpeed(vajra, Blocks.OBSIDIAN.defaultBlockState()) >= 2_000F, "vajra speed");
        h.succeed();
    }

    private static void jetpackServerHover(GameTestHelper h) {
        ServerPlayer sp = player(h, "hover_srv");
        ItemStack jetpack = charged(ModItems.ADVANCED_JETPACK.get(), 1_000D);
        jetpack.set(ModComponents.HOVER.get(), true);
        sp.setItemSlot(EquipmentSlot.CHEST, jetpack);
        sp.setOnGround(false);
        sp.setDeltaMovement(0D, 0D, 0D);
        sp.setKnownMovement(new Vec3(0D, -0.12D, 0D));
        sp.fallDistance = 20D;
        h.assertTrue(JetpackLogic.tick(sp, false, false), "server hover engages from knownMovement");
        near(h, energy(sp.getItemBySlot(EquipmentSlot.CHEST)), 997D, "server hover drains energy");
        h.assertTrue(sp.fallDistance == 0D, "server hover clears fall distance");
        h.succeed();
    }

    /** Swapping to a Quantum Chestplate in the air keeps flight, and taking that off ends it. */
    private static void flightQuantumSwap(GameTestHelper h) {
        ServerPlayer sp = player(h, "flight_swap");
        ItemStack chest = charged(ModItems.GRAVITATION_CHESTPLATE.get(), 1_000D);
        chest.set(ModComponents.FLIGHT.get(), true);
        sp.setItemSlot(EquipmentSlot.CHEST, chest);
        GearEvents.tickFlight(sp);
        sp.getAbilities().flying = true;
        ItemStack quantum = new ItemStack(ftbic("quantum_chestplate"));
        ((EnergyItemHandler) quantum.getItem()).setEnergy(quantum, 1_000_000D);
        sp.setItemSlot(EquipmentSlot.CHEST, quantum);
        QuantumFlightHandler.onPlayerTick(new PlayerTickEvent.Post(sp));
        GearEvents.tickFlight(sp);
        h.assertTrue(sp.getAbilities().mayfly && sp.getAbilities().flying, "flight kept with the quantum chestplate");
        h.assertTrue(sp.getAbilities().getFlyingSpeed() == GearEvents.DEFAULT_FLY_SPEED, "fly speed restored");
        sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        QuantumFlightHandler.onPlayerTick(new PlayerTickEvent.Post(sp));
        GearEvents.tickFlight(sp);
        h.assertTrue(!sp.getAbilities().mayfly && !sp.getAbilities().flying, "flight ends without a chestplate");
        h.succeed();
    }

    private static void flightCreativeSpeedReset(GameTestHelper h) {
        ServerPlayer sp = player(h, "flight_crea");
        ItemStack chest = charged(ModItems.GRAVITATION_CHESTPLATE.get(), 1_000D);
        chest.set(ModComponents.FLIGHT.get(), true);
        sp.setItemSlot(EquipmentSlot.CHEST, chest);
        GearEvents.tickFlight(sp);
        h.assertTrue(sp.getAbilities().getFlyingSpeed() == 0.1F, "fly speed raised");
        sp.setGameMode(GameType.CREATIVE);
        GearEvents.tickFlight(sp);
        h.assertTrue(sp.getAbilities().getFlyingSpeed() == GearEvents.DEFAULT_FLY_SPEED, "fly speed reset in creative");
        h.assertTrue(!sp.getPersistentData().getBooleanOr(GearEvents.FLIGHT_FLAG, false), "flag cleared in creative");
        h.succeed();
    }

    private static void shieldIframes(GameTestHelper h) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ftbic("quantum_helmet")));
        zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ftbic("quantum_leggings")));
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(ftbic("quantum_boots")));
        ItemStack chest = charged(ModItems.GRAVITATION_CHESTPLATE.get(), 2_500_000D);
        chest.set(ModComponents.SHIELD.get(), true);
        zombie.setItemSlot(EquipmentSlot.CHEST, chest);
        zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 5F);
        near(h, energy(zombie.getItemBySlot(EquipmentSlot.CHEST)), 2_400_000D, "first hit drained");
        // Second identical hit during i-frames must not drain again.
        zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 5F);
        near(h, energy(zombie.getItemBySlot(EquipmentSlot.CHEST)), 2_400_000D, "iframe hit did not double drain");
        h.succeed();
    }

    private static void drillAreaReserve(GameTestHelper h) {
        ServerPlayer sp = player(h, "drill_res");
        ItemStack drill = charged(ModItems.ADVANCED_DRILL.get(), 160D); // exactly 2 blocks
        drill.set(ModComponents.MODE.get(), 3); // big holes
        sp.setItemInHand(InteractionHand.MAIN_HAND, drill);
        for (int x = 3; x <= 5; x++) for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        BlockPos center = h.absolutePos(new BlockPos(4, 3, 5));
        int broken = GearEvents.breakArea(sp, center, Direction.NORTH);
        h.assertValueEqual(broken, 1, "only 1 extra block broken so center keeps its energy");
        near(h, energy(sp.getMainHandItem()), 80D, "energy reserved for origin block");
        h.assertTrue(((ElectricToolItem) sp.getMainHandItem().getItem()).isCorrectToolForDrops(sp.getMainHandItem(), Blocks.STONE.defaultBlockState()),
                "origin block still harvestable");
        h.succeed();
    }

    private static void unpoweredMeleeAndShear(GameTestHelper h) {
        ItemStack saw = new ItemStack(ModItems.ADVANCED_CHAINSAW.get());
        h.assertTrue(saw.getAttributeModifiers().modifiers().isEmpty(), "empty chainsaw has no attack bonus");
        h.assertTrue(!saw.canPerformAction(ItemAbilities.SHEARS_DIG), "empty chainsaw cannot shear dig");
        ((EnergyItemHandler) saw.getItem()).setEnergy(saw, 1_000D);
        h.assertTrue(!saw.getAttributeModifiers().modifiers().isEmpty(), "powered chainsaw has attack bonus");
        h.assertTrue(saw.canPerformAction(ItemAbilities.SHEARS_DIG), "powered chainsaw supports shear dig");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, String recipe, int width, int height, List<ItemStack> grid) {
        var holder = h.getLevel().getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE, GraviSuitContra.id(recipe)));
        h.assertTrue(holder.isPresent(), "recipe " + recipe);
        CraftingRecipe r = (CraftingRecipe) holder.get().value();
        CraftingInput input = CraftingInput.of(width, height, grid);
        h.assertTrue(r.matches(input, h.getLevel()), "grid matches " + recipe);
        return r.assemble(input);
    }

    private static void upgradeRecipesKeepGear(GameTestHelper h) {
        var lookup = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var protection = lookup.getOrThrow(Enchantments.PROTECTION);
        ItemStack S = new ItemStack(ModItems.SUPERCONDUCTOR.get());
        ItemStack G = new ItemStack(ModItems.GRAVITATION_ENGINE.get());

        // Advanced Carbon Chestplate -> Gravitation Chestplate keeps energy, enchantments and name.
        ItemStack carbon = charged(ModItems.ADVANCED_CARBON_CHESTPLATE.get(), 1_000_000D);
        EnchantmentHelper.updateEnchantments(carbon, m -> m.set(protection, 4));
        carbon.set(DataComponents.CUSTOM_NAME, Component.literal("Suit"));
        ArmorTrim trim = new ArmorTrim(
                h.getLevel().registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.DIAMOND),
                h.getLevel().registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SILENCE));
        carbon.set(DataComponents.TRIM, trim);
        ItemStack lappack = charged(ModItems.ULTIMATE_LAPPACK.get(), 500_000D);
        ItemStack grav = craft(h, "gravitation_chestplate_from_advanced_carbon", 3, 3, List.of(
                S.copy(), carbon, S.copy(),
                G.copy(), lappack, G.copy(),
                S.copy(), new ItemStack(ftbic("antimatter")), S.copy()));
        h.assertTrue(grav.is(ModItems.GRAVITATION_CHESTPLATE.get()), "result is the gravitation chestplate");
        near(h, energy(grav), 1_500_000D, "energy carried over and added up");
        h.assertValueEqual(grav.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(protection), 4, "protection kept");
        h.assertValueEqual(grav.getHoverName().getString(), "Suit", "custom name kept");
        h.assertTrue(trim.equals(grav.get(DataComponents.TRIM)), "armor trim kept");

        // Quantum Chestplate path keeps energy too, capped at the chestplate's capacity.
        ItemStack quantum = new ItemStack(ftbic("quantum_chestplate"));
        ((EnergyItemHandler) quantum.getItem()).setEnergy(quantum, 1_000D);
        ItemStack full = charged(ModItems.ULTIMATE_LAPPACK.get(), 60_000_000D);
        ItemStack grav2 = craft(h, "gravitation_chestplate", 3, 3, List.of(
                S.copy(), quantum, S.copy(),
                G.copy(), full, G.copy(),
                S.copy(), ItemStack.EMPTY, S.copy()));
        near(h, energy(grav2), ((EnergyItemHandler) grav2.getItem()).getEnergyCapacity(grav2), "energy capped at capacity");

        // Advanced Jetpack + Carbon Chestplate keeps the jetpack's charge.
        ItemStack jet = charged(ModItems.ADVANCED_JETPACK.get(), 2_000_000D);
        ItemStack adv = craft(h, "advanced_carbon_chestplate", 1, 3, List.of(
                jet, new ItemStack(ftbic("carbon_chestplate")), new ItemStack(ftbic("advanced_circuit"))));
        h.assertTrue(adv.is(ModItems.ADVANCED_CARBON_CHESTPLATE.get()), "result is the advanced carbon chestplate");
        near(h, energy(adv), 2_000_000D, "jetpack energy kept");

        // Lappack upgrade keeps energy.
        ItemStack adLap = charged(ModItems.ADVANCED_LAPPACK.get(), 3_000_000D);
        ItemStack I = new ItemStack(ftbic("iridium_plate"));
        ItemStack A = new ItemStack(ftbic("antimatter_crystal"));
        ItemStack ult = craft(h, "ultimate_lappack", 3, 3, List.of(
                I.copy(), new ItemStack(ftbic("iridium_circuit")), I.copy(),
                A.copy(), adLap, A.copy(),
                I.copy(), ItemStack.EMPTY, I.copy()));
        near(h, energy(ult), 3_000_000D, "lappack energy kept");
        h.succeed();
    }

    // ---------------------------------------------------------------- config

    /** An item, its data map entry and its place in the creative tab exist exactly when a group that needs it is on. */
    private static void configMatchesRegistry(GameTestHelper h) {
        ModItems.GROUPS.forEach((id, groups) -> {
            boolean on = GearConfig.any(groups.toArray(Group[]::new));
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(id) == on, id + " registered should be " + on);
            h.assertTrue(ModItems.ALL.stream().anyMatch(item -> item.getId().equals(id)) == on, id + " in the tab should be " + on);
        });
        h.succeed();
    }

    /** Everything in the shipped data that names one of the mod's items copes with that item being gone. */
    private static void configDataGuarded(GameTestHelper h) {
        recipes(h).forEach((id, recipe) -> {
            JsonObject body = recipe.deepCopy();
            body.remove(CONDITIONS);
            h.assertTrue(ownItems(body).equals(required(recipe)), "recipe " + id + " has a condition for every own item");
        });
        var resources = h.getLevel().getServer().getResourceManager();
        int[] seen = new int[2];
        resources.listResources("data_maps/item", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            for (var entry : GsonHelper.getAsJsonObject(read(resource), "values", new JsonObject()).entrySet()) {
                if (!ModItems.GROUPS.containsKey(Identifier.tryParse(entry.getKey()))) continue;
                seen[0]++;
                h.assertTrue(required(entry.getValue().getAsJsonObject()).contains(Identifier.parse(entry.getKey())),
                        "data map " + id + " has a condition for " + entry.getKey());
            }
        });
        resources.listResourceStacks("tags/item", id -> id.getPath().endsWith(".json")).forEach((id, stack) -> stack.forEach(resource -> {
            JsonObject tag = read(resource);
            if (!tag.has("values")) return;
            for (JsonElement value : tag.getAsJsonArray("values")) {
                if (ownItems(value).isEmpty()) continue;
                seen[1]++;
                h.assertTrue(value.isJsonObject() && !GsonHelper.getAsBoolean(value.getAsJsonObject(), "required", true),
                        "tag " + id + " marks " + value + " as optional");
            }
        }));
        h.assertTrue(seen[0] >= 25 && seen[1] >= 20, "found the data to check: " + seen[0] + " map entries, " + seen[1] + " tag entries");
        h.succeed();
    }

    /** For all 32 switch combinations, every item left in the game can still be crafted from items left in the game. */
    private static void configEveryCombination(GameTestHelper h) {
        Map<Identifier, JsonObject> recipes = recipes(h);
        Group[] all = Group.values();
        for (int mask = 0; mask < 1 << all.length; mask++) {
            Set<Group> on = EnumSet.noneOf(Group.class);
            for (Group group : all) {
                if ((mask & 1 << group.ordinal()) != 0) on.add(group);
            }
            Set<Identifier> present = new HashSet<>();
            ModItems.GROUPS.forEach((id, groups) -> {
                if (groups.stream().anyMatch(on::contains)) present.add(id);
            });
            Set<Identifier> craftable = new HashSet<>();
            recipes.values().stream().filter(recipe -> present.containsAll(required(recipe)))
                    .forEach(recipe -> craftable.addAll(ownItems(recipe.get("result"))));
            if (!on.contains(Group.LAPPACKS)) present.remove(GraviSuitContra.id("gravitation_chestplate")); // known: both recipes use a lappack
            h.assertTrue(craftable.equals(present), "with " + on + " on, present " + present + " but craftable " + craftable);
        }
        h.succeed();
    }

    private static final String CONDITIONS = "neoforge:conditions";

    private static Map<Identifier, JsonObject> recipes(GameTestHelper h) {
        Map<Identifier, JsonObject> found = new LinkedHashMap<>();
        h.getLevel().getServer().getResourceManager()
                .listResources("recipe", id -> id.getNamespace().equals(GraviSuitContra.MODID) && id.getPath().endsWith(".json"))
                .forEach((id, resource) -> found.put(id, read(resource)));
        h.assertTrue(found.size() >= 17, "recipe files found: " + found.size());
        return found;
    }

    private static JsonObject read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return GsonHelper.parse(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The items a file's {@code neoforge:registered} conditions ask for. */
    private static Set<Identifier> required(JsonObject json) {
        Set<Identifier> ids = new HashSet<>();
        for (JsonElement condition : GsonHelper.getAsJsonArray(json, CONDITIONS, new JsonArray())) {
            JsonObject c = condition.getAsJsonObject();
            if ("neoforge:registered".equals(c.get("type").getAsString())) ids.add(Identifier.parse(c.get("value").getAsString()));
        }
        return ids;
    }

    /** Every item of this mod named anywhere in the values of the JSON. */
    private static Set<Identifier> ownItems(JsonElement json) {
        Set<Identifier> ids = new HashSet<>();
        if (json.isJsonObject()) {
            json.getAsJsonObject().asMap().values().forEach(value -> ids.addAll(ownItems(value)));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(value -> ids.addAll(ownItems(value)));
        } else if (json.isJsonPrimitive()) {
            Identifier id = Identifier.tryParse(json.getAsString());
            if (id != null && ModItems.GROUPS.containsKey(id)) ids.add(id);
        }
        return ids;
    }
}
