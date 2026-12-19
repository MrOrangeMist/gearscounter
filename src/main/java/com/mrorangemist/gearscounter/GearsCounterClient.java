package com.mrorangemist.gearscounter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GearsCounterClient implements ClientModInitializer {
    public static final String MOD_ID = "gearscounter";
    private static final Logger LOGGER = LoggerFactory.getLogger("GearsCounter");
    private static final ItemStack WIND_CHARGE_STACK = new ItemStack(Items.WIND_CHARGE);
    private static final ItemStack ENDER_PEARL_STACK = new ItemStack(Items.ENDER_PEARL);
    private static final CounterState STATE = new CounterState(128, 192);

    private static GearsCounterConfig config;
    private static RoundEventDetector roundEventDetector;
    private static KeyBinding useWindCharge;
    private static KeyBinding useEnderPearl;
    private static KeyBinding useBoth;
    private static KeyBinding reset;

    @Override
    public void onInitializeClient() {
        config = GearsCounterConfig.get();
        STATE.reset(config.defaultWindCharges, config.defaultEnderPearls);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        useWindCharge = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gearscounter.use_wind_charge", GLFW.GLFW_KEY_1, category));
        useEnderPearl = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gearscounter.use_ender_pearl", GLFW.GLFW_KEY_2, category));
        useBoth = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gearscounter.use_both", GLFW.GLFW_KEY_3, category));
        reset = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gearscounter.reset", GLFW.GLFW_KEY_R, category));

        roundEventDetector = new RoundEventDetector(GearsCounterClient::resetCounters);
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.SUBTITLES,
                Identifier.of(MOD_ID, "counter_hud"),
                GearsCounterClient::renderHud);
        ClientTickEvents.END_CLIENT_TICK.register(GearsCounterClient::onEndTick);
        LOGGER.info("GearsCounter initialized");
    }

    private static void onEndTick(MinecraftClient client) {
        roundEventDetector.tick(client);
        if (client.player == null || client.world == null) {
            return;
        }

        boolean handleCounterKeys = client.currentScreen == null && !config.inventoryMode;
        while (useWindCharge.wasPressed()) {
            if (handleCounterKeys) {
                STATE.useWindCharge();
            }
        }
        while (useEnderPearl.wasPressed()) {
            if (handleCounterKeys) {
                STATE.useEnderPearl();
            }
        }
        while (useBoth.wasPressed()) {
            if (handleCounterKeys) {
                STATE.useBoth();
            }
        }
        while (reset.wasPressed()) {
            if (client.currentScreen == null) {
                resetCounters();
            }
        }

        if (config.inventoryMode) {
            updateInventoryCounts(client.player);
        }
    }

    private static void updateInventoryCounts(ClientPlayerEntity player) {
        int windCharges = 0;
        int enderPearls = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(Items.WIND_CHARGE)) {
                windCharges += stack.getCount();
            } else if (stack.isOf(Items.ENDER_PEARL)) {
                enderPearls += stack.getCount();
            }
        }
        STATE.setCounts(windCharges, enderPearls);
    }

    private static void resetCounters() {
        STATE.reset(config.defaultWindCharges, config.defaultEnderPearls);
        LOGGER.info("GearsCounter: counters reset to kit defaults");
    }

    private static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        String windChargesText = "WC " + STATE.getWindCharges();
        String enderPearlsText = "EP " + STATE.getEnderPearls();
        int textWidth = Math.max(client.textRenderer.getWidth(windChargesText), client.textRenderer.getWidth(enderPearlsText));
        int width = 28 + textWidth + 4;
        int height = 42;
        float scale = config.hudScale;
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();
        int x = Math.round(screenWidth * config.hudXPercent / 100.0f);
        int y = Math.round(screenHeight * config.hudYPercent / 100.0f);
        x = Math.max(0, Math.min(x, screenWidth - Math.round(width * scale)));
        y = Math.max(0, Math.min(y, screenHeight - Math.round(height * scale)));

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(scale, scale);
        if (config.hudBackground) {
            context.fill(0, 0, width, height, config.backgroundOpacity << 24);
        }
        context.drawItem(WIND_CHARGE_STACK, 4, 4);
        context.drawTextWithShadow(client.textRenderer, windChargesText, 24, 8,
                colorFor(STATE.getWindCharges(), config.defaultWindCharges));
        context.drawItem(ENDER_PEARL_STACK, 4, 24);
        context.drawTextWithShadow(client.textRenderer, enderPearlsText, 24, 28,
                colorFor(STATE.getEnderPearls(), config.defaultEnderPearls));
        matrices.popMatrix();
    }

    private static int colorFor(int count, int initialCount) {
        if (count <= 0) {
            return 0xFFB06A6A;
        }
        float ratio = initialCount <= 0 ? 1.0f : count / (float) initialCount;
        if (ratio > 0.5f) {
            return 0xFF8FAF8F;
        }
        if (ratio > 0.2f) {
            return 0xFFB3A66A;
        }
        return 0xFFB06A6A;
    }
}
