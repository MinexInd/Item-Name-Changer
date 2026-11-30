package net.minex.customname.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minex.customname.core.CustomNameManager;
import net.minex.customname.matching.ItemFingerprint;
import net.minex.customname.storage.StorageManager;
import net.minex.customname.storage.StoredItem;

import java.util.ArrayList;
import java.util.List;

public class ItemEditorScreen extends Screen {

    private static final int MAX_PANEL_W = 400;
    private static final int SCREEN_MARGIN = 8;
    private static final int HEADER_H = 22;
    private static final int FOOTER_H = 32;
    private static final int PAD = 12;
    private static final int COL_SW = 16;
    private static final int COL_GAP = 2;
    private static final int MAX_LORE = 20;
    private static final int LORE_VISIBLE = 5;
    private static final int LORE_ROW_H = 24;
    private static final int SCROLL_STEP = 18;

    private static final Formatting[] COLORS = {
        Formatting.BLACK, Formatting.DARK_BLUE, Formatting.DARK_GREEN, Formatting.DARK_AQUA,
        Formatting.DARK_RED, Formatting.DARK_PURPLE, Formatting.GOLD, Formatting.GRAY,
        Formatting.DARK_GRAY, Formatting.BLUE, Formatting.GREEN, Formatting.AQUA,
        Formatting.RED, Formatting.LIGHT_PURPLE, Formatting.YELLOW, Formatting.WHITE
    };

    private final Screen parent;
    private final ItemStack itemStack;
    private final String fingerprint;
    private int panelX, panelY, panelW, panelH;
    private int bodyTop, bodyBottom, bodyViewH, bodyContentH;
    private int panelScroll = 0;
    private int maxPanelScroll = 0;
    private boolean draggingPanelScrollbar = false;
    private boolean dataLoaded = false;

    // Palette layout
    private int paletteCols = 8;
    private int paletteRows = 2;

    // Body widgets (rendered inside scissor)
    private final List<ButtonWidget> bodyButtons = new ArrayList<>();

    // Name
    private TextFieldWidget nameField;
    private Formatting nameColor = Formatting.WHITE;
    private boolean nameBold, nameItalic, nameUnderline, nameStrike;
    private String savedNameText = "";
    private ButtonWidget boldBtn, italicBtn, underlineBtn, strikeBtn;
    private int focusedTicks = 0;

    // Lore
    private final List<LoreLine> loreLines = new ArrayList<>();
    private int loreScroll = 0;
    private ButtonWidget addBtn;

    // Color
    private String colorTarget = "name";
    private int colorHover = -1;

    // Relative Y positions within scrollable body
    private int rNameLabel;
    private int rNameField;
    private int rNamePaletteLabel;
    private int rNamePalette;
    private int rLoreLabel;
    private int rLoreArea;
    private int loreAreaH;
    private int rLoreAreaEnd;
    private int rLorePaletteLabel;
    private int rLorePalette;
    private int rAddBtn;
    private int rPreviewLabel;
    private int rPreviewBg;
    private int previewBgH;

    public ItemEditorScreen(Screen parent, ItemStack itemStack) {
        super(Text.literal("Item Editor"));
        this.parent = parent;
        this.itemStack = itemStack.copy();
        this.fingerprint = ItemFingerprint.getFingerprint(this.itemStack);
    }

