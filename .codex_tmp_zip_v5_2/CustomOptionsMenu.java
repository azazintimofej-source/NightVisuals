package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.*;import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;import fun.nightvisuals.render.effects.BlurRenderer;
import fun.nightvisuals.render.font.UIFont;import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.*;import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;import java.awt.Color;
public class CustomOptionsMenu extends Screen implements MenuDecorHost {
    private enum CT{START,END}
    private final Screen parent;private final GameOptions options;
    private boolean dSP,dSH,dEP,dEH;private long openTime;private float hF;private float[] bF;private float pF,wv;
    private int gT,gG,gW,gLX,gRX;
    public CustomOptionsMenu(Screen p,GameOptions o){super(new LiteralText("Options"));parent=p;options=o;}
    @Override protected void init(){UIFont.init();MenuState.ensureLoaded();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();
        openTime=System.currentTimeMillis();hF=0f;pF=0f;wv=0f;int cx=width/2;gT=Math.max(72,height/2-164);gW=200;gG=32;gLX=cx-gW-6;gRX=cx+6;
        addButton(new NVMenuButton(gLX,gT,gW,24,new LiteralText(MenuState.tr("Скин","Skin")),b->client.openScreen(new SkinOptionsScreen(this,options))));
        addButton(new NVMenuButton(gRX,gT,gW,24,new LiteralText(MenuState.tr("Звуки","Sounds")),b->client.openScreen(new SoundOptionsScreen(this,options))));
        addButton(new NVMenuButton(gLX,gT+gG,gW,24,new LiteralText(MenuState.tr("Видео","Video")),b->client.openScreen(new VideoOptionsScreen(this,options))));
        addButton(new NVMenuButton(gRX,gT+gG,gW,24,new LiteralText(MenuState.tr("Управление","Controls")),b->client.openScreen(new ControlsOptionsScreen(this,options))));
        addButton(new NVMenuButton(gLX,gT+gG*2,gW,24,new LiteralText(MenuState.tr("Чат","Chat")),b->client.openScreen(new ChatOptionsScreen(this,options))));
        addButton(new NVMenuButton(gRX,gT+gG*2,gW,24,new LiteralText(MenuState.tr("Мышь","Mouse")),b->client.openScreen(new MouseOptionsScreen(this,options))));
        addButton(new NVMenuButton(gLX,gT+gG*3,gW,24,new LiteralText(MenuState.tr("Язык","Language")),b->client.openScreen(new LanguageOptionsScreen(this,options,client.getLanguageManager()))));
        addButton(new NVMenuButton(gRX,gT+gG*3,gW,24,new LiteralText(MenuState.tr("Доступность","Accessibility")),b->client.openScreen(new AccessibilityOptionsScreen(this,options))));
        int fy=gT+gG*4+10,sw=108,sg=8,fx=cx-(sw*2+sg)/2;
        addButton(new NVMenuButton(fx,fy,sw,22,new LiteralText(MenuState.tr("Тема","Theme")),b->{MenuState.nextTheme();NVToastManager.show(MenuState.tr("Тема изменена","Theme changed"));init(client,width,height);},true));
        addButton(new NVMenuButton(fx+sw+sg,fy,sw,22,new LiteralText(MenuState.tr("Курсор","Cursor")+": "+MenuState.tr(MenuState.nvCursor()?"вкл":"выкл",MenuState.nvCursor()?"on":"off")),
                b->{MenuState.toggleNvCursor();MenuVisuals.updateCursorMode(this);NVToastManager.show(MenuState.tr("Курсор "+(MenuState.nvCursor()?"вкл":"выкл"),"Cursor "+(MenuState.nvCursor()?"on":"off")));init(client,width,height);},true));
        addButton(new NVMenuButton(cx-74,getBY(),148,22,new LiteralText(MenuState.tr("Назад","Back")),b->client.openScreen(parent),true));
        bF=new float[this.buttons.size()];}
    private void tick(float d){hF=Math.min(1f,hF+d*3.2f);pF=Math.min(1f,pF+d*2.4f);wv+=d;float el=(System.currentTimeMillis()-openTime)/1000f;for(int i=0;i<bF.length;i++)if(el>0.06f+i*0.05f)bF[i]=Math.min(1f,bF[i]+d*5f);}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+1.1f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){tick(d);renderBackground(m);NVRainRenderer.render(m,width,height,d,0.5f);
        for(int i=0;i<this.buttons.size();i++)this.buttons.get(i).setAlpha(eo(bF[i]));
        super.render(m,mx,my,d);
        float pa=eo(pF);int cx=width/2;float py=getPT();
        drawPE(m,cx-154f,py,144f,72f,MenuState.gradientStartColor(),MenuState.tr("Цвет 1","Color 1"),dSP||dSH,pa);
        drawPE(m,cx+10f,py,144f,72f,MenuState.gradientEndColor(),MenuState.tr("Цвет 2","Color 2"),dEP||dEH,pa);
        MenuVisuals.drawGradientPalettePreview(this,m,cx-154f,py+110f);
        NVToastManager.render(m,width);
        MenuVisuals.drawCursorGlow(this,m,mx,my);}
    private void drawPE(MatrixStack m,float x,float y,float w,float ph,int col,String lbl,boolean act,float al){
        MenuState.ThemePreset th=MenuState.theme();float h=102f;
        Render.shadow(m,x-2,y-2,w+4,h+4,14f,ColorUtils.withAlpha(0xFF000000,0.20f*al));
        Render.roundedRect(m,x,y,w,h,14f,ColorUtils.withAlpha(th.panelColor,0.85f*al));
        Render.roundedBorder(m,x,y,w,h,14f,1f,ColorUtils.withAlpha(act?th.accent:th.panelEdge,(act?0.90f:0.55f)*al));
        MenuVisuals.drawScaledText(m,UIFont.fontBold,lbl,x+8,y+10,0.68f,ColorUtils.withAlpha(0xFFE9EEFF,al));
        Render.roundedRect(m,x+w-28,y+8,18,18,5,col);
        ColorPickerDrawer.drawPicker(m,x+8,y+28,w-16,ph-10,col);ColorPickerDrawer.drawHueSlider(m,x+8,y+28+ph-2,w-16,8);
        float[] hsb=Color.RGBtoHSB((col>>16)&0xFF,(col>>8)&0xFF,col&0xFF,null);
        float px=x+8+hsb[1]*(w-16),py2=y+28+(1-hsb[2])*(ph-10);
        Render.shadow(m,px-4,py2-4,8,8,4,ColorUtils.withAlpha(0xFF000000,0.3f));
        Render.roundedRect(m,px-3,py2-3,6,6,3,0xFFFFFFFF);
        float hx=x+8+hsb[0]*(w-16);Render.shadow(m,hx-3,y+28+ph-5,6,14,3,ColorUtils.withAlpha(0xFF000000,0.25f));
        Render.roundedRect(m,hx-2,y+28+ph-4,4,12,2,0xFFFFFFFF);}
    @Override public boolean mouseClicked(double mx,double my,int b){if(super.mouseClicked(mx,my,b))return true;
        dSP=inP(mx,my,true);dSH=inH(mx,my,true);dEP=inP(mx,my,false);dEH=inH(mx,my,false);
        if(dSP||dSH){uC(mx,my,CT.START,dSP);return true;}if(dEP||dEH){uC(mx,my,CT.END,dEP);return true;}return false;}
    @Override public boolean mouseDragged(double mx,double my,int b,double dx,double dy){
        if(dSP||dSH){uC(mx,my,CT.START,dSP);return true;}if(dEP||dEH){uC(mx,my,CT.END,dEP);return true;}return super.mouseDragged(mx,my,b,dx,dy);}
    @Override public boolean mouseReleased(double mx,double my,int b){dSP=dSH=dEP=dEH=false;return super.mouseReleased(mx,my,b);}
    private boolean inP(double mx,double my,boolean s){float x=s?width/2f-154f:width/2f+10f;return in(mx,my,x+8,getPT()+28,128,62);}
    private boolean inH(double mx,double my,boolean s){float x=s?width/2f-154f:width/2f+10f;return in(mx,my,x+8,getPT()+98,128,8);}
    private void uC(double mx,double my,CT t,boolean p){int c=t==CT.START?MenuState.gradientStartColor():MenuState.gradientEndColor();
        float[] hsb=Color.RGBtoHSB((c>>16)&0xFF,(c>>8)&0xFF,c&0xFF,null);float bx=t==CT.START?width/2f-146f:width/2f+18f;float py=getPT()+28;
        if(p){float s=cl((float)((mx-bx)/128f)),b=cl(1f-(float)((my-py)/62f));aC(t,Color.HSBtoRGB(hsb[0],s,b));}else{float h=cl((float)((mx-bx)/128f));aC(t,Color.HSBtoRGB(h,hsb[1],hsb[2]));}}
    private void aC(CT t,int rgb){if(t==CT.START)MenuState.setGradientStartColor(rgb);else MenuState.setGradientEndColor(rgb);}
    private float getPT(){return gT+gG*4+10+34f;}private int getBY(){return(int)(getPT()+132f);}
    private boolean in(double mx,double my,float x,float y,float w,float h){return mx>=x&&mx<=x+w&&my>=y&&my<=y+h;}
    private float cl(float v){return Math.max(0f,Math.min(1f,v));}
    private static float eo(float t){return 1f-(1f-t)*(1f-t)*(1f-t);}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}
