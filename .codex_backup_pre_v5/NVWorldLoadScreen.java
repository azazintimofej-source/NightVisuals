package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.*;import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.effects.BlurRenderer;import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;
public class NVWorldLoadScreen extends Screen {
    private final String worldName;private long openTime;
    public NVWorldLoadScreen(String n){super(new LiteralText("Loading"));worldName=n!=null?n:"";}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);NVRainRenderer.reset();openTime=System.currentTimeMillis();}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+8f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){renderBackground(m);NVRainRenderer.render(m,width,height,d,0.4f);
        NVConnectingOverlay.render(this,m,mx,my,d,(System.currentTimeMillis()-openTime)/1000f,MenuState.tr("Загрузка мира","Loading world"),worldName);
        MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}