package pl.hazard;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class HazardConfig {
    public int intervalSec = 60;
    public double taxPercent = 10;
    public boolean announce = true;
    // grupa 1 = nick, grupa 2 = kwota. Dopasuj do wiadomosci na swoim serwerze!
    public String regex = "(\\w{3,16})\\s+(?:przelal|przelał|sent you|paid you)[^0-9]*([0-9][0-9.,]*[kmb]?)";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("hazard.json"); }

    public static HazardConfig load() {
        try {
            if (Files.exists(path())) {
                HazardConfig c = GSON.fromJson(Files.readString(path()), HazardConfig.class);
                if (c != null) return c;
            }
        } catch (Exception ignored) {}
        HazardConfig c = new HazardConfig();
        c.save();
        return c;
    }

    public void save() {
        try { Files.writeString(path(), GSON.toJson(this)); } catch (Exception ignored) {}
    }
}
