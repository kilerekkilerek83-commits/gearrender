package pl.kaczka.gearrender;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.*;

@Mod(modid = "gearrender", name = "Gear Render Kaczka", version = "1.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12,1.13)")
public class GearRenderMod {

    // --- ustawienia ---
    public static boolean autoTp = false;
    public static boolean showAll = false;      // opcja "Wszyscy"
    public static int radius = 2000;             // min. odleglosc od (0,0) = "wyszedl ze spawnu"
    public static final Set<String> blocked = new LinkedHashSet<String>();

    private static final Map<String, Long> recent = new HashMap<String, Long>();
    private static KeyBinding openKey;
    private static File cfgFile;
    private int tick = 0;

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        openKey = new KeyBinding("Otworz Gear Render", Keyboard.KEY_P, "Gear Render Kaczka");
        ClientRegistry.registerKeyBinding(openKey);
        cfgFile = new File(Minecraft.getMinecraft().mcDataDir, "config/gearrender.properties");
        load();
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Czy gracz jest "po RTP" (albo wszyscy, jesli wlaczone). */
    public static boolean passes(EntityPlayer p) {
        Minecraft mc = Minecraft.getMinecraft();
        if (p == mc.player) return false;
        if (showAll) return true;
        return Math.sqrt(p.posX * p.posX + p.posZ * p.posZ) >= radius;
    }

    public static List<EntityPlayer> visiblePlayers() {
        List<EntityPlayer> out = new ArrayList<EntityPlayer>();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) return out;
        for (EntityPlayer p : mc.world.playerEntities) {
            if (passes(p) && !blocked.contains(p.getName().toLowerCase())) out.add(p);
        }
        return out;
    }

    public static void tpa(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) mc.player.sendChatMessage("/tpa " + name);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (openKey.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new GearGui());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !autoTp) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) return;
        if (++tick < 200) return;               // co ok. 10 sekund
        tick = 0;
        long now = System.currentTimeMillis();
        for (EntityPlayer p : visiblePlayers()) {
            Long last = recent.get(p.getName());
            if (last == null || now - last > 60000) {   // ten sam gracz max raz na minute
                recent.put(p.getName(), now);
                tpa(p.getName());
                return;
            }
        }
    }

    // --- zapis / odczyt ---
    public static void save() {
        try {
            Properties pr = new Properties();
            pr.setProperty("autoTp", String.valueOf(autoTp));
            pr.setProperty("showAll", String.valueOf(showAll));
            pr.setProperty("radius", String.valueOf(radius));
            StringBuilder sb = new StringBuilder();
            for (String s : blocked) sb.append(s).append(",");
            pr.setProperty("blocked", sb.toString());
            cfgFile.getParentFile().mkdirs();
            FileOutputStream o = new FileOutputStream(cfgFile);
            pr.store(o, "Gear Render Kaczka");
            o.close();
        } catch (Exception ignored) {}
    }

    private static void load() {
        try {
            if (!cfgFile.exists()) return;
            Properties pr = new Properties();
            FileInputStream i = new FileInputStream(cfgFile);
            pr.load(i);
            i.close();
            autoTp = Boolean.parseBoolean(pr.getProperty("autoTp", "false"));
            showAll = Boolean.parseBoolean(pr.getProperty("showAll", "false"));
            radius = Integer.parseInt(pr.getProperty("radius", "2000"));
            for (String s : pr.getProperty("blocked", "").split(","))
                if (!s.trim().isEmpty()) blocked.add(s.trim().toLowerCase());
        } catch (Exception ignored) {}
    }
}
