package ua.ft.ftmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** Статистика гравців. Зберігається у світі: ftmod_stats.json */
public final class FtStats {

    public static final class PlayerStats {
        public String name = "";
        public Map<String, Integer> joined = new HashMap<>();
        public int bloodKills;
        public int eliteKills;
        public int goldOres;

        public int joined(String id) { return joined.getOrDefault(id, 0); }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, PlayerStats>>() {}.getType();

    private Map<String, PlayerStats> data = new HashMap<>();
    private int ticks;

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("ftmod_stats.json");
    }

    public PlayerStats of(ServerPlayer player) {
        PlayerStats s = data.computeIfAbsent(player.getUUID().toString(), k -> new PlayerStats());
        s.name = player.getName().getString();
        return s;
    }

    public void load(MinecraftServer server) {
        Path p = file(server);
        if (!Files.exists(p)) return;
        try (Reader r = Files.newBufferedReader(p)) {
            Map<String, PlayerStats> loaded = GSON.fromJson(r, TYPE);
            if (loaded != null) data = loaded;
        } catch (Exception e) {
            FtMod.LOG.error("Не вдалося завантажити статистику", e);
        }
    }

    public void save(MinecraftServer server) {
        try {
            Files.writeString(file(server), GSON.toJson(data));
        } catch (Exception e) {
            FtMod.LOG.error("Не вдалося зберегти статистику", e);
        }
    }

    public void autosave(MinecraftServer server) {
        if (++ticks >= 6000) {
            ticks = 0;
            save(server);
        }
    }
}
