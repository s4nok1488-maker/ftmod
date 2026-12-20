package ua.ft.ftmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ua.ft.ftmod.event.FtEvent;

public final class FtCommands {
    private FtCommands() {}

    // Якщо тут помилка компіляції — заміни на: src -> src.hasPermission(2)
    private static final Predicate<CommandSourceStack> ADMIN = Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);

    public static void register(CommandDispatcher<CommandSourceStack> d, CommandBuildContext ctx, Commands.CommandSelection env) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("ft");

        root.executes(c -> help(c.getSource()));
        root.then(Commands.literal("help").executes(c -> help(c.getSource())));

        root.then(Commands.literal("stats").executes(c -> stats(c.getSource(), c.getSource().getPlayerOrException())));

        root.then(Commands.literal("event")
                .then(Commands.literal("list").executes(c -> eventList(c.getSource())))
                .then(Commands.literal("status").executes(c -> eventStatus(c.getSource())))
                .then(Commands.literal("start").requires(ADMIN)
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(FtMod.events().ids(), b))
                                .executes(c -> eventStart(c.getSource(), StringArgumentType.getString(c, "id")))))
                .then(Commands.literal("stop").requires(ADMIN).executes(c -> eventStop(c.getSource()))));

        root.then(Commands.literal("sphere").executes(c -> listPowers(c.getSource(), Power.Kind.SPHERE)));
        root.then(Commands.literal("talisman").executes(c -> listPowers(c.getSource(), Power.Kind.TALISMAN)));

        root.then(Commands.literal("give").requires(ADMIN)
                .then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(FtItems.ALL.keySet(), b))
                        .executes(c -> give(c.getSource(), c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id")))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> give(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "id"))))));

        d.register(root);
    }

    private static int help(CommandSourceStack s) {
        s.sendSuccess(() -> FtEvent.msg("Команди: /ft stats, /ft event list|status, /ft sphere, /ft talisman", ChatFormatting.YELLOW), false);
        s.sendSuccess(() -> FtEvent.msg("Адмін: /ft event start <id>, /ft event stop, /ft give <предмет> [гравець]", ChatFormatting.GRAY), false);
        return 1;
    }

    private static int stats(CommandSourceStack s, ServerPlayer p) {
        FtStats.PlayerStats st = FtMod.stats().of(p);
        s.sendSuccess(() -> FtEvent.msg("Статистика " + st.name, ChatFormatting.GOLD), false);
        s.sendSuccess(() -> Component.literal(" ☄ Метеоритів: " + st.joined("meteor")
                + "  🌑 Кривавих місяців: " + st.joined("bloodmoon")
                + "  ✨ Золотих годин: " + st.joined("golden")
                + "  🛒 Караванів: " + st.joined("caravan")).withStyle(ChatFormatting.YELLOW), false);
        s.sendSuccess(() -> Component.literal(" Вбито кривавих мобів: " + st.bloodKills
                + " (еліти: " + st.eliteKills + ")  Руд у золоту годину: " + st.goldOres).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int eventList(CommandSourceStack s) {
        s.sendSuccess(() -> FtEvent.msg("Івенти: meteor (☄), bloodmoon (🌑), golden (✨), caravan (🛒)", ChatFormatting.YELLOW), false);
        s.sendSuccess(() -> Component.literal(FtMod.config().autoEvents
                ? " Автозапуск увімкнено: кожні " + FtMod.config().minIntervalMinutes + "–" + FtMod.config().maxIntervalMinutes + " хв."
                : " Автозапуск вимкнено.").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int eventStatus(CommandSourceStack s) {
        var a = FtMod.events().active();
        s.sendSuccess(() -> a.isPresent()
                ? FtEvent.msg("Зараз триває: " + a.get().title().getString(), ChatFormatting.GREEN)
                : FtEvent.msg("Активних івентів немає.", ChatFormatting.GRAY), false);
        return 1;
    }

    private static int eventStart(CommandSourceStack s, String id) {
        ServerPlayer target = s.getPlayer(); // null, якщо з консолі — тоді вибереться випадковий гравець
        Component err = FtMod.events().start(s.getServer(), id, target);
        if (err != null) { s.sendFailure(err); return 0; }
        return 1;
    }

    private static int eventStop(CommandSourceStack s) {
        FtMod.events().stop(s.getServer());
        s.sendSuccess(() -> FtEvent.msg("Івент зупинено.", ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int listPowers(CommandSourceStack s, Power.Kind kind) {
        s.sendSuccess(() -> FtEvent.msg(kind == Power.Kind.SPHERE ? "Сфери (у лівій руці):" : "Талісмани (в інвентарі):", ChatFormatting.GOLD), false);
        for (Power pw : FtItems.POWER_LIST) {
            if (pw.kind() != kind) continue;
            s.sendSuccess(() -> Component.literal(" • " + pw.name()).withColor(pw.color())
                    .append(Component.literal(" — " + pw.effectText()).withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("\n    " + pw.obtainText()).withStyle(ChatFormatting.GRAY)), false);
        }
        return 1;
    }

    private static int give(CommandSourceStack s, ServerPlayer p, String id) {
        Item item = FtItems.byId(id);
        if (item == null) { s.sendFailure(FtEvent.msg("Невідомий предмет: " + id, ChatFormatting.RED)); return 0; }
        ItemStack st = new ItemStack(item);
        if (!p.getInventory().add(st)) p.drop(st, false);
        s.sendSuccess(() -> FtEvent.msg("Видано " + id + " → " + p.getName().getString(), ChatFormatting.GREEN), true);
        return 1;
    }
}
