package ua.ft.ftmod.event;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import ua.ft.ftmod.FtConfig;
import ua.ft.ftmod.FtItems;
import ua.ft.ftmod.FtMod;
import ua.ft.ftmod.SafeSpot;

public final class BloodMoonEvent extends FtEvent {
    private static final List<EntityType<? extends Mob>> TYPES =
            List.of(EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER);
    private static final String[] NAMES = { "Кривавий зомбі", "Кривавий зомбі", "Кривавий скелет", "Кривавий павук" };

    private ServerBossEvent bar;
    private int age;
    private int duration;

    @Override public String id() { return "bloodmoon"; }

    @Override public Component title() { return Component.literal("🌑 Кривавий місяць"); }

    @Override
    public Component start(MinecraftServer server, ServerPlayer target) {
        if (overworldPlayers(server).isEmpty()) return msg("Немає гравців у Верхньому світі.", ChatFormatting.RED);
        FtConfig cfg = FtMod.config();
        duration = cfg.bloodMoonSeconds * 20;
        bar = new ServerBossEvent(Component.literal("Кривавий місяць").withStyle(ChatFormatting.DARK_RED),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        syncPlayers(server);
        broadcast(server, msg("🌑 Кривавий місяць! Нечисть шаленіє — вбивай мобів, збирай уламки крові. "
                + "Еліта може дропнути Сферу вампіра!", ChatFormatting.DARK_RED));
        return null;
    }

    private void syncPlayers(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (inOverworld(p)) bar.addPlayer(p); else bar.removePlayer(p);
        }
    }

    @Override
    public void tick(MinecraftServer server) {
        age++;
        bar.setProgress(Math.max(0f, 1f - age / (float) duration));
        if (age % 20 == 0) syncPlayers(server);
        if (age % 100 == 0) {
            for (ServerPlayer p : overworldPlayers(server)) spawnWave(p);
        }
    }

    private void spawnWave(ServerPlayer player) {
        FtConfig cfg = FtMod.config();
        ServerLevel level = level(player);
        int nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40),
                m -> FtMod.events().isEventMob(m.getUUID())).size();
        if (nearby >= cfg.bloodMoonMaxMobsPerPlayer) return;

        RandomSource r = level.getRandom();
        for (int i = 0; i < 2; i++) {
            Optional<BlockPos> spot = SafeSpot.find(level, player.blockPosition(), 10, 22);
            if (spot.isEmpty()) continue;
            int idx = r.nextInt(TYPES.size());
            boolean elite = r.nextFloat() < 0.10f;
            Mob mob = TYPES.get(idx).spawn(level, spot.get(), EntitySpawnReason.EVENT);
            if (mob == null) continue;

            double hp = elite ? 60 : 30;
            AttributeInstance a = mob.getAttribute(Attributes.MAX_HEALTH);
            if (a != null) { a.setBaseValue(hp); mob.setHealth((float) hp); }

            mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, false, false));
            mob.setCustomName(Component.literal(elite ? "☠ Кривавий володар" : NAMES[idx])
                    .withStyle(elite ? ChatFormatting.DARK_PURPLE : ChatFormatting.DARK_RED));
            mob.setCustomNameVisible(elite);
            if (elite) {
                mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 600, 1, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 600, 0, false, false));
            }
            FtMod.events().registerMob(mob.getUUID(), elite);
        }
    }

    @Override
    public void onMobDeath(LivingEntity mob, DamageSource source) {
        if (!FtMod.events().isEventMob(mob.getUUID())) return;
        boolean elite = FtMod.events().isElite(mob.getUUID());
        ServerLevel level = level(mob);
        RandomSource r = level.getRandom();

        if (source.getEntity() instanceof ServerPlayer killer) {
            var st = FtMod.stats().of(killer);
            st.bloodKills++;
            if (elite) st.eliteKills++;
        }
        if (r.nextFloat() < (elite ? 1.0f : 0.30f)) {
            mob.spawnAtLocation(level, new ItemStack(FtItems.BLOOD_SHARD, elite ? 2 + r.nextInt(2) : 1));
        }
        if (elite && r.nextFloat() < 0.20f) {
            mob.spawnAtLocation(level, new ItemStack(FtItems.SPHERE_VAMPIRE));
            broadcast(level.getServer(), msg("🩸 З кривавого володаря випала Сфера вампіра!", ChatFormatting.DARK_PURPLE));
        }
    }

    @Override
    public void end(MinecraftServer server) {
        for (ServerPlayer p : bar.getPlayers().stream().toList()) join(p, "bloodmoon");
        bar.removeAllPlayers();
        broadcast(server, msg("🌅 Кривавий місяць зник. Нечисть розсіялась.", ChatFormatting.GRAY));
    }

    @Override
    public boolean isFinished() { return age >= duration; }
}
