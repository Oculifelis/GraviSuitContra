package com.oculifelis.gravisuitcontra;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * On/off switches in {@code gravisuitcontra-common.toml}, all on by default and read once at startup, before anything
 * registers. A group that is off registers no items, components, keys or event handlers, and its recipes and data map
 * entries drop out through {@code neoforge:registered} conditions. Numbers live in the gear data map.
 */
public final class GearConfig {
    public static final String FILE = "gravisuitcontra-common.toml";
    public static final ModConfigSpec SPEC;

    public enum Group {
        GRAVITATION_CHESTPLATE("Gravitation Chestplate, with its flight and Quantum Shield.",
                "Both of its recipes use the Ultimate Lappack, so with lappacks off it has no recipe unless a datapack adds one."),
        JETPACKS("Advanced Jetpack and the Advanced Carbon Chestplate made from it.",
                "With this off, the Gravitation Chestplate can only be made from the Quantum Chestplate."),
        LAPPACKS("Advanced, Ultimate and Epic Lappacks."),
        MINING_TOOLS("Advanced Drill and Advanced Chainsaw."),
        VAJRA("Vajra.");

        private final String[] comment;
        private ModConfigSpec.BooleanValue value;

        Group(String... comment) {
            this.comment = comment;
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public boolean on() {
            return value.get();
        }
    }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Gear groups. With one off, none of its items or recipes are added.",
                "Read once when the game starts, so a change needs a restart. A server and its players need the same switches.",
                "Crafting parts stay while any group that uses them is on.",
                "Turning a group off deletes its items from existing worlds as they load.").push("features");
        for (Group group : Group.values()) {
            group.value = b.comment(group.comment).gameRestart().define(group.key(), true);
        }
        b.pop();
        SPEC = b.build();
    }

    /** True when at least one of these groups is on. */
    public static boolean any(Group... groups) {
        for (Group group : groups) {
            if (group.on()) return true;
        }
        return false;
    }

    /** The flight and hover key does something. */
    public static boolean flightKey() {
        return any(Group.GRAVITATION_CHESTPLATE, Group.JETPACKS);
    }

    /** The tool mode and shield key does something. */
    public static boolean modeKey() {
        return any(Group.GRAVITATION_CHESTPLATE, Group.MINING_TOOLS, Group.VAJRA);
    }

    private GearConfig() {}
}
