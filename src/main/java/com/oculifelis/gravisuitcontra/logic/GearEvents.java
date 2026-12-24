package com.oculifelis.gravisuitcontra.logic;

import com.oculifelis.gravisuitcontra.GearConfig;
import com.oculifelis.gravisuitcontra.GearConfig.Group;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.item.ChainsawItem;
import com.oculifelis.gravisuitcontra.item.ChargingGear;
import com.oculifelis.gravisuitcontra.item.ElectricToolItem;
import com.oculifelis.gravisuitcontra.item.GravitationChestplateItem;
import com.oculifelis.gravisuitcontra.item.JetpackGear;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import dev.ftb.mods.ftbic.events.QuantumFlightHandler;
import dev.ftb.mods.ftbic.item.BatteryItem;
import dev.ftb.mods.ftbic.item.FTBICItems;
import dev.ftb.mods.ftbic.util.BatterySlotHelper;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-side gear behaviour: flight, jetpack energy, pack charging, the Quantum Shield and area mining. */
public final class GearEvents {
    public static final String FLIGHT_FLAG = "gravisuitcontra_flight";
    public static final float DEFAULT_FLY_SPEED = 0.05F;
    public static final TagKey<Item> SHIELD_HELMET = TagKey.create(Registries.ITEM, GraviSuitContra.id("shield_helmet"));
    public static final TagKey<Item> SHIELD_LEGGINGS = TagKey.create(Registries.ITEM, GraviSuitContra.id("shield_leggings"));
    public static final TagKey<Item> SHIELD_BOOTS = TagKey.create(Registries.ITEM, GraviSuitContra.id("shield_boots"));

    /** Set while this mod breaks extra blocks, so those breaks do not start more area breaks. */
    private static boolean breaking;

    private GearEvents() {}

    public static void register(IEventBus bus) {
        boolean gravitation = Group.GRAVITATION_CHESTPLATE.on();
        if (GearConfig.any(Group.GRAVITATION_CHESTPLATE, Group.JETPACKS, Group.LAPPACKS)) bus.addListener(GearEvents::onPlayerTick);
        if (gravitation) {
            bus.addListener(EventPriority.HIGH, GearEvents::onDamage);
            bus.addListener(GearEvents::onDeath);
        } else {
            bus.addListener(GearEvents::onLoginWithoutFlight);
        }
        if (GearConfig.any(Group.MINING_TOOLS, Group.VAJRA)) bus.addListener(EventPriority.LOWEST, GearEvents::onBreak);
    }

