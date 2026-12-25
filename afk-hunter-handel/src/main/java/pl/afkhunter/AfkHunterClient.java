package pl.afkhunter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import org.lwjgl.glfw.GLFW;

public class AfkHunterClient implements ClientModInitializer {
    public static final HunterController CONTROLLER = new HunterController();
    static KeyBinding openGuiKey;
    private static KeyBinding toggleKey;
    private static KeyBinding chestKey;
    private static KeyBinding returnKey;
    private static KeyBinding visionKey;
    private static KeyBinding npcKey;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.afk_hunter"
        ));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.afk_hunter"
        ));
        chestKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.set_chest", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.afk_hunter"));
        returnKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.return", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.afk_hunter"));
        visionKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.vision", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.afk_hunter"));
        npcKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.afk_hunter.set_npc", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.afk_hunter"));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(MobVision::renderTracers);
        WorldRenderEvents.START.register(context -> CONTROLLER.smoothLook(MinecraftClient.getInstance()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HunterScreen());
                }
            while (chestKey.wasPressed()) CONTROLLER.setChest(client);
            while (returnKey.wasPressed()) CONTROLLER.returnNow(client);
            while (visionKey.wasPressed()) MobVision.enabled = !MobVision.enabled;
            while (npcKey.wasPressed()) CONTROLLER.setNpc(client);
            while (toggleKey.wasPressed()) {
                if (CONTROLLER.enabled) CONTROLLER.stop(client);
                else CONTROLLER.enabled = true;
            }
            CONTROLLER.tick(client);
        });
    }
}
