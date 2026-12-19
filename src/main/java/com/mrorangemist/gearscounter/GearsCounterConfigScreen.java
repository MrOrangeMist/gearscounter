package com.mrorangemist.gearscounter;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public final class GearsCounterConfigScreen extends Screen {
    private final Screen parent;
    private final GearsCounterConfig config;
    private TextFieldWidget windChargesField;
    private TextFieldWidget enderPearlsField;
    private int countFieldsX;
    private int windChargesFieldY;
    private int enderPearlsFieldY;

    public GearsCounterConfigScreen(Screen parent) {
        super(Text.translatable("gearscounter.config.title"));
        this.parent = parent;
        this.config = GearsCounterConfig.get();
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        int y = 35;
        addDrawableChild(toggle("gearscounter.config.inventory_mode", config.inventoryMode, x, y,
                value -> config.inventoryMode = value));
        y += 22;
        addDrawableChild(toggle("gearscounter.config.hud_background", config.hudBackground, x, y,
                value -> config.hudBackground = value));
        y += 22;
        addDrawableChild(new ConfigSlider(x, y, 300, 20, "gearscounter.config.hud_scale",
                0.5, 3.0, config.hudScale, value -> config.hudScale = (float) value));
        y += 22;
        addDrawableChild(new ConfigSlider(x, y, 300, 20, "gearscounter.config.hud_x",
                0.0, 100.0, config.hudXPercent, value -> config.hudXPercent = (float) value));
        y += 22;
        addDrawableChild(new ConfigSlider(x, y, 300, 20, "gearscounter.config.hud_y",
                0.0, 100.0, config.hudYPercent, value -> config.hudYPercent = (float) value));

        y += 22;
        countFieldsX = x;
        windChargesFieldY = y;
        windChargesField = countField(x + 110, y, config.defaultWindCharges,
                value -> config.defaultWindCharges = value);
        addDrawableChild(windChargesField);
        y += 22;
        enderPearlsFieldY = y;
        enderPearlsField = countField(x + 110, y, config.defaultEnderPearls,
                value -> config.defaultEnderPearls = value);
        addDrawableChild(enderPearlsField);

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(x, height - 26, 300, 20)
                .build());
    }

    private CyclingButtonWidget<Boolean> toggle(String translationKey, boolean initial, int x, int y,
                                                 Consumer<Boolean> consumer) {
        return CyclingButtonWidget.<Boolean>builder(value -> Text.literal(value ? "ON" : "OFF"), initial)
                .values(true, false)
                .build(x, y, 300, 20, Text.translatable(translationKey),
                        (button, value) -> consumer.accept(value));
    }

    private TextFieldWidget countField(int x, int y, int initial, Consumer<Integer> consumer) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x, y, 190, 20, Text.empty());
        field.setMaxLength(6);
        field.setTextPredicate(value -> value.isEmpty() || value.chars().allMatch(character -> character >= '0' && character <= '9'));
        field.setText(Integer.toString(initial));
        field.setChangedListener(value -> {
            if (value.isEmpty()) {
                consumer.accept(0);
                return;
            }
            try {
                consumer.accept(Math.min(100_000, Integer.parseInt(value)));
            } catch (NumberFormatException ignored) {
            }
        });
        return field;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, Text.translatable("gearscounter.config.default_wind_charges"),
                countFieldsX, windChargesFieldY + 6, 0xFFAAAAAA);
        context.drawTextWithShadow(textRenderer, Text.translatable("gearscounter.config.default_ender_pearls"),
                countFieldsX, enderPearlsFieldY + 6, 0xFFAAAAAA);
    }

    @Override
    public void close() {
        config.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    private static final class ConfigSlider extends SliderWidget {
        private final String translationKey;
        private final double min;
        private final double max;
        private final DoubleConsumer consumer;

        private ConfigSlider(int x, int y, int width, int height, String translationKey,
                             double min, double max, double initial, DoubleConsumer consumer) {
            super(x, y, width, height, Text.empty(), (initial - min) / (max - min));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.consumer = consumer;
            updateMessage();
        }

        private double actualValue() {
            return min + value * (max - min);
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.translatable(translationKey)
                    .append(": ")
                    .append(String.format(Locale.ROOT, "%.2f", actualValue())));
        }

        @Override
        protected void applyValue() {
            consumer.accept(actualValue());
        }
    }
}
