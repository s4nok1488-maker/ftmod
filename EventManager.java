package ua.ft.ftmod.event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ua.ft.ftmod.FtConfig;
import ua.ft.ftmod.FtMod;

public final class EventManager {
    private final Map<String, Supplier<FtEvent>> registry = new LinkedHashMap<>();
    private FtEvent active;
    private int cooldown = -1;

    /** Моби, створені івентами (щоб прибрати їх у кінці й видати нагороди). */
    private final Set<UUID> eventMobs = new HashSet<>();
    private final Set<UUID> elites = new HashSet<>();

    public EventManager() {
        registry.put("meteor", MeteorEvent::new);
        registry.put("bloodmoon", BloodMoonEvent::new);
        registry.put("golden", GoldenHourEvent::new);
        registry.put("caravan", CaravanEvent::new);
    }

    public List<String> ids() { return new ArrayList<>(registry.keySet()); }

    public Optional<FtEvent> active() { return Optional.ofNullable(active); }

    public void registerMob(UUID id, boolean elite) {
        eventMobs.add(id);
        if (elite) elites.add(id);
    }

    public boolean isEventMob(UUID id) { return eventMobs.contains(id); }

    public boolean isElite(UUID id) { return elites.contains(id); }

    /** @return null при успіху, інакше текст помилки */
    public Component start(MinecraftServer server, String id, ServerPlayer target) {
        if (active != null) {
            return FtEvent.msg("Івент уже триває: " + active.title().getString(), ChatFormatting.RED);
        }
        Supplier<FtEvent> sup = registry.get(id);
        if (sup == null) return FtEvent.msg("Невідомий івент: " + id, ChatFormatting.RED);

        if (target == null || target.level().dimension() != Level.OVERWORLD) target = pickPlayer(server);
        if (target == null) return FtEvent.msg("Немає гравців у Верхньому світі.", ChatFormatting.RED);

        FtEvent ev = sup.get();
        Component err = ev.start(server, target);
        if (err != null) return err;
        active = ev;
        return null;
    }

    public void stop(MinecraftServer server) {
        if (active != null) {
            try {
                active.end(server);
            } catch (Exception e) {
                FtMod.LOG.error("Помилка завершення івенту", e);
            }
            active = null;
            cleanupMobs(server);
            cooldown = interval();
        }
    }

    public void tick(MinecraftServer server) {
        if (active != null) {
            try {
                active.tick(server);
            } catch (Exception e) {
                FtMod.LOG.error("Помилка в івенті " + active.id(), e);
                stop(server);
                return;
            }
            if (active.isFinished()) stop(server);
            return;
        }

        FtConfig cfg = FtMod.config();
        if (!cfg.autoEvents) return;
        if (server.getPlayerList().getPlayerCount() == 0) return;
        if (cooldown < 0) cooldown = interval();
        if (--cooldown > 0) return;

        String id = pickWeighted(cfg, server);
        Component err = start(server, id, null);
        if (err != null) cooldown = 1200; // спробуємо ще раз за хвилину
    }

    private static String pickWeighted(FtConfig c, MinecraftServer server) {
        int total = c.weightMeteor + c.weightBloodMoon + c.weightGolden + c.weightCaravan;
        int r = server.overworld().getRandom().nextInt(Math.max(1, total));
        if ((r -= c.weightMeteor) < 0) return "meteor";
        if ((r -= c.weightBloodMoon) < 0) return "bloodmoon";
        if ((r -= c.weightGolden) < 0) return "golden";
        return "caravan";
    }

    private int interval() {
        FtConfig c = FtMod.config();
        int min = Math.max(1, c.minIntervalMinutes);
        int max = Math.max(min, c.maxIntervalMinutes);
        int minutes = min + (int) (Math.random() * (max - min + 1));
        return minutes * 60 * 20;
    }

    private ServerPlayer pickPlayer(MinecraftServer server) {
        List<ServerPlayer> list = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() == Level.OVERWORLD && !p.isSpectator()) list.add(p);
        }
        if (list.isEmpty()) return null;
        return list.get((int) (Math.random() * list.size()));
    }

    private void cleanupMobs(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (UUID id : eventMobs) {
                Entity e = level.getEntity(id);
                if (e != null) e.discard();
            }
        }
        eventMobs.clear();
        elites.clear();
    }

    // ---- хуки ----

    public void onDeath(LivingEntity entity, DamageSource source) {
        if (active != null) active.onMobDeath(entity, source);
    }

    public void onBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity be) {
        if (active != null && player instanceof ServerPlayer sp) active.onBlockBreak(sp, pos, state);
    }
}
