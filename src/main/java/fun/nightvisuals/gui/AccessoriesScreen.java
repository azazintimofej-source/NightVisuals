package fun.nightvisuals.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.client.util.CursorHoverProvider;
import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.Accessories;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.accessories.Accessory;
import fun.nightvisuals.render.effects.accessories.AccessoryManager;
import fun.nightvisuals.render.effects.accessories.ToolSkinManager;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * Маркет аксессуаров NightVisuals: горизонтальные вкладки сверху, широкая
 * сетка карточек (слева-направо) с превью, серо-чёрная тема с фиолетовыми
 * акцентами и переход на nightvisuals.fun. Бинд по умолчанию — Right Ctrl.
 */
public class AccessoriesScreen extends Screen implements CursorHoverProvider {

    private static final String SITE_URL = "https://nightvisuals.fun";

    // ---- глубокая серо-чёрная палитра с фиолетом ----
    private static final int C_PANEL       = 0xFF09090D;
    private static final int C_PANEL_EDGE  = 0xFF241F36;
    private static final int C_CARD        = 0xFF111118;
    private static final int C_CARD_HOVER  = 0xFF1B1B24;
    private static final int C_CARD_EDGE   = 0xFF24242E;
    private static final int C_PREVIEW     = 0xFF050507;
    private static final int C_PURPLE      = 0xFF9D5BF0;
    private static final int C_PURPLE_DK   = 0xFF6E37B0;
    private static final int C_PURPLE_LT   = 0xFFCBA6FF;
    private static final int C_GREEN       = 0xFF34C759;
    private static final int C_GREEN_DK    = 0xFF1C6E33;
    private static final int C_RED         = 0xFFE2453C;
    private static final int C_RED_DK      = 0xFF7A2520;
    private static final int C_TEXT        = 0xFFF1F1F6;
    private static final int C_MUTED       = 0xFF8C8C9E;
    private static final int C_WHITE       = 0xFFFFFFFF;
    private static final int C_TICKET      = 0xFFF2C94C;
    private static final int C_TICKET_DK   = 0xFFB8881F;
    private static final int C_TICKET_PANEL= 0xFF221A33;

    private static final float PANEL_W = 560f;
    private static final float PANEL_H = 364f;
    private static final float PANEL_RADIUS = 16f;
    private static final float PAD = 18f;
    private static final float HEADER_H = 46f;

    private static final float TAB_H = 30f;
    private static final float TAB_W = 122f;
    private static final float TAB_GAP = 8f;
    private static final float SITE_W = 132f;

    private static final int COLS = 5;
    private static final float GGAP = 8f;
    private static final float CARD_H = 84f;
    private static final float MASTER_H = 34f;
    private static final float BANNER_H = 46f;
    private static final float ROW_H = 42f;
    private static final float ROW_GAP = 10f;
    private static final float TOGGLE_W = 20f;
    private static final float TOGGLE_H = 10f;

    private enum Tab {EQUIP, MARKET, SETTINGS}

    private static final String[] TAB_NAMES = {"Аксессуары", "Маркет", "Настройки"};

    private final AnimationUtils.Spring openAnim = AnimationUtils.Spring.smooth();
    private final AnimationUtils.Spring masterToggle = AnimationUtils.Spring.snappy();
    private final AnimationUtils.Spring onlySelfToggle = AnimationUtils.Spring.snappy();
    private AnimationUtils.Spring[] cardAnim;

    private Tab tab = Tab.EQUIP;
    private int draggingSlider = -1;

    /** Внутриигровая валюта маркета (пока косметическая — предметы бесплатны). */
    private static int tickets = 0;

    /** Косметический товар маркета (драконьи скины инструментов). */
    private record Product(String name, Identifier tex, int tw, int th) {}

    private static final Product[] PRODUCTS = {
            new Product("Драконий меч",
                    Identifier.of("nightvisuals", "textures/accessories/dragon_sword.png"), 32, 32),
            new Product("Драконья кирка",
                    Identifier.of("nightvisuals", "textures/accessories/dragon_pickaxe.png"), 32, 32),
    };

    private float panelX;
    private float panelY;

    public AccessoriesScreen() {
        super(Text.literal("Accessories"));
        AccessoryManager.init();
    }

    private Accessories module() {
        return ModuleManager.getModule(Accessories.class);
    }