    @Override
    protected void init() {
        clearChildren();
        bodyButtons.clear();
        if (!dataLoaded) {
            loadFromStorage();
            dataLoaded = true;
        }

        panelW = Math.min(MAX_PANEL_W, Math.max(220, width - SCREEN_MARGIN * 2));
        int fw = panelW - PAD * 2;
        int singleRowW = COLORS.length * (COL_SW + COL_GAP) - COL_GAP;
        paletteCols = fw >= singleRowW ? 16 : 8;
        paletteRows = (COLORS.length + paletteCols - 1) / paletteCols;
        int palH = paletteRows * (COL_SW + COL_GAP) - COL_GAP;

        // Relative body layout (0 = top of scrollable body)
        rNameLabel = 4;
        rNameField = rNameLabel + 12;
        rNamePaletteLabel = rNameField + 25;
        rNamePalette = rNamePaletteLabel + 12;
        rLoreLabel = rNamePalette + palH + 8;
        rLoreArea = rLoreLabel + 12;
        int visibleLore = Math.min(Math.max(loreLines.size(), 1), LORE_VISIBLE);
        loreAreaH = visibleLore * LORE_ROW_H + 4;
        rLoreAreaEnd = rLoreArea + loreAreaH;
        rLorePaletteLabel = rLoreAreaEnd + 6;
        rLorePalette = rLorePaletteLabel + 12;
        rAddBtn = rLorePalette + palH + 6;
        rPreviewLabel = rAddBtn + 26;
        previewBgH = 16 + Math.min(loreLines.size(), 3) * 12 + (loreLines.size() > 3 ? 12 : 0);
        rPreviewBg = rPreviewLabel + 14;
        bodyContentH = rPreviewBg + previewBgH + 8;

        int naturalPanelH = HEADER_H + bodyContentH + FOOTER_H;
        panelH = Math.min(naturalPanelH, Math.max(100, height - SCREEN_MARGIN * 2));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        bodyTop = panelY + HEADER_H;
        bodyBottom = panelY + panelH - FOOTER_H;
        bodyViewH = Math.max(1, bodyBottom - bodyTop);
        maxPanelScroll = Math.max(0, bodyContentH - bodyViewH);
        panelScroll = Math.max(0, Math.min(panelScroll, maxPanelScroll));

        int fx = panelX + PAD;
        int nameFieldW = fw - 80;

        // Name field
        nameField = new TextFieldWidget(textRenderer, fx + 1, bodyY(rNameField) + 1, nameFieldW, 18, Text.empty());
        nameField.setMaxLength(100);
        nameField.setDrawsBackground(false);
        if (!savedNameText.isEmpty()) nameField.setText(savedNameText);
        addSelectableChild(nameField);

        // Name format buttons
        int nbx = fx + nameFieldW + 4;
        boldBtn = mkBodyBtn(nbx, bodyY(rNameField), "§lB");
        italicBtn = mkBodyBtn(nbx + 20, bodyY(rNameField), "§oI");
        underlineBtn = mkBodyBtn(nbx + 40, bodyY(rNameField), "§nU");
        strikeBtn = mkBodyBtn(nbx + 60, bodyY(rNameField), "§mS");

        // Lore widgets
        buildLoreWidgets();

        // Add button
        addBtn = ButtonWidget.builder(Text.literal("+ Add Lore Line"), b -> addLoreLine())
            .dimensions(fx, bodyY(rAddBtn), Math.min(120, fw), 20).build();
        addSelectableChild(addBtn);
        bodyButtons.add(addBtn);

        // Pinned footer buttons
        int bottomBtnY = panelY + panelH - FOOTER_H + 5;
        int bw = Math.min(100, (fw - 12) / 3);
        int totalBw = bw * 3 + 12;
        int bx = panelX + (panelW - totalBw) / 2;
        ButtonWidget applyBtn = ButtonWidget.builder(Text.literal("Apply").formatted(Formatting.GREEN), b -> apply()).dimensions(bx, bottomBtnY, bw, 22).build();
        ButtonWidget cancelBtn = ButtonWidget.builder(Text.literal("Cancel"), b -> close()).dimensions(bx + bw + 6, bottomBtnY, bw, 22).build();
        ButtonWidget resetBtn = ButtonWidget.builder(Text.literal("Reset").formatted(Formatting.RED), b -> reset()).dimensions(bx + (bw + 6) * 2, bottomBtnY, bw, 22).build();
        addDrawableChild(applyBtn);
        addDrawableChild(cancelBtn);
        addDrawableChild(resetBtn);

        syncBodyLayout();
    }

    private int bodyY(int relY) {
        return bodyTop + relY - panelScroll;
    }

    private void syncBodyLayout() {
        if (nameField != null) {
            nameField.setY(bodyY(rNameField) + 1);
            updateFieldVisibility(nameField);
        }
        if (boldBtn != null) boldBtn.setY(bodyY(rNameField));
        if (italicBtn != null) italicBtn.setY(bodyY(rNameField));
        if (underlineBtn != null) underlineBtn.setY(bodyY(rNameField));
        if (strikeBtn != null) strikeBtn.setY(bodyY(rNameField));
        if (addBtn != null) addBtn.setY(bodyY(rAddBtn));

        for (LoreLine ll : loreLines) {
            if (ll.field == null) continue;
            int vi = ll.index - loreScroll;
            if (vi < 0 || vi >= LORE_VISIBLE) continue;
            int y = bodyY(rLoreArea) + 2 + vi * LORE_ROW_H;
            ll.field.setY(y);
            updateFieldVisibility(ll.field);
            if (ll.boldBtn != null) ll.boldBtn.setY(y);
            if (ll.italicBtn != null) ll.italicBtn.setY(y);
            if (ll.underlineBtn != null) ll.underlineBtn.setY(y);
            if (ll.removeBtn != null) ll.removeBtn.setY(y);
        }

        for (ButtonWidget btn : bodyButtons) {
            boolean vis = btn.getY() + btn.getHeight() > bodyTop && btn.getY() < bodyBottom;
            btn.visible = vis;
            btn.active = vis;
        }
    }

