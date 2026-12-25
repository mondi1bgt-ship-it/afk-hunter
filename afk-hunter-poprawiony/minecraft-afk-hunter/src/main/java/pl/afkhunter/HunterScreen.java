package pl.afkhunter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class HunterScreen extends Screen {
    private final HunterController bot = AfkHunterClient.CONTROLLER;

    public HunterScreen() {
        super(Text.literal("AFK Hunter"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = height / 2 - 82;
        clearChildren();

        addDrawableChild(ButtonWidget.builder(Text.literal(bot.enabled ? "STOP" : "START"), b -> {
            if (bot.enabled) bot.stop(client);
            else bot.enabled = true;
            clearAndInit();
        }).dimensions(cx - 100, y, 200, 22).build());

        y += 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Tryb: " + (bot.allHostiles ? "Wszyscy wrodzy" : "Wybrane moby")), b -> {
            bot.allHostiles = !bot.allHostiles;
            clearAndInit();
        }).dimensions(cx - 100, y, 200, 20).build());

        y += 25;
        addDrawableChild(ButtonWidget.builder(Text.literal("Zombie: " + onOff(bot.targetZombie)), b -> {
            bot.targetZombie = !bot.targetZombie; clearAndInit();
        }).dimensions(cx - 100, y, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Skeleton: " + onOff(bot.targetSkeleton)), b -> {
            bot.targetSkeleton = !bot.targetSkeleton; clearAndInit();
        }).dimensions(cx + 4, y, 96, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("Spider: " + onOff(bot.targetSpider)), b -> {
            bot.targetSpider = !bot.targetSpider; clearAndInit();
        }).dimensions(cx - 100, y, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Creeper: " + onOff(bot.targetCreeper)), b -> {
            bot.targetCreeper = !bot.targetCreeper; clearAndInit();
        }).dimensions(cx + 4, y, 96, 20).build());

        y += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Jedzenie: " + onOff(bot.autoEat)), b -> {
            bot.autoEat = !bot.autoEat; clearAndInit();
        }).dimensions(cx - 100, y, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Drop: " + onOff(bot.collectDrops)), b -> {
            bot.collectDrops = !bot.collectDrops; clearAndInit();
        }).dimensions(cx + 4, y, 96, 20).build());

        y += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Zasięg: " + (int)bot.range + "  (+)"), b -> {
            bot.range = Math.min(32, bot.range + 4); clearAndInit();
        }).dimensions(cx + 4, y, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zasięg: (-)"), b -> {
            bot.range = Math.max(4, bot.range - 4); clearAndInit();
        }).dimensions(cx - 100, y, 96, 20).build());

        y += 27;
        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), b -> close())
                .dimensions(cx - 100, y, 200, 20).build());
    }

    private String onOff(boolean value) { return value ? "ON" : "OFF"; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "AFK HUNTER  |  Fabric 1.21.4", width / 2, height / 2 - 108, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, "Status: " + bot.status + "  |  Zabójstwa: " + bot.kills,
                width / 2, height / 2 + 105, 0xA0FFA0);
        context.drawCenteredTextWithShadow(textRenderer, "Klawisze zmienisz w: Opcje > Sterowanie", width / 2, height - 14, 0xAAAAAA);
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
