package com.amensjobs.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.amensjobs.network.BuyItemPacket;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.shop.ShopItem;
import com.amensjobs.shop.ShopRegistry;

public class GuiShop extends GuiScreen {

    private static final int ROW_HEIGHT = 28;
    private static final int VISIBLE_ROWS = 8;

    private static final int GUI_WIDTH = 360;
    private static final int LIST_WIDTH = 340;
    private static final int TAB_HEIGHT = 20;

    /** Кнопки вкладок используют этот диапазон id - выше любого разумного числа товаров в магазине. */
    private static final int TAB_BUTTON_BASE = 95000;
    private static final int CLOSE_BUTTON_ID = 90001;

    private int guiX;
    private int guiY;
    private int guiHeight;

    private int scroll;
    private int maxScroll;

    private List<String> categories = new ArrayList<String>();
    private int currentCategoryIndex;

    /** Глобальные индексы (см. {@link ShopRegistry#getByIndex}) товаров текущей вкладки. */
    private List<Integer> visibleIndices = new ArrayList<Integer>();

    public GuiShop() {}

    @Override
    public void initGui() {
        categories = ShopRegistry.getCategories();
        if (currentCategoryIndex >= categories.size()) {
            currentCategoryIndex = 0;
        }

        refreshCategory();
    }

    /** Пересобирает список товаров текущей вкладки и сбрасывает прокрутку - вызывается при смене вкладки. */
    private void refreshCategory() {
        guiHeight = 60 + TAB_HEIGHT + 6 + VISIBLE_ROWS * ROW_HEIGHT + 16;
        guiX = (this.width - GUI_WIDTH) / 2;
        guiY = (this.height - guiHeight) / 2;

        if (!categories.isEmpty()) {
            String category = categories.get(currentCategoryIndex);
            visibleIndices = ShopRegistry.getIndicesByCategory(category);
        } else {
            visibleIndices = new ArrayList<Integer>();
        }

        scroll = 0;
        maxScroll = Math.max(0, visibleIndices.size() - VISIBLE_ROWS);

        rebuildButtons();
    }