    private void updateFieldVisibility(TextFieldWidget field) {
        boolean vis = field.getY() + field.getHeight() > bodyTop && field.getY() < bodyBottom;
        field.setVisible(vis);
        field.active = vis;
    }

    @Override
    public void tick() {
        focusedTicks++;
    }

    private ButtonWidget mkBodyBtn(int x, int y, String label) {
        ButtonWidget b = ButtonWidget.builder(Text.literal(label), btn -> {}).dimensions(x, y, 18, 18).build();
        addSelectableChild(b);
        bodyButtons.add(b);
        return b;
    }

    private void saveAllText() {
        if (nameField != null) savedNameText = nameField.getText();
        for (LoreLine ll : loreLines) {
            if (ll.field != null) ll.savedText = ll.field.getText();
        }
    }

    private void buildLoreWidgets() {
        for (LoreLine ll : loreLines) {
            if (ll.field != null) { super.remove(ll.field); ll.field = null; }
            if (ll.boldBtn != null) { super.remove(ll.boldBtn); bodyButtons.remove(ll.boldBtn); ll.boldBtn = null; }
            if (ll.italicBtn != null) { super.remove(ll.italicBtn); bodyButtons.remove(ll.italicBtn); ll.italicBtn = null; }
            if (ll.underlineBtn != null) { super.remove(ll.underlineBtn); bodyButtons.remove(ll.underlineBtn); ll.underlineBtn = null; }
            if (ll.removeBtn != null) { super.remove(ll.removeBtn); bodyButtons.remove(ll.removeBtn); ll.removeBtn = null; }
        }

        int fx = panelX + PAD;
        int fw = panelW - PAD * 2;
        int fmtW = 82;
        int rmW = 18;
        int fieldW = Math.max(40, fw - fmtW - rmW);

        for (int i = 0; i < loreLines.size(); i++) {
            LoreLine ll = loreLines.get(i);
            int vi = i - loreScroll;
            if (vi < 0 || vi >= LORE_VISIBLE) continue;

            int y = bodyY(rLoreArea) + 2 + vi * LORE_ROW_H;

            ll.field = new TextFieldWidget(textRenderer, fx + 1, y, fieldW, 18, Text.empty());
            ll.field.setMaxLength(100);
            ll.field.setDrawsBackground(false);
            if (!ll.savedText.isEmpty()) ll.field.setText(ll.savedText);
            addSelectableChild(ll.field);

            int bx = fx + fieldW + 4;
            ll.boldBtn = ButtonWidget.builder(Text.literal("§lB"), btn -> ll.bold = !ll.bold).dimensions(bx, y, 18, 18).build();
            ll.italicBtn = ButtonWidget.builder(Text.literal("§oI"), btn -> ll.italic = !ll.italic).dimensions(bx + 20, y, 18, 18).build();
            ll.underlineBtn = ButtonWidget.builder(Text.literal("§nU"), btn -> ll.underline = !ll.underline).dimensions(bx + 40, y, 18, 18).build();
            ll.removeBtn = ButtonWidget.builder(Text.literal("§cX"), btn -> removeLoreLine(ll.index)).dimensions(bx + 62, y, rmW, 18).build();

            addSelectableChild(ll.boldBtn);
            addSelectableChild(ll.italicBtn);
            addSelectableChild(ll.underlineBtn);
            addSelectableChild(ll.removeBtn);
            bodyButtons.add(ll.boldBtn);
            bodyButtons.add(ll.italicBtn);
            bodyButtons.add(ll.underlineBtn);
            bodyButtons.add(ll.removeBtn);
        }
        syncBodyLayout();
    }

    private void addLoreLine() {
        saveAllText();
        if (loreLines.size() >= MAX_LORE) return;
        loreLines.add(new LoreLine(loreLines.size()));
        loreScroll = Math.max(0, loreLines.size() - LORE_VISIBLE);
        init();
    }