    /** A player who logged out in flight still has it saved. With the chestplate gone, nothing else would take it back. */
    private static void onLoginWithoutFlight(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) tickFlight(sp);
    }

    // ---------------------------------------------------------------- ticking

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        boolean gravitation = Group.GRAVITATION_CHESTPLATE.on();
        if (gravitation) tickFlight(sp);
        if (Group.JETPACKS.on()) JetpackLogic.tick(sp, sp.getLastClientInput().jump(), sp instanceof FakePlayer);
        if (gravitation || Group.LAPPACKS.on()) tickCharging(sp);
        if (gravitation) tickShield(sp);
    }

    /** Gives or takes creative-style flight for the gravitation chestplate and drains energy while flying. */
    public static void tickFlight(ServerPlayer sp) {
        boolean granted = sp.getPersistentData().getBooleanOr(FLIGHT_FLAG, false);
        if (sp.isCreative() || sp.isSpectator()) {
            if (granted) {
                sp.getAbilities().setFlyingSpeed(DEFAULT_FLY_SPEED);
                sp.getPersistentData().remove(FLIGHT_FLAG);
                sp.onUpdateAbilities();
            }
            return;
        }
        ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
        GearStats.Flight flight = null;
        GravitationChestplateItem item = null;
        if (chest.getItem() instanceof GravitationChestplateItem g && chest.getOrDefault(ModComponents.FLIGHT.get(), false)) {
            flight = GearStats.of(chest).flight().orElse(null);
            item = g;
        }
        boolean want = flight != null && item.getEnergy(chest) >= flight.flightCost();
        var abilities = sp.getAbilities();
        if (want) {
            if (!granted || !abilities.mayfly || abilities.getFlyingSpeed() != flight.flySpeed()) {
                abilities.mayfly = true;
                abilities.setFlyingSpeed(flight.flySpeed());
                sp.getPersistentData().putBoolean(FLIGHT_FLAG, true);
                sp.onUpdateAbilities();
            }
            if (abilities.flying) {
                double next = Math.max(0D, item.getEnergy(chest) - flight.flightCost());
                item.setEnergy(chest, next);
                sp.resetFallDistance();
                if (next < flight.flightCost()) {
                    revokeFlight(sp);
                }
            }
        } else if (granted) {
            revokeFlight(sp);
        }
    }

    /**
     * Takes flight back. FTB Industrial Contraptions only takes back flight it gave itself, so a player who swapped to
     * its Quantum Chestplate gets flight from that mod again here, while still in the air.
     */
    private static void revokeFlight(ServerPlayer sp) {
        var abilities = sp.getAbilities();
        abilities.mayfly = false;
        if (sp.getItemBySlot(EquipmentSlot.CHEST).is(FTBICItems.QUANTUM_CHESTPLATE.get())) {
            QuantumFlightHandler.onPlayerTick(new PlayerTickEvent.Post(sp));
        }
        if (!abilities.mayfly) abilities.flying = false;
        abilities.setFlyingSpeed(DEFAULT_FLY_SPEED);
        sp.getPersistentData().remove(FLIGHT_FLAG);
        sp.onUpdateAbilities();
    }

    /** A worn pack with a transfer rate charges the wearer's other energy items. Returns Zaps moved. */
    public static double tickCharging(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!isCharger(chest) || !(chest.getItem() instanceof EnergyItemHandler source)) return 0D;
        double budget = Math.min(GearStats.of(chest).transfer(), source.getEnergy(chest));
        if (budget <= 0D) return 0D;
        double moved = 0D;
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        seen.add(chest);
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && moved < budget; i++) {
            moved += chargeOne(inv.getItem(i), budget - moved, seen);
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (moved >= budget) break;
            moved += chargeOne(player.getItemBySlot(slot), budget - moved, seen);
        }
        if (moved > 0D) source.setEnergy(chest, Math.max(0D, source.getEnergy(chest) - moved));
        return moved;
    }

    private static double chargeOne(ItemStack stack, double max, Set<ItemStack> seen) {
        if (stack.isEmpty() || !seen.add(stack)) return 0D;
        if (stack.getItem() instanceof EnergyItemHandler target) {
            if (!target.canInsertEnergy() || stack.getItem() instanceof BatteryItem || isCharger(stack) || target.isCreativeEnergyItem()) {
                return 0D;
            }
            double need = target.getEnergyCapacity(stack) - target.getEnergy(stack);
            if (need <= 0D) return 0D;
            return target.insertEnergy(stack, Math.min(need, max), false);
        }
        return BatterySlotHelper.chargeForeignItem(stack, max);
    }

    public static boolean isCharger(ItemStack stack) {
        return stack.getItem() instanceof ChargingGear && GearStats.of(stack).transfer() > 0D;
    }

    // ---------------------------------------------------------------- shield

    public static boolean wearsShieldSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof GravitationChestplateItem
                && entity.getItemBySlot(EquipmentSlot.HEAD).is(SHIELD_HELMET)
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(SHIELD_LEGGINGS)
                && entity.getItemBySlot(EquipmentSlot.FEET).is(SHIELD_BOOTS);
    }

    private static GearStats.Shield activeShield(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.getOrDefault(ModComponents.SHIELD.get(), false) || !wearsShieldSet(entity)) return null;
        return GearStats.of(chest).shield().orElse(null);
    }

    /** Idle drain. The shield switches itself off without the full set or enough energy. */
    public static void tickShield(ServerPlayer sp) {
        ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof GravitationChestplateItem g) || !chest.getOrDefault(ModComponents.SHIELD.get(), false)) return;
        if (sp.isCreative() || sp.isSpectator()) return;
        GearStats.Shield shield = GearStats.of(chest).shield().orElse(null);
        if (shield == null || !wearsShieldSet(sp) || g.getEnergy(chest) < shield.idleCost()) {
            chest.set(ModComponents.SHIELD.get(), false);
            sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.shield_down"));
            return;
        }
        g.setEnergy(chest, g.getEnergy(chest) - shield.idleCost());
    }

    private static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        float dmg = event.getNewDamage();
        if (dmg <= 0F) return;
        GearStats.Shield shield = activeShield(entity);
        if (shield == null) return;
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        GravitationChestplateItem g = (GravitationChestplateItem) chest.getItem();
        double cost = shield.damageCost() * dmg;
        if (g.getEnergy(chest) >= cost) {
            g.setEnergy(chest, g.getEnergy(chest) - cost);
            event.setNewDamage(0F);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        GearStats.Shield shield = activeShield(entity);
        if (shield == null || shield.deathCost() <= 0D) return;
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        GravitationChestplateItem g = (GravitationChestplateItem) chest.getItem();
        if (g.getEnergy(chest) >= shield.deathCost()) {
            g.setEnergy(chest, g.getEnergy(chest) - shield.deathCost());
            entity.setHealth(entity.getMaxHealth());
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- keys

    /** Key 0 toggles flight (gravitation chestplate) or hover (jetpacks). Key 1 cycles the held tool's mode, else toggles the shield. */
    public static void handleKey(ServerPlayer sp, int key) {
        ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
        if (key == 0) {
            if (chest.getItem() instanceof GravitationChestplateItem) {
                sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.flight", onOff(toggle(chest, ModComponents.FLIGHT.get()))));
            } else if (chest.getItem() instanceof JetpackGear) {
                sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.hover", onOff(toggle(chest, ModComponents.HOVER.get()))));
            }
        } else if (key == 1) {
            ItemStack held = sp.getMainHandItem();
            if (held.getItem() instanceof ElectricToolItem tool) {
                GearStats.Mode mode = tool.cycleMode(held);
                sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.mode", ElectricToolItem.modeName(mode)));
            } else if (chest.getItem() instanceof GravitationChestplateItem g) {
                boolean on = chest.getOrDefault(ModComponents.SHIELD.get(), false);
                if (!on) {
                    if (!wearsShieldSet(sp)) {
                        sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.shield_needs_set"));
                        return;
                    }
                    GearStats.Shield shield = GearStats.of(chest).shield().orElse(null);
                    if (!sp.isCreative() && !sp.isSpectator() && (shield == null || g.getEnergy(chest) < shield.idleCost())) {
                        sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.shield_down"));
                        return;
                    }
                }
                chest.set(ModComponents.SHIELD.get(), !on);
                sp.sendOverlayMessage(Component.translatable("message.gravisuitcontra.shield", onOff(!on)));
            }
        }
    }

    private static boolean toggle(ItemStack stack, DataComponentType<Boolean> type) {
        boolean now = !stack.getOrDefault(type, false);
        stack.set(type, now);
        return now;
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off");
    }

    // ---------------------------------------------------------------- area mining

    private static void onBreak(BreakBlockEvent event) {
        if (breaking || !(event.getPlayer() instanceof ServerPlayer sp)) return;
        ItemStack held = sp.getMainHandItem();
        if (!(held.getItem() instanceof ElectricToolItem tool)) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        if (!tool.handles(state) || !tool.powered(held)) return;
        if (tool instanceof ChainsawItem saw && saw.treecapitator(held) && state.is(BlockTags.LOGS)) {
            fellTree(sp, pos);
        } else if (tool.mode(held).radius() > 0) {
            breakArea(sp, pos, hitFace(sp, pos));
        }
    }

    private static Direction hitFace(ServerPlayer sp, BlockPos pos) {
        HitResult hit = sp.pick(sp.blockInteractionRange(), 1F, false);
        if (hit instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK && bhr.getBlockPos().equals(pos)) {
            return bhr.getDirection();
        }
        return Direction.getApproximateNearest(sp.getLookAngle()).getOpposite();
    }

    /**
     * Breaks the square around {@code pos} on the plane facing {@code face}, sized by the held tool's
     * mode. Skips blocks the tool is not for and blocks much harder than the one mined. Each extra block
     * gives the tool one experience point. Returns how many extra blocks broke.
     */
    public static int breakArea(ServerPlayer sp, BlockPos pos, Direction face) {
        ItemStack held = sp.getMainHandItem();
        if (!(held.getItem() instanceof ElectricToolItem tool)) return 0;
        int radius = tool.mode(held).radius();
        if (radius <= 0) return 0;
        Level level = sp.level();
        float originHardness = level.getBlockState(pos).getDestroySpeed(level, pos);
        Direction.Axis axis = face.getAxis();
        boolean creative = sp.isCreative();
        // Reserve one block's cost for the origin block, which destroyBlock harvests and drains after BreakBlockEvent.
        double minEnergy = creative ? 0D : tool.blockCost(held) * 2D;
        int count = 0;
        breaking = true;
        try {
            for (int a = -radius; a <= radius; a++) {
                for (int b = -radius; b <= radius; b++) {
                    if (a == 0 && b == 0) continue;
                    BlockPos p = switch (axis) {
                        case X -> pos.offset(0, a, b);
                        case Y -> pos.offset(a, 0, b);
                        case Z -> pos.offset(a, b, 0);
                    };
                    if (!level.isLoaded(p)) continue;
                    BlockState st = level.getBlockState(p);
                    if (st.isAir() || !tool.handles(st)) continue;
                    float hardness = st.getDestroySpeed(level, p);
                    if (hardness < 0F || hardness > originHardness + 1.5F) continue;
                    if (!creative && tool.getEnergy(held) < minEnergy) return count;
                    if (sp.gameMode.destroyBlock(p)) count++;
                }
            }
        } finally {
            breaking = false;
            if (!creative && count > 0 && GearStats.of(held).xpFactor() > 0D) {
                held.set(ModComponents.XP.get(), held.getOrDefault(ModComponents.XP.get(), 0) + count);
            }
        }
        return count;
    }

    /** Breaks every log touching the one cut, up to the chainsaw's {@code max_blocks}. Returns how many extra logs broke. */
    public static int fellTree(ServerPlayer sp, BlockPos origin) {
        ItemStack held = sp.getMainHandItem();
        if (!(held.getItem() instanceof ElectricToolItem tool)) return 0;
        int max = Math.max(0, GearStats.of(held).maxBlocks());
        Level level = sp.level();
        boolean creative = sp.isCreative();
        double minEnergy = creative ? 0D : tool.blockCost(held) * 2D;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);
        int count = 0;
        breaking = true;
        try {
            while (!queue.isEmpty() && count < max) {
                BlockPos at = queue.poll();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos next = at.offset(dx, dy, dz);
                            if (!visited.add(next) || !level.isLoaded(next) || !level.getBlockState(next).is(BlockTags.LOGS)) continue;
                            if (level.getBlockState(next).getDestroySpeed(level, next) < 0F) continue; // unbreakable
                            if (count >= max || (!creative && tool.getEnergy(held) < minEnergy)) return count;
                            if (sp.gameMode.destroyBlock(next)) {
                                count++;
                                queue.add(next);
                            }
                        }
                    }
                }
            }
        } finally {
            breaking = false;
        }
        return count;
    }
}
