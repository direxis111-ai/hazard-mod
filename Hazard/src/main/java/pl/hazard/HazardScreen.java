package pl.hazard;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public class HazardScreen extends Screen {
    private TextFieldWidget interval, tax, regex;
    private ButtonWidget toggle, announce;

    public HazardScreen() { super(Text.literal("Hazard")); }

    @Override
    protected void init() {
        int x = width / 2 - 120, y = height / 2 - 70;
        interval = new TextFieldWidget(textRenderer, x, y, 240, 20, Text.literal("Czas"));
        interval.setText(String.valueOf(HazardClient.config.intervalSec));
        addDrawableChild(interval);
        tax = new TextFieldWidget(textRenderer, x, y + 36, 240, 20, Text.literal("Podatek"));
        tax.setText(String.valueOf(HazardClient.config.taxPercent));
        addDrawableChild(tax);
        regex = new TextFieldWidget(textRenderer, x, y + 72, 240, 20, Text.literal("Regex"));
        regex.setMaxLength(400);
        regex.setText(HazardClient.config.regex);
        addDrawableChild(regex);
        toggle = ButtonWidget.builder(label(), b -> { apply(); if (HazardClient.running) HazardClient.stop(); else HazardClient.start(); b.setMessage(label()); })
                .dimensions(x, y + 100, 118, 20).build();
        addDrawableChild(toggle);
        announce = ButtonWidget.builder(annLabel(), b -> { HazardClient.config.announce = !HazardClient.config.announce; HazardClient.config.save(); b.setMessage(annLabel()); })
                .dimensions(x + 122, y + 100, 118, 20).build();
        addDrawableChild(announce);
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz i zamknij"), b -> { apply(); close(); })
                .dimensions(x, y + 126, 240, 20).build());
    }

    private Text label() { return Text.literal(HazardClient.running ? "Wylacz" : "Wlacz"); }
    private Text annLabel() { return Text.literal("Ogloszenie: " + (HazardClient.config.announce ? "TAK" : "NIE")); }

    private void apply() {
        try { HazardClient.config.intervalSec = Math.max(5, Integer.parseInt(interval.getText().trim())); } catch (Exception ignored) {}
        try { HazardClient.config.taxPercent = Double.parseDouble(tax.getText().trim().replace(',', '.')); } catch (Exception ignored) {}
        if (!regex.getText().isBlank()) HazardClient.config.regex = regex.getText();
        HazardClient.config.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        int x = width / 2 - 120, y = height / 2 - 70;
        ctx.drawTextWithShadow(textRenderer, "Czas losowania (s)", x, y - 11, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Podatek % (wyplata = 100 - podatek)", x, y + 25, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Regex wplaty: grupa 1 = nick, grupa 2 = kwota", x, y + 61, 0xFFFFFF);
        String info = String.format(Locale.US, "Pula: %.2f | graczy: %d | losowanie za: %ds",
                HazardClient.total(), HazardClient.entries.size(), HazardClient.running ? HazardClient.ticksLeft / 20 : 0);
        ctx.drawCenteredTextWithShadow(textRenderer, info, width / 2, y + 152, 0xFFD700);
    }
}
