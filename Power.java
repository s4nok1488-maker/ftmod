package ua.ft.ftmod;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Rarity;

public record Power(String id, Kind kind, String name, int color, Rarity rarity,
                    String effectText, String obtainText,
                    List<EffectSpec> effects, float lifesteal) {

    public enum Kind { SPHERE, TALISMAN }

    public record EffectSpec(Holder<MobEffect> effect, int amplifier) {}
}
