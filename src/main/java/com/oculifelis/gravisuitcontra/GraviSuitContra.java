package com.oculifelis.gravisuitcontra;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.logic.GearEvents;
import com.oculifelis.gravisuitcontra.network.KeyPayload;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import com.oculifelis.gravisuitcontra.registry.ModItems;
import com.oculifelis.gravisuitcontra.registry.UpgradeShapedRecipe;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(GraviSuitContra.MODID)
public final class GraviSuitContra {
    public static final String MODID = "gravisuitcontra";
    public static final Logger LOG = LoggerFactory.getLogger("GraviSuit Contra");

    public GraviSuitContra(IEventBus bus, ModContainer container) {
        // A startup config loads inside this call. The other config types load after registration.
        container.registerConfig(ModConfig.Type.STARTUP, GearConfig.SPEC, GearConfig.FILE);
        ModComponents.REGISTRY.register(bus);
        ModItems.REGISTRY.register(bus);
        ModItems.TABS.register(bus);
        UpgradeShapedRecipe.SERIALIZERS.register(bus);
        bus.addListener(GearStats::registerDataMap);
        bus.addListener(ModItems::registerCapabilities);
        if (GearConfig.flightKey() || GearConfig.modeKey()) bus.addListener(KeyPayload::register);
        GearEvents.register(NeoForge.EVENT_BUS);
        if (GearConfig.Group.GRAVITATION_CHESTPLATE.on() && !GearConfig.Group.LAPPACKS.on()) {
            LOG.info("Lappacks are off in {}, so the Gravitation Chestplate has no recipe unless a datapack adds one.", GearConfig.FILE);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
