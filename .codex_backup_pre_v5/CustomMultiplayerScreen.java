package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.gui.utils.NVRainRenderer;
import fun.nightvisuals.render.Render;import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.effects.BlurRenderer;import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;
public class CustomMultiplayerScreen extends Screen implements MenuDecorHost {
    private final Screen parent;private long openTime;private float hF;private float[] rF;
    public CustomMultiplayerScreen(Screen p){super(new LiteralText("Multiplayer"));parent=p;}
    @Override protected void init(){UIFont.init();MenuVisuals.updateCursorMode(this);this.buttons.clear();this.children.clear();NVRainRenderer.reset();openTime=System.currentTimeMillis();hF=0f;
        int cx=width/2,cw=340,sx=cx-cw/2,sy=height/2-56,rh=38;
        asc(sx,sy,cw,MenuState.tr("Холи Ворлд","HolyWorld"),"play.holyworld.ru");
        asc(sx,sy+rh,cw,"FunTime","mc.funtime.su");asc(sx,sy+rh*2,cw,"ReallyWorld","mc.reallyworld.ru");
        addButton(new NVMenuButton(cx-120,sy+rh*3+20,240,26,new LiteralText(MenuState.tr("Полный список","Full server list")),b->client.openScreen(new CustomServerListScreen(this))));
        addButton(new NVMenuButton(cx-74,sy+rh*3+58,148,22,new LiteralText(MenuState.tr("Назад","Back")),b->client.openScreen(parent),true));
        rF=new float[this.buttons.size()];}
    private void asc(int x,int y,int w,String n,String a){addButton(new NVMenuButton(x,y,w-96,30,new LiteralText(n+"  §7"+a),b->cn(a)));addButton(new NVMenuButton(x+w-88,y,88,30,new LiteralText(MenuState.tr("Войти","Join")),b->cn(a),true));}
    private void cn(String a){if(client!=null)client.openScreen(new NVConnectScreen(this,a));}
    private void tick(float d){hF=Math.min(1f,hF+d*3f);float el=(System.currentTimeMillis()-openTime)/1000f;for(int i=0;i<rF.length;i++)if(el>0.10f+i*0.08f)rF[i]=Math.min(1f,rF[i]+d*5f);}
    @Override public void renderBackground(MatrixStack m){MenuVisuals.drawBackground(this,m,System.currentTimeMillis()/1000f+4.7f);BlurRenderer.drawFullScreen(Render.ctx(m),28f);}
    @Override public void render(MatrixStack m,int mx,int my,float d){tick(d);renderBackground(m);NVRainRenderer.render(m,width,height,d,0.7f);
        MenuVisuals.drawHeaderAnimated(this,m,MenuState.tr("Сетевая игра","Multiplayer"),MenuState.tr("Быстрый вход","Quick access"),eo(hF));
        for(int i=0;i<this.buttons.size();i++)this.buttons.get(i).setAlpha(eo(rF[i]));
        super.render(m,mx,my,d);MenuVisuals.drawTopRightInfo(this,m);MenuVisuals.drawCursorGlow(this,m,mx,my);}
    private static float eo(float t){return 1f-(1f-t)*(1f-t)*(1f-t);}
    @Override public void removed(){MenuVisuals.restoreSystemCursor();super.removed();}
}