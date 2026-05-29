package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;import fun.nightvisuals.render.effects.BlurRenderer;
import fun.nightvisuals.render.font.UIFont;import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;import java.lang.reflect.*;
public class CustomLanguageMenu extends Screen implements MenuDecorHost {
    private final Screen parent;private float fade;
    public CustomLanguageMenu(Screen p){super(new LiteralText("Language"));parent=p;}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();fade=0f;
        int cx=width/2,cy=height/2-20;
        addButton(new NVMenuButton(cx-100,cy,200,30,new LiteralText("Русский"),b->{MenuState.setLanguage(MenuState.Language.RU);aL("ru_ru");client.openScreen(parent);}));
        addButton(new NVMenuButton(cx-100,cy+40,200,30,new LiteralText("English"),b->{MenuState.setLanguage(MenuState.Language.EN);aL("en_us");client.openScreen(parent);}));
        addButton(new NVMenuButton(cx-74,cy+90,148,22,new LiteralText(MenuState.tr("Назад","Back")),b->client.openScreen(parent),true));}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+0.4f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){fade=Math.min(1f,fade+d*3.6f);float e=1f-(1f-fade)*(1f-fade)*(1f-fade);renderBackground(m);NVRainRenderer.render(m,width,height,d,0.6f);
        MenuVisuals.drawHeaderAnimated(this,m,MenuState.tr("Язык","Language"),MenuState.tr("Русский и English","Russian and English"),e);
        for(var btn:this.buttons)btn.setAlpha(e);super.render(m,mx,my,d);MenuVisuals.drawTopRightInfo(this,m);MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
    private void aL(String c){MinecraftClient mc=MinecraftClient.getInstance();if(mc==null||mc.options==null)return;
        try{Field f=mc.options.getClass().getDeclaredField("language");f.setAccessible(true);f.set(mc.options,c);}catch(Throwable ignored){}
        try{Method m=mc.options.getClass().getMethod("write");m.invoke(mc.options);}catch(Throwable ignored){}
        try{mc.reloadResources();}catch(Throwable ignored){}}
}