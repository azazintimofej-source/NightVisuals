package fun.nightvisuals.gui;

import fun.nightvisuals.gui.menu.*;
import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.effects.BlurRenderer;
import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

public class CustomMainMenu extends Screen implements MenuDecorHost {
    private long openTime; private float panelSlide, brandPop; private float[] btnProg;
    private static final float PS=3f,BS=2.2f,BTS=5.5f,BST=0.065f,BLUR=28f,PR=18f;

    public CustomMainMenu(){super(new LiteralText(MenuVisuals.BRAND_TITLE));}

    @Override protected void init(){
        UIFont.init();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();
        openTime=System.currentTimeMillis();panelSlide=0f;brandPop=0f;
        boolean c=MenuVisuals.isCompactMenuLayout(this);
        int pw=Math.min(c?210:290,(int)(width*(c?0.40f:0.25f)));
        int px=Math.max(c?12:30,(int)(width*(c?0.04f:0.07f)));
        int py=Math.max(c?40:68,height/2-(c?136:144));
        int bw=pw-(c?30:40),bh=c?24:32,g=c?6:8,bx=px+(c?15:20),top=py+(c?64:106);
        addButton(new NVMenuButton(bx,top,bw,bh,new LiteralText(MenuState.tr("Одиночная игра","Singleplayer")),b->client.openScreen(new CustomWorldSelectScreen(this))));
        addButton(new NVMenuButton(bx,top+(bh+g),bw,bh,new LiteralText(MenuState.tr("Сетевая игра","Multiplayer")),b->client.openScreen(new CustomMultiplayerScreen(this))));
        addButton(new NVMenuButton(bx,top+(bh+g)*2,bw,bh,new LiteralText(MenuState.tr("Настройки","Options")),b->client.openScreen(new CustomOptionsMenu(this,client.options))));
        addButton(new NVMenuButton(bx,top+(bh+g)*3,bw,bh,new LiteralText(MenuState.tr("Меню визуала","Visual menu")),b->client.openScreen(new CsGUI())));
        int sw=c?48:66,sg=c?5:7,fy=top+(bh+g)*4+(c?12:18);
        addButton(new NVMenuButton(bx,fy,sw,20,new LiteralText(MenuState.tr("Тема","Theme")),b->{MenuState.nextTheme();init(client,width,height);},true));
        addButton(new NVMenuButton(bx+sw+sg,fy,sw,20,new LiteralText(MenuState.tr("Язык","Lang")),b->client.openScreen(new CustomLanguageMenu(this)),true));
        addButton(new NVMenuButton(bx+(sw+sg)*2,fy,sw,20,new LiteralText(MenuState.tr("Выход","Quit")),b->client.scheduleStop(),true));
        btnProg=new float[this.buttons.size()];
    }

    private void tick(float d){float el=(System.currentTimeMillis()-openTime)/1000f;
        panelSlide=Math.min(1f,panelSlide+d*PS);brandPop=Math.min(1f,brandPop+d*BS);
        for(int i=0;i<btnProg.length;i++)if(el>0.15f+i*BST)btnProg[i]=Math.min(1f,btnProg[i]+d*BTS);}

    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f);BlurRenderer.drawFullScreen(Render.ctx(m),BLUR);}

    @Override public void render(MatrixStack m,int mx,int my,float d){
        tick(d);renderBackground(m);NVRainRenderer.render(m,width,height,d,0.8f);
        float e=eOB(panelSlide);boolean c=MenuVisuals.isCompactMenuLayout(this);
        int pw=Math.min(c?210:290,(int)(width*(c?0.40f:0.25f)));
        int px=Math.max(c?12:30,(int)(width*(c?0.04f:0.07f)));
        int py=Math.max(c?40:68,height/2-(c?136:144));int ph=c?290:370;
        float dx=px-(1f-e)*80f,a=e*0.78f;MenuState.ThemePreset th=MenuState.theme();
        Render.shadow(m,dx-6f,py-6f,pw+12f,ph+12f,28f,ColorUtils.withAlpha(0xFF000000,0.32f*e));
        Render.roundedRect(m,dx,py,pw,ph,PR,ColorUtils.withAlpha(th.panelColor,a));
        Render.roundedBorder(m,dx,py,pw,ph,PR,1f,ColorUtils.withAlpha(th.panelEdge,e*0.45f));
        Render.roundedRect(m,dx+14f,py+3f,pw-28f,2.5f,1.2f,ColorUtils.withAlpha(th.accent,e*0.55f));
        MenuVisuals.drawMainBrandScaled(this,m,System.currentTimeMillis()/1000f,dx,py,eOB(brandPop));
        for(int i=0;i<this.buttons.size();i++){float p=eOC(btnProg[i]);this.buttons.get(i).setAlpha(p);this.buttons.get(i).y+=(int)((1f-p)*14f);}
        super.render(m,mx,my,d);
        for(int i=0;i<this.buttons.size();i++){float p=eOC(btnProg[i]);this.buttons.get(i).y-=(int)((1f-p)*14f);}
        MenuVisuals.drawTopRightInfo(this,m);MenuVisuals.drawCursorGlow(this,m,mx,my);
    }
    private static float eOC(float t){return 1f-(1f-t)*(1f-t)*(1f-t);}
    private static float eOB(float t){float c=1.70158f;return 1f+(c+1f)*(float)Math.pow(t-1,3)+c*(float)Math.pow(t-1,2);}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}
