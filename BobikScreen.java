package cz.bobik.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public final class BobikScreen extends Screen {
    private static final int RED = 0xFFFF394D;
    private static final int WHITE = 0xFFF9F2F4;
    private static final int MUTED = 0xFFB6A2A8;
    private static final int BG = 0xFF141014;
    private static final int NAV = 0xFF21171C;
    private static final int CARD = 0xFF291E25;
    private static final int HOVER = 0xFF382630;
    private static final int ACTIVE = 0xFF57212D;
    private static final Map<String, List<String>> CATEGORIES = new LinkedHashMap<>();
    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    static {
        CATEGORIES.put("PvP", List.of("KillAura", "AutoClicker", "AimAssist", "Reach", "Velocity", "Crystal Aura", "Anchor Aura"));
        CATEGORIES.put("Donut", List.of("Donut HUD", "Player Markers", "Server Info"));
        CATEGORIES.put("Base Finding", List.of("Base Finder", "Chunk Notes", "Sus Chunk", "Chest ESP", "Spawner ESP"));
        CATEGORIES.put("Render", List.of("ESP", "Tracers", "Fullbright", "Xray Preview", "Freecam Preview"));
        CATEGORIES.put("Movement", List.of("Toggle Sprint", "Keystrokes", "Sprint HUD"));
        CATEGORIES.put("Utility", List.of("CPS Counter", "FPS Counter", "Coordinates", "Armor HUD"));
        CATEGORIES.put("Configs", List.of("Default Red", "Dark Red"));
        CATEGORIES.put("Favorites", List.of());
        for (List<String> names : CATEGORIES.values()) {
            for (String name : names) PROFILES.put(name, new Profile());
        }
    }

    private static final class Profile {
        boolean preview;
        boolean highlight = true;
        boolean showStatus = true;
        boolean compact;
        boolean favorite;
    }

    private String selected = "PvP";
    private String settings;
    private String query = "";
    private int page, navStep;
    private EditBox searchBox;
    private int x, y, w, h, nav, rx, rw, top, step;

    public BobikScreen() { super(Component.literal("Bobíkův Client")); }

    @Override
    protected void init() {
        w = Math.min(570, width - 16);
        h = Math.min(330, height - 16);
        x = (width - w) / 2;
        y = (height - h) / 2;
        nav = Math.min(120, Math.max(84, w / 4));
        rx = x + nav + 20;
        rw = x + w - 12 - rx;
        top = y + 67;
        step = Math.min(33, (h - 88) / 7);
        navStep = Math.min(28, (h - 78) / 8);
        searchBox = null;
        if (!small()) {
            searchBox = new EditBox(font, rx + 7, y + 28, rw - 14, 17, Component.literal("Search modules"));
            searchBox.setBordered(false);
            searchBox.setMaxLength(40);
            searchBox.setHint(Component.literal("Search all modules..."));
            searchBox.setValue(query);
            searchBox.setResponder(value -> { query = value; page = 0; settings = null; });
            addRenderableWidget(searchBox);
        }
    }

    private boolean small() { return width < 285 || height < 215; }

    // Draw with plain GUI fills instead of asking the renderer to apply a second blur.
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) { }

    private static void rounded(GuiGraphics g, int l, int t, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.min(radius, Math.min(width, height) / 2);
        if (r <= 0) { g.fill(l, t, l + width, t + height, color); return; }
        if (height > r * 2) g.fill(l, t + r, l + width, t + height - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = Math.max(0, (int)Math.ceil(r - Math.sqrt(r * r - dy * dy)));
            g.fill(l + inset, t + i, l + width - inset, t + i + 1, color);
            g.fill(l + inset, t + height - i - 1, l + width - inset, t + height - i, color);
        }
    }

    private static boolean hit(double mx, double my, int l, int t, int width, int height) {
        return mx >= l && my >= t && mx < l + width && my < t + height;
    }

    private void label(GuiGraphics g, String value, int l, int t, int max, int color) {
        if (max <= 0) return;
        String s = value;
        if (font.width(s) > max) {
            while (!s.isEmpty() && font.width(s + "...") > max) s = s.substring(0, s.length() - 1);
            s += "...";
            if (font.width(s) > max) return;
        }
        g.drawString(font, s, l, t, color);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xC0080609);
        if (small()) {
            g.drawCenteredString(font, "Bobikuv Client", width / 2, height / 2 - 12, RED);
            g.drawCenteredString(font, "Increase window size or lower GUI scale", width / 2, height / 2 + 4, WHITE);
            return;
        }
        rounded(g, x - 2, y - 2, w + 4, h + 4, 15, 0xFF4A1A26);
        rounded(g, x, y, w, h, 13, BG);
        rounded(g, x + 7, y + 8, nav + 5, h - 16, 10, NAV);
        rounded(g, x + 16, y + 17, 15, 15, 5, RED);
        g.drawString(font, "B", x + 20, y + 20, WHITE);
        label(g, "BOBÍKŮV", x + 37, y + 17, nav - 30, WHITE);
        label(g, "CLIENT", x + 37, y + 28, nav - 30, RED);
        int i = 0;
        for (String cat : CATEGORIES.keySet()) {
            int cy = y + 52 + i * navStep;
            boolean active = cat.equals(selected);
            rounded(g, x + 13, cy, nav - 7, navStep - 3, 5, active ? ACTIVE : (hit(mx, my, x + 13, cy, nav - 7, navStep - 3) ? HOVER : NAV));
            if (active) rounded(g, x + 15, cy + 3, 3, navStep - 9, 2, RED);
            label(g, cat, x + 23, cy + (navStep - 3 - 9) / 2, nav - 21, active ? WHITE : MUTED);
            i++;
        }
        label(g, "GUI preview", x + 17, y + h - 22, nav - 14, MUTED);
        rounded(g, x + w - 29, y + 11, 17, 17, 6, hit(mx, my, x + w - 29, y + 11, 17, 17) ? ACTIVE : CARD);
        g.drawString(font, "X", x + w - 24, y + 15, WHITE);
        label(g, "Bobíkův Client", rx, y + 16, rw - 25, RED);
        rounded(g, rx, y + 28, rw, 17, 5, CARD);
        if (settings == null) {
            label(g, query.isBlank() ? selected : "Search results", rx, y + 49, rw, WHITE);
            renderList(g, mx, my);
            renderFooter(g, mx, my);
        } else {
            renderSettings(g, mx, my);
        }
        super.render(g, mx, my, delta);
    }

    private List<String> matchingNames() {
        if (!query.isBlank()) return PROFILES.keySet().stream().filter(n -> n.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT))).toList();
        if (selected.equals("Favorites")) return PROFILES.keySet().stream().filter(n -> PROFILES.get(n).favorite).toList();
        return CATEGORIES.get(selected);
    }

    private List<String> visibleNames() {
        List<String> all = matchingNames();
        page = Math.max(0, Math.min(page, (all.size() - 1) / 7));
        int from = page * 7;
        return all.subList(from, Math.min(from + 7, all.size()));
    }

    private void renderFooter(GuiGraphics g, int mx, int my) {
        int total = matchingNames().size();
        if (total <= 7) { label(g, "Click: preview | ... settings | * favorite", rx, y + h - 15, rw, MUTED); return; }
        int maxPage = (total - 1) / 7;
        label(g, "Page " + (page + 1) + "/" + (maxPage + 1), rx, y + h - 15, rw - 70, MUTED);
        for (int i = 0; i < 2; i++) {
            int px = rx + rw - 67 + i * 34;
            boolean enabled = i == 0 ? page > 0 : page < maxPage;
            rounded(g, px, y + h - 18, 30, 14, 4, enabled ? (hit(mx, my, px, y + h - 18, 30, 14) ? ACTIVE : HOVER) : CARD);
            label(g, i == 0 ? "Prev" : "Next", px + 3, y + h - 15, 25, enabled ? WHITE : MUTED);
        }
    }

    private void renderList(GuiGraphics g, int mx, int my) {
        List<String> names = visibleNames();
        if (names.isEmpty()) label(g, query.isBlank() ? "No favorites yet" : "No matching items", rx + 8, top + 8, rw - 16, MUTED);
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            Profile p = PROFILES.get(name);
            int cy = top + i * step;
            int rh = step - 3;
            int rowColor = hit(mx, my, rx, cy, rw, rh) ? HOVER : CARD;
            if (p.preview && p.highlight) rowColor = ACTIVE;
            rounded(g, rx, cy, rw, rh, 6, rowColor);
            if (p.preview && p.highlight) rounded(g, rx + 3, cy + 3, 3, rh - 6, 2, RED);
            if (!p.compact) rounded(g, rx + 8, cy + (rh - 10) / 2, 10, 10, 4, p.preview ? RED : 0xFF614B55);
            int left = rx + (p.compact ? 9 : 24);
            int switchX = rx + rw - 48;
            int starX = switchX - 18;
            g.drawString(font, p.favorite ? "★" : "☆", starX + 3, cy + (rh - 9) / 2, p.favorite ? RED : MUTED);
            label(g, name, left, cy + (rh - 9) / 2, starX - left - 5 - (p.showStatus && rw >= 260 ? 28 : 0), WHITE);
            rounded(g, switchX, cy + (rh - 10) / 2, 23, 10, 5, p.preview ? RED : 0xFF61515A);
            rounded(g, switchX + (p.preview ? 14 : 2), cy + (rh - 8) / 2, 7, 7, 4, WHITE);
            rounded(g, rx + rw - 20, cy + 2, 17, rh - 4, 4, hit(mx, my, rx + rw - 20, cy, 20, rh) ? ACTIVE : 0xFF382833);
            g.drawString(font, "...", rx + rw - 16, cy + (rh - 9) / 2, MUTED);
            if (p.showStatus && rw >= 260) label(g, p.preview ? "ON" : "OFF", starX - 28, cy + (rh - 9) / 2, 26, MUTED);
        }
    }

    private void settingRow(GuiGraphics g, String name, String value, int cy, int mx, int my) {
        int rh = step - 3;
        rounded(g, rx, cy, rw, rh, 6, hit(mx, my, rx, cy, rw, rh) ? HOVER : CARD);
        int valueWidth = font.width(value);
        label(g, name, rx + 8, cy + (rh - 9) / 2, rw - valueWidth - 20, WHITE);
        g.drawString(font, value, rx + rw - valueWidth - 8, cy + (rh - 9) / 2, RED);
    }

    private void renderSettings(GuiGraphics g, int mx, int my) {
        Profile p = PROFILES.get(settings);
        label(g, "< Back", rx, y + 49, 45, RED);
        label(g, settings, rx + 49, y + 49, rw - 49, WHITE);
        settingRow(g, "Preview state", p.preview ? "ON" : "OFF", top, mx, my);
        settingRow(g, "Red highlight", p.highlight ? "ON" : "OFF", top + step, mx, my);
        settingRow(g, "State label", p.showStatus ? "ON" : "OFF", top + step * 2, mx, my);
        settingRow(g, "Card style", p.compact ? "Compact" : "Icon", top + step * 3, mx, my);
        settingRow(g, "Reset appearance", "Reset", top + step * 4, mx, my);
        label(g, "Local visual settings only", rx, y + h - 15, rw, MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (small()) return false;
        double mx = event.x(), my = event.y();
        int button = event.button();
        if (button == 0 && searchBox != null && hit(mx, my, rx, y + 28, rw, 17)) return super.mouseClicked(event, doubleClick);
        if (button == 0) clearFocus();
        if (button == 0 && hit(mx, my, x + w - 29, y + 11, 17, 17)) { onClose(); return true; }
        int i = 0;
        for (String cat : CATEGORIES.keySet()) {
            if (button == 0 && hit(mx, my, x + 13, y + 52 + i * navStep, nav - 7, navStep - 3)) {
                selected = cat; settings = null; page = 0; query = "";
                if (searchBox != null) searchBox.setValue("");
                return true;
            }
            i++;
        }
        if (settings != null) {
            if (button != 0) return false;
            if (hit(mx, my, rx, y + 45, 49, 17)) { settings = null; return true; }
            Profile p = PROFILES.get(settings);
            for (int row = 0; row < 5; row++) {
                if (!hit(mx, my, rx, top + row * step, rw, step - 3)) continue;
                switch (row) {
                    case 0 -> p.preview = !p.preview;
                    case 1 -> p.highlight = !p.highlight;
                    case 2 -> p.showStatus = !p.showStatus;
                    case 3 -> p.compact = !p.compact;
                    case 4 -> { Profile fresh = new Profile(); fresh.favorite = p.favorite; PROFILES.put(settings, fresh); }
                }
                return true;
            }
        } else {
            if (button == 0 && matchingNames().size() > 7) {
                if (hit(mx, my, rx + rw - 67, y + h - 18, 30, 14)) { page = Math.max(0, page - 1); return true; }
                if (hit(mx, my, rx + rw - 33, y + h - 18, 30, 14)) { page = Math.min((matchingNames().size() - 1) / 7, page + 1); return true; }
            }
            List<String> names = visibleNames();
            for (int row = 0; row < names.size(); row++) {
                if (!hit(mx, my, rx, top + row * step, rw, step - 3)) continue;
                String name = names.get(row);
                if (button == 1 || (button == 0 && mx >= rx + rw - 20)) { settings = name; return true; }
                if (button == 0) {
                    Profile p = PROFILES.get(name);
                    if (mx >= rx + rw - 66 && mx < rx + rw - 48) p.favorite = !p.favorite;
                    else p.preview = !p.preview;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