    @Override
    protected void init() {
        super.init();
        UIFont.init();
        panelX = (width - PANEL_W) / 2f;
        panelY = (height - PANEL_H) / 2f;
        openAnim.setValue(0f);
        openAnim.setTarget(1f);

        List<Accessory> accessories = AccessoryManager.getAccessories();
        cardAnim = new AnimationUtils.Spring[accessories.size()];
        for (int i = 0; i < accessories.size(); i++) {
            cardAnim[i] = AnimationUtils.Spring.snappy();
            cardAnim[i].setValue(accessories.get(i).isEnabled() ? 1f : 0f);
        }
        Accessories module = module();
        masterToggle.setValue(module != null && module.isEnabled() ? 1f : 0f);
        onlySelfToggle.setValue(module != null && module.onlySelf.get() ? 1f : 0f);
    }

    // ===== geometry =====
    private float contentTop() { return panelY + HEADER_H + TAB_H + 14f; }
    private float gridX() { return panelX + PAD; }
    private float gridW() { return PANEL_W - PAD * 2f; }
    private float cardW() { return (gridW() - GGAP * (COLS - 1)) / COLS; }

    private float gridTop() {
        if (tab == Tab.MARKET) return contentTop() + BANNER_H + 12f;
        return contentTop() + MASTER_H + 12f; // EQUIP
    }

    private float[] cardRect(int i) {
        int col = i % COLS;
        int row = i / COLS;
        float x = gridX() + col * (cardW() + GGAP);
        float y = gridTop() + row * (CARD_H + GGAP);
        return new float[]{x, y, cardW(), CARD_H};
    }

    private float[] tabRect(int i) {
        return new float[]{panelX + PAD + i * (TAB_W + TAB_GAP), panelY + HEADER_H, TAB_W, TAB_H};
    }

    private float[] siteRect() {
        return new float[]{panelX + PANEL_W - PAD - SITE_W, panelY + HEADER_H, SITE_W, TAB_H};
    }

    private float[] masterRect() {
        return new float[]{gridX(), contentTop(), gridW(), MASTER_H};
    }

    private float[] bannerRect() {
        return new float[]{gridX(), contentTop(), gridW(), BANNER_H};
    }

    private int fade(int color, float a) {
        int base = (color >>> 24) & 0xFF;
        return ColorUtils.withAlpha(color, (int) (base * a));
    }

    private void border(DrawContext c, float x, float y, float w, float h, float r, int col, float a) {
        Render.roundedRect(c, x - 1f, y - 1f, w + 2f, h + 2f, r + 1f, fade(col, a));
    }

    // ===== render =====
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        UIFont.init();
        if (UIFont.fontNormal == null) return;
        openAnim.update();
        float alpha = MathHelper.clamp(openAnim.getSmoothValue(), 0f, 1f);
        if (alpha < 0.01f) return;
        float time = (float) ((System.currentTimeMillis() % 3_600_000L) / 1000.0);

        Render.rect(Render.ctx(context), 0, 0, width, height, fade(0xFF000000, alpha * 0.74f));

        border(context, panelX, panelY, PANEL_W, PANEL_H, PANEL_RADIUS, C_PANEL_EDGE, alpha);
        Render.roundedRect(context, panelX, panelY, PANEL_W, PANEL_H, PANEL_RADIUS, fade(C_PANEL, alpha));

        // header
        GuiTextHelper.drawGradient(context, UIFont.fontTitle, "NightVisuals", panelX + PAD, panelY + 28f, 1.0f,
                C_PURPLE_LT, C_PURPLE);

        // top tabs
        for (int i = 0; i < TAB_NAMES.length; i++) {
            float[] r = tabRect(i);
            boolean active = tab.ordinal() == i;
            boolean hov = hovered(mouseX, mouseY, r[0], r[1], r[2], r[3]);
            if (active) {
                Render.roundedRect(context, r[0], r[1], r[2], r[3], 9f, fade(C_PURPLE, alpha));
            } else {
                Render.roundedRect(context, r[0], r[1], r[2], r[3], 9f, fade(hov ? C_CARD_HOVER : C_CARD, alpha));
            }
            int col = active ? C_WHITE : (hov ? C_TEXT : C_MUTED);
            GuiTextHelper.drawCentered(context, UIFont.fontNormal, TAB_NAMES[i], r[0] + r[2] / 2f, r[1] + r[3] / 2f + 3f,
                    0.95f, fade(col, alpha));
        }
        // site pill (top-right)
        float[] sr = siteRect();
        boolean siteHov = hovered(mouseX, mouseY, sr[0], sr[1], sr[2], sr[3]);
        Render.roundedRect(context, sr[0], sr[1], sr[2], sr[3], 9f, fade(siteHov ? C_PURPLE : C_PURPLE_DK, alpha));
        GuiTextHelper.drawCentered(context, UIFont.fontNormal, "Открыть сайт", sr[0] + sr[2] / 2f, sr[1] + sr[3] / 2f + 3f,
                0.92f, fade(C_WHITE, alpha));

