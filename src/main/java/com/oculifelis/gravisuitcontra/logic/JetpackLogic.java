package com.oculifelis.gravisuitcontra.logic;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.item.JetpackGear;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Jetpack thrust and hover. The client moves its own player; the server takes the energy, clears fall
 * distance and resets the anti-fly counter. A fake player (tests, machines) gets its motion on the server.
 */
public final class JetpackLogic {
    private JetpackLogic() {}

    /** Runs one tick. Returns true when the jetpack thrust or hovered this tick. */
    public static boolean tick(Player player, boolean jumping, boolean applyMotion) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof JetpackGear) || !(chest.getItem() instanceof EnergyItemHandler h)) return false;
        GearStats.Flight flight = GearStats.of(chest).flight().orElse(null);
        if (flight == null || player.getAbilities().flying || player.isSpectator()
                || player.isPassenger() || player.isFallFlying()) return false;

        boolean server = !player.level().isClientSide();
        boolean creative = player.isCreative();
        double energy = h.getEnergy(chest);
        Vec3 v = player.getDeltaMovement();

        if (jumping && (creative || energy >= flight.flightCost())) {
            if (applyMotion) {
                double vy = Math.min(v.y + flight.thrust(), flight.maxClimb());
                player.setDeltaMovement(v.x, Math.max(vy, v.y), v.z);
            }
            if (server) {
                if (!creative) h.setEnergy(chest, Math.max(0D, energy - flight.flightCost()));
                player.resetFallDistance();
                if (player instanceof ServerPlayer sp && sp.connection != null) {
                    sp.connection.resetFlyingTicks();
                }
            }
            return true;
        }

        boolean hover = chest.getOrDefault(ModComponents.HOVER.get(), false);
        if (!hover || player.onGround() || (!creative && energy < flight.hoverCost())) return false;

        // Real server players receive client motion via knownMovement (already clamped to -hoverFall on the client).
        boolean hovering = applyMotion
                ? v.y < -flight.hoverFall()
                : (player instanceof ServerPlayer sp && sp.getKnownMovement().y < -0.02D) || player.fallDistance > 0D;
        if (hovering) {
            if (applyMotion) player.setDeltaMovement(v.x, -flight.hoverFall(), v.z);
            if (server) {
                if (!creative) h.setEnergy(chest, Math.max(0D, energy - flight.hoverCost()));
                player.resetFallDistance();
                if (player instanceof ServerPlayer sp && sp.connection != null) {
                    sp.connection.resetFlyingTicks();
                }
            }
            return true;
        }
        return false;
    }
}
