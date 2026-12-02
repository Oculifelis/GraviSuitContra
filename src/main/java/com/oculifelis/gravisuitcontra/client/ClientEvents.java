package com.oculifelis.gravisuitcontra.client;

import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.logic.JetpackLogic;
import com.oculifelis.gravisuitcontra.network.KeyPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = GraviSuitContra.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final int KEY_G = 71;
    private static final int KEY_M = 77;
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(GraviSuitContra.id("gear"));
    public static final KeyMapping FLIGHT_KEY = new KeyMapping("key.gravisuitcontra.flight", KEY_G, CATEGORY);
    public static final KeyMapping MODE_KEY = new KeyMapping("key.gravisuitcontra.mode", KEY_M, CATEGORY);

    private ClientEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(FLIGHT_KEY);
        event.register(MODE_KEY);
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;
        while (FLIGHT_KEY.consumeClick()) ClientPacketDistributor.sendToServer(new KeyPayload(KeyPayload.FLIGHT));
        while (MODE_KEY.consumeClick()) ClientPacketDistributor.sendToServer(new KeyPayload(KeyPayload.MODE));
        JetpackLogic.tick(player, player.input.keyPresses.jump(), true);
    }
}
