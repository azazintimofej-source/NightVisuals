package fun.nightvisuals.gui;

import fun.nightvisuals.gui.utils.GuiDimHelper;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;

public class GUIBackground {

    private static final float PANEL_RADIUS = 22f;

    public void renderBlurred(RenderContext ctx, int width, int height,
                              float panelX, float panelY, float panelW, float panelH,
                              float alpha, float t, int accent) {

        int dimAlpha = (int) (0.24f * alpha * 255f);
        int dimColor = ColorUtils.withAlpha(0x000000, dimAlpha);

        GuiDimHelper.drawDimWithCutout(ctx, width, height,
                panelX, panelY, panelW, panelH,
                PANEL_RADIUS, dimColor);
    }

    @Deprecated
    public void render(RenderContext ctx, int width, int height, float alpha, float t, int accent) {
        renderBlurred(ctx, width, height, 0, 0, 0, 0, alpha, t, accent);
    }
}
