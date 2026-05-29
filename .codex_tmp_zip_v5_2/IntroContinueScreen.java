package fun.nightvisuals.gui;

import fun.nightvisuals.gui.menu.MenuVisuals;
import fun.nightvisuals.gui.menu.NVMenuButton;
import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.effects.BlurRenderer;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public class IntroContinueScreen extends Screen {
    private long openTime;
    private float sceneFade, titleFade, subFade, blurAmt;
    private static final float BLUR_T = 28f;

    public IntroContinueScreen() { super(new LiteralText("NightVisuals")); }

    @Override protected void init() {
        UIFont.init(); MenuVisuals.updateCursorMode(this);
        this.buttons.clear(); this.children.clear(); NVRainRenderer.reset();
        openTime = System.currentTimeMillis(); sceneFade=0f; titleFade=0f; subFade=0f; blurAmt=0f;
        boolean c = MenuVisuals.isCompactMenuLayout(this);
        int bw=c?200:260, bh=c?30:38;
        addButton(new NVMenuButton(width/2-bw/2,(int)(height*(c?0.68f:0.71f)),bw,bh,
                new LiteralText("Нажмите пробел"),b->proceed(),true));
    }

    private void tick(float d) {
        float el=(System.currentTimeMillis()-openTime)/1000f;
        sceneFade=Math.min(1f,sceneFade+d*1.2f);
        titleFade=el>0.6f?Math.min(1f,titleFade+d*1.8f):0f;
        subFade=el>1.2f?Math.min(1f,subFade+d*2f):0f;
        blurAmt=Math.min(BLUR_T,blurAmt+d*BLUR_T*0.8f);
    }

    @Override public void render(MatrixStack m, int mx, int my, float d) {
        tick(d); float el=(System.currentTimeMillis()-openTime)/1000f;
        MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f);
        BlurRenderer.drawFullScreen(Render.ctx(m),blurAmt);
        float dark=1f-(1f-sceneFade)*(1f-sceneFade);
        if(1f-dark>0.001f) Render.fill(m,0,0,width,height,ColorUtils.withAlpha(0xFF000000,1f-dark));
        NVRainRenderer.render(m,width,height,d,sceneFade*0.7f);
        float ta=1f-(1f-titleFade)*(1f-titleFade), ty=height*0.30f+(1f-ta)*20f;
        MenuVisuals.drawCenteredScaledText(m,UIFont.fontBold,"NightVisuals",width/2f,ty,1.8f,ColorUtils.withAlpha(0xFFFFFFFF,ta));
        float sa=1f-(1f-subFade)*(1f-subFade);
        MenuVisuals.drawCenteredScaledText(m,UIFont.fontSmall,"Кастомное меню",width/2f,ty+40f,0.82f,ColorUtils.withAlpha(0xFFB0B8D0,sa));
        float pulse=(float)(0.5+0.5*Math.sin(el*2.2));
        if(!this.buttons.isEmpty()){var btn=this.buttons.get(0);float ba=Math.min(1f,Math.max(0f,(el-1.5f)*1.5f));btn.setAlpha(ba);
            if(ba>0.1f)GlowRenderer.drawGlow(m,btn.x-10f,btn.y-8f,btn.getWidth()+20f,btn.getHeight()+16f,30f,ColorUtils.withAlpha(MenuVisuals.accentColor(),(0.05f+pulse*0.08f)*ba));}
        super.render(m,mx,my,d); MenuVisuals.drawCursorGlow(this,m,mx,my);
    }

    @Override public boolean keyPressed(int k,int s,int mod) {
        if(k==GLFW.GLFW_KEY_SPACE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){proceed();return true;}
        return super.keyPressed(k,s,mod);
    }
    private void proceed(){if(client!=null)client.openScreen(new CustomMainMenu());}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}
