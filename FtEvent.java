package ua.ft.ftmod.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import ua.ft.ftmod.FtMod;

public abstract class FtEvent {

    public abstract String id();

    public abstract Component title();

    /** Повертає null при успіху, або текст помилки. */
    public abstract Component start(MinecraftServer server, ServerPlayer target);

    public abstract void tick(MinecraftServer server);

    public abstract boolean isFinished();

    public void end(MinecraftServer server) {}

    public void onMobDeath(LivingEntity mob, DamageSource source) {}

    public void onBlockBreak(ServerPlayer player, BlockPos pos, BlockState state) {}

    // ---- helpers ----

    protected static ServerLevel level(Entity e) { return (ServerLevel) e.level(); }

    protected static boolean inOverworld(ServerPlayer p) { return p.level().dimension() == Level.OVERWORLD; }

    protected static List<ServerPlayer> overworldPlayers(MinecraftServer s) {
        List<ServerPlayer> list = new ArrayList<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (inOverworld(p) && !p.isSpectator()) list.add(p);
        }
        return list;
    }

    public static MutableComponent msg(String text, ChatFormatting color) {
        return Component.literal("[FT] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text).withStyle(color));
    }

    protected static void broadcast(MinecraftServer s, Component c) {
        s.getPlayerList().broadcastSystemMessage(c, false);
    }

    protected static void join(ServerPlayer p, String eventId) {
        FtMod.stats().of(p).joined.merge(eventId, 1, Integer::sum);
    }
}
