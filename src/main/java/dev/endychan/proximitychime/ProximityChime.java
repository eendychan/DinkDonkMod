package dev.endychan.proximitychime;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side only. When two players get closer than RADIUS blocks to each other,
 * both of them hear a short chime. Nobody else hears it (the sound is sent
 * directly to each player, not played in the world).
 * The chime plays only at the moment of approaching, not continuously.
 */
public class ProximityChime implements ModInitializer {

    // ===== settings =====
    private static final double RADIUS = 5.0;          // blocks
    private static final int CHECK_EVERY_TICKS = 5;    // 20 ticks = 1 second
    private static final SoundEvent SOUND = SoundEvents.AMETHYST_BLOCK_CHIME;
    private static final float VOLUME = 1.0f;
    private static final float PITCH = 1.5f;
    // =====================

    private record Pair(UUID a, UUID b) {
        static Pair of(UUID x, UUID y) {
            return x.compareTo(y) < 0 ? new Pair(x, y) : new Pair(y, x);
        }
    }

    private Set<Pair> closePairs = new HashSet<>();
    private int tickCounter = 0;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
    }

    private void onServerTick(MinecraftServer server) {
        if (++tickCounter < CHECK_EVERY_TICKS) {
            return;
        }
        tickCounter = 0;

        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        Set<Pair> nowClose = new HashSet<>();
        Set<ServerPlayer> toNotify = new HashSet<>();
        double radiusSq = RADIUS * RADIUS;

        for (int i = 0; i < players.size(); i++) {
            ServerPlayer p1 = players.get(i);
            if (p1.isSpectator()) continue;

            for (int j = i + 1; j < players.size(); j++) {
                ServerPlayer p2 = players.get(j);
                if (p2.isSpectator()) continue;
                if (p1.level() != p2.level()) continue; // different dimensions

                if (p1.distanceToSqr(p2) <= radiusSq) {
                    Pair pair = Pair.of(p1.getUUID(), p2.getUUID());
                    nowClose.add(pair);

                    // sound only for pairs that were NOT close on the previous check
                    if (!closePairs.contains(pair)) {
                        toNotify.add(p1);
                        toNotify.add(p2);
                    }
                }
            }
        }

        closePairs = nowClose;

        // each player hears it at most once per check, only on their own client
        for (ServerPlayer player : toNotify) {
            player.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SOUND),
                    SoundSource.PLAYERS,
                    player.getX(), player.getY(), player.getZ(),
                    VOLUME, PITCH,
                    player.getRandom().nextLong()));
        }
    }
}
