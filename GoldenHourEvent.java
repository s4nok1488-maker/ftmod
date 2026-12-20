package ua.ft.ftmod.event;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import ua.ft.ftmod.FtConfig;
import ua.ft.ftmod.FtItems;
import ua.ft.ftmod.FtMod;

public final class GoldenHourEvent extends FtEvent {
    private ServerBossEvent bar;
    private int age;
    private int duration;
    private final Map<UUID, Integer> mined = new HashMap<>();

    @Override public String id() { return "golden"; }

    @Override public Component title() { return Component.literal("✨ Золота година"); }

    @Override
    public Component start(MinecraftServer server, ServerPlayer target) {
        if (overworldPlayers(server).isEmpty()) return msg("Немає гравців у Верхньому світі.", ChatFormatting.RED);
        FtConfig cfg = FtMod.config();
        duration = cfg.goldenHourSeconds * 20;
        bar = new ServerBossEvent(Component.literal("Золота година").withStyle(ChatFormatting.GOLD),
                BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        sync(server);
        broadcast(server, msg("✨ Золота година! Прискорене копання, удача і шанс на золотий пил з кожної руди.", ChatFormatting.GOLD));
        return null;
    }

    private void sync(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (inOverworld(p)) bar.addPlayer(p); else bar.removePlayer(p);
        }
    }

    @Override
    public void tick(MinecraftServer server) {
        age++;
        bar.setProgress(Math.max(0f, 1f - age / (float) duration));
        if (age % 20 == 0) sync(server);
        if (age % 40 == 0) {
            for (ServerPlayer p : overworldPlayers(server)) {
                p.addEffect(new MobEffectInstance(MobEffects.HASTE, 100, 1, true, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.LUCK, 100, 1, true, false, true));
                level(p).sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 6, 0.5, 0.6, 0.5, 0);
            }
        }
    }

    private static boolean isOre(BlockState s) {
        return s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES)
                || s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.LAPIS_ORES)
                || s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES);
    }

    @Override
    public void onBlockBreak(ServerPlayer player, BlockPos pos, BlockState state) {
        if (!isOre(state)) return;
        ServerLevel level = level(player);
        mined.merge(player.getUUID(), 1, Integer::sum);
        FtMod.stats().of(player).goldOres++;
        if (level.getRandom().nextFloat() < 0.35f) {
            Block.popResource(level, pos, new ItemStack(FtItems.GOLD_DUST, 1 + level.getRandom().nextInt(2)));
            level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0);
        }
    }

    @Override
    public void end(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Integer n = mined.get(p.getUUID());
            if (n == null || n <= 0) continue;
            join(p, "golden");
            int bonus = Math.min(8, n / 5);
            if (bonus > 0) {
                if (!p.getInventory().add(new ItemStack(FtItems.GOLD_DUST, bonus))) {
                    p.drop(new ItemStack(FtItems.GOLD_DUST, bonus), false);
                }
                p.sendSystemMessage(msg("✨ За " + n + " руд тобі додатково видано золотого пилу: " + bonus, ChatFormatting.YELLOW), false);
            }
        }
        bar.removeAllPlayers();
        broadcast(server, msg("🌇 Золота година закінчилась.", ChatFormatting.GRAY));
    }

    @Override
    public boolean isFinished() { return age >= duration; }
}