    private void removeLoreLine(int idx) {
        if (idx < 0 || idx >= loreLines.size()) return;
        saveAllText();
        loreLines.remove(idx);
        for (int i = 0; i < loreLines.size(); i++) loreLines.get(i).index = i;
        loreScroll = Math.min(loreScroll, Math.max(0, loreLines.size() - LORE_VISIBLE));
        if (colorTarget.equals("lore_" + idx)) colorTarget = "name";
        init();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int fw = panelW - PAD * 2;
        int fx = panelX + PAD;
        int loreY = bodyY(rLoreArea);
        int loreEndY = bodyY(rLoreAreaEnd);

        if (mx >= fx && mx <= fx + fw && my >= Math.max(bodyTop, loreY) && my <= Math.min(bodyBottom, loreEndY)) {
            if (amount < 0 && loreScroll < loreLines.size() - LORE_VISIBLE) {
                saveAllText(); loreScroll++; buildLoreWidgets(); return true;
            }
            if (amount > 0 && loreScroll > 0) {
                saveAllText(); loreScroll--; buildLoreWidgets(); return true;
            }
        }

        if (maxPanelScroll > 0 && mx >= panelX && mx <= panelX + panelW && my >= panelY && my <= panelY + panelH) {
            int next = panelScroll - (int) Math.signum(amount) * SCROLL_STEP;
            int clamped = Math.max(0, Math.min(maxPanelScroll, next));
            if (clamped != panelScroll) {
                panelScroll = clamped;
                syncBodyLayout();
                return true;
            }
        }

        return super.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Panel scrollbar click/drag
        if (button == 0 && maxPanelScroll > 0) {
            int sbX = panelX + panelW - 7;
            if (mx >= sbX - 1 && mx <= sbX + 5 && my >= bodyTop && my <= bodyBottom) {
                draggingPanelScrollbar = true;
                updatePanelScrollFromMouse(my);
                return true;
            }
        }

        boolean inBody = mx >= panelX && mx <= panelX + panelW && my >= bodyTop && my < bodyBottom;
        if (inBody) {
            int fx = panelX + PAD;

            // Toggle buttons
            if (hit(mx, my, boldBtn)) { nameBold = !nameBold; return true; }
            if (hit(mx, my, italicBtn)) { nameItalic = !nameItalic; return true; }
            if (hit(mx, my, underlineBtn)) { nameUnderline = !nameUnderline; return true; }
            if (hit(mx, my, strikeBtn)) { nameStrike = !nameStrike; return true; }

            // Lore toggle buttons
            for (LoreLine ll : loreLines) {
                if (ll.field == null) continue;
                if (hit(mx, my, ll.boldBtn)) { ll.bold = !ll.bold; return true; }
                if (hit(mx, my, ll.italicBtn)) { ll.italic = !ll.italic; return true; }
                if (hit(mx, my, ll.underlineBtn)) { ll.underline = !ll.underline; return true; }
            }

            // Name palette
            int palW = paletteCols * (COL_SW + COL_GAP) - COL_GAP;
            int palH = paletteRows * (COL_SW + COL_GAP) - COL_GAP;
            int namePalY = bodyY(rNamePalette);
            if (mx >= fx && mx < fx + palW && my >= namePalY && my < namePalY + palH) {
                colorTarget = "name";
                pickColor(mx, my, fx, namePalY);
                return true;
            }

            // Lore palette
            int lorePalY = bodyY(rLorePalette);
            if (!loreLines.isEmpty() && mx >= fx && mx < fx + palW && my >= lorePalY && my < lorePalY + palH) {
                pickColor(mx, my, fx, lorePalY);
                return true;
            }

            // Click lore field sets target
            for (LoreLine ll : loreLines) {
                if (ll.field != null && ll.field.isVisible()
                    && mx >= ll.field.getX() - 2 && mx <= ll.field.getX() + ll.field.getWidth() + 2
                    && my >= ll.field.getY() - 2 && my <= ll.field.getY() + ll.field.getHeight() + 2) {
                    colorTarget = "lore_" + ll.index;
                }
            }
        } else {
            // Prevent partially-clipped body widgets from receiving clicks outside the body viewport
            for (ButtonWidget btn : bodyButtons) btn.active = false;
            if (nameField != null) nameField.active = false;
            for (LoreLine ll : loreLines) {
                if (ll.field != null) ll.field.active = false;
            }
        }

        boolean handled = super.mouseClicked(mx, my, button);
        if (!inBody) {
            syncBodyLayout();
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingPanelScrollbar && maxPanelScroll > 0) {
            updatePanelScrollFromMouse(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (draggingPanelScrollbar) {
            draggingPanelScrollbar = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private void updatePanelScrollFromMouse(double my) {
        int thumbH = Math.max(16, (int) (bodyViewH * ((float) bodyViewH / bodyContentH)));
        int trackRange = Math.max(1, bodyViewH - thumbH);
        double rel = (my - bodyTop - thumbH / 2.0) / trackRange;
        panelScroll = Math.max(0, Math.min(maxPanelScroll, (int) Math.round(rel * maxPanelScroll)));
        syncBodyLayout();
    }

    private boolean hit(double mx, double my, ButtonWidget btn) {
        return btn != null && btn.visible && mx >= btn.getX() && mx <= btn.getX() + btn.getWidth()
            && my >= btn.getY() && my <= btn.getY() + btn.getHeight();
    }

    private void pickColor(double mx, double my, int sx, int sy) {
        for (int i = 0; i < COLORS.length; i++) {
            int c = i % paletteCols, r = i / paletteCols;
            int x = sx + c * (COL_SW + COL_GAP), y = sy + r * (COL_SW + COL_GAP);
            if (mx >= x && mx < x + COL_SW && my >= y && my < y + COL_SW) {
                if (colorTarget.equals("name")) nameColor = COLORS[i];
                else if (colorTarget.startsWith("lore_")) {
                    int li = Integer.parseInt(colorTarget.substring(5));
                    if (li >= 0 && li < loreLines.size()) loreLines.get(li).color = COLORS[i];
                }
                break;
            }
        }
    }

    // ========== RENDER ==========

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int fw = panelW - PAD * 2;
        int fx = panelX + PAD;
        colorHover = -1;

        // Panel shell
        ctx.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, 0xFF555555);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF010101C);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 2, 0xFF4444CC);

        // Pinned header
        ctx.drawCenteredTextWithShadow(textRenderer, "§l§fItem Editor", panelX + panelW / 2, panelY + 8, 0xFFFFFFFF);
        ctx.fill(panelX + 1, bodyTop - 1, panelX + panelW - 1, bodyTop, 0xFF2A2A40);

        // Scrollable body viewport
        boolean inBody = mouseX >= panelX && mouseX <= panelX + panelW && mouseY >= bodyTop && mouseY < bodyBottom;
        int bodyMouseX = inBody ? mouseX : -1;
        int bodyMouseY = inBody ? mouseY : -1;

        ctx.enableScissor(panelX + 1, bodyTop, panelX + panelW - 1, bodyBottom);

        // ===== NAME SECTION =====
        int nameFieldY = bodyY(rNameField);
        int namePalLabelY = bodyY(rNamePaletteLabel);
        int namePaletteY = bodyY(rNamePalette);

        ctx.drawTextWithShadow(textRenderer, "§bName", fx, bodyY(rNameLabel), 0xFF88BBFF);
        drawFieldBg(ctx, nameField);

        drawBtnHighlight(ctx, boldBtn, nameBold);
        drawBtnHighlight(ctx, italicBtn, nameItalic);
        drawBtnHighlight(ctx, underlineBtn, nameUnderline);
        drawBtnHighlight(ctx, strikeBtn, nameStrike);

        // Name palette + target indicator
        ctx.drawTextWithShadow(textRenderer, "§7Name Color:", fx, namePalLabelY, 0xFF888888);
        String tLabel = colorTarget.equals("name") ? "§aName" : colorTarget.startsWith("lore_")
            ? "§aLore #" + (Integer.parseInt(colorTarget.substring(5)) + 1) : "§7-";
        ctx.drawTextWithShadow(textRenderer, "§7Editing: " + tLabel, fx + 72, namePalLabelY, 0xFFAAAAAA);
        drawPalette(ctx, fx, namePaletteY, colorTarget.equals("name") ? nameColor : null, bodyMouseX, bodyMouseY);

        // ===== LORE SECTION =====
        int loreLabelY = bodyY(rLoreLabel);
        int loreAreaY = bodyY(rLoreArea);
        int loreAreaEndY = bodyY(rLoreAreaEnd);
        int lorePalLabelY = bodyY(rLorePaletteLabel);
        int lorePaletteY = bodyY(rLorePalette);

        ctx.drawTextWithShadow(textRenderer, "§bLore §8(" + loreLines.size() + " lines)", fx, loreLabelY, 0xFF88BBFF);

        // Lore area bg
        ctx.fill(fx, loreAreaY, fx + fw, loreAreaEndY, 0xFF141420);
        ctx.fill(fx, loreAreaY, fx + fw, loreAreaY + 1, 0xFF333355);
        ctx.fill(fx, loreAreaEndY - 1, fx + fw, loreAreaEndY, 0xFF333355);

        if (loreLines.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "§8No lore lines yet", panelX + panelW / 2, loreAreaY + loreAreaH / 2 - 4, 0xFF555555);
        }

