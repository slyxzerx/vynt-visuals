package vynt;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public enum Module {
    WATERMARK("Watermark", "Название сверху", "HUD"),
    FPS("FPS", "Кадры в секунду", "HUD"),
    PING("Ping", "Задержка сети", "HUD"),
    CPS("CPS", "Клики в секунду", "HUD"),
    XYZ("XYZ", "Координаты", "HUD"),
    BIOME("Biome", "Текущий биом", "HUD"),
    KEYS("Keystrokes", "WASD и пробел", "PvP"),
    ARMOR("Armor", "Броня и прочность", "PvP"),
    POTIONS("Potions", "Эффекты и время", "PvP"),
    TARGET("Target HUD", "HP под прицелом", "PvP");

    public final String title, desc, category;
    public boolean enabled;

    Module(String title, String desc, String category) {
        this.title = title;
        this.desc = desc;
        this.category = category;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("vynt-modules.json");
    }

    public static void load() {
        try {
            String[] on = new Gson().fromJson(Files.readString(file()), String[].class);
            for (Module m : values()) m.enabled = Arrays.asList(on).contains(m.name());
        } catch (Exception e) {
            WATERMARK.enabled = FPS.enabled = true;
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), new Gson().toJson(
                    Arrays.stream(values()).filter(m -> m.enabled).map(Enum::name).toArray()));
        } catch (Exception ignored) {
        }
    }
}
