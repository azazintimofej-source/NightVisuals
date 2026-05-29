package fun.nightvisuals.gui.utils;

import fun.nightvisuals.gui.menu.MenuState;
import fun.nightvisuals.gui.menu.MenuVisuals;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;

public final class NVConnectingOverlay {
    private NVConnectingOverlay() {}
    private static final int HP = 16;
    private static final float HW = 50f, HH = 60f, HS = 3f;
    private static final float DSM = 1.5f, DSX = 4f;
    private static final float BW = 160f, BH = 2.5f;
    private static final int WS = 36;

    public static void render(Screen s, MatrixStack m, int mx, int my, float d,
                              float el, String title, String sub) {
        int w=s.width, h=s.height; float cx=w/2f, cy=h/2f-28f;
        MenuState.ThemePreset th = MenuState.theme(); int ac = th.accent;
        float dim = Math.min(0.55f, el*2.2f);
        Render.fill(m, 0, 0, w, h, ColorUtils.withAlpha(0xFF000000, dim));
        for (int i=0;i<HP;i++) {
            float t=(float)i/(HP-1), ph=el*HS+t*(float)(Math.PI*2.5);
            float s1=(float)Math.sin(ph), s2=(float)Math.sin(ph+Math.PI);
            float x1=cx+s1*HW*0.5f, x2=cx+s2*HW*0.5f, y=cy-HH/2f+t*HH;
            float d1=(s1+1f)/2f, d2=(s2+1f)/2f;
            float sz1=DSM+d1*(DSX-DSM), sz2=DSM+d2*(DSX-DSM);
            Render.roundedRect(m,x1-sz1,y-sz1,sz1*2,sz1*2,sz1,ColorUtils.withAlpha(ac,0.25f+d1*0.65f));
            Render.roundedRect(m,x2-sz2,y-sz2,sz2*2,sz2*2,sz2,ColorUtils.withAlpha(0xFFFFFFFF,(0.25f+d2*0.65f)*0.6f));
            if(i%3==0) Render.line(m,x1,y,x2,y,0.6f,ColorUtils.withAlpha(ac,0.06f+0.06f*(float)Math.sin(el*2f+i)));
        }
        float br=(float)(0.5+0.5*Math.sin(el*2.5));
        GlowRenderer.drawGlow(m,cx-20f,cy-20f,40f,40f,24f,ColorUtils.withAlpha(ac,0.06f+br*0.08f));
        float ty=cy+HH/2f+30f;
        int dc=((int)(el/0.35f))%4; String dots=dc==0?"":"." .repeat(dc);
        MenuVisuals.drawCenteredScaledText(m,UIFont.fontBold,title+dots,cx,ty,1.05f,ColorUtils.withAlpha(0xFFFFFFFF,0.92f));
        if(sub!=null&&!sub.isEmpty()) MenuVisuals.drawCenteredScaledText(m,UIFont.fontSmall,sub,cx,ty+22f,0.72f,ColorUtils.withAlpha(0xFF8890AA,0.7f));
        float bx=cx-BW/2f, by=ty+(sub!=null&&!sub.isEmpty()?48f:34f);
        Render.roundedRect(m,bx,by,BW,BH,1.2f,ColorUtils.withAlpha(0xFFFFFFFF,0.05f));
        for(int si=0;si<WS;si++){float sx=bx+(float)si/WS*BW,sw=BW/WS+0.5f;
            float wv=(float)Math.sin(el*5f-(float)si/WS*Math.PI*4);
            Render.roundedRect(m,sx,by,sw,BH,0.8f,ColorUtils.withAlpha(ac,0.12f+0.30f*(wv*0.5f+0.5f)));}
    }
}
