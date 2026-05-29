package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.*;import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;import fun.nightvisuals.render.effects.*;import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;
public class NVFunTimeLoadScreen extends Screen {
    private long openTime;
    public NVFunTimeLoadScreen(){super(new LiteralText("FunTime"));}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);NVRainRenderer.reset();openTime=System.currentTimeMillis();}
    @Override public void render(MatrixStack m,int mx,int my,float d){
        MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+3f);
        BlurRenderer.drawFullScreen(Render.ctx(m),32f);
        NVRainRenderer.render(m,width,height,d,0.3f);
        float el=(System.currentTimeMillis()-openTime)/1000f;
        float cx=width/2f,cy=height/2f-30f;
        MenuState.ThemePreset th=MenuState.theme();int ac=th.accent;
        float dim=Math.min(0.5f,el*2f);Render.fill(m,0,0,width,height,ColorUtils.withAlpha(0xFF000000,dim));
        /* crescent moon that fills into full moon */
        float moonR=28f;float fill=Math.min(1f,el/8f);
        float crescentOff=moonR*(1f-fill)*0.7f;
        /* full circle bg */
        Render.roundedRect(m,cx-moonR,cy-moonR,moonR*2,moonR*2,moonR,ColorUtils.withAlpha(ac,0.12f+fill*0.15f));
        /* crescent shadow (moves left as moon fills) */
        if(fill<0.95f)Render.roundedRect(m,cx-moonR-crescentOff,cy-moonR,moonR*2,moonR*2,moonR,ColorUtils.withAlpha(0xFF000000,0.7f*(1f-fill)));
        /* glow */
        GlowRenderer.drawGlow(m,cx-moonR-8,cy-moonR-8,moonR*2+16,moonR*2+16,moonR+8,ColorUtils.withAlpha(ac,0.06f+fill*0.08f));
        /* small NV labels floating toward moon */
        for(int i=0;i<6;i++){
            float angle=el*0.3f+i*(float)(Math.PI/3);
            float dist=60f+30f*(1f-fill)-el*2f+i*8f;
            if(dist<0)dist=0;
            float nx=cx+(float)Math.cos(angle)*dist;
            float ny=cy+(float)Math.sin(angle)*dist;
            float na=Math.max(0f,Math.min(0.4f,(dist/60f)*0.4f));
            MenuVisuals.drawCenteredScaledText(m,UIFont.fontSmall,"NV",nx,ny,0.5f,ColorUtils.withAlpha(ac,na));}
        /* spinner ring below moon */
        float spinY=cy+moonR+24f;
        for(int i=0;i<24;i++){
            float a=el*2.5f+(float)i/24*(float)(Math.PI*2);
            float sx=cx+(float)Math.cos(a)*14f,sy=spinY+(float)Math.sin(a)*14f;
            float sa=(float)i/24;sa=sa*sa*0.7f;
            Render.roundedRect(m,sx-1.2f,sy-1.2f,2.4f,2.4f,1.2f,ColorUtils.withAlpha(ac,sa));}
        /* text */
        float ty=spinY+28f;int dc=((int)(el/0.35f))%4;String dots=dc==0?"":"." .repeat(dc);
        MenuVisuals.drawCenteredScaledText(m,UIFont.fontBold,MenuState.tr("Подключение","Connecting")+dots,cx,ty,1f,ColorUtils.withAlpha(0xFFFFFFFF,0.9f));
        MenuVisuals.drawCenteredScaledText(m,UIFont.fontSmall,"mc.funtime.su",cx,ty+20f,0.7f,ColorUtils.withAlpha(0xFF8890AA,0.65f));
        MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public boolean shouldCloseOnEsc(){return true;}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}
