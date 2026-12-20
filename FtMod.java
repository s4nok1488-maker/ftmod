package ua.ft.ftmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.ft.ftmod.event.EventManager;

public class FtMod implements ModInitializer {
    public static final String MOD_ID = "ftmod";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    private static FtConfig config;
    private static FtStats stats;
    private static EventManager events;

    public static FtConfig config() { return config; }
    public static FtStats stats() { return stats; }
    public static EventManager events() { return events; }

    @Override
    public void onInitialize() {
        config = FtConfig.load();
        stats = new FtStats();
        events = new EventManager();

        FtItems.init();

        CommandRegistrationCallback.EVENT.register(FtCommands::register);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> stats.load(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            events.stop(server);
            stats.save(server);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            PowerManager.tick(server);
            events.tick(server);
            stats.autosave(server);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register(PowerManager::onDamage);
        ServerLivingEntityEvents.AFTER_DEATH.register(events::onDeath);
        PlayerBlockBreakEvents.AFTER.register(events::onBlockBreak);

        LOG.info("FT mod завантажено: сфери, талісмани, івенти.");
    }
}
