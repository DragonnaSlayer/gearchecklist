package com.gearchecklist.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.ItemStack;

/** Placa tipo logro: icono, título y subtítulo. Se oculta sola a los 5 segundos. */
public final class AchievementToast implements Toast {

    private static final long DURATION_MS = 5000L;
    private static final int WIDTH = 160;
    private static final int HEIGHT = 32;
    private static final int BORDER = 0xFFF5C400;
    private static final int BACKGROUND = 0xF0101010;
    private static final int TITLE_COLOR = 0xFFFF55;
    private static final int TEXT_COLOR = 0xFFFFFF;

    private final String title;
    private final String subtitle;
    private final ItemStack icon;

    public AchievementToast(String title, String subtitle, ItemStack icon) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
    }

    @Override
    public Toast.Visibility render(GuiGraphics g, ToastComponent toasts, long timeSinceLastVisible) {
        g.fill(0, 0, WIDTH, HEIGHT, BORDER);
        g.fill(1, 1, WIDTH - 1, HEIGHT - 1, BACKGROUND);
        if (!icon.isEmpty()) {
            g.renderItem(icon, 8, 8);
        }
        Font font = Minecraft.getInstance().font;
        g.drawString(font, title, 32, 7, TITLE_COLOR, false);
        g.drawString(font, font.plainSubstrByWidth(subtitle, WIDTH - 40), 32, 18, TEXT_COLOR, false);
        return timeSinceLastVisible >= DURATION_MS ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

    public int width() {
        return WIDTH;
    }

    public int height() {
        return HEIGHT;
    }

    /** Cada placa es distinta: una nueva no reemplaza a la anterior. */
    public Object getToken() {
        return this;
    }
}
