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
        WorldRenderEvents.START.register(context -> CONTROLLER.smoothLook(MinecraftClient.getInstance()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HunterScreen());
                }
            while (toggleKey.wasPressed()) {
                if (CONTROLLER.enabled) CONTROLLER.stop(client);
                else CONTROLLER.enabled = true;
            }
            CONTROLLER.tick(client);
        });
    }
}