        // Draw lore area bg behind fields
        for (LoreLine ll : loreLines) {
            if (ll.field == null) continue;
            drawFieldBg(ctx, ll.field);
            drawBtnHighlight(ctx, ll.boldBtn, ll.bold);
            drawBtnHighlight(ctx, ll.italicBtn, ll.italic);
            drawBtnHighlight(ctx, ll.underlineBtn, ll.underline);
        }

        // Lore list scroll bar
        if (loreLines.size() > LORE_VISIBLE) {
            int sbX = fx + fw - 7;
            ctx.fill(sbX, loreAreaY + 1, sbX + 6, loreAreaEndY - 1, 0xFF1A1A28);
            float ratio = (float) loreScroll / (loreLines.size() - LORE_VISIBLE);
            int thumbH = Math.max(16, (int) (loreAreaH * ((float) LORE_VISIBLE / loreLines.size())));
            int thumbY = loreAreaY + (int) ((loreAreaH - thumbH) * ratio);
            ctx.fill(sbX + 1, thumbY, sbX + 5, thumbY + thumbH, 0xFF7777BB);
        }

        // Lore palette
        ctx.drawTextWithShadow(textRenderer, "§7Lore Color:", fx, lorePalLabelY, 0xFF888888);
        Formatting ltc = null;
        if (colorTarget.startsWith("lore_")) {
            int li = Integer.parseInt(colorTarget.substring(5));
            if (li >= 0 && li < loreLines.size()) ltc = loreLines.get(li).color;
        }
        drawPalette(ctx, fx, lorePaletteY, ltc, bodyMouseX, bodyMouseY);

