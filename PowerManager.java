package ua.ft.ftmod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ua.ft.ftmod.Power.EffectSpec;
import ua.ft.ftmod.Power.Kind;

/** Пасивні ефекти сфер (ліва рука) і талісманів (інвентар). */
public final class PowerManager {
    private PowerManager() {}

    private static int tick;

    public static void tick(MinecraftServer server) {
        if (++tick % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Map<Holder<MobEffect>, Integer> best = new HashMap<>();

            Inventory inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.isEmpty()) continue;
                Power pw = FtItems.powerOf(st.getItem());
                if (pw != null && pw.kind() == Kind.TALISMAN) collect(best, pw);
            }
            Power sphere = offhandSphere(p);
            if (sphere != null) collect(best, sphere);

            best.forEach((eff, amp) ->
                    p.addEffect(new MobEffectInstance(eff, 60, amp, true, false, true)));
        }
    }

    private static void collect(Map<Holder<MobEffect>, Integer> best, Power pw) {
        for (EffectSpec e : pw.effects()) best.merge(e.effect(), e.amplifier(), Math::max);
    }

    public static Power offhandSphere(ServerPlayer p) {
        Power pw = FtItems.powerOf(p.getOffhandItem().getItem());
        return (pw != null && pw.kind() == Kind.SPHERE) ? pw : null;
    }

    /** Вампіризм: лікування від нанесеної шкоди. */
    public static void onDamage(LivingEntity victim, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0) return;
        if (source.getEntity() instanceof ServerPlayer attacker) {
            Power sphere = offhandSphere(attacker);
            if (sphere != null && sphere.lifesteal() > 0) {
                attacker.heal(damageTaken * sphere.lifesteal());
                ((ServerLevel) attacker.level()).sendParticles(ParticleTypes.HEART,
                        attacker.getX(), attacker.getY() + 1.6, attacker.getZ(), 3, 0.3, 0.3, 0.3, 0);
            }
        }
    }
}
