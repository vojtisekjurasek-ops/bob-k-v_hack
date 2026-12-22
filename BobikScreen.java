package cz.bobik.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.Properties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.input.KeyEvent;
import java.util.Set;
import net.minecraft.server.permissions.Permissions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.BlockHitResult;
import java.util.HashSet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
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
    private static int BG = 0xFF141014;
    private static int NAV = 0xFF21171C;
    private static int CARD = 0xFF291E25;
    private static final int HOVER = 0xFF382630;
    private static final int ACTIVE = 0xFF57212D;
    private static final Map<String, List<String>> CATEGORIES = new LinkedHashMap<>();
    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    private static final Set<String> AVAILABLE = Set.of("FPS Counter", "CPS Counter", "Coordinates", "Armor HUD", "Keystrokes", "Sprint HUD", "Toggle Sprint", "Brightness", "Server Info", "Session HUD", "KillAura", "AutoClicker", "AimAssist", "Crystal Aura", "Chest Locator", "Spawner Locator", "Ore Locator", "Base Finder", "Chunk Notes", "Sus Chunk", "Mob Locator", "Default Red", "Dark Red", "Reach", "Velocity", "Anchor Trigger", "Player Markers", "Tracers", "Spectator Cam");
    private static final Set<String> HUD_PREFS = Set.of("FPS Counter", "CPS Counter", "Coordinates", "Armor HUD", "Keystrokes", "Sprint HUD", "Server Info", "Session HUD");
    private static volatile boolean reachRequested, velocityRequested, cameraRequested;
    private static final Set<String> HOST_ONLY = Set.of("Reach", "Velocity", "Spectator Cam");
    private static volatile java.util.UUID hostId;
    private static final Identifier REACH_ID = Identifier.fromNamespaceAndPath("bobikuv_client", "reach");
    private static final Identifier VELOCITY_ID = Identifier.fromNamespaceAndPath("bobikuv_client", "velocity");
    private static ServerPlayer cameraPlayer;
    private static ServerLevel cameraLevel;
    private static GameType cameraMode;
    private static double cameraX, cameraY, cameraZ;
    private static float cameraYaw, cameraPitch;
    private static int anchorCooldown;
    private static final Set<String> SOLO_ONLY = Set.of("KillAura", "AutoClicker", "AimAssist", "Crystal Aura", "Chest Locator", "Spawner Locator", "Ore Locator", "Base Finder", "Sus Chunk", "Mob Locator", "Reach", "Velocity", "Anchor Trigger", "Spectator Cam");
    private static final Set<Long> visited = new HashSet<>();
    private static Object lastWorld;
    private static int scanTicks, attackTicks, chests, spawners, ores;
    private static String chestPos = "-", spawnerPos = "-", orePos = "-", mobInfo = "-";
    private static boolean hudRegistered, lastLeft, lastRight;
    private static final ArrayDeque<Long> leftClicks = new ArrayDeque<>(), rightClicks = new ArrayDeque<>();
    private static Boolean oldSprint;
    private static Double oldGamma;
    static {
        CATEGORIES.put("PvP", List.of("KillAura", "AutoClicker", "AimAssist", "Reach", "Velocity", "Crystal Aura", "Anchor Trigger"));
        CATEGORIES.put("Donut", List.of("Session HUD", "Player Markers", "Server Info"));
        CATEGORIES.put("Base Finding", List.of("Base Finder", "Chunk Notes", "Sus Chunk", "Chest Locator", "Spawner Locator"));
        CATEGORIES.put("Render", List.of("Mob Locator", "Tracers", "Brightness", "Ore Locator", "Spectator Cam"));
        CATEGORIES.put("Movement", List.of("Toggle Sprint", "Keystrokes", "Sprint HUD"));
        CATEGORIES.put("Utility", List.of("CPS Counter", "FPS Counter", "Coordinates", "Armor HUD"));
        CATEGORIES.put("Configs", List.of("Default Red", "Dark Red"));
        CATEGORIES.put("Favorites", List.of());
        for (List<String> names : CATEGORIES.values()) {
            for (String name : names) PROFILES.put(name, new Profile());
        }
        PROFILES.get("Default Red").preview=true;
    }

    private static final class Profile {
        boolean preview;
        boolean highlight = true;
        boolean showStatus = true;
        boolean compact;
        boolean favorite;
        int key = GLFW.GLFW_KEY_UNKNOWN;
        boolean keyDown;
    }

    private String selected = "Utility";
    private String settings;
    private String bindingModule;
    private String query = "";
    private int page, navStep;
    private EditBox searchBox;
    private int x, y, w, h, nav, rx, rw, top, step;

    public BobikScreen() {
        super(Component.literal("Bobíkův Client V8 — Gift Edition"));
        if (!hudRegistered) {
            loadPreferences();
            HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bobikuv_client", "hud"), (g, tick) -> renderHud(g));
            ClientTickEvents.END_CLIENT_TICK.register(BobikScreen::tickModules);
            ServerTickEvents.END_SERVER_TICK.register(BobikScreen::serverModules);
            ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (server instanceof IntegratedServer) restoreCamera(); });
            hudRegistered = true;
        }
    }

    private static boolean enabled(String name) { return PROFILES.get(name).preview; }

    private static Path preferencesPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("bobikuv-client.properties");
    }
    private static boolean supportedKey(int key) {
        return (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z)
            || (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)
            || (key >= GLFW.GLFW_KEY_F6 && key <= GLFW.GLFW_KEY_F10);
    }
    private static String keyLabel(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "None";
        if (key >= GLFW.GLFW_KEY_F6 && key <= GLFW.GLFW_KEY_F10) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        return supportedKey(key) ? Character.toString((char)key) : "None";
    }
    private static void applyTheme(boolean dark) {
        BG = dark ? 0xFF0D0A0D : 0xFF141014;
        NAV = dark ? 0xFF1B1016 : 0xFF21171C;
        CARD = dark ? 0xFF22121A : 0xFF291E25;
        PROFILES.get("Dark Red").preview = dark;
        PROFILES.get("Default Red").preview = !dark;
    }
    private static void loadPreferences() {
        Path path = preferencesPath();
        if (!Files.isRegularFile(path)) return;
        Properties props = new Properties();
        try (var in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Bobikuv Client: preferences could not be loaded: " + e.getMessage());
            return;
        }
        applyTheme(Boolean.parseBoolean(props.getProperty("dark", "false")));
        Set<Integer> used = new HashSet<>();
        for (var entry : PROFILES.entrySet()) {
            String name = entry.getKey(); Profile p = entry.getValue();
            p.favorite = Boolean.parseBoolean(props.getProperty(name + ".favorite", "false"));
            p.highlight = Boolean.parseBoolean(props.getProperty(name + ".highlight", "true"));
            p.showStatus = Boolean.parseBoolean(props.getProperty(name + ".status", "true"));
            p.compact = Boolean.parseBoolean(props.getProperty(name + ".compact", "false"));
            if (HUD_PREFS.contains(name)) {
                p.preview = Boolean.parseBoolean(props.getProperty(name + ".enabled", "false"));
                try {
                    int key = Integer.parseInt(props.getProperty(name + ".key", "-1"));
                    if (supportedKey(key) && used.add(key)) p.key = key;
                } catch (NumberFormatException ignored) { }
            }
        }
    }
    private static void savePreferences() {
        Properties props = new Properties();
        props.setProperty("dark", Boolean.toString(enabled("Dark Red")));
        for (var entry : PROFILES.entrySet()) {
            String name = entry.getKey(); Profile p = entry.getValue();
            props.setProperty(name + ".favorite", Boolean.toString(p.favorite));
            props.setProperty(name + ".highlight", Boolean.toString(p.highlight));
            props.setProperty(name + ".status", Boolean.toString(p.showStatus));
            props.setProperty(name + ".compact", Boolean.toString(p.compact));
            if (HUD_PREFS.contains(name)) {
                props.setProperty(name + ".enabled", Boolean.toString(p.preview));
                props.setProperty(name + ".key", Integer.toString(p.key));
            }
        }
        try {
            Path path = preferencesPath();
            Files.createDirectories(path.getParent());
            try (var out = Files.newOutputStream(path)) { props.store(out, "Bobikuv Client V8 preferences"); }
        } catch (IOException e) {
            System.err.println("Bobikuv Client: preferences could not be saved: " + e.getMessage());
        }
    }
    private static void tickHudKeys(Minecraft mc) {
        if (mc.getWindow() == null) return;
        for (String name : HUD_PREFS) {
            Profile p = PROFILES.get(name);
            boolean down = supportedKey(p.key) && GLFW.glfwGetKey(mc.getWindow().handle(), p.key) == GLFW.GLFW_PRESS;
            if (down && !p.keyDown && mc.screen == null && mc.player != null && mc.level != null) setEnabled(name, !p.preview);
            p.keyDown = down;
        }
    }
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (bindingModule == null) return super.keyPressed(event);
        int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) { bindingModule = null; return true; }
        if (key != GLFW.GLFW_KEY_DELETE && !supportedKey(key)) return true;
        Profile chosen = PROFILES.get(bindingModule);
        if (key == GLFW.GLFW_KEY_DELETE) chosen.key = GLFW.GLFW_KEY_UNKNOWN;
        else {
            for (String name : HUD_PREFS) if (PROFILES.get(name).key == key) PROFILES.get(name).key = GLFW.GLFW_KEY_UNKNOWN;
            chosen.key = key;
        }
        chosen.keyDown = true;
        bindingModule = null;
        savePreferences();
        return true;
    }

    private static void setEnabled(String name, boolean value) {
        if (!AVAILABLE.contains(name)) return;
        Profile p = PROFILES.get(name);
        if (p.preview == value) return;
        if (value && !canUse(name, Minecraft.getInstance())) return;
        Minecraft mc = Minecraft.getInstance();
        if (name.equals("Toggle Sprint")) {
            if (value) {
                oldSprint = mc.options.toggleSprint().get();
                mc.options.toggleSprint().set(true);
            } else if (oldSprint != null) {
                mc.options.toggleSprint().set(oldSprint);
                oldSprint = null;
            }
        }
        if (name.equals("Brightness")) {
            if (value) {
                oldGamma = mc.options.gamma().get();
                mc.options.gamma().set(1.0);
            } else if (oldGamma != null) {
                mc.options.gamma().set(oldGamma);
                oldGamma = null;
            }
        }
        if (name.equals("Dark Red") || name.equals("Default Red")) {
            boolean dark = name.equals("Dark Red") && value;
            applyTheme(dark);
            savePreferences();
            return;
        }
        if (name.equals("Reach")) reachRequested = value;
        if (name.equals("Velocity")) velocityRequested = value;
        if (name.equals("Spectator Cam")) cameraRequested = value;
        p.preview = value;
        if (HUD_PREFS.contains(name)) savePreferences();
    }

    private static void attribute(AttributeInstance attribute, Identifier id, double amount, boolean on) {
        if (attribute == null) return;
        if (on && !attribute.hasModifier(id)) attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        if (!on && attribute.hasModifier(id)) attribute.removeModifier(id);
    }
    private static void restoreCamera() {
        if (cameraPlayer == null) return;
        cameraPlayer.teleportTo(cameraLevel, cameraX, cameraY, cameraZ, Set.of(), cameraYaw, cameraPitch, false);
        cameraPlayer.setGameMode(cameraMode);
        cameraPlayer = null; cameraLevel = null; cameraMode = null;
    }
    private static void serverModules(MinecraftServer server) {
        if (!(server instanceof IntegratedServer)) return;
        java.util.UUID owner = hostId;
        ServerPlayer host = owner == null ? null : server.getPlayerList().getPlayer(owner);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean isHost = p == host;
            attribute(p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), REACH_ID, 1.5, isHost && reachRequested);
            attribute(p.getAttribute(Attributes.KNOCKBACK_RESISTANCE), VELOCITY_ID, 1.0, isHost && velocityRequested);
        }
        if ((!cameraRequested || cameraPlayer != host) && cameraPlayer != null) restoreCamera();
        if (cameraRequested && cameraPlayer == null && host != null) {
            ServerPlayer p = host;
            cameraPlayer=p; cameraMode=p.gameMode(); cameraLevel=p.level();
            cameraX=p.getX(); cameraY=p.getY(); cameraZ=p.getZ(); cameraYaw=p.getYRot(); cameraPitch=p.getXRot();
            p.setGameMode(GameType.SPECTATOR);
        }
    }
    private static boolean solo(Minecraft mc) { return mc.getSingleplayerServer() != null; }
    // 2b2t permits client modifications; its server protections still apply.
    private static boolean is2b2t(Minecraft mc) {
        var server = mc.getCurrentServer();
        if (server == null || server.ip == null) return false;
        String address = server.ip.trim().toLowerCase(Locale.ROOT);
        return address.equals("2b2t.org") || address.equals("2b2t.org:25565");
    }
    private static boolean trainingAllowed(Minecraft mc) {
        return solo(mc) || (mc.player != null && mc.level != null &&
            (mc.player.permissions().hasPermission(Permissions.COMMANDS_OWNER) || is2b2t(mc)));
    }
    private static boolean canUse(String name, Minecraft mc) {
        if (HOST_ONLY.contains(name)) return solo(mc);
        return !SOLO_ONLY.contains(name) || trainingAllowed(mc);
    }
    private static String xyz(BlockPos p) { return p.getX() + " " + p.getY() + " " + p.getZ(); }
    private static void tickModules(Minecraft mc) {
        tickHudKeys(mc);
        if (mc.level != lastWorld) { lastWorld = mc.level; visited.clear(); scanTicks = 0; attackTicks = 0; chestPos = spawnerPos = orePos = mobInfo = "-"; chests = spawners = ores = 0; }
        if (mc.level == null || mc.player == null) { hostId=null; reachRequested=false; velocityRequested=false; cameraRequested=false; for (String name : SOLO_ONLY) PROFILES.get(name).preview=false; return; }
        if (enabled("Chunk Notes")) { int cx=mc.player.blockPosition().getX()>>4, cz=mc.player.blockPosition().getZ()>>4; visited.add(((long)cx<<32)^(cz&0xFFFFFFFFL)); }
        if (!trainingAllowed(mc)) { hostId=null; reachRequested=false; velocityRequested=false; cameraRequested=false; for (String name : SOLO_ONLY) PROFILES.get(name).preview = false; return; }
        if (solo(mc)) hostId=mc.player.getUUID();
        else { hostId=null; reachRequested=false; velocityRequested=false; cameraRequested=false; for(String name:HOST_ONLY) PROFILES.get(name).preview=false; }
        if (mc.screen != null || mc.gameMode == null || mc.player.isSpectator()) return;
        if (anchorCooldown > 0) anchorCooldown--;
        if (enabled("Anchor Trigger") && anchorCooldown == 0 && mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit) {
            var state=mc.level.getBlockState(hit.getBlockPos());
            if (state.is(Blocks.RESPAWN_ANCHOR) && state.getValue(RespawnAnchorBlock.CHARGE)>0 && mc.level.dimension()!=net.minecraft.world.level.Level.NETHER) {
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit); anchorCooldown=10;
            }
        }
        Entity nearest=null, crystal=null; double best=9.0, crystalBest=9.0;
        if (enabled("KillAura") || enabled("AimAssist") || enabled("Crystal Aura") || enabled("Mob Locator")) {
            double locatorBest=1024.0; mobInfo="None nearby";
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!e.isAlive() || e==mc.player) continue;
                double d=mc.player.distanceToSqr(e);
                if (e instanceof Monster && d<locatorBest) { locatorBest=d; mobInfo=e.getName().getString()+" "+xyz(e.blockPosition()); }
                if (e instanceof Monster && d<=best && mc.player.hasLineOfSight(e)) { nearest=e; best=d; }
                if (e instanceof EndCrystal && d<=crystalBest && mc.player.hasLineOfSight(e)) { crystal=e; crystalBest=d; }
            }
        }
        if (enabled("AimAssist") && nearest!=null) {
            double dx=nearest.getX()-mc.player.getX(), dz=nearest.getZ()-mc.player.getZ(), dy=nearest.getY()+0.7-mc.player.getEyeY();
            float yaw=(float)(Math.toDegrees(Math.atan2(dz,dx))-90), pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
            float turn=net.minecraft.util.Mth.wrapDegrees(yaw-mc.player.getYRot());
            mc.player.setYRot(mc.player.getYRot()+Math.max(-8F,Math.min(8F,turn)));
            mc.player.setXRot(mc.player.getXRot()+Math.max(-5F,Math.min(5F,pitch-mc.player.getXRot())));
        }
        if (attackTicks>0) attackTicks--;
        if (attackTicks==0 && mc.player.getAttackStrengthScale(0.5F)>=0.9F) {
            Entity target=enabled("KillAura")?nearest:null;
            if (target==null && enabled("AutoClicker") && mc.options.keyAttack.isDown() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Monster) target=hit.getEntity();
            if (target==null && enabled("Crystal Aura")) target=crystal;
            if (target!=null) { mc.gameMode.attack(mc.player,target); mc.player.swing(InteractionHand.MAIN_HAND); attackTicks=5; }
        }
        if ((enabled("Chest Locator")||enabled("Spawner Locator")||enabled("Ore Locator")||enabled("Base Finder")||enabled("Sus Chunk")) && scanTicks++%20==0) {
            BlockPos center=mc.player.blockPosition(); int x=center.getX(),y=center.getY(),z=center.getZ();
            chests=spawners=ores=0; chestPos=spawnerPos=orePos="None within scan";
            long cd=Long.MAX_VALUE,sd=Long.MAX_VALUE,od=Long.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(x-12,y-8,z-12,x+12,y+8,z+12)) {
                var b=mc.level.getBlockState(p); long dx=p.getX()-x,dy=p.getY()-y,dz=p.getZ()-z,d=dx*dx+dy*dy+dz*dz;
                if (b.is(Blocks.CHEST)||b.is(Blocks.TRAPPED_CHEST)||b.is(Blocks.BARREL)) { chests++; if (d<cd) { cd=d;chestPos=xyz(p); } }
                if (b.is(Blocks.SPAWNER)) { spawners++; if (d<sd) { sd=d;spawnerPos=xyz(p); } }
                if (b.is(Blocks.DIAMOND_ORE)||b.is(Blocks.DEEPSLATE_DIAMOND_ORE)||b.is(Blocks.ANCIENT_DEBRIS)) { ores++; if (d<od) { od=d;orePos=xyz(p); } }
            }
        }
    }
    private static int hudLine(GuiGraphics g, Minecraft mc, int y, String line) {
        int w = mc.font.width(line) + 13;
        rounded(g, 6, y, w, 17, 5, 0xD921171C);
        rounded(g, 7, y + 3, 2, 11, 1, RED);
        g.drawString(mc.font, line, 13, y + 5, WHITE);
        return y + 19;
    }

    private static void key(GuiGraphics g, Minecraft mc, int x, int y, String name, boolean down) {
        rounded(g, x, y, 20, 18, 4, down ? RED : 0xD921171C);
        g.drawCenteredString(mc.font, name, x + 10, y + 5, WHITE);
    }

    private static void radarLine(GuiGraphics g,int x0,int y0,int x1,int y1,int color) {
        int dx=Math.abs(x1-x0), dy=Math.abs(y1-y0), sx=x0<x1?1:-1, sy=y0<y1?1:-1, err=dx-dy;
        while(true){ g.fill(x0,y0,x0+1,y0+1,color); if(x0==x1&&y0==y1)break; int e=err*2; if(e>-dy){err-=dy;x0+=sx;}if(e<dx){err+=dx;y0+=sy;} }
    }
    private static void radar(GuiGraphics g,Minecraft mc) {
        int cx=g.guiWidth()-47,cy=53; rounded(g,cx-41,cy-41,82,82,7,0xCC21171C);
        radarLine(g,cx,cy-39,cx,cy+39,0x555F4A55); radarLine(g,cx-39,cy,cx+39,cy,0x555F4A55);
        double angle=Math.toRadians(mc.player.getYRot()),sin=Math.sin(angle),cos=Math.cos(angle);
        int count=0;
        for(Entity e:mc.level.entitiesForRendering()) {
            if(e==mc.player||!e.isAlive()||(!(e instanceof Player)&&!(e instanceof Monster))||mc.player.distanceToSqr(e)>1024||!mc.player.hasLineOfSight(e))continue;
            double dx=e.getX()-mc.player.getX(),dz=e.getZ()-mc.player.getZ();
            int px=cx+(int)((dx*cos+dz*sin)*1.1),py=cy-(int)((dz*cos-dx*sin)*1.1);
            radarLine(g,cx,cy,px,py,e instanceof Player?RED:0xFFFFB766);g.fill(px-1,py-1,px+2,py+2,WHITE);
            if(++count>=24)break;
        }
        g.fill(cx-1,cy-1,cx+2,cy+2,WHITE);
    }
    private static void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            leftClicks.clear(); rightClicks.clear(); lastLeft = false; lastRight = false;
            return;
        }
        long now = System.nanoTime();
        long window = mc.getWindow().handle();
        boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (left && !lastLeft) leftClicks.addLast(now);
        if (right && !lastRight) rightClicks.addLast(now);
        lastLeft = left; lastRight = right;
        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() >= 1_000_000_000L) leftClicks.removeFirst();
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() >= 1_000_000_000L) rightClicks.removeFirst();
        int y = 6;
        if (enabled("Session HUD")) y = hudLine(g, mc, y, "Bobikuv V8 | bobo6321");
        if (enabled("FPS Counter")) y = hudLine(g, mc, y, "FPS: " + mc.getFps());
        if (enabled("CPS Counter")) y = hudLine(g, mc, y, "CPS: " + leftClicks.size() + " L / " + rightClicks.size() + " R");
        if (enabled("Coordinates")) y = hudLine(g, mc, y, String.format(Locale.ROOT, "XYZ: %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (enabled("Armor HUD")) y = hudLine(g, mc, y, "Armor: " + mc.player.getArmorValue());
        if (enabled("Sprint HUD")) y = hudLine(g, mc, y, mc.player.isSprinting() ? "Sprinting" : "Not sprinting");
        if (enabled("Server Info")) y = hudLine(g, mc, y, mc.getSingleplayerServer() != null ? (mc.getSingleplayerServer().isPublished() ? "LAN host" : "Singleplayer") : (mc.getCurrentServer() == null ? "Multiplayer" : "Server: " + mc.getCurrentServer().name));
        if (enabled("Chunk Notes")) y=hudLine(g,mc,y,"Visited chunks: "+visited.size());
        if (trainingAllowed(mc)) {
            if (enabled("Chest Locator")) y=hudLine(g,mc,y,"Storage: "+chestPos);
            if (enabled("Spawner Locator")) y=hudLine(g,mc,y,"Spawner: "+spawnerPos);
            if (enabled("Ore Locator")) y=hudLine(g,mc,y,"Diamond/debris: "+orePos);
            if (enabled("Base Finder")) y=hudLine(g,mc,y,"Storage markers: "+chests+" | "+chestPos);
            if (enabled("Sus Chunk")) y=hudLine(g,mc,y,"Nearby storage density: "+chests);
            if (enabled("Mob Locator")) y=hudLine(g,mc,y,"Mob: "+mobInfo);
        }
        if (enabled("Player Markers")) {
            int shown=0;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof Player && e!=mc.player && e.isAlive() && !e.isInvisible() && mc.player.distanceToSqr(e)<=1024 && mc.player.hasLineOfSight(e)) {
                    y=hudLine(g,mc,y,e.getName().getString()+" | "+(int)Math.sqrt(mc.player.distanceToSqr(e))+"m"); if(++shown==3)break;
                }
            }
            if(shown==0)y=hudLine(g,mc,y,"No visible players nearby");
        }
        if (enabled("Tracers")) radar(g,mc);
        if (solo(mc) && enabled("Spectator Cam")) y=hudLine(g,mc,y,"Spectator cam - turn off to return");
        if (enabled("Keystrokes")) {
            key(g, mc, 28, y, "W", mc.options.keyUp.isDown());
            key(g, mc, 6, y + 20, "A", mc.options.keyLeft.isDown());
            key(g, mc, 28, y + 20, "S", mc.options.keyDown.isDown());
            key(g, mc, 50, y + 20, "D", mc.options.keyRight.isDown());
        }
    }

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
        label(g, "For bobo6321", x + 17, y + h - 22, nav - 14, MUTED);
        rounded(g, x + w - 29, y + 11, 17, 17, 6, hit(mx, my, x + w - 29, y + 11, 17, 17) ? ACTIVE : CARD);
        g.drawString(font, "X", x + w - 24, y + 15, WHITE);
        label(g, "V8 · Gift Edition", rx, y + 16, rw - 25, RED);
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
        if (total <= 7) { label(g, "Click: toggle | ... settings | * favorite", rx, y + h - 15, rw, MUTED); return; }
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
            if (!canUse(name, Minecraft.getInstance())) label(g, HOST_ONLY.contains(name) ? "Host" : "Auth", switchX, cy + (rh - 9) / 2, 25, MUTED);
            else if (!AVAILABLE.contains(name)) label(g, "N/A", switchX, cy + (rh - 9) / 2, 25, MUTED);
            else rounded(g, switchX, cy + (rh - 10) / 2, 23, 10, 5, p.preview ? RED : 0xFF61515A);
            if (AVAILABLE.contains(name) && canUse(name, Minecraft.getInstance())) rounded(g, switchX + (p.preview ? 14 : 2), cy + (rh - 8) / 2, 7, 7, 4, WHITE);
            rounded(g, rx + rw - 20, cy + 2, 17, rh - 4, 4, hit(mx, my, rx + rw - 20, cy, 20, rh) ? ACTIVE : 0xFF382833);
            g.drawString(font, "...", rx + rw - 16, cy + (rh - 9) / 2, MUTED);
            if (AVAILABLE.contains(name) && p.showStatus && rw >= 260) label(g, p.preview ? "ON" : "OFF", starX - 28, cy + (rh - 9) / 2, 26, MUTED);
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
        settingRow(g, "Module state", AVAILABLE.contains(settings) ? (p.preview ? "ON" : "OFF") : "Unavailable", top, mx, my);
        settingRow(g, "Red highlight", p.highlight ? "ON" : "OFF", top + step, mx, my);
        settingRow(g, "State label", p.showStatus ? "ON" : "OFF", top + step * 2, mx, my);
        settingRow(g, "Card style", p.compact ? "Compact" : "Icon", top + step * 3, mx, my);
        settingRow(g, "Reset appearance", "Reset", top + step * 4, mx, my);
        if (HUD_PREFS.contains(settings)) settingRow(g, "HUD keybind", settings.equals(bindingModule) ? "Press key" : keyLabel(p.key), top + step * 5, mx, my);
        if (settings.equals(bindingModule)) { label(g, "A-Z, 0-9, F6-F10 | Del clears | Esc cancels", rx, y + h - 15, rw, MUTED); return; }
        label(g, HOST_ONLY.contains(settings) ? "Own world / LAN host only" : SOLO_ONLY.contains(settings) ? "Own world, server owner, or 2b2t" : AVAILABLE.contains(settings) ? "Changes apply immediately" : "Not implemented in this build", rx, y + h - 15, rw, MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (small()) return false;
        double mx = event.x(), my = event.y();
        int button = event.button();
        if (button == 0) bindingModule = null;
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
            for (int row = 0; row < (HUD_PREFS.contains(settings) ? 6 : 5); row++) {
                if (!hit(mx, my, rx, top + row * step, rw, step - 3)) continue;
                switch (row) {
                    case 0 -> setEnabled(settings, !p.preview);
                    case 1 -> p.highlight = !p.highlight;
                    case 2 -> p.showStatus = !p.showStatus;
                    case 3 -> p.compact = !p.compact;
                    case 4 -> { p.highlight = true; p.showStatus = true; p.compact = false; }
                    case 5 -> bindingModule = settings;
                }
                if (row >= 1 && row <= 4) savePreferences();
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
                    if (mx >= rx + rw - 66 && mx < rx + rw - 48) { p.favorite = !p.favorite; savePreferences(); }
                    else setEnabled(name, !p.preview);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
