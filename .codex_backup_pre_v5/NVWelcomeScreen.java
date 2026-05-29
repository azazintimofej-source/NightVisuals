package fun.nightvisuals.gui;
import fun.nightvisuals.gui.menu.*;import fun.nightvisuals.render.Render;import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.effects.GlowRenderer;import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.util.math.MatrixStack;import net.minecraft.text.LiteralText;
public class NVWelcomeScreen extends Screen {
    private long openTime;private int lastVis;private int spC;private static final int MSP=50;
    private final float[] spX=new float[MSP],spY=new float[MSP],spVX=new float[MSP],spVY=new float[MSP],spL=new float[MSP],spS=new float[MSP];
    private static final String T="Добро Пожаловать",SUB="B Night Visuals";
    private static final int TL=22;private final float[] trX=new float[TL],trY=new float[TL];private int trH;private boolean trF;
    public NVWelcomeScreen(){super(new LiteralText("Welcome"));}
    @Override protected void init(){UIFont.init();openTime=System.currentTimeMillis();trH=0;trF=false;spC=0;lastVis=0;}
    private int ink(){return MenuState.theme().accent;}
    private int inkD(){int c=ink();return 0xFF000000|(Math.max(0,((c>>16)&0xFF)-40)<<16)|(Math.max(0,((c>>8)&0xFF)-40)<<8)|Math.max(0,(c&0xFF)-40);}
    private int inkG(){int c=ink();return 0xFF000000|(Math.min(255,((c>>16)&0xFF)+20)<<16)|(Math.min(255,((c>>8)&0xFF)+20)<<8)|Math.min(255,(c&0xFF)+20);}
    @Override public void render(MatrixStack m,int mx,int my,float d){
        float el=(System.currentTimeMillis()-openTime)/1000f;Render.fill(m,0,0,width,height,0xFF000000);
        int tot=T.length();float prog=Math.min(1f,el/3.2f),fC=prog*tot;int vis=(int)fC;float fr=fC-vis;
        float br=el<3.2f?0.55f:el<3.8f?0.55f+(el-3.2f)/0.6f*0.45f:1f;
        float fa=el<5.6f?1f:el<6.6f?1f-(el-5.6f)/1f:0f;float ta=br*fa;
        float cx=width/2f,cy=height/2f-16f,cW=12.5f*1.4f,tW=tot*cW,sX=cx-tW/2f,tY=cy;
        if(vis>0&&ta>0)MenuVisuals.drawCenteredScaledText(m,UIFont.fontBold,T.substring(0,Math.min(vis,tot)),cx,tY,1.4f,ColorUtils.withAlpha(ink(),ta*0.95f));
        if(vis<tot&&el<3.2f&&ta>0){String ch=T.substring(vis,vis+1);if(!ch.equals(" ")){float chX=sX+vis*cW+cW/2f;MenuVisuals.drawCenteredScaledText(m,UIFont.fontBold,ch,chX,tY,1.4f,ColorUtils.withAlpha(ink(),fr*ta*0.95f));}}
        float pX=sX+fC*cW,pY=tY+8f;if(el<3.2f){pY+=(float)Math.sin(el*14f)*1f;pX+=(float)Math.cos(el*10f)*0.5f;}
        if(el<3.2f&&ta>0){trX[trH]=pX;trY[trH]=pY;trH=(trH+1)%TL;if(!trF&&trH==0)trF=true;
            int cnt=trF?TL:trH;for(int i=0;i<cnt-1;i++){int idx=(trH-cnt+i+TL)%TL,nx=(idx+1)%TL;float age=(float)i/cnt;
                Render.line(m,trX[idx],trY[idx],trX[nx],trY[nx],0.4f+age*1.8f,ColorUtils.withAlpha(inkD(),age*age*0.30f*ta));}
            GlowRenderer.drawGlow(m,pX-5f,pY-5f,10f,10f,7f,ColorUtils.withAlpha(inkG(),0.20f*ta));
            Render.roundedRect(m,pX-1.5f,pY-1.5f,3f,3f,1.5f,ColorUtils.withAlpha(ink(),0.85f*ta));}
        if(vis>lastVis&&el<3.2f){for(int s=0;s<2&&spC<MSP;s++){int i=spC++;spX[i]=pX;spY[i]=pY;spVX[i]=(float)(Math.random()-0.5)*45f;spVY[i]=(float)(Math.random()-0.65)*40f;spL[i]=0.5f+(float)Math.random()*0.3f;spS[i]=0.6f+(float)Math.random()*1.2f;}lastVis=vis;}
        for(int i=0;i<spC;i++){spL[i]-=d;if(spL[i]<=0)continue;spX[i]+=spVX[i]*d;spY[i]+=spVY[i]*d;spVY[i]+=70f*d;spVX[i]*=0.96f;
            Render.roundedRect(m,spX[i]-spS[i],spY[i]-spS[i],spS[i]*2,spS[i]*2,spS[i],ColorUtils.withAlpha(inkG(),Math.max(0,spL[i]/0.6f)*0.30f*fa));}
        if(ta>0&&vis>0){float uS=sX+2f,uE=sX+Math.min(fC,tot)*cW-2f,uY=tY+22f;
            for(float ux=uS;ux<uE-1f;ux+=1.5f){float u1=uY+(float)Math.sin(ux*0.12f+el*2.5f)*1f,u2=uY+(float)Math.sin((ux+1.5f)*0.12f+el*2.5f)*1f;
                Render.line(m,ux,u1,ux+1.5f,u2,1.6f-Math.abs(ux-cx)/(tW/2f)*0.6f,ColorUtils.withAlpha(inkD(),0.22f*ta));}}
        if(el>3.2f&&fa>0){float gT=Math.min(1f,(el-3.2f)/1f),pu=(float)(0.5+0.5*Math.sin(el*2.5));
            GlowRenderer.drawGlow(m,cx-tW/2f-24f,cy-24f,tW+48f,56f,36f,ColorUtils.withAlpha(inkG(),(0.04f+gT*0.06f+pu*0.03f)*fa));}
        if(el>3.8f&&fa>0){float sT=el<4.6f?(el-3.8f)/0.8f:1f;float sA=sT*fa*0.75f,sY2=tY+42f+(1f-sT)*10f;
            MenuVisuals.drawCenteredScaledText(m,UIFont.fontSmall,SUB,cx,sY2,0.9f,ColorUtils.withAlpha(0xFFB0B8D0,sA));}
        if(el>=6.8f&&client!=null)client.openScreen(new IntroContinueScreen());}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public boolean keyPressed(int k,int s,int mod){if(client!=null){client.openScreen(new IntroContinueScreen());return true;}return super.keyPressed(k,s,mod);}
    @Override public boolean mouseClicked(double mx,double my,int b){if(client!=null){client.openScreen(new IntroContinueScreen());return true;}return super.mouseClicked(mx,my,b);}
}
