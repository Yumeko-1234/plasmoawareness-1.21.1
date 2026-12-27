package net.offkung.plasmoaw;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import su.plo.voice.api.server.PlasmoVoiceServer;

@Mod(PlasmoAwareness.MODID)
public class PlasmoAwareness {
    public static final String MODID = "plasmoawareness";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PlasmoAwareness(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // Plasmo Voice server addons must be registered before the server starts.
        // Runs on both dedicated and integrated (singleplayer/LAN) servers.
        VoiceAwarenessAddon addon = new VoiceAwarenessAddon();
        PlasmoVoiceServer.getAddonsLoader().load(addon);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class,
                e -> addon.forget(e.getEntity().getUUID()));

        LOGGER.info("PlasmoAwareness: Plasmo Voice proximity speech now alerts Zombie Awareness mobs");
    }
}
