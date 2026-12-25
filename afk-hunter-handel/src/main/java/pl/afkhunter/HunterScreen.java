package pl.afkhunter;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class HunterScreen extends Screen {
    private static final int W = 232, H = 206;
    private static final int ACCENT = 0xFF4ADE80;
    private final HunterController bot = AfkHunterClient.CONTROLLER;

    public HunterScreen() {
        super(Text.literal("AFK Hunter"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        int x = left() + 12;
        int x2 = x + 107;
        int y = top() + 38;

        button(x, y, 208, Text.literal(bot.enabled ? "■  STOP" : "▶  START")
                .formatted(bot.enabled ? Formatting.RED : Formatting.GREEN, Formatting.BOLD), () -> {
            if (bot.enabled) bot.stop(client);
            else bot.enabled = true;
        });

        y += 23;
        button(x, y, 208, Text.literal("Cel: " + (bot.allHostiles ? "wszyscy wrodzy" : "wybrane moby")),
                () -> bot.allHostiles = !bot.allHostiles);

        y += 23;
        button(x, y, 101, toggle("Zombie", bot.targetZombie), () -> bot.targetZombie = !bot.targetZombie)
                .active = !bot.allHostiles;
        button(x2, y, 101, toggle("Szkielet", bot.targetSkeleton), () -> bot.targetSkeleton = !bot.targetSkeleton)
                .active = !bot.allHostiles;

        y += 23;
        button(x, y, 101, toggle("Pająk", bot.targetSpider), () -> bot.targetSpider = !bot.targetSpider)
                .active = !bot.allHostiles;
        button(x2, y, 101, toggle("Creeper", bot.targetCreeper), () -> bot.targetCreeper = !bot.targetCreeper)
                .active = !bot.allHostiles;

        y += 23;
        button(x, y, 101, toggle("Jedzenie", bot.autoEat), () -> bot.autoEat = !bot.autoEat);
        button(x2, y, 101, toggle("Drop", bot.collectDrops), () -> bot.collectDrops = !bot.collectDrops);

        y += 23;
        button(x, y, 30, Text.literal("-"), () -> bot.range = Math.max(4, bot.range - 4));
        button(x + 178, y, 30, Text.literal("+"), () -> bot.range = Math.min(100, bot.range + 4));

        y += 23;
        button(x, y, 208, Text.literal("Zamknij"), this::close);
    }

    private Text toggle(String name, boolean on) {
        return Text.literal(name + ": ")
                .append(Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED));
    }

    private ButtonWidget button(int x, int y, int w, Text label, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(label, b -> {
            action.run();
            if (client.currentScreen == this) clearAndInit();
        }).dimensions(x, y, w, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        int l = left(), t = top();
        context.fill(l, t, l + W, t + H, 0xE0101418);
        context.fill(l, t, l + W, t + 3, ACCENT);
        context.drawBorder(l, t, W, H, 0xFF2E3A44);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2, t = top();
        context.drawCenteredTextWithShadow(textRenderer, "⚔  AFK HUNTER  ⚔", cx, t + 10, ACCENT);
        context.drawCenteredTextWithShadow(textRenderer,
                bot.status + "  •  zabójstwa: " + bot.kills, cx, t + 24, 0xB0BEC5);
        context.drawCenteredTextWithShadow(textRenderer,
                "Zasięg: " + (int) bot.range + " kratek", cx, t + 159, 0xFFFFFF);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (AfkHunterClient.openGuiKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}
