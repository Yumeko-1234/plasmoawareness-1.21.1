package net.offkung.plasmoaw;

import com.corosus.zombieawareness.EntityScent;
import com.corosus.zombieawareness.EnumSenseType;
import com.corosus.zombieawareness.ZAUtil;
import com.corosus.zombieawareness.ZombieAwareness;
import com.corosus.zombieawareness.config.ZAConfigGeneral;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3d;
import su.plo.slib.api.entity.player.McPlayer;
import su.plo.slib.api.server.entity.player.McServerPlayer;
import su.plo.voice.api.addon.AddonLoaderScope;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent;
import su.plo.voice.proto.data.audio.capture.VoiceActivation;
import su.plo.voice.proto.packets.udp.serverbound.PlayerAudioPacket;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plasmo Voice server addon: when a player talks on the proximity activation with a
 * distance above the configured threshold, a Zombie Awareness SOUND sense is spawned at
 * the player's position, exactly like ZA's explosion handling (soundStrength * 10).
 */
@Addon(
        id = "pv-addon-plasmoawareness",
        name = "PlasmoAwareness",
        version = "1.0.0",
        authors = {"OffKunG"},
        scope = AddonLoaderScope.SERVER
)
public final class VoiceAwarenessAddon {

    /** Per-player game time of the last emitted sense (written on the server thread). */
    private final Map<UUID, Long> lastEmitTick = new ConcurrentHashMap<>();
    /** Per-player flag so at most one task per player is queued on the server thread. */
    private final Map<UUID, Boolean> pending = new ConcurrentHashMap<>();

    // Fired on Plasmo Voice's netty UDP thread for every audio packet (~every 20ms),
    // after the mute check; cancelled events are skipped (ignoreCancelled defaults to true).
    @EventSubscribe
    public void onPlayerSpeak(PlayerSpeakEvent event) {
        if (!Config.SPEC.isLoaded() || !Config.ENABLED.get()) return;

        PlayerAudioPacket packet = event.getPacket();
        if (!VoiceActivation.PROXIMITY_ID.equals(packet.getActivationId())) return;

        int distance = packet.getDistance();
        int threshold = Config.MIN_VOICE_DISTANCE.get();
        if (distance <= threshold) return;

        McPlayer mcPlayer = event.getPlayer().getInstance();
        if (!(mcPlayer instanceof McServerPlayer serverMcPlayer)) return;
        Object handle = serverMcPlayer.getInstance();
        if (!(handle instanceof ServerPlayer player)) return;

        UUID id = player.getUUID();
        if (pending.putIfAbsent(id, Boolean.TRUE) != null) return; // already queued

        MinecraftServer server = player.getServer();
        if (server == null) {
            pending.remove(id);
            return;
        }
        server.execute(() -> {
            try {
                emit(player, distance, threshold);
            } finally {
                pending.remove(id);
            }
        });
    }

    private void emit(ServerPlayer player, int distance, int threshold) {
        if (player.isRemoved() || !player.isAlive()) return;
        if (Config.IGNORE_CREATIVE_AND_SPECTATOR.get() && (player.isCreative() || player.isSpectator())) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long last = lastEmitTick.get(player.getUUID());
        if (last != null && now - last < Config.COOLDOWN_TICKS.get()) return;

        // Same gates ZA uses for its own sound hooks (feature start delay, sense entity cap, etc.)
        if (!ZAUtil.isZombieAwarenessActive(level) || !ZAUtil.canSpawnTraceQuickCheck(level)) return;

        double strength = ZAConfigGeneral.soundStrength * Config.SOUND_MULTIPLIER.get();
        if (Config.SCALE_WITH_DISTANCE.get() && threshold > 0) {
            strength *= (double) distance / threshold;
        }
        int strengthInt = (int) Math.min(strength, Integer.MAX_VALUE);
        if (strengthInt <= 0) return;

        Vector3d pos = new Vector3d(player.getX(), player.getEyeY() - 0.5, player.getZ());
        if (!ZAUtil.canSpawnTrace(level, pos.x, pos.y, pos.z)) {
            pos.y = player.getY();
        }

        // 'true' = buff an existing nearby sound node instead of only reusing it,
        // so continuous talking keeps the sense strong while the player moves around.
        EntityScent sense = ZAUtil.spawnOrBuffSenseAtPos(level, pos, EnumSenseType.SOUND, strengthInt, true);
        if (sense != null) {
            sense.resetAge();
            if (sense.getStrengthPeak() < strengthInt) sense.setStrengthPeak(strengthInt);
        }
        lastEmitTick.put(player.getUUID(), now);

        ZombieAwareness.dbg("PlasmoAwareness voice sense from " + player.getGameProfile().getName()
                + " distance=" + distance + " strength=" + strengthInt);
    }

    public void forget(UUID playerId) {
        lastEmitTick.remove(playerId);
        pending.remove(playerId);
    }
}