        switch (tab) {
            case EQUIP -> renderEquip(context, mouseX, mouseY, alpha, time);
            case MARKET -> renderMarket(context, mouseX, mouseY, alpha, time);
            case SETTINGS -> renderSettings(context, mouseX, mouseY, alpha, time);
        }
    }

    private void renderEquip(DrawContext context, int mouseX, int mouseY, float alpha, float time) {
        Accessories module = module();
        boolean masterOn = module != null && module.isEnabled();

        float[] m = masterRect();
        border(context, m[0], m[1], m[2], m[3], 11f, C_CARD_EDGE, alpha);
        Render.roundedRect(context, m[0], m[1], m[2], m[3], 11f, fade(C_CARD, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, "Включить функцию", m[0] + 14f, m[1] + m[3] / 2f + 3f, 0.95f,
                fade(C_TEXT, alpha));
        masterToggle.setTarget(masterOn ? 1f : 0f);
        masterToggle.update();
        ToggleSwitch.render(Render.ctx(context), m[0] + m[2] - 16f - TOGGLE_W, m[1] + (m[3] - TOGGLE_H) / 2f,
                masterToggle.getSmoothValue(), C_PURPLE, alpha, time, -1);

        float ga = masterOn ? alpha : alpha * 0.6f;
        List<Accessory> accessories = AccessoryManager.getAccessories();
        for (int i = 0; i < accessories.size(); i++) {
            Accessory acc = accessories.get(i);
            float[] r = cardRect(i);
            boolean hov = hovered(mouseX, mouseY, r[0], r[1], r[2], r[3]) && masterOn;
            boolean on = acc.isEnabled();
            cardAnim[i].setTarget(on ? 1f : 0f);
            cardAnim[i].update();
            drawCard(context, acc, r, hov, ga, on ? "Вкл" : "Выкл", on, cardAnim[i].getSmoothValue());
        }
    }

    private void renderMarket(DrawContext context, int mouseX, int mouseY, float alpha, float time) {
        float[] b = bannerRect();
        boolean bHov = hovered(mouseX, mouseY, b[0], b[1], b[2], b[3]);
        Render.roundedRect(context, b[0], b[1], b[2], b[3], 12f, fade(bHov ? C_PURPLE : C_PURPLE_DK, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, "Магазин косметики NightVisuals", b[0] + 16f, b[1] + 19f, 0.98f,
                fade(C_WHITE, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontSmall, "Открой больше скинов на nightvisuals.fun", b[0] + 16f, b[1] + 34f,
                0.86f, fade(C_WHITE, alpha * 0.85f));

        // валюта «тикеты» справа сверху
        float tkW = 104f, tkH = 26f;
        float tkX = b[0] + b[2] - tkW - 10f, tkY = b[1] + (b[3] - tkH) / 2f;
        border(context, tkX, tkY, tkW, tkH, 9f, C_PURPLE_LT, alpha * 0.6f);
        Render.roundedRect(context, tkX, tkY, tkW, tkH, 9f, fade(0xFF221A33, alpha));
        // жёлтый билетик-тикет с насечками-перфорацией
        float icx = tkX + 9f, ich = 14f, icw = 18f, icy = tkY + (tkH - ich) / 2f;
        Render.roundedRect(context, icx, icy, icw, ich, 3f, fade(C_TICKET_DK, alpha));
        Render.roundedRect(context, icx + 1f, icy + 1f, icw - 2f, ich - 2f, 3f, fade(C_TICKET, alpha));
        // перфорация сверху/снизу по центру
        Render.roundedRect(context, icx + icw / 2f - 1f, icy - 1f, 2f, 3f, 1f, fade(C_TICKET_PANEL, alpha));
        Render.roundedRect(context, icx + icw / 2f - 1f, icy + ich - 2f, 2f, 3f, 1f, fade(C_TICKET_PANEL, alpha));
        // центральная звёздочка
        Render.roundedRect(context, icx + icw / 2f - 1.5f, icy + ich / 2f - 1.5f, 3f, 3f, 1f, fade(C_TICKET_DK, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, String.valueOf(tickets), tkX + 32f, tkY + tkH / 2f + 3f,
                0.92f, fade(C_TICKET, alpha));

        List<Accessory> accessories = AccessoryManager.getAccessories();
        for (int i = 0; i < accessories.size(); i++) {
            Accessory acc = accessories.get(i);
            float[] r = cardRect(i);
            boolean hov = hovered(mouseX, mouseY, r[0], r[1], r[2], r[3]);
            boolean owned = acc.isEnabled();
            cardAnim[i].setTarget(owned ? 1f : 0f);
            cardAnim[i].update();
            drawCard(context, acc, r, hov, alpha, owned ? "Надето" : "Получить", owned, cardAnim[i].getSmoothValue());
        }

        // товары-скины инструментов (драконья шкура)
        boolean skinOn = ToolSkinManager.isDragonSkin();
        float fill = ToolSkinManager.fillProgress();
        for (int k = 0; k < PRODUCTS.length; k++) {
            Product p = PRODUCTS[k];
            float[] r = cardRect(accessories.size() + k);
            boolean hov = hovered(mouseX, mouseY, r[0], r[1], r[2], r[3]);
            drawProductCard(context, p, r, hov, alpha, skinOn ? "Надето" : "0 · бесплатно", skinOn, fill);
        }
    }

    /** Карточка товара-скина (превью текстуры инструмента + кнопка). */
    private void drawProductCard(DrawContext context, Product p, float[] r, boolean hov, float alpha,
                                 String btnText, boolean on, float anim) {
        float x = r[0], y = r[1], w = r[2], h = r[3];
        border(context, x, y, w, h, 12f, on ? C_PURPLE : C_CARD_EDGE, alpha * (on ? 0.9f : 1f));
        Render.roundedRect(context, x, y, w, h, 12f, fade(hov ? C_CARD_HOVER : C_CARD, alpha));

        // имя НАД картинкой
        GuiTextHelper.drawCentered(context, UIFont.fontNormal, p.name(), x + w / 2f, y + 14f, 0.78f,
                fade(C_TEXT, alpha));
        float pvX = x + 8f, pvY = y + 19f, pvW = w - 16f, pvH = 36f;
        Render.roundedRect(context, pvX, pvY, pvW, pvH, 8f, fade(C_PREVIEW, alpha));
        drawPreviewTex(context, p.tex(), p.tw(), p.th(), pvX + 5f, pvY + 3f, pvW - 10f, pvH - 6f);

        float bx = x + 8f, bw = w - 16f, bh = 18f, by = y + h - bh - 7f;
        int fillCol = ColorUtils.lerp(C_CARD_HOVER, C_PURPLE, anim);
        Render.roundedRect(context, bx, by, bw, bh, 8f, fade(fillCol, alpha));
        GuiTextHelper.drawCentered(context, UIFont.fontSmall, btnText, bx + bw / 2f, by + bh / 2f + 3f, 0.78f,
                fade(on ? C_WHITE : C_PURPLE_LT, alpha));
    }

    /** Карточка предмета: превью сверху, имя, кнопка снизу. */
    private void drawCard(DrawContext context, Accessory acc, float[] r, boolean hov, float alpha,
                          String btnText, boolean on, float anim) {
        float x = r[0], y = r[1], w = r[2], h = r[3];
        border(context, x, y, w, h, 12f, on ? C_PURPLE : C_CARD_EDGE, alpha * (on ? 0.9f : 1f));
        Render.roundedRect(context, x, y, w, h, 12f, fade(hov ? C_CARD_HOVER : C_CARD, alpha));

        // имя НАД картинкой
        GuiTextHelper.drawCentered(context, UIFont.fontNormal, acc.getName(), x + w / 2f, y + 14f, 0.78f,
                fade(C_TEXT, alpha));
        float pvX = x + 8f, pvY = y + 19f, pvW = w - 16f, pvH = 36f;
        Render.roundedRect(context, pvX, pvY, pvW, pvH, 8f, fade(C_PREVIEW, alpha));
        drawPreview(context, acc, pvX + 5f, pvY + 4f, pvW - 10f, pvH - 8f);

        float bx = x + 8f, bw = w - 16f, bh = 18f, by = y + h - bh - 6f;
        // кнопка: зелёная во включённом состоянии, красная в выключенном (плавный переход)
        int fill = ColorUtils.lerp(C_RED_DK, C_GREEN_DK, anim);
        int edge = ColorUtils.lerp(C_RED, C_GREEN, anim);
        border(context, bx, by, bw, bh, 8f, edge, alpha * 0.9f);
        Render.roundedRect(context, bx, by, bw, bh, 8f, fade(fill, alpha));
        GuiTextHelper.drawCentered(context, UIFont.fontSmall, btnText, bx + bw / 2f, by + bh / 2f + 3f, 0.84f,
                fade(C_WHITE, alpha));
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY, float alpha, float time) {
        Accessories module = module();
        float cx = gridX();
        float cw = gridW();
        float y = contentTop();

        border(context, cx, y, cw, ROW_H, 11f, C_CARD_EDGE, alpha);
        Render.roundedRect(context, cx, y, cw, ROW_H, 11f, fade(C_CARD, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, "Только я", cx + 14f, y + 16f, 0.95f, fade(C_TEXT, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontSmall, "Показывать аксессуары только на себе", cx + 14f, y + 31f, 0.82f,
                fade(C_MUTED, alpha));
        boolean onlySelf = module != null && module.onlySelf.get();
        onlySelfToggle.setTarget(onlySelf ? 1f : 0f);
        onlySelfToggle.update();
        ToggleSwitch.render(Render.ctx(context), cx + cw - 16f - TOGGLE_W, y + (ROW_H - TOGGLE_H) / 2f,
                onlySelfToggle.getSmoothValue(), C_PURPLE, alpha, time, 99);

        float sy1 = y + (ROW_H + ROW_GAP);
        float sy2 = sy1 + (ROW_H + ROW_GAP);
        if (module != null) {
            drawSlider(context, cx, sy1, cw, module.scale, "Размер", alpha);
            drawSlider(context, cx, sy2, cw, module.yOffset, "Смещение Y", alpha);
        }

        float hy = sy2 + (ROW_H + ROW_GAP);
        border(context, cx, hy, cw, ROW_H, 11f, C_CARD_EDGE, alpha);
        Render.roundedRect(context, cx, hy, cw, ROW_H, 11f, fade(C_CARD, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, "Бинд: Right Ctrl", cx + 14f, hy + 16f, 0.95f, fade(C_TEXT, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontSmall, "Открыть / закрыть это окно", cx + 14f, hy + 31f, 0.82f,
                fade(C_MUTED, alpha));
    }

    private void drawSlider(DrawContext context, float x, float y, float w, NumberSetting setting, String label, float alpha) {
        border(context, x, y, w, ROW_H, 11f, C_CARD_EDGE, alpha);
        Render.roundedRect(context, x, y, w, ROW_H, 11f, fade(C_CARD, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontNormal, label, x + 14f, y + 15f, 0.92f, fade(C_TEXT, alpha));
        GuiTextHelper.drawLeft(context, UIFont.fontSmall, String.format("%.2f", setting.getFloat()),
                x + w - 48f, y + 15f, 0.9f, fade(C_PURPLE_LT, alpha));

        float trackX = x + 14f, trackY = y + 28f, trackW = w - 28f, trackH = 5f;
        RenderContext ctx = Render.ctx(context);
        Render.roundedRect(ctx, trackX, trackY, trackW, trackH, trackH / 2f, fade(C_PREVIEW, alpha));
        float min = setting.getMin(), max = setting.getMax();
        float t = MathHelper.clamp((setting.getFloat() - min) / (max - min), 0f, 1f);
        Render.roundedRect(ctx, trackX, trackY, trackW * t, trackH, trackH / 2f, fade(C_PURPLE, alpha));
        float knobX = trackX + trackW * t;
        Render.roundedRect(ctx, knobX - 4f, trackY - 3f, 8f, trackH + 6f, 4f, fade(C_WHITE, alpha));
    }

    private void drawPreview(DrawContext context, Accessory acc, float bx, float by, float bw, float bh) {
        drawPreviewTex(context, acc.getTexture(), acc.getTexW(), acc.getTexH(), bx, by, bw, bh);
    }

    private void drawPreviewTex(DrawContext context, Identifier tex, int tw, int th,
                                float bx, float by, float bw, float bh) {
        float ar = (float) tw / th;
        float boxAr = bw / bh;
        float dw, dh;
        if (ar > boxAr) { dw = bw; dh = bw / ar; }
        else { dh = bh; dw = bh * ar; }
        int dx = Math.round(bx + (bw - dw) / 2f);
        int dy = Math.round(by + (bh - dh) / 2f);
        RenderSystem.enableBlend();
        context.drawTexture(RenderLayer::getGuiTextured, tex, dx, dy, 0f, 0f,
                Math.round(dw), Math.round(dh), tw, th, tw, th);
    }

    // ===== input =====
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        for (int i = 0; i < TAB_NAMES.length; i++) {
            float[] r = tabRect(i);
            if (hovered(mouseX, mouseY, r[0], r[1], r[2], r[3])) { tab = Tab.values()[i]; return true; }
        }
        float[] sr = siteRect();
        if (hovered(mouseX, mouseY, sr[0], sr[1], sr[2], sr[3])) { openSite(); return true; }

        List<Accessory> accessories = AccessoryManager.getAccessories();

        if (tab == Tab.EQUIP) {
            float[] m = masterRect();
            if (hovered(mouseX, mouseY, m[0], m[1], m[2], m[3])) {
                Accessories module = module();
                if (module != null) { module.toggle(); ConfigManager.requestAutoSave(); }
                return true;
            }
            for (int i = 0; i < accessories.size(); i++) {
                float[] r = cardRect(i);
                if (hovered(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
                    accessories.get(i).toggle();
                    ConfigManager.requestAutoSave();
                    return true;
                }
            }
        } else if (tab == Tab.MARKET) {
            float[] b = bannerRect();
            if (hovered(mouseX, mouseY, b[0], b[1], b[2], b[3])) { openSite(); return true; }
            for (int i = 0; i < accessories.size(); i++) {
                float[] r = cardRect(i);
                if (hovered(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
                    accessories.get(i).toggle();
                    ConfigManager.requestAutoSave();
                    return true;
                }
            }
            // клики по товарам-скинам инструментов
            for (int k = 0; k < PRODUCTS.length; k++) {
                float[] r = cardRect(accessories.size() + k);
                if (hovered(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
                    ToolSkinManager.toggleDragonSkin();
                    ConfigManager.requestAutoSave();
                    return true;
                }
            }
        } else {
            Accessories module = module();
            if (module == null) return super.mouseClicked(mouseX, mouseY, button);
            float cx = gridX(), cw = gridW(), y = contentTop();
            if (hovered(mouseX, mouseY, cx, y, cw, ROW_H)) {
                module.onlySelf.set(!module.onlySelf.get());
                ConfigManager.requestAutoSave();
                return true;
            }
            float sy1 = y + (ROW_H + ROW_GAP);
            float sy2 = sy1 + (ROW_H + ROW_GAP);
            if (hovered(mouseX, mouseY, cx, sy1, cw, ROW_H)) { draggingSlider = 0; applySlider(module.scale, cx, cw, mouseX); return true; }
            if (hovered(mouseX, mouseY, cx, sy2, cw, ROW_H)) { draggingSlider = 1; applySlider(module.yOffset, cx, cw, mouseX); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingSlider != -1) {
            Accessories module = module();
            if (module != null) {
                applySlider(draggingSlider == 0 ? module.scale : module.yOffset, gridX(), gridW(), mouseX);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingSlider != -1) {
            draggingSlider = -1;
            ConfigManager.requestAutoSave();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void applySlider(NumberSetting setting, float cx, float cw, double mouseX) {
        float trackX = cx + 14f;
        float trackW = cw - 28f;
        float t = MathHelper.clamp((float) ((mouseX - trackX) / trackW), 0f, 1f);
        float min = setting.getMin();
        float max = setting.getMax();
        float step = setting.getStep();
        float value = min + (max - min) * t;
        if (step > 0) value = Math.round(value / step) * step;
        setting.setValue(MathHelper.clamp(value, min, max));
    }

    private void openSite() {
        try {
            Util.getOperatingSystem().open(java.net.URI.create(SITE_URL));
        } catch (Throwable ignored) {
        }
    }

    private boolean hovered(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isCursorHovering(double mouseX, double mouseY) {
        return mouseX >= panelX && mouseX <= panelX + PANEL_W && mouseY >= panelY && mouseY <= panelY + PANEL_H;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
