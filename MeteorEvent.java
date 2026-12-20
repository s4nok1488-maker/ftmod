package ua.ft.ftmod.event;

import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ua.ft.ftmod.FtConfig;
import ua.ft.ftmod.FtItems;
import ua.ft.ftmod.FtMod;
import ua.ft.ftmod.SafeSpot;

public final class MeteorEvent extends FtEvent {
    private static final int FALL_TICKS = 100;

    private ServerLevel level;
    private BlockPos impact;
    private int age;
    private int lingerLeft;
    private boolean landed;

    @Override public String id() { return "meteor"; }

    @Override public Component title() { return Component.literal("☄ Метеорит"); }

    @Override
    public Component start(MinecraftServer server, ServerPlayer target) {
        FtConfig cfg = FtMod.config();
        level = level(target);
        Optional<BlockPos> spot = SafeSpot.find(level, target.blockPosition(), cfg.minDistance, cfg.maxDistance);
        if (spot.isEmpty()) {
            return msg("Не знайшов безпечного місця для метеорита поруч із " + target.getName().getString(), ChatFormatting.RED);
        }
        impact = spot.get();
        lingerLeft = cfg.meteorLingerSeconds * 20;
        broadcast(server, msg("☄ Метеорит падає біля гравця " + target.getName().getString()
                + "! Місце падіння: " + impact.getX() + " " + impact.getY() + " " + impact.getZ(), ChatFormatting.GOLD));
        return null;
    }

    @Override
    public void tick(MinecraftServer server) {
        if (!landed) {
            age++;
            double t = age / (double) FALL_TICKS;
            double x = impact.getX() + 0.5 + 30 * (1 - t);
            double y = impact.getY() + 90 * (1 - t);
            double z = impact.getZ() + 0.5 + 20 * (1 - t);
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 25, 0.6, 0.6, 0.6, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 10, 0.8, 0.8, 0.8, 0.01);
            if (age % 20 == 1) {
                level.playSound(null, impact, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6f, 0.6f);
            }
            if (age >= FALL_TICKS) land(server);
        } else {
            lingerLeft--;
            if (lingerLeft % 10 == 0) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        impact.getX() + 0.5, impact.getY() + 1, impact.getZ() + 0.5, 3, 0.6, 0.3, 0.6, 0.01);
                level.sendParticles(ParticleTypes.END_ROD,
                        impact.getX() + 0.5, impact.getY() + 1.5, impact.getZ() + 0.5, 2, 0.6, 0.6, 0.6, 0.01);
            }
        }
    }

    private void land(MinecraftServer server) {
        landed = true;
        double cx = impact.getX() + 0.5, cy = impact.getY(), cz = impact.getZ() + 0.5;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + 1, cz, 3, 1, 1, 1, 0);
        level.sendParticles(ParticleTypes.LAVA, cx, cy + 1, cz, 40, 1.5, 0.5, 1.5, 0);
        level.playSound(null, impact, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 8f, 0.5f);

        RandomSource r = level.getRandom();
        drop(new ItemStack(FtItems.METEOR_CORE, 2 + r.nextInt(3)), cx, cy, cz);
        drop(new ItemStack(Items.IRON_INGOT, 4 + r.nextInt(5)), cx, cy, cz);
        drop(new ItemStack(Items.GOLD_NUGGET, 6 + r.nextInt(8)), cx, cy, cz);
        if (r.nextFloat() < 0.06f) {
            Item[] rare = { FtItems.SPHERE_POWER, FtItems.SPHERE_SPEED, FtItems.SPHERE_DEFENSE };
            drop(new ItemStack(rare[r.nextInt(rare.length)]), cx, cy, cz);
        }

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() == level && p.distanceToSqr(cx, cy, cz) < 128 * 128) {
                join(p, "meteor");
                p.sendSystemMessage(msg("☄ Метеорит впав! Швидше збирай уламки — вони світяться.", ChatFormatting.YELLOW), false);
            }
        }
    }

    private void drop(ItemStack stack, double cx, double cy, double cz) {
        RandomSource r = level.getRandom();
        ItemEntity ie = new ItemEntity(level, cx + (r.nextDouble() - 0.5) * 2, cy + 1, cz + (r.nextDouble() - 0.5) * 2, stack);
        ie.setGlowingTag(true);
        ie.setDeltaMovement((r.nextDouble() - 0.5) * 0.3, 0.3, (r.nextDouble() - 0.5) * 0.3);
        level.addFreshEntity(ie);
    }

    @Override
    public boolean isFinished() { return landed && lingerLeft <= 0; }
}
