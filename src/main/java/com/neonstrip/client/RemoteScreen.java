package com.neonstrip.client;

import java.util.function.IntConsumer;

import com.neonstrip.NeonStripBlock;
import com.neonstrip.NeonStripBlockEntity;
import com.neonstrip.network.ApplyPacket;
import com.neonstrip.network.NetworkHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class RemoteScreen extends Screen {
    private static final int[] PRESETS = {
            0xFFFFFF, 0xFF0000, 0xFF8000, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0000FF, 0xFF00FF
    };

    private final BlockPos pos;
    private int r = 255, g = 255, b = 255;
    private int brightness = 15;
    private boolean group = true;
    private int top;

    public RemoteScreen(BlockPos pos) {
        super(Component.translatable("gui.neonstrip.title"));
        this.pos = pos;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            BlockState st = mc.level.getBlockState(pos);
            if (st.getBlock() instanceof NeonStripBlock) {
                brightness = st.getValue(NeonStripBlock.BRIGHTNESS);
            }
            if (mc.level.getBlockEntity(pos) instanceof NeonStripBlockEntity be) {
                int c = be.getColor();
                r = (c >> 16) & 0xFF;
                g = (c >> 8) & 0xFF;
                b = c & 0xFF;
            }
        }
    }

    @Override
    protected void init() {
        int cx = width / 2;
        top = height / 2 - 98;
        int left = cx - 100;

        for (int i = 0; i < PRESETS.length; i++) {
            final int rgb = PRESETS[i];
            addRenderableWidget(new ColorButton(left + i * 25, top + 28, 22, rgb, () -> {
                r = (rgb >> 16) & 0xFF;
                g = (rgb >> 8) & 0xFF;
                b = rgb & 0xFF;
                send();
                rebuildWidgets();
            }));
        }

        addRenderableWidget(new IntSlider(left, top + 54, 200, 20,
                Component.translatable("gui.neonstrip.red"), r, 255, v -> r = v, this::send));
        addRenderableWidget(new IntSlider(left, top + 78, 200, 20,
                Component.translatable("gui.neonstrip.green"), g, 255, v -> g = v, this::send));
        addRenderableWidget(new IntSlider(left, top + 102, 200, 20,
                Component.translatable("gui.neonstrip.blue"), b, 255, v -> b = v, this::send));
        addRenderableWidget(new IntSlider(left, top + 126, 200, 20,
                Component.translatable("gui.neonstrip.brightness"), brightness, 15, v -> brightness = v, this::send));

        addRenderableWidget(Button.builder(groupText(), btn -> {
            group = !group;
            btn.setMessage(groupText());
            send();
        }).bounds(left, top + 150, 200, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.neonstrip.done"), btn -> onClose())
                .bounds(left, top + 174, 200, 20).build());
    }

    private Component groupText() {
        return Component.translatable(group ? "gui.neonstrip.group_on" : "gui.neonstrip.group_off");
    }

    private void send() {
        int color = (r << 16) | (g << 8) | b;
        NetworkHandler.CHANNEL.sendToServer(new ApplyPacket(pos, color, brightness, group));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        renderBackground(gui);
        int cx = width / 2;
        int left = cx - 100;
        gui.drawCenteredString(font, title, cx, top + 2, 0xFFFFFF);

        // предпросмотр ленты
        float f = brightness == 0 ? 0.10F : 0.30F + 0.70F * (brightness / 15.0F);
        int pr = (int) (r * f), pg = (int) (g * f), pb = (int) (b * f);
        int col = 0xFF000000 | (pr << 16) | (pg << 8) | pb;
        gui.fill(left - 1, top + 14, left + 201, top + 24, 0xFF000000);
        gui.fill(left, top + 15, left + 200, top + 23, col);

        super.render(gui, mouseX, mouseY, partial);
    }

    private static class ColorButton extends Button {
        private final int rgb;

        ColorButton(int x, int y, int size, int rgb, Runnable action) {
            super(x, y, size, size, CommonComponents.EMPTY, btn -> action.run(), DEFAULT_NARRATION);
            this.rgb = rgb;
        }

        @Override
        public void renderWidget(GuiGraphics gui, int mx, int my, float pt) {
            int border = isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF000000;
            gui.fill(getX(), getY(), getX() + width, getY() + height, border);
            gui.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, 0xFF000000 | rgb);
        }
    }

    private static class IntSlider extends AbstractSliderButton {
        private final Component label;
        private final int max;
        private final IntConsumer setter;
        private final Runnable onReleased;

        IntSlider(int x, int y, int w, int h, Component label, int value, int max,
                  IntConsumer setter, Runnable onReleased) {
            super(x, y, w, h, CommonComponents.EMPTY, (double) value / max);
            this.label = label;
            this.max = max;
            this.setter = setter;
            this.onReleased = onReleased;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (label == null) {
                return;
            }
            setMessage(label.copy().append(": " + Math.round(value * max)));
        }

        @Override
        protected void applyValue() {
            setter.accept((int) Math.round(value * max));
        }

        @Override
        public void onRelease(double mx, double my) {
            super.onRelease(mx, my);
            onReleased.run();
        }
    }
}
