package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.*;import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.effects.BlurRenderer;import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.ConnectScreen;import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.*;import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;
public class NVConnectScreen extends Screen {
    private final Screen parent;private final String address;private long openTime;private boolean started;
    public NVConnectScreen(Screen p,String a){super(new LiteralText("Connecting"));parent=p;address=a!=null?a:"";}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();openTime=System.currentTimeMillis();
        addButton(new NVMenuButton(width/2-74,(int)(height*0.83f),148,22,new LiteralText(MenuState.tr("Отмена","Cancel")),b->{if(client!=null)client.openScreen(parent);},true));
        if(!started&&client!=null){started=true;ServerAddress sa=ServerAddress.parse(address);ServerInfo info=new ServerInfo(address,address,false);ConnectScreen.connect(this,client,sa,info);}}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+5f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){renderBackground(m);NVRainRenderer.render(m,width,height,d,0.4f);
        NVConnectingOverlay.render(this,m,mx,my,d,(System.currentTimeMillis()-openTime)/1000f,MenuState.tr("Подключение","Connecting"),address);
        super.render(m,mx,my,d);MenuVisuals.drawCursorGlow(this,m,mx,my);}
    @Override public boolean shouldCloseOnEsc(){return true;}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}