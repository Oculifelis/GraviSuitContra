package com.oculifelis.gravisuitcontra.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Numbers for one piece of gear, read from the item data map {@code gravisuitcontra:gear}
 * ({@code data/gravisuitcontra/data_maps/item/gear.json}). Energy is in Zaps. An item with no
 * entry falls back to the defaults it was registered with.
 */
public record GearStats(double capacity, double transfer, double useCost, float digSpeed,
                        Optional<Flight> flight, Optional<Shield> shield, List<Mode> modes,
                        double xpFactor, int maxBlocks) {

    /** Largest mode radius a data pack can set, a 17x17 face. Every block of it is looked at when one breaks. */
    public static final int MAX_RADIUS = 8;
    /** Most logs a data pack can let one cut fell. */
    public static final int MAX_TREE_BLOCKS = 4096;
    /** Fastest a data pack can move a player, in blocks per tick. */
    private static final double MAX_MOTION = 10D;

    /** Ranges for the numbers. On their own, as the records below can be loaded before the rest of this class. */
    private static final class Range {
        /** Energy and experience. Below zero, using the gear would fill it up. */
        static final Codec<Double> AMOUNT = Codec.doubleRange(0D, Double.MAX_VALUE);
        static final Codec<Double> MOTION = Codec.doubleRange(0D, MAX_MOTION);
        static final Codec<Float> FACTOR = Codec.floatRange(0F, Float.MAX_VALUE);
    }

    /** Flight and jetpack numbers. Costs are per tick. */
    public record Flight(double flightCost, double hoverCost, double thrust, double maxClimb,
                         double hoverFall, float flySpeed) {
        public static final Codec<Flight> CODEC = RecordCodecBuilder.create(i -> i.group(
                Range.AMOUNT.optionalFieldOf("flight_cost", 0D).forGetter(Flight::flightCost),
                Range.AMOUNT.optionalFieldOf("hover_cost", 0D).forGetter(Flight::hoverCost),
                Range.MOTION.optionalFieldOf("thrust", 0D).forGetter(Flight::thrust),
                Range.MOTION.optionalFieldOf("max_climb", 0.4D).forGetter(Flight::maxClimb),
                Range.MOTION.optionalFieldOf("hover_fall", 0.1D).forGetter(Flight::hoverFall),
                Codec.floatRange(0F, (float) MAX_MOTION).optionalFieldOf("fly_speed", 0.05F).forGetter(Flight::flySpeed)
        ).apply(i, Flight::new));
    }

    /** Quantum Shield numbers. Idle cost is per tick, damage cost per point of damage stopped. */
    public record Shield(double idleCost, double damageCost, double deathCost) {
        public static final Codec<Shield> CODEC = RecordCodecBuilder.create(i -> i.group(
                Range.AMOUNT.optionalFieldOf("idle_cost", 0D).forGetter(Shield::idleCost),
                Range.AMOUNT.optionalFieldOf("damage_cost", 0D).forGetter(Shield::damageCost),
                Range.AMOUNT.optionalFieldOf("death_cost", 0D).forGetter(Shield::deathCost)
        ).apply(i, Shield::new));
    }

    /** A tool mode. Radius 0 mines one block, 1 a 3x3 face, 2 a 5x5 face. Level is the tool level it needs. */
    public record Mode(String name, int radius, float speed, float cost, int level) {
        public static final Codec<Mode> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Mode::name),
                Codec.intRange(0, MAX_RADIUS).optionalFieldOf("radius", 0).forGetter(Mode::radius),
                Range.FACTOR.optionalFieldOf("speed", 1F).forGetter(Mode::speed),
                Range.FACTOR.optionalFieldOf("cost", 1F).forGetter(Mode::cost),
                Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("level", 0).forGetter(Mode::level)
        ).apply(i, Mode::new));
    }

    public static final Codec<GearStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Range.AMOUNT.fieldOf("capacity").forGetter(GearStats::capacity),
            Range.AMOUNT.optionalFieldOf("transfer", 0D).forGetter(GearStats::transfer),
            Range.AMOUNT.optionalFieldOf("use_cost", 0D).forGetter(GearStats::useCost),
            Range.FACTOR.optionalFieldOf("dig_speed", 1F).forGetter(GearStats::digSpeed),
            Flight.CODEC.optionalFieldOf("flight").forGetter(GearStats::flight),
            Shield.CODEC.optionalFieldOf("shield").forGetter(GearStats::shield),
            Mode.CODEC.listOf().optionalFieldOf("modes", List.of()).forGetter(GearStats::modes),
            Range.AMOUNT.optionalFieldOf("xp_factor", 0D).forGetter(GearStats::xpFactor),
            Codec.intRange(0, MAX_TREE_BLOCKS).optionalFieldOf("max_blocks", 0).forGetter(GearStats::maxBlocks)
    ).apply(i, GearStats::new));

    public static final DataMapType<Item, GearStats> GEAR = DataMapType
            .builder(GraviSuitContra.id("gear"), Registries.ITEM, CODEC)
            .synced(CODEC, false)
            .build();

    public static void registerDataMap(RegisterDataMapTypesEvent event) {
        event.register(GEAR);
    }

    /** Data map entry for this item, if a datapack gave one. */
    @SuppressWarnings("deprecation")
    public static Optional<GearStats> lookup(Item item) {
        return Optional.ofNullable(item.builtInRegistryHolder().getData(GEAR));
    }

    /** Stats for a stack: the data map entry, else the item's own defaults. */
    public static GearStats of(ItemStack stack) {
        Item item = stack.getItem();
        GearStats stats = lookup(item).orElse(null);
        if (stats != null) return stats;
        return item instanceof HasGearStats h ? h.defaultStats() : EMPTY;
    }

    public static final GearStats EMPTY = new GearStats(0D, 0D, 0D, 1F, Optional.empty(), Optional.empty(), List.of(), 0D, 0);

    /** Builder helpers for code defaults. */
    public static GearStats simple(double capacity, double transfer) {
        return new GearStats(capacity, transfer, 0D, 1F, Optional.empty(), Optional.empty(), List.of(), 0D, 0);
    }

    public GearStats withFlight(Flight f) {
        return new GearStats(capacity, transfer, useCost, digSpeed, Optional.of(f), shield, modes, xpFactor, maxBlocks);
    }

    public GearStats withShield(Shield s) {
        return new GearStats(capacity, transfer, useCost, digSpeed, flight, Optional.of(s), modes, xpFactor, maxBlocks);
    }

    public static GearStats tool(double capacity, double useCost, float digSpeed, List<Mode> modes, double xpFactor, int maxBlocks) {
        return new GearStats(capacity, 0D, useCost, digSpeed, Optional.empty(), Optional.empty(), modes, xpFactor, maxBlocks);
    }

    public Mode mode(int index) {
        if (modes.isEmpty()) return new Mode("normal", 0, 1F, 1F, 0);
        return modes.get(Math.floorMod(index, modes.size()));
    }

    /** Tool level from gathered experience: floor(sqrt(xp / xp_factor)). */
    public int level(int xp) {
        if (xpFactor <= 0D || xp <= 0) return 0;
        return (int) Math.floor(Math.sqrt(xp / xpFactor));
    }

    /** Items that carry code defaults for their stats. */
    public interface HasGearStats {
        GearStats defaultStats();
    }
}
