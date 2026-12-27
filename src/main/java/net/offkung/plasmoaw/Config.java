package net.offkung.plasmoaw;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config: world/serverconfig/plasmoawareness-server.toml
 */
public final class Config {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue MIN_VOICE_DISTANCE;
    public static final ModConfigSpec.DoubleValue SOUND_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue SCALE_WITH_DISTANCE;
    public static final ModConfigSpec.IntValue COOLDOWN_TICKS;
    public static final ModConfigSpec.BooleanValue IGNORE_CREATIVE_AND_SPECTATOR;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        ENABLED = b.comment("Enable Plasmo Voice -> Zombie Awareness sound sense.")
                .define("enabled", true);

        MIN_VOICE_DISTANCE = b.comment(
                        "Proximity voice distance (blocks) that must be EXCEEDED to alert mobs.",
                        "Default 8: speaking at distance 16, 24, ... alerts mobs; 8 or lower (whisper/normal) does not.")
                .defineInRange("minVoiceDistance", 8, 0, 1024);

        SOUND_MULTIPLIER = b.comment(
                        "Multiplier applied to Zombie Awareness 'soundStrength' for the voice sense.",
                        "10.0 matches Zombie Awareness's explosion (creeper) sound profile.")
                .defineInRange("soundMultiplier", 10.0, 0.0, 1000.0);

        SCALE_WITH_DISTANCE = b.comment(
                        "If true, strength is further scaled by (voiceDistance / minVoiceDistance),",
                        "so shouting further attracts mobs from further away.")
                .define("scaleWithDistance", false);

        COOLDOWN_TICKS = b.comment(
                        "Minimum ticks between sense emissions per speaking player.",
                        "Voice packets arrive ~50 times a second; this throttles them. While the player keeps",
                        "talking the sense keeps being refreshed at their current position.")
                .defineInRange("cooldownTicks", 20, 1, 1200);

        IGNORE_CREATIVE_AND_SPECTATOR = b.comment("Do not alert mobs for creative/spectator players.")
                .define("ignoreCreativeAndSpectator", true);

        SPEC = b.build();
    }

    private Config() {}
}
