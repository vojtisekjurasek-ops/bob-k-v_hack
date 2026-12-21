package cz.bobik.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class BobikClient implements ClientModInitializer {
    private boolean rightShiftWasDown = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() == null) return;

            boolean down = GLFW.glfwGetKey(
                client.getWindow().getWindow(),
                GLFW.GLFW_KEY_RIGHT_SHIFT
            ) == GLFW.GLFW_PRESS;

            if (down && !rightShiftWasDown && client.screen == null) {
                client.setScreen(new BobikScreen());
            }
            rightShiftWasDown = down;
        });
    }
}
