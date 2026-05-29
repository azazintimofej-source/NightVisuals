package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;import fun.nightvisuals.render.effects.BlurRenderer;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.util.math.MatrixStack;
public class CustomServerListScreen extends MultiplayerScreen implements MenuDecorHost {
    private float fade;
    public CustomServerListScreen(Screen p){super(p);}
    @Override protected void init(){super.init();MenuVisuals.updateCursorMode(this);NVRainRenderer.reset();fade=0f;}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+6.1f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){fade=Math.min(1f,fade+d*3f);super.render(m,mx,my,d);NVRainRenderer.render(m,width,height,d,0.6f);MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}