    private void rebuildButtons() {
        this.buttonList.clear();

        // ===== Вкладки категорий =====
        int tabX = guiX + 10;
        int tabY = guiY + 34;
        for (int i = 0; i < categories.size(); i++) {
            String label = categories.get(i);
            int tabW = Math.max(50, this.fontRendererObj.getStringWidth(label) + 14);
            GuiButton tabButton = new GuiButton(TAB_BUTTON_BASE + i, tabX, tabY, tabW, TAB_HEIGHT, label);
            this.buttonList.add(tabButton);
            tabX += tabW + 4;
        }

        // ===== Строки товаров текущей вкладки =====
        int rows = Math.min(VISIBLE_ROWS, visibleIndices.size() - scroll);

        int rowX = guiX + 10;
        int rowY = guiY + 40 + TAB_HEIGHT + 6;

        for (int i = 0; i < rows; i++) {
            int globalIndex = visibleIndices.get(scroll + i);
            int y = rowY + i * ROW_HEIGHT;

            int btnY = y + 4;
            int btnW = 38;
            int btnH = 20;
            int rightX = rowX + LIST_WIDTH - btnW - 6;

            this.buttonList.add(new GuiButton(2000 + globalIndex, rightX, btnY, btnW, btnH, "x64"));
            this.buttonList.add(new GuiButton(1000 + globalIndex, rightX - btnW - 4, btnY, btnW, btnH, "x16"));
            this.buttonList.add(new GuiButton(globalIndex, rightX - (btnW + 4) * 2, btnY, btnW, btnH, "x1"));
        }

        this.buttonList.add(
            new GuiButton(
                CLOSE_BUTTON_ID,
                guiX + GUI_WIDTH - 80,
                guiY + guiHeight - 26,
                70,
                20,
                StatCollector.translateToLocal("gui.amensjobs.shop.close")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == CLOSE_BUTTON_ID) {
            this.mc.displayGuiScreen(null);
            return;
        }

        if (button.id >= TAB_BUTTON_BASE) {
            int tabIndex = button.id - TAB_BUTTON_BASE;
            if (tabIndex != currentCategoryIndex && tabIndex < categories.size()) {
                currentCategoryIndex = tabIndex;
                refreshCategory();
            }
            return;
        }

        int amount;
        int itemIndex;
        if (button.id >= 2000) {
            amount = 64;
            itemIndex = button.id - 2000;
        } else if (button.id >= 1000) {
            amount = 16;
            itemIndex = button.id - 1000;
        } else {
            amount = 1;
            itemIndex = button.id;
        }

        NetworkHandler.INSTANCE.sendToServer(new BuyItemPacket(itemIndex, amount));
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            if (dWheel > 0) {
                scroll--;
            } else {
                scroll++;
            }
            if (scroll < 0) {
                scroll = 0;
            }
            if (scroll > maxScroll) {
                scroll = maxScroll;
            }
            rebuildButtons();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawPanel(guiX, guiY, GUI_WIDTH, guiHeight);

        FontRenderer fr = this.fontRendererObj;

        String title = StatCollector.translateToLocal("gui.amensjobs.shop.title");
        fr.drawStringWithShadow(title, guiX + 12, guiY + 12, 0xFFFFFF);

        int cubics = getPlayerCubics();
        String balance = StatCollector.translateToLocalFormatted("gui.amensjobs.shop.balance", cubics);
        int bw = fr.getStringWidth(balance);
        fr.drawStringWithShadow(balance, guiX + GUI_WIDTH - bw - 12, guiY + 12, 0xFFFFFF);

        // Подсветка активной вкладки - рисуем под кнопками категорий, которые сами себя не подсвечивают
        int tabX = guiX + 10;
        int tabY = guiY + 34;
        for (int i = 0; i < categories.size(); i++) {
            int tabW = Math.max(50, fr.getStringWidth(categories.get(i)) + 14);
            if (i == currentCategoryIndex) {
                drawRect(tabX - 1, tabY - 1, tabX + tabW + 1, tabY + TAB_HEIGHT + 2, 0xFFB68A4E);
            }
            tabX += tabW + 4;
        }

        int total = visibleIndices.size();
        int rows = Math.min(VISIBLE_ROWS, total - scroll);

        int rowX = guiX + 10;
        int rowY = guiY + 40 + TAB_HEIGHT + 6;

        for (int i = 0; i < rows; i++) {
            int globalIndex = visibleIndices.get(scroll + i);
            int y = rowY + i * ROW_HEIGHT;

            drawRect(rowX, y, rowX + LIST_WIDTH, y + ROW_HEIGHT - 2, 0xFF22222A);
            drawRect(rowX, y, rowX + LIST_WIDTH, y + 1, 0xFF3A3A48);
            drawRect(rowX, y + ROW_HEIGHT - 3, rowX + LIST_WIDTH, y + ROW_HEIGHT - 2, 0xFF12121A);

            ShopItem item = ShopRegistry.getByIndex(globalIndex);
            if (item == null) {
                continue;
            }
            ItemStack stack = item.getStack();

            String priceText = StatCollector.translateToLocalFormatted("gui.amensjobs.shop.price", item.getPrice());

            if (stack != null) {
                drawItemStack(stack, rowX + 6, y + 4);
                String name = stack.getDisplayName();
                fr.drawStringWithShadow("§f" + name, rowX + 30, y + 4, 0xFFFFFF);
                fr.drawStringWithShadow(priceText, rowX + 30, y + 14, 0xAAAAAA);
            } else {
                fr.drawStringWithShadow(
                    StatCollector.translateToLocalFormatted("gui.amensjobs.shop.unavailable", item.getRawId()),
                    rowX + 6,
                    y + 4,
                    0xFF5555);
                fr.drawStringWithShadow(priceText, rowX + 6, y + 14, 0xAAAAAA);
            }
        }

        if (maxScroll > 0) {
            int sbX = guiX + GUI_WIDTH - 6;
            int sbY = rowY;
            int sbH = VISIBLE_ROWS * ROW_HEIGHT;
            drawRect(sbX, sbY, sbX + 2, sbY + sbH, 0xFF111118);

            int thumbH = Math.max(10, sbH * VISIBLE_ROWS / Math.max(1, total));
            int thumbY = sbY + (sbH - thumbH) * scroll / Math.max(1, maxScroll);
            drawRect(sbX, thumbY, sbX + 2, thumbY + thumbH, 0xFFB68A4E);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private int getPlayerCubics() {
        return ClientCubicsCache.getTotalCubics();
    }

    private void drawItemStack(ItemStack stack, int x, int y) {
        GL11.glPushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        RenderItem ri = new RenderItem();
        ri.zLevel = 200.0F;
        ri.renderItemAndEffectIntoGUI(this.fontRendererObj, this.mc.getTextureManager(), stack, x, y);
        ri.renderItemOverlayIntoGUI(this.fontRendererObj, this.mc.getTextureManager(), stack, x, y);
        ri.zLevel = 0.0F;
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
    }

    private void drawPanel(int x, int y, int w, int h) {
        int bg = 0xF01A1A1F;
        int border = 0xFF6A4A28;
        int borderLight = 0xFFB68A4E;

        drawRect(x, y, x + w, y + h, bg);
        drawRect(x, y, x + w, y + 1, borderLight);
        drawRect(x, y + h - 1, x + w, y + h, border);
        drawRect(x, y, x + 1, y + h, borderLight);
        drawRect(x + w - 1, y, x + w, y + h, border);
        drawRect(x + 2, y + 2, x + w - 2, y + 3, 0xFF2A2A30);
        drawRect(x + 2, y + h - 3, x + w - 2, y + h - 2, 0xFF2A2A30);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