        // ===== PREVIEW =====
        int previewLabelY = bodyY(rPreviewLabel);
        int previewBgY = bodyY(rPreviewBg);
        ctx.fill(fx, previewLabelY - 2, fx + fw, previewLabelY + 2, 0xFF333355);
        ctx.drawTextWithShadow(textRenderer, "§bPreview", fx, previewLabelY + 3, 0xFF88BBFF);
        ctx.fill(fx, previewBgY, fx + fw, previewBgY + previewBgH, 0xFF1A1A28);
        ctx.drawItem(itemStack, fx + fw - 20, previewBgY);

        String dn = nameField.getText().isEmpty() ? strip(itemStack.getName().getString()) : nameField.getText();
        ctx.drawText(textRenderer, Text.literal(buildFmt(dn, nameColor, nameBold, nameItalic, nameUnderline, nameStrike)), fx + 4, previewBgY + 4, 0xFFFFFFFF, false);

        int lpY = previewBgY + 16;
        for (int i = 0; i < Math.min(3, loreLines.size()); i++) {
            LoreLine ll = loreLines.get(i);
            String lt = (ll.field != null && !ll.field.getText().isEmpty()) ? ll.field.getText() : ll.savedText;
            if (!lt.isEmpty()) {
                ctx.drawText(textRenderer, Text.literal(buildFmt(lt, ll.color, ll.bold, ll.italic, ll.underline, false)), fx + 4, lpY + i * 12, 0xFFFFFFFF, false);
            }
        }
        if (loreLines.size() > 3) {
            ctx.drawTextWithShadow(textRenderer, "§8+" + (loreLines.size() - 3) + " more", fx + 4, lpY + 36, 0xFF555555);
        }

        // Body buttons rendered inside scissor
        for (ButtonWidget btn : bodyButtons) {
            if (btn.visible) {
                btn.render(ctx, bodyMouseX, bodyMouseY, delta);
            }
        }

        // Name field text + blinking cursor
        if (nameField != null && nameField.isVisible()) {
            int textY = nameField.getY() + 5;
            String text = nameField.getText();

            if (!text.isEmpty() || nameField.isFocused()) {
                int color = nameField.isFocused() ? 0xFFE0E0E0 : 0xFFAAAAAA;
                ctx.drawText(textRenderer, text, nameField.getX() + 4, textY, color, false);
            }

            if (nameField.isFocused() && (focusedTicks / 6) % 2 == 0) {
                int cursorPos = nameField.getCursor();
                String textBeforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
                int cx = nameField.getX() + 4 + textRenderer.getWidth(textBeforeCursor);
                ctx.fill(cx, nameField.getY() + 4, cx + 1, nameField.getY() + 14, 0xFFFFFFFF);
            }

            if (text.isEmpty() && !nameField.isFocused()) {
                ctx.drawTextWithShadow(textRenderer, "§7Type item name...", nameField.getX() + 4, textY, 0xFF555555);
            }
        }

        // Lore fields text + blinking cursor
        for (LoreLine ll : loreLines) {
            if (ll.field == null || !ll.field.isVisible()) continue;
            int ly = ll.field.getY() + 5;
            String text = ll.field.getText();

            if (!text.isEmpty() || ll.field.isFocused()) {
                int color = ll.field.isFocused() ? 0xFFE0E0E0 : 0xFFAAAAAA;
                ctx.drawText(textRenderer, text, ll.field.getX() + 4, ly, color, false);
            }

            if (ll.field.isFocused() && (focusedTicks / 6) % 2 == 0) {
                int cursorPos = ll.field.getCursor();
                String textBeforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
                int cx = ll.field.getX() + 4 + textRenderer.getWidth(textBeforeCursor);
                ctx.fill(cx, ll.field.getY() + 4, cx + 1, ll.field.getY() + 14, 0xFFFFFFFF);
            }

            if (text.isEmpty() && !ll.field.isFocused()) {
                ctx.drawTextWithShadow(textRenderer, "§7Line " + (ll.index + 1) + "...", ll.field.getX() + 4, ly, 0xFF555555);
            }
        }

