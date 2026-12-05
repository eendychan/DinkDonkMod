package ru.endychan.proximityding;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ProximityDingMod implements ModInitializer {
    private static final double RADIUS_SQUARED = 5.0 * 5.0;
    private static final float VOLUME = 0.75F;
    private static final float PITCH = 1.25F;

    // Contains pairs that were already close on the previous server tick.
    private final Set<PlayerPair> nearbyPairs = new HashSet<>();

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Set<PlayerPair> currentPairs = new HashSet<>();

            for (ServerWorld world : server.getWorlds()) {
                var players = world.getPlayers();

                for (int i = 0; i < players.size(); i++) {
                    ServerPlayerEntity first = players.get(i);

                    for (int j = i + 1; j < players.size(); j++) {
                        ServerPlayerEntity second = players.get(j);

                        if (first.squaredDistanceTo(second) > RADIUS_SQUARED) {
                            continue;
                        }

                        PlayerPair pair = PlayerPair.of(first.getUuid(), second.getUuid());
                        currentPairs.add(pair);

                        // Trigger only on the moment the pair enters the five-block radius.
                        if (!nearbyPairs.contains(pair)) {
                            playPrivateDing(first);
                            playPrivateDing(second);
                        }
                    }
                }
            }

            nearbyPairs.clear();
            nearbyPairs.addAll(currentPairs);
        });
    }

    private static void playPrivateDing(ServerPlayerEntity player) {
        // Send the sound packet only to this player's connection. Other nearby players
        // do not receive it and therefore cannot hear this ding.
        player.networkHandler.sendPacket(new PlaySoundS2CPacket(
                SoundEvents.BLOCK_NOTE_BLOCK_CHIME,
                SoundCategory.PLAYERS,
                player.getX(),
                player.getY(),
                player.getZ(),
                VOLUME,
                PITCH,
                player.getRandom().nextLong()
        ));
    }

    private record PlayerPair(UUID first, UUID second) {
        private static PlayerPair of(UUID a, UUID b) {
            return a.compareTo(b) <= 0 ? new PlayerPair(a, b) : new PlayerPair(b, a);
        }
    }
}
