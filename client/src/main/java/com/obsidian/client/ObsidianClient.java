package com.obsidian.client;

import com.obsidian.client.config.HudConfigStore;
import com.obsidian.client.event.ClientEventBus;
import com.obsidian.client.event.ClientTickEvent;
import com.obsidian.client.event.HudRenderEvent;
import com.obsidian.client.event.MouseInputEvent;
import com.obsidian.client.hud.HudEditorScreen;
import com.obsidian.client.hud.HudManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ObsidianClient implements ClientModInitializer {
    public static final String MOD_ID = "obsidian-client";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final ClientEventBus EVENTS = new ClientEventBus();

    private static HudManager hudManager;
    private static KeyBinding openHudEditor;
    private static long clientTick;

    @Override
    public void onInitializeClient() {
        HudConfigStore configStore = new HudConfigStore(
                FabricLoader.getInstance().getConfigDir().resolve("obsidian-client.json"));
        hudManager = new HudManager(configStore);
        openHudEditor = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.obsidian.open_hud_editor",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.obsidian.client"));

        EVENTS.subscribe(ClientTickEvent.class, event -> {
            MinecraftClient client = event.client();
            hudManager.tick(client);
            while (openHudEditor.wasPressed()) {
                client.setScreen(new HudEditorScreen(hudManager));
            }
        });
        EVENTS.subscribe(HudRenderEvent.class, event -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!(client.currentScreen instanceof HudEditorScreen)) {
                hudManager.render(event.context(), client);
            }
        });
        EVENTS.subscribe(MouseInputEvent.class, event -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    && event.action() == MouseInputEvent.PRESS
                    && client.player != null
                    && client.currentScreen == null) {
                hudManager.cpsCounter().recordLeftClick(event.timeNanos());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client ->
                EVENTS.publish(ClientTickEvent.INSTANCE.update(client, ++clientTick)));
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            HudRenderEvent event = HudRenderEvent.INSTANCE.update(context, tickCounter);
            try {
                EVENTS.publish(event);
            } finally {
                event.clear();
            }
        });

        LOGGER.info("Obsidian Client {} initialized with {} HUD modules", MOD_ID, hudManager.widgets().length);
    }

    public static void publishMouseInput(int button, int action, long timeNanos) {
        EVENTS.publish(MouseInputEvent.INSTANCE.update(button, action, timeNanos));
    }
}