        ctx.disableScissor();

        // Panel vertical scrollbar (when content exceeds viewport)
        if (maxPanelScroll > 0) {
            int sbX = panelX + panelW - 7;
            ctx.fill(sbX, bodyTop + 1, sbX + 5, bodyBottom - 1, 0xFF1A1A28);
            int thumbH = Math.max(16, (int) (bodyViewH * ((float) bodyViewH / bodyContentH)));
            float ratio = (float) panelScroll / maxPanelScroll;
            int thumbY = bodyTop + (int) ((bodyViewH - thumbH) * ratio);
            ctx.fill(sbX + 1, thumbY, sbX + 4, thumbY + thumbH, 0xFF7777BB);
        }

        // Pinned footer separator & footer buttons
        ctx.fill(panelX + 1, bodyBottom, panelX + panelW - 1, bodyBottom + 1, 0xFF2A2A40);
        super.render(ctx, mouseX, mouseY, delta);

        // Tooltip drawn last and clamped inside screen bounds
        if (colorHover >= 0) {
            String cn = COLORS[colorHover].getName();
            int tw = 6 + textRenderer.getWidth(cn);
            int tx = Math.min(width - tw - 2, Math.max(2, mouseX + 10));
            int ty = Math.max(2, mouseY - 14);
            ctx.fill(tx, ty, tx + tw, ty + 12, 0xEE000000);
            ctx.drawTextWithShadow(textRenderer, cn, tx + 3, ty + 2, 0xFFFFFFFF);
        }
    }

    private void drawFieldBg(DrawContext ctx, TextFieldWidget field) {
        if (field == null || !field.isVisible()) return;
        int x = field.getX() - 2;
        int y = field.getY() - 2;
        int w = field.getWidth() + 4;
        int h = field.getHeight() + 4;
        ctx.fill(x, y, x + w, y + h, 0x80000000);
        ctx.fill(x, y, x + w, y + 1, 0xFF555555);
        ctx.fill(x, y + h - 1, x + w, y + h, 0xFF555555);
        ctx.fill(x, y, x + 1, y + h, 0xFF555555);
        ctx.fill(x + w - 1, y, x + w, y + h, 0xFF555555);
    }

    private void drawBtnHighlight(DrawContext ctx, ButtonWidget btn, boolean on) {
        if (btn == null || !on || !btn.visible) return;
        int x = btn.getX(), y = btn.getY(), w = btn.getWidth(), h = btn.getHeight();
        ctx.fill(x, y, x + w, y + h, 0x4444FF44);
        ctx.fill(x, y, x + w, y + 1, 0xFF44FF44);
        ctx.fill(x, y + h - 1, x + w, y + h, 0xFF44FF44);
        ctx.fill(x, y, x + 1, y + h, 0xFF44FF44);
        ctx.fill(x + w - 1, y, x + w, y + h, 0xFF44FF44);
    }

    private void drawPalette(DrawContext ctx, int sx, int sy, Formatting sel, int mx, int my) {
        for (int i = 0; i < COLORS.length; i++) {
            int c = i % paletteCols, r = i / paletteCols;
            int x = sx + c * (COL_SW + COL_GAP), y = sy + r * (COL_SW + COL_GAP);
            boolean s = COLORS[i] == sel;
            boolean h = mx >= x && mx < x + COL_SW && my >= y && my < y + COL_SW;
            if (h) colorHover = i;
            ctx.fill(x, y, x + COL_SW, y + COL_SW, s ? 0xFFFFFFFF : (h ? 0xFF777777 : 0xFF2A2A2A));
            int p = s ? 2 : 3;
            ctx.fill(x + p, y + p, x + COL_SW - p, y + COL_SW - p, colVal(COLORS[i]) | 0xFF000000);
        }
    }

    // ========== DATA ==========

    private void loadFromStorage() {
        loreLines.clear();
        nameColor = Formatting.WHITE;
        nameBold = nameItalic = nameUnderline = nameStrike = false;
        savedNameText = "";

        StoredItem stored = StorageManager.getItem(fingerprint);
        if (stored != null) {
            if (stored.getName() != null && !stored.getName().isEmpty()) {
                parseFmt(stored.getName());
                savedNameText = strip(stored.getName());
            }
            if (stored.getLore() != null) {
                for (int i = 0; i < stored.getLore().size(); i++) {
                    LoreLine ll = new LoreLine(i);
                    ll.parseFrom(stored.getLore().get(i));
                    loreLines.add(ll);
                }
            }
            return;
        }

        String cn = CustomNameManager.getName(itemStack);
        if (cn != null) {
            parseFmt(cn);
            savedNameText = strip(cn);
        }
        List<String> lc = CustomNameManager.getLore(itemStack);
        for (int i = 0; i < lc.size(); i++) {
            LoreLine ll = new LoreLine(i);
            ll.parseFrom(lc.get(i));
            loreLines.add(ll);
        }
    }

    private void parseFmt(String t) {
        if (t == null) return;
        for (Formatting f : COLORS) {
            if (t.contains(f.toString())) { nameColor = f; break; }
        }
        nameBold = t.contains(Formatting.BOLD.toString());
        nameItalic = t.contains(Formatting.ITALIC.toString());
        nameUnderline = t.contains(Formatting.UNDERLINE.toString());
        nameStrike = t.contains(Formatting.STRIKETHROUGH.toString());
    }

    private void apply() {
        MinecraftClient cl = MinecraftClient.getInstance();
        if (cl.player == null) { close(); return; }
        ItemStack held = cl.player.getMainHandStack();
        if (held.isEmpty()) { close(); return; }

        String fp = ItemFingerprint.getFingerprint(held);
        String nt = nameField.getText().trim();

        if (!nt.isEmpty()) {
            String fmt = buildFmt(nt, nameColor, nameBold, nameItalic, nameUnderline, nameStrike);
            CustomNameManager.applyName(fmt);
        }

        List<String> fl = new ArrayList<>();
        for (LoreLine ll : loreLines) {
            String t = ll.field != null ? ll.field.getText().trim() : ll.savedText.trim();
            if (!t.isEmpty()) fl.add(buildFmt(t, ll.color, ll.bold, ll.italic, ll.underline, false));
        }
        if (!fl.isEmpty()) CustomNameManager.applyLore(fl);

        String store = nt.isEmpty() ? null : buildFmt(nt, nameColor, nameBold, nameItalic, nameUnderline, nameStrike);
        StorageManager.storeItem(fp, store, fl.isEmpty() ? null : fl);
        close();
    }

    private void reset() {
        MinecraftClient cl = MinecraftClient.getInstance();
        if (cl.player == null) { close(); return; }
        ItemStack held = cl.player.getMainHandStack();
        if (held.isEmpty()) { close(); return; }
        CustomNameManager.resetName();
        CustomNameManager.resetLore();
        StorageManager.removeItem(ItemFingerprint.getFingerprint(held));
        close();
    }

    private static String buildFmt(String text, Formatting color, boolean b, boolean i, boolean u, boolean s) {
        StringBuilder sb = new StringBuilder("§");
        sb.append(Integer.toHexString(color.getColorIndex()));
        if (b) sb.append("§l");
        if (i) sb.append("§o");
        if (u) sb.append("§n");
        if (s) sb.append("§m");
        sb.append(text);
        return sb.toString();
    }

    private static String strip(String t) { return t == null ? "" : t.replaceAll("§.", ""); }

    private static int colVal(Formatting f) {
        return switch (f) {
            case BLACK -> 0x000000; case DARK_BLUE -> 0x0000AA; case DARK_GREEN -> 0x00AA00;
            case DARK_AQUA -> 0x00AAAA; case DARK_RED -> 0xAA0000; case DARK_PURPLE -> 0xAA00AA;
            case GOLD -> 0xFFAA00; case GRAY -> 0xAAAAAA; case DARK_GRAY -> 0x555555;
            case BLUE -> 0x5555FF; case GREEN -> 0x55FF55; case AQUA -> 0x55FFFF;
            case RED -> 0xFF5555; case LIGHT_PURPLE -> 0xFF55FF; case YELLOW -> 0xFFFF55;
            case WHITE -> 0xFFFFFF; default -> 0xFFFFFF;
        };
    }

    @Override
    public void close() { if (client != null) client.setScreen(parent); }

    private static class LoreLine {
        int index;
        String savedText = "";
        Formatting color = Formatting.DARK_PURPLE;
        boolean bold, italic, underline;
        TextFieldWidget field;
        ButtonWidget boldBtn, italicBtn, underlineBtn, removeBtn;

        LoreLine(int index) { this.index = index; }

        void parseFrom(String raw) {
            if (raw == null) return;
            for (Formatting f : COLORS) { if (raw.contains(f.toString())) { color = f; break; } }
            bold = raw.contains(Formatting.BOLD.toString());
            italic = raw.contains(Formatting.ITALIC.toString());
            underline = raw.contains(Formatting.UNDERLINE.toString());
            savedText = strip(raw);
        }
    }
}
