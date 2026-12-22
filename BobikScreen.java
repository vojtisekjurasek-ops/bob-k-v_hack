package cz.bobik.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BobikScreen extends Screen {
    private static final int RED = 0xFFFF2525;
    private static final int DARK_RED = 0xFF8F1010;
    private static final int PANEL = 0xE8171010;
    private static final int BLACK = 0xE9080808;
    private static final int WHITE = 0xFFF2EEEE;
    private static final int MUTED = 0xFFB9AFAF;

    private final Map<String, List<String>> categories = new LinkedHashMap<>();
    private final Map<String, Boolean> enabled = new LinkedHashMap<>();
    private String selected = "PVP";
    private int panelX;
    private int panelY;

    public BobikScreen() {
        super(Component.literal("Bobíkův Client"));
        categories.put("PVP", List.of("KillAura", "AutoClicker", "AimAssist", "Reach", "Velocity", "Crystal Aura", "Anchor Aura"));
        categories.put("Donut", List.of("Donut HUD", "Player Markers", "Server Info"));
        categories.put("Base Finding", List.of("Base Finder", "Chunk Notes", "Sus Chunk", "Chest ESP", "Spawner ESP"));
        categories.put("Render", List.of("ESP", "Tracers", "Fullbright", "Xray Preview", "Freecam Preview"));
        categories.put("Movement", List.of("Toggle Sprint", "Keystrokes", "Sprint HUD"));
        categories.put("Utility", List.of("CPS Counter", "FPS Counter", "Coordinates", "Armor HUD"));
        categories.put("Configs", List.of("Default Red", "Dark Red"));
        for (List<String> entries : categories.values()) {
            for (String entry : entries) enabled.put(entry, false);
        }
    }

    @Override
    protected void init() {
        panelX = Math.max(12, (width - 620) / 2);
        panelY = Math.max(12, (height - 390) / 2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        int x = panelX;
        int y = panelY;
        g.fill(x, y, x + 620, y + 390, BLACK);
        g.fill(x, y, x + 620, y + 4, RED);
        g.fill(x, y, x + 150, y + 390, PANEL);
        g.fill(x + 150, y + 48, x + 620, y + 49, DARK_RED);

        g.drawString(font, "BOBIKUV CLIENT", x + 16, y + 14, RED);
        g.drawString(font, "BOBIK  /  CLIENT MENU", x + 170, y + 16, WHITE);
        g.drawString(font, "Right Shift  •  close with ESC", x + 420, y + 18, MUTED);

        int cy = y + 58;
        for (String category : categories.keySet()) {
            boolean active = category.equals(selected);
            int color = active ? 0xFF401010 : 0xFF171010;
            g.fill(x + 10, cy - 5, x + 140, cy + 19, color);
            if (active) g.fill(x + 10, cy - 5, x + 13, cy + 19, RED);
            g.drawString(font, category, x + 20, cy + 2, active ? RED : WHITE);
            cy += 36;
        }

        g.drawString(font, selected.toUpperCase(), x + 170, y + 62, RED);
        g.drawString(font, "LOCAL GUI TOGGLES  /  PROTOTYPE", x + 330, y + 62, MUTED);

        List<String> entries = categories.getOrDefault(selected, List.of());
        int colWidth = 205;
        int startY = y + 92;
        for (int i = 0; i < entries.size(); i++) {
            int col = i / 7;
            int row = i % 7;
            int bx = x + 170 + col * (colWidth + 18);
            int by = startY + row * 37;
            String name = entries.get(i);
            boolean on = enabled.getOrDefault(name, false);

            g.fill(bx, by, bx + colWidth, by + 29, PANEL);
            g.fill(bx, by, bx + 2, by + 29, on ? RED : DARK_RED);
            g.drawString(font, name, bx + 10, by + 10, WHITE);

            int toggleColor = on ? RED : 0xFF514747;
            g.fill(bx + colWidth - 47, by + 7, bx + colWidth - 10, by + 22, toggleColor);
            g.fill(bx + colWidth - (on ? 22 : 43), by + 9, bx + colWidth - (on ? 12 : 33), by + 20, WHITE);
        }

        g.fill(x + 165, y + 356, x + 610, y + 357, DARK_RED);
        g.drawString(font, "BOBIK  •  RED EDITION", x + 170, y + 368, RED);
        g.drawString(font, "Visual menu prototype", x + 445, y + 368, MUTED);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button != 0) return super.mouseClicked(event, doubleClick);

        int x = panelX;
        int y = panelY;
        int cy = y + 58;
        for (String category : categories.keySet()) {
            if (mouseX >= x + 10 && mouseX <= x + 140 && mouseY >= cy - 5 && mouseY <= cy + 19) {
                selected = category;
                return true;
            }
            cy += 36;
        }

        List<String> entries = categories.getOrDefault(selected, List.of());
        int colWidth = 205;
        int startY = y + 92;
        for (int i = 0; i < entries.size(); i++) {
            int col = i / 7;
            int row = i % 7;
            int bx = x + 170 + col * (colWidth + 18);
            int by = startY + row * 37;
            if (mouseX >= bx && mouseX <= bx + colWidth && mouseY >= by && mouseY <= by + 29) {
                String name = entries.get(i);
                enabled.put(name, !enabled.getOrDefault(name, false));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
