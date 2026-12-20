package ua.ft.ftmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import ua.ft.ftmod.Power.EffectSpec;
import ua.ft.ftmod.Power.Kind;

public final class FtItems {
    private FtItems() {}

    public static final Map<String, Item> ALL = new LinkedHashMap<>();
    public static final Map<Item, Power> POWERS = new HashMap<>();
    public static final List<Power> POWER_LIST = new ArrayList<>();

    public static Item METEOR_CORE;
    public static Item BLOOD_SHARD;
    public static Item GOLD_DUST;
    public static Item SPHERE_POWER, SPHERE_SPEED, SPHERE_DEFENSE, SPHERE_VAMPIRE;
    public static Item TALISMAN_POWER, TALISMAN_REGEN, TALISMAN_INVULNERABLE, TALISMAN_LUCK;

    public static void init() {
        METEOR_CORE = material("meteor_core", "Метеоритне ядро", 0xFF8844, Rarity.RARE,
                "Уламок небесного каменя. Ще тепле.", "Падає з метеоритів, продається в Караванах");
        BLOOD_SHARD = material("blood_shard", "Уламок крові", 0xCC1122, Rarity.UNCOMMON,
                "Застиглий кристал із кривавого місяця.", "Падає з мобів Кривавого місяця");
        GOLD_DUST = material("gold_dust", "Золотий пил", 0xFFD700, Rarity.UNCOMMON,
                "Блискучий пил із жил золотої години.", "Видобувається під час Золотої години");

        SPHERE_POWER = power(new Power("sphere_power", Kind.SPHERE, "Сфера сили", 0xFF5533, Rarity.EPIC,
                "Сила II", "Крафт: метеоритне ядро + 4 вогняні стрижні",
                List.of(new EffectSpec(MobEffects.STRENGTH, 1)), 0f));
        SPHERE_SPEED = power(new Power("sphere_speed", Kind.SPHERE, "Сфера швидкості", 0x33DDFF, Rarity.EPIC,
                "Швидкість II", "Крафт: метеоритне ядро + 4 ендер-перлини",
                List.of(new EffectSpec(MobEffects.SPEED, 1)), 0f));
        SPHERE_DEFENSE = power(new Power("sphere_defense", Kind.SPHERE, "Сфера захисту", 0x5577FF, Rarity.EPIC,
                "Опір шкоді I", "Крафт: метеоритне ядро + 4 алмази",
                List.of(new EffectSpec(MobEffects.RESISTANCE, 0)), 0f));
        SPHERE_VAMPIRE = power(new Power("sphere_vampire", Kind.SPHERE, "Сфера вампіра", 0xAA0022, Rarity.EPIC,
                "Лікує 20% нанесеної шкоди", "Тільки з еліти Кривавого місяця (не крафтиться)",
                List.of(), 0.20f));

        TALISMAN_POWER = power(new Power("talisman_power", Kind.TALISMAN, "Талісман сили", 0xFFAA00, Rarity.RARE,
                "Сила I", "Крафт: 4 уламки крові + 4 золотий пил + алмаз",
                List.of(new EffectSpec(MobEffects.STRENGTH, 0)), 0f));
        TALISMAN_REGEN = power(new Power("talisman_regen", Kind.TALISMAN, "Талісман відновлення", 0xFF66AA, Rarity.RARE,
                "Регенерація I", "Крафт: 4 уламки крові + 4 золотий пил + золоте яблуко",
                List.of(new EffectSpec(MobEffects.REGENERATION, 0)), 0f));
        TALISMAN_INVULNERABLE = power(new Power("talisman_invulnerable", Kind.TALISMAN, "Талісман невразливості", 0xE8E8FF, Rarity.EPIC,
                "Опір шкоді I + вогнестійкість", "Тільки в Каравані торговця (не крафтиться)",
                List.of(new EffectSpec(MobEffects.RESISTANCE, 0), new EffectSpec(MobEffects.FIRE_RESISTANCE, 0)), 0f));
        TALISMAN_LUCK = power(new Power("talisman_luck", Kind.TALISMAN, "Талісман удачі", 0x44DD55, Rarity.RARE,
                "Удача II", "Крафт: 4 уламки крові + 4 золотий пил + смарагд",
                List.of(new EffectSpec(MobEffects.LUCK, 1)), 0f));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
                .register(entries -> ALL.values().forEach(entries::accept));
    }

    public static Power powerOf(Item item) { return POWERS.get(item); }

    public static Item byId(String id) { return ALL.get(id); }

    // ---------------------------------------------------------------

    private static Style style(int color) { return Style.EMPTY.withColor(color).withItalic(false); }

    private static Component line(String text, int color) { return Component.literal(text).setStyle(style(color)); }

    private static Item register(String id, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(FtMod.MOD_ID, id));
        Item item = new Item(props.setId(key));
        Registry.register(BuiltInRegistries.ITEM, key, item);
        ALL.put(id, item);
        return item;
    }

    private static Item material(String id, String name, int color, Rarity rarity, String lore, String obtain) {
        Item.Properties p = new Item.Properties()
                .rarity(rarity)
                .component(DataComponents.ITEM_NAME, Component.literal(name).setStyle(style(color)))
                .component(DataComponents.LORE, new ItemLore(List.of(
                        line(lore, 0xAAAAAA), line(obtain, 0x777777))));
        return register(id, p);
    }

    private static Item power(Power pw) {
        String where = pw.kind() == Kind.SPHERE ? "Працює: у лівій руці" : "Працює: в інвентарі";
        Item.Properties p = new Item.Properties()
                .stacksTo(1)
                .rarity(pw.rarity())
                .component(DataComponents.ITEM_NAME, Component.literal(pw.name()).setStyle(style(pw.color())))
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        line("✦ " + pw.effectText(), 0x55FF55),
                        line(where, 0xAAAAAA),
                        line(pw.obtainText(), 0x777777))));
        Item item = register(pw.id(), p);
        POWERS.put(item, pw);
        POWER_LIST.add(pw);
        return item;
    }
}
