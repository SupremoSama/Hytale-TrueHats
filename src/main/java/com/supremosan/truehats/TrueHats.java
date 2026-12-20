package com.supremosan.truehats;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.supremosan.custominventory.api.PlayerMotion;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Hats for CustomInventory's hat slot. The Torch Bandana lights up in the dark and wears down while it burns. */
public class TrueHats extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Logger JUL = Logger.getLogger("TrueHats");
    private static final String MOTION_OWNER = "TrueHats";

    public TrueHats(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        com.supremosan.custominventory.CustomInventoryPlugin.get();
        try {
            HatConfigService.reloadAndRegister(JUL);
        } catch (Exception e) {
            JUL.log(Level.SEVERE, "[TrueHats] Failed to load hats.json", e);
        }

        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> {
            var uuid = event.getPlayerRef().getUuid();
            HatArmorListener.onPlayerRemove(uuid.toString());
            HatDurabilitySystem.onPlayerRemove(uuid.toString());
            HatLightSystem.onPlayerRemove(uuid);
        });
        LOGGER.atInfo().log("[TrueHats] Setup complete");
    }

    @Override
    protected void start() {
        HatEquipment.register(this);
        getEntityStoreRegistry().registerSystem(new HatDurabilitySystem());
        getEntityStoreRegistry().registerSystem(new HatLightSystem());

        int moving = PlayerMotion.register(MOTION_OWNER, TrueHats.class, "hat_motion.json");
        LOGGER.atInfo().log("[TrueHats] Hat motion added to %s player animations", moving);
        LOGGER.atInfo().log("[TrueHats] Ready");
    }

    @Override
    protected void shutdown() {
        try {
            HatEquipment.unregister();
        } finally {
            PlayerMotion.unregister(MOTION_OWNER);
        }
    }
}
