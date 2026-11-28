package pl.kaczka.gearrender;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GearGui extends GuiScreen {

    private static final int PER_PAGE = 5;
    private static final int ROW_H = 30;

    private int tab = 1;   // 0 = Ustawienia, 1 = Gracze, 2 = Zablokowani
    private int page = 0;
    private List<EntityPlayer> shown = new ArrayList<EntityPlayer>();
    private List<String> blockedList = new ArrayList<String>();

    @Override
    public void initGui() {
        buttonList.clear();
        int cx = width / 2;
        buttonList.add(new GuiButton(0, cx - 155, 30, 100, 20, "Ustawienia"));
        buttonList.add(new GuiButton(1, cx - 50, 30, 100, 20, "Gracze"));
        buttonList.add(new GuiButton(2, cx + 55, 30, 100, 20, "Zablokowani"));
        buttonList.add(new GuiButton(3, 5, height - 25, 110, 20, "Auto TP: " + (GearRenderMod.autoTp ? "§aON" : "§cOFF")));

        int top = 65;
        if (tab == 1) {
            shown = GearRenderMod.visiblePlayers();
            clampPage(shown.size());
            int start = page * PER_PAGE;
            for (int i = 0; i < PER_PAGE && start + i < shown.size(); i++) {
                int y = top + i * ROW_H;
                buttonList.add(new GuiButton(100 + i, cx + 60, y, 75, 20, "Teleportuj"));
                buttonList.add(new GuiButton(200 + i, cx + 138, y, 60, 20, "Zablokuj"));
            }
            addPager(shown.size());
        } else if (tab == 2) {
            blockedList = new ArrayList<String>(GearRenderMod.blocked);
            clampPage(blockedList.size());
            int start = page * PER_PAGE;
            for (int i = 0; i < PER_PAGE && start + i < blockedList.size(); i++) {
                buttonList.add(new GuiButton(300 + i, cx + 60, top + i * ROW_H, 75, 20, "Odblokuj"));
            }
            addPager(blockedList.size());
        } else {
            buttonList.add(new GuiButton(10, cx - 100, top, 200, 20, "Wszyscy: " + (GearRenderMod.showAll ? "§aON" : "§cOFF")));
            buttonList.add(new GuiButton(30, cx - 100, top + 28, 32, 20, "-10k"));
            buttonList.add(new GuiButton(31, cx - 66, top + 28, 32, 20, "-1k"));
            buttonList.add(new GuiButton(32, cx - 32, top + 28, 32, 20, "-100"));
            buttonList.add(new GuiButton(33, cx + 0, top + 28, 32, 20, "+100"));
            buttonList.add(new GuiButton(34, cx + 34, top + 28, 32, 20, "+1k"));
            buttonList.add(new GuiButton(35, cx + 68, top + 28, 32, 20, "+10k"));
            buttonList.add(new GuiButton(13, cx - 100, top + 80, 200, 20, "Auto TP: " + (GearRenderMod.autoTp ? "§aON" : "§cOFF")));
        }
    }

    private void addPager(int total) {
        int cx = width / 2;
        buttonList.add(new GuiButton(20, cx - 60, height - 25, 50, 20, "<"));
        buttonList.add(new GuiButton(21, cx + 10, height - 25, 50, 20, ">"));
    }

    private void clampPage(int total) {
        int maxPage = Math.max(0, (total - 1) / PER_PAGE);
        if (page > maxPage) page = maxPage;
        if (page < 0) page = 0;
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        int id = b.id;
        if (id <= 2) { tab = id; page = 0; }
        else if (id == 3 || id == 13) { GearRenderMod.autoTp = !GearRenderMod.autoTp; }
        else if (id == 10) { GearRenderMod.showAll = !GearRenderMod.showAll; }
        else if (id >= 30 && id <= 35) {
            int[] d = {-10000, -1000, -100, 100, 1000, 10000};
            GearRenderMod.radius = Math.max(0, Math.min(220000, GearRenderMod.radius + d[id - 30]));
        }
        else if (id == 20) { page--; }
        else if (id == 21) { page++; }
        else if (id >= 100 && id < 200) {
            int idx = page * PER_PAGE + (id - 100);
            if (idx < shown.size()) GearRenderMod.tpa(shown.get(idx).getName());
        } else if (id >= 200 && id < 300) {
            int idx = page * PER_PAGE + (id - 200);
            if (idx < shown.size()) GearRenderMod.blocked.add(shown.get(idx).getName().toLowerCase());
        } else if (id >= 300 && id < 400) {
            int idx = page * PER_PAGE + (id - 300);
            if (idx < blockedList.size()) GearRenderMod.blocked.remove(blockedList.get(idx));
        }
        GearRenderMod.save();
        initGui();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "§a§lGEAR RENDER KACZKA", width / 2, 10, 0xFFFFFF);

        int cx = width / 2;
        int top = 65;
        if (tab == 1) {
            if (shown.isEmpty())
                drawCenteredString(fontRenderer, "Brak graczy w poblizu (po RTP)", cx, top + 20, 0xAAAAAA);
            int start = page * PER_PAGE;
            for (int i = 0; i < PER_PAGE && start + i < shown.size(); i++) {
                EntityPlayer p = shown.get(start + i);
                int y = top + i * ROW_H;
                int dist = (int) Math.sqrt(p.posX * p.posX + p.posZ * p.posZ);
                drawString(fontRenderer, p.getName(), cx - 200, y + 2, 0xFFFFFF);
                drawString(fontRenderer, dist + " bl. od spawnu", cx - 200, y + 12, 0x888888);
                drawGear(p, cx - 90, y + 2);
            }
        } else if (tab == 2) {
            if (blockedList.isEmpty())
                drawCenteredString(fontRenderer, "Nikt nie jest zablokowany", cx, top + 20, 0xAAAAAA);
            int start = page * PER_PAGE;
            for (int i = 0; i < PER_PAGE && start + i < blockedList.size(); i++) {
                drawString(fontRenderer, blockedList.get(start + i), cx - 100, top + i * ROW_H + 6, 0xFF5555);
            }
        } else {
            drawCenteredString(fontRenderer, "Promien od spawnu: " + GearRenderMod.radius + " bl.", cx, top + 58, 0xFFFFFF);
        }
        super.drawScreen(mx, my, pt);
    }

    private void drawGear(EntityPlayer p, int x, int y) {
        ItemStack[] items = new ItemStack[]{
                p.getHeldItemMainhand(), p.getHeldItemOffhand(),
                p.getItemStackFromSlot(EntityEquipmentSlot.HEAD),
                p.getItemStackFromSlot(EntityEquipmentSlot.CHEST),
                p.getItemStackFromSlot(EntityEquipmentSlot.LEGS),
                p.getItemStackFromSlot(EntityEquipmentSlot.FEET)
        };
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < items.length; i++) {
            ItemStack s = items[i];
            if (s == null || s.isEmpty()) continue;
            mc.getRenderItem().renderItemAndEffectIntoGUI(s, x + i * 20, y);
            mc.getRenderItem().renderItemOverlays(fontRenderer, s, x + i * 20, y);
        }
        RenderHelper.disableStandardItemLighting();
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
