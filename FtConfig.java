package ua.ft.ftmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Конфіг: config/ftmod.json */
public final class FtConfig {
    public boolean autoEvents = true;
    public int minIntervalMinutes = 20;
    public int maxIntervalMinutes = 40;

    /** Відстань появи івентів від гравця (блоки) — поруч, а не десь далеко. */
    public int minDistance = 25;
    public int maxDistance = 60;

    public int meteorLingerSeconds = 45;
    public int bloodMoonSeconds = 300;
    public int bloodMoonMaxMobsPerPlayer = 8;
    public int goldenHourSeconds = 180;
    public int caravanSeconds = 300;

    public int weightMeteor = 30;
    public int weightBloodMoon = 20;
    public int weightGolden = 30;
    public int weightCaravan = 20;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static FtConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("ftmod.json");
        FtConfig cfg = null;
        try {
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path)) {
                    cfg = GSON.fromJson(r, FtConfig.class);
                }
            }
        } catch (Exception e) {
            FtMod.LOG.error("Не вдалося прочитати ftmod.json, беру значення за замовчуванням", e);
        }
        if (cfg == null) cfg = new FtConfig();
        try {
            Files.writeString(path, GSON.toJson(cfg));
        } catch (Exception e) {
            FtMod.LOG.error("Не вдалося записати ftmod.json", e);
        }
        return cfg;
    }
}
