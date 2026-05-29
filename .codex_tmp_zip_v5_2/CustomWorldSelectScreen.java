package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;import fun.nightvisuals.render.effects.BlurRenderer;
import fun.nightvisuals.render.font.UIFont;import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
public class CustomWorldSelectScreen extends Screen implements MenuDecorHost {
    private final Screen parent;private float fade;
    public CustomWorldSelectScreen(Screen p){super(new LiteralText("Singleplayer"));parent=p;}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();fade=0f;
        addButton(new NVMenuButton(width/2-120,height/2-28,240,30,new LiteralText(MenuState.tr("Открыть список миров","Open world list")),b->client.openScreen(new SelectWorldScreen(this))));
        addButton(new NVMenuButton(width/2-74,height/2+18,148,22,new LiteralText(MenuState.tr("Назад","Back")),b->client.openScreen(parent),true));}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+2.3f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){fade=Math.min(1f,fade+d*3.6f);float e=1f-(1f-fade)*(1f-fade)*(1f-fade);renderBackground(m);NVRainRenderer.render(m,width,height,d,0.7f);
        MenuVisuals.drawHeaderAnimated(this,m,MenuState.tr("Одиночная игра","Singleplayer"),MenuState.tr("Чистый экран","Clean screen"),e);
        for(var btn:this.buttons)btn.setAlpha(e);super.render(m,mx,my,d);MenuVisuals.drawTopRightInfo(this,m);MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}