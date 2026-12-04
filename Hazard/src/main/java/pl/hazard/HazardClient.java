package pl.hazard;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HazardClient implements ClientModInitializer {
    public static HazardConfig config;
    public static final Map<String, Double> entries = new LinkedHashMap<>();
    public static boolean running = false;
    public static long ticksLeft = 0;
    private static KeyBinding menuKey;
    private static final Random RND = new Random();

    @Override
    public void onInitializeClient() {
        config = HazardConfig.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hazard.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.hazard"));

        // tylko wiadomosci systemowe serwera (trudniej je podrobic niz czat graczy)
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HazardScreen());
            }
            if (!running || client.player == null) return;
            if (ticksLeft > 0) ticksLeft--;
            if (ticksLeft <= 0) {
                ticksLeft = Math.max(5, config.intervalSec) * 20L;
                draw(client);
            }
        });
    }

    public static void start() {
        running = true;
        ticksLeft = Math.max(5, config.intervalSec) * 20L;
        say("Hazard wlaczony. Losowanie co " + config.intervalSec + "s.");
    }

    public static void stop() {
        running = false;
        say("Hazard wylaczony.");
    }

    public static double total() {
        double t = 0;
        for (double v : entries.values()) t += v;
        return t;
    }

    static void say(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("\u00a76[Hazard] \u00a7e" + s), false);
    }

    private static double parse(String s) {
        s = s.toLowerCase(Locale.ROOT).replace(",", "");
        double mul = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') mul = 1e3; else if (last == 'm') mul = 1e6; else if (last == 'b') mul = 1e9;
        if (mul != 1) s = s.substring(0, s.length() - 1);
        return Double.parseDouble(s) * mul;
    }

    private static void onMessage(String text) {
        if (!running) return;
        try {
            Matcher m = Pattern.compile(config.regex, Pattern.CASE_INSENSITIVE).matcher(text);
            if (!m.find()) return;
            String nick = m.group(1);
            double amount = parse(m.group(2));
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!(amount > 0) || mc.player == null || nick.equalsIgnoreCase(mc.player.getName().getString())) return;
            entries.merge(nick, amount, Double::sum);
            say(nick + " wplaca " + fmt(amount) + " (pula: " + fmt(total()) + ")");
        } catch (Exception ignored) {}
    }

    private static String fmt(double d) { return String.format(Locale.US, "%.2f", d); }

    private static void draw(MinecraftClient mc) {
        if (entries.isEmpty()) return;
        double total = total();
        double r = RND.nextDouble() * total, acc = 0;
        String winner = null;
        for (Map.Entry<String, Double> e : entries.entrySet()) {
            acc += e.getValue();
            winner = e.getKey();
            if (r < acc) break;
        }
        double prize = total * (1 - Math.max(0, Math.min(100, config.taxPercent)) / 100.0);
        double chance = entries.get(winner) / total * 100;
        entries.clear();
        if (mc.player == null || mc.player.networkHandler == null) return;
        mc.player.networkHandler.sendChatCommand("pay " + winner + " " + fmt(prize));
        say("Wygrywa " + winner + ": " + fmt(prize) + " (szansa " + fmt(chance) + "%)");
        if (config.announce) {
            mc.player.networkHandler.sendChatMessage("[Hazard] Wygrywa " + winner + " " + fmt(prize)
                    + " (szansa " + fmt(chance) + "%, pula " + fmt(total) + ")");
        }
    }
}
