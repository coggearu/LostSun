package com.lostsun.client;

import com.lostsun.LostSunMod;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private static final String[] LABELS = {"days", "phase_two", "spawn", "aggressive", "phase_three", "red", "stalker", "demon"};
    private static final int[] MIN = {1, 0, 0, 0, 0, 0, 0, 0};
    private static final int[] MAX = {365, 365, 100, 100, 365, 100, 100, 100};
    private final int[] values;

    public ConfigScreen(int[] values) {
        super(Text.translatable("lostsun.screen.title"));
        this.values = values;
    }

    private int top() {
        return height / 2 - 90;
    }

    @Override
    protected void init() {
        int x = width / 2;
        for (int i = 0; i < LABELS.length; i++) {
            int index = i;
            int y = top() + 32 + (i % 4) * 34;
            int column = x + (i < 4 ? -95 : 95);
            TextFieldWidget field = new TextFieldWidget(textRenderer, column - 30, y, 60, 20,
                    Text.translatable("lostsun.screen." + LABELS[i]));
            field.setTextPredicate(text -> text.matches("\\d{0,3}"));
            field.setText(String.valueOf(values[i]));
            field.setChangedListener(text -> {
                if (!text.isEmpty()) values[index] = clamp(index, Integer.parseInt(text));
            });
            addDrawableChild(field);
            addDrawableChild(ButtonWidget.builder(Text.literal("-"),
                            b -> field.setText(String.valueOf(clamp(index, values[index] - 1))))
                    .dimensions(column - 55, y, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"),
                            b -> field.setText(String.valueOf(clamp(index, values[index] + 1))))
                    .dimensions(column + 35, y, 20, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("lostsun.screen.save"), b -> saveAndClose())
                .dimensions(x - 102, top() + 170, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("lostsun.screen.cancel"), b -> close())
                .dimensions(x + 2, top() + 170, 100, 20).build());
    }

    private static int clamp(int index, int value) {
        return Math.max(MIN[index], Math.min(MAX[index], value));
    }

    private void saveAndClose() {
        PacketByteBuf buf = PacketByteBufs.create();
        for (int value : values) buf.writeInt(value);
        ClientPlayNetworking.send(LostSunMod.SAVE_CONFIG, buf);
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top(), 0xFF5555);
        for (int i = 0; i < LABELS.length; i++) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("lostsun.screen." + LABELS[i]),
                    width / 2 + (i < 4 ? -95 : 95), top() + 21 + (i % 4) * 34, 0xFFFFFF);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
