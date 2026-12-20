package ua.ft.ftmod.event;

import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import ua.ft.ftmod.FtConfig;
import ua.ft.ftmod.FtItems;
import ua.ft.ftmod.FtMod;
import ua.ft.ftmod.SafeSpot;

public final class CaravanEvent extends FtEvent {
    private ServerLevel level;
    private Mob trader;
    private int age;
    private int duration;

    @Override public String id() { return "caravan"; }

    @Override public Component title() { return Component.literal("🛒 Караван торговця"); }

    @Override
    public Component start(MinecraftServer server, ServerPlayer target) {
        FtConfig cfg = FtMod.config();
        level = level(target);
        Optional<BlockPos> spot = SafeSpot.find(level, target.blockPosition(), 15, Math.max(20, cfg.minDistance));
        if (spot.isEmpty()) {
            return msg("Не знайшов безпечного місця для каравану поруч із " + target.getName().getString(), ChatFormatting.RED);
        }
        duration = cfg.caravanSeconds * 20;

        var t = EntityType.WANDERING_TRADER.spawn(level, spot.get(), EntitySpawnReason.EVENT);
        if (t == null) return msg("Не вдалося створити торговця.", ChatFormatting.RED);
        trader = t;

        t.setCustomName(Component.literal("Караванник").withStyle(ChatFormatting.GOLD));
        t.setCustomNameVisible(true);
        t.setGlowingTag(true);
        t.setDespawnDelay(duration + 200);

        var offers = t.getOffers();
        offers.clear();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 12), java.util.Optional.empty(),
                new ItemStack(FtItems.METEOR_CORE, 1), 0, 4, 10, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 8), java.util.Optional.empty(),
                new ItemStack(FtItems.BLOOD_SHARD, 2), 0, 6, 8, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 8), java.util.Optional.empty(),
                new ItemStack(FtItems.GOLD_DUST, 3), 0, 6, 8, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 40), java.util.Optional.empty(),
                new ItemStack(FtItems.SPHERE_SPEED), 0, 1, 20, 0.0f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 64), java.util.Optional.of(new ItemCost(Items.DIAMOND, 8)),
                new ItemStack(FtItems.TALISMAN_INVULNERABLE), 0, 1, 30, 0.0f));

        BlockPos p = spot.get();
        broadcast(server, msg("🛒 Караван торговця прибув біля гравця " + target.getName().getString()
                + "! Координати: " + p.getX() + " " + p.getY() + " " + p.getZ()
                + ". Тут єдине місце, де купити Талісман невразливості!", ChatFormatting.AQUA));

        for (ServerPlayer pl : server.getPlayerList().getPlayers()) {
            if (pl.level() == level && pl.distanceToSqr(p.getX(), p.getY(), p.getZ()) < 128 * 128) join(pl, "caravan");
        }
        return null;
    }

    @Override
    public void tick(MinecraftServer server) {
        age++;
        if (age % 20 == 0 && trader != null && !trader.isRemoved()) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, trader.getX(), trader.getY() + 2.2, trader.getZ(), 4, 0.3, 0.3, 0.3, 0);
        }
    }

    @Override
    public void end(MinecraftServer server) {
        if (trader != null && !trader.isRemoved()) trader.discard();
        broadcast(server, msg("🐪 Караван вирушив далі.", ChatFormatting.GRAY));
    }

    @Override
    public boolean isFinished() {
        return age >= duration || (trader != null && trader.isRemoved());
    }
}
