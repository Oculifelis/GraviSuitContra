package com.oculifelis.gravisuitcontra.logic;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.item.JetpackGear;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Jetpack thrust and hover. The client moves its own player; the server takes the energy and clears
 * fall distance. A fake player (tests, machines) gets its motion on the server.
 */
public final class JetpackLogic {
    private JetpackLogic() {}

    /** Runs one tick. Returns true when the jetpack thrust or hovered this tick. */
    public static boolean tick(Player player, boolean jumping, boolean applyMotion) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof JetpackGear) || !(chest.getItem() instanceof EnergyItemHandler h)) return false;
        GearStats.Flight flight = GearStats.of(chest).flight().orElse(null);
        if (flight == null || player.getAbilities().flying || player.isSpectator()) return false;

        boolean server = !player.level().isClientSide();
        double energy = h.getEnergy(chest);
        Vec3 v = player.getDeltaMovement();

        if (jumping && energy >= flight.flightCost()) {
            if (applyMotion) {
                double vy = Math.min(v.y + flight.thrust(), flight.maxClimb());
                player.setDeltaMovement(v.x, Math.max(vy, v.y), v.z);
            }
            if (server) {
                h.setEnergy(chest, Math.max(0D, energy - flight.flightCost()));
                player.resetFallDistance();
            }
            return true;
        }

        boolean hover = chest.getOrDefault(ModComponents.HOVER.get(), false);
        if (hover && !player.onGround() && v.y < -flight.hoverFall() && energy >= flight.hoverCost()) {
            if (applyMotion) player.setDeltaMovement(v.x, -flight.hoverFall(), v.z);
            if (server) {
                h.setEnergy(chest, Math.max(0D, energy - flight.hoverCost()));
                player.resetFallDistance();
            }
            return true;
        }
        return false;
    }
}
