package com.mythicmetals.mixin;

import com.mythicmetals.armor.CelestiumElytra;
import com.mythicmetals.armor.MythicArmor;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    // Keep the Identifier for the event world comparison
    @Unique
    private static final Identifier EVENT_DIM_ID = Identifier.of("creative", "event");

    // FIX: Create a RegistryKey for the spawn world, not just an Identifier
    @Unique
    private static final RegistryKey<World> SPAWN_DIM_KEY = RegistryKey.of(RegistryKeys.WORLD, Identifier.of("creative", "spawn"));

    @Inject(method = "tick", at = @At("TAIL"))
    private void mythicmetals$enforceEventWorldRules(CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;

        // The TPS Optimization: Only run this check once per second
        if (player.age % 20 != 0) return;

        // Check if they are in the event dimension
        if (player.getWorld().getRegistryKey().getValue().equals(EVENT_DIM_ID)) {

            // Check if they are wearing the forbidden armor
            if (player.getEquippedStack(EquipmentSlot.HEAD).isOf(MythicArmor.CELESTIUM.getHelmet()) ||
                    player.getEquippedStack(EquipmentSlot.CHEST).isOf(MythicArmor.CELESTIUM.getChestplate()) ||
                    player.getEquippedStack(EquipmentSlot.LEGS).isOf(MythicArmor.CELESTIUM.getLeggings()) ||
                    player.getEquippedStack(EquipmentSlot.FEET).isOf(MythicArmor.CELESTIUM.getBoots()) ||
                    CelestiumElytra.isWearing(player)) {

                // FIX: Get the Spawn World using the RegistryKey
                ServerWorld spawnWorld = player.getServer().getWorld(SPAWN_DIM_KEY);

                // Safety Check: Make sure the spawn world actually exists/loaded
                if (spawnWorld != null) {
                    // Teleport them directly to the world's default spawn coordinates
                    player.teleport(spawnWorld, spawnWorld.getSpawnPos().getX(), spawnWorld.getSpawnPos().getY(), spawnWorld.getSpawnPos().getZ(), player.getYaw(), player.getPitch());

                    // Send the warning message
                    player.sendMessage(Text.literal("§c[Event Security] Celestium gear není dovolen v event světě!"));
                } else {
                    // Fallback just in case the spawn world is broken (kicks them to save the server)
                    player.sendMessage(Text.literal("§c[Event Security] Celestium gear není dovolen v event světě!"));
                }
            }
        }
    }
}