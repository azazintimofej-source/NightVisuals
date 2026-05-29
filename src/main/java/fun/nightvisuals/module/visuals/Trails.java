package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.effects.GhostCloudTrailRenderer;
import fun.nightvisuals.render.effects.trails.*;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.*;

@ModuleRegister(
        name = "Trails",
        description = "След за вашей спиной",
        category = Module.Category.VISUALS
)
public class Trails extends Module {

    public final ModeSetting    mode          = new ModeSetting("Режим", "Призрак", "Призрак", "Обычный", "Частицы");
    public final BooleanSetting useGradient   = new BooleanSetting("Градиент", true);
    public final ColorSetting   singleColor   = new ColorSetting("Цвет",            new Color(0, 255, 150).getRGB());
    public final ColorSetting   color1        = new ColorSetting("Цвет 1 (Начало)", new Color(0, 255, 150).getRGB());
    public final ColorSetting   color2        = new ColorSetting("Цвет 2 (Конец)",  new Color(0, 100, 255).getRGB());
    public final NumberSetting  ghostSize     = new NumberSetting("Размер",    0.15f, 0.1f, 1.5f, 0.01f);
    public final NumberSetting  duration      = new NumberSetting("Длина",     700f,  300f, 3000f, 100f);

    public final BooleanSetting pCircle    = new BooleanSetting("Круг",      true);
    public final BooleanSetting pSquare    = new BooleanSetting("Квадрат",   false);
    public final BooleanSetting pStar      = new BooleanSetting("Звезда",    false);
    public final BooleanSetting pHeart     = new BooleanSetting("Сердце",    false);
    public final BooleanSetting pDollar    = new BooleanSetting("Доллар",    false);
    public final BooleanSetting pLightning = new BooleanSetting("Молния",    false);
    public final BooleanSetting pCube      = new BooleanSetting("Куб",       false);
    public final BooleanSetting pDiamond   = new BooleanSetting("Ромб",      false);
    public final BooleanSetting pSnowflake = new BooleanSetting("Снежинка",  false);
    public final BooleanSetting pFlame     = new BooleanSetting("Пламя",     false);
    public final BooleanSetting pSpiral    = new BooleanSetting("Спираль",   false);
    public final BooleanSetting pCross     = new BooleanSetting("Крест",     false);
    public final BooleanSetting pNeon      = new BooleanSetting("Неон",      true);

    public final NumberSetting particleSize  = new NumberSetting("Размер частиц", 0.15f, 0.05f, 0.5f, 0.01f);
    public final NumberSetting particleCount = new NumberSetting("Количество",    3f, 1f, 20f, 1f);
    public final NumberSetting spawnRate     = new NumberSetting("Частота спавна",1f, 0.1f, 5f, 0.1f);

    private final Deque<TrailPoint>    points         = new ArrayDeque<>();
    private final List<TrailParticle>  trailParticles = new ArrayList<>();

    private Vec3d   lastPlayerPos    = null;
    private double  playerSpeed      = 0;
    private long    lastSpawnTime    = 0;
    private long    currentFrameTime = 0;

    private boolean isGhostMode    = false;
    private boolean isParticleMode = false;

    private List<TrailShape> cachedEnabledShapes = null;

    public Trails() {
        singleColor.setVisible(() -> !useGradient.get());
        color1.setVisible(useGradient::get);
        color2.setVisible(useGradient::get);
        ghostSize.setVisible(() -> mode.getMode().equalsIgnoreCase("Призрак"));
        for (BooleanSetting s : new BooleanSetting[]{
            pCircle, pSquare, pStar, pHeart, pDollar, pLightning, pCube, pDiamond, pSnowflake, pFlame, pSpiral, pCross, pNeon}) {
            s.setVisible(() -> mode.getMode().equalsIgnoreCase("Частицы"));
        }
        particleSize.setVisible(() -> mode.getMode().equalsIgnoreCase("Частицы"));
        particleCount.setVisible(() -> mode.getMode().equalsIgnoreCase("Частицы"));
        spawnRate.setVisible(() -> mode.getMode().equalsIgnoreCase("Частицы"));

        addSettings(mode, useGradient, singleColor, color1, color2,
            ghostSize, duration,
            pCircle, pSquare, pStar, pHeart, pDollar, pLightning, pCube, pDiamond, pSnowflake, pFlame, pSpiral, pCross,
            pNeon, particleSize, particleCount, spawnRate);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("trails")) return;
        if (event instanceof EventTick) {
            onTick();
        } else if (event instanceof EventRender3D e) {
            render(e.getPartialTicks(), e.getCameraPos());
        }
    }

    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) {
            points.clear(); trailParticles.clear();
            lastPlayerPos = null; return;
        }

        String m = mode.getMode();
        isGhostMode    = m.equalsIgnoreCase("Призрак");
        isParticleMode = m.equalsIgnoreCase("Частицы");

        long  now    = System.currentTimeMillis();
        float maxAge = duration.getFloat();

        while (!points.isEmpty() && now - points.peekFirst().time > maxAge)
            points.pollFirst();
        trailParticles.removeIf(p -> now - p.spawnTime > p.lifetime);

        Vec3d cur = mc.player.getPos();
        playerSpeed   = lastPlayerPos != null ? cur.distanceTo(lastPlayerPos) : 0;
        lastPlayerPos = cur;

        cachedEnabledShapes = null;
    }

    public List<TrailShape> getEnabledShapes() {
        if (cachedEnabledShapes == null) {
            List<TrailShape> list = new ArrayList<>();
            if (pCircle.get())    list.add(TrailShape.CIRCLE);
            if (pSquare.get())    list.add(TrailShape.SQUARE);
            if (pStar.get())      list.add(TrailShape.STAR);
            if (pHeart.get())     list.add(TrailShape.HEART);
            if (pDollar.get())    list.add(TrailShape.DOLLAR);
            if (pLightning.get()) list.add(TrailShape.LIGHTNING);
            if (pCube.get())      list.add(TrailShape.CUBE);
            if (pDiamond.get())   list.add(TrailShape.DIAMOND);
            if (pSnowflake.get()) list.add(TrailShape.SNOWFLAKE);
            if (pFlame.get())     list.add(TrailShape.FLAME);
            if (pSpiral.get())    list.add(TrailShape.SPIRAL);
            if (pCross.get())     list.add(TrailShape.CROSS);
            if (list.isEmpty())   list.add(TrailShape.CIRCLE);
            cachedEnabledShapes = list;
        }
        return cachedEnabledShapes;
    }

    private void render(float delta, Vec3d camPos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        currentFrameTime = System.currentTimeMillis();

        Vec3d curPos = new Vec3d(
                MathHelper.lerp(delta, mc.player.prevX, mc.player.getX()),
                MathHelper.lerp(delta, mc.player.prevY, mc.player.getY()),
                MathHelper.lerp(delta, mc.player.prevZ, mc.player.getZ())
        );

        double minDist = isGhostMode ? 0.018 : isParticleMode ? 0.02 : 0.001;
        if (points.isEmpty() || points.peekLast().pos.distanceTo(curPos) > minDist)
            points.addLast(new TrailPoint(curPos, currentFrameTime));

        int maxPoints = Math.max(200, (int)(duration.getFloat() / 10));
        while (points.size() > maxPoints) points.pollFirst();

        if (isParticleMode && playerSpeed > 0.03) {
            long interval = (long)(1000f / (spawnRate.getFloat() * 20f));
            if (currentFrameTime - lastSpawnTime >= interval) {
                TrailParticleSpawner.spawn(this, trailParticles, curPos,
                        getEnabledShapes(), currentFrameTime);
                lastSpawnTime = currentFrameTime;
            }
        }

        if (mc.options.getPerspective().isFirstPerson()) return;
        if (points.size() < 2 && !isParticleMode) return;

        if (isParticleMode) {
            MatrixStack ms = new MatrixStack();
            TrailParticleRenderer.render(this, trailParticles, ms, camPos, currentFrameTime);
            return;
        }

        boolean grad = useGradient.get();
        Color   gc1  = grad ? color1.getJavaColor() : singleColor.getJavaColor();
        Color   gc2  = grad ? color2.getJavaColor() : gc1;
        int startColor = (grad ? color1.getColor() : singleColor.getColor()) | 0xFF000000;
        int endColor   = (grad ? color2.getColor() : singleColor.getColor()) | 0xFF000000;

        boolean needAdditive = (gc1.getRed() + gc1.getGreen() + gc1.getBlue()) / 3 > 17
                && (gc2.getRed() + gc2.getGreen() + gc2.getBlue()) / 3 > 17;

        NVRenderSystem.begin3D(isGhostMode && needAdditive
                ? NVRenderSystem.BlendMode.ADDITIVE
                : NVRenderSystem.BlendMode.NORMAL);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);

        MatrixStack ms   = new MatrixStack();
        Tessellator tess = Tessellator.getInstance();
        float maxAge     = duration.getFloat();
        float playerH    = mc.player.getHeight();

        if (isGhostMode) {
            renderGhost(mc, ms, camPos, delta, startColor, endColor, maxAge, playerH);
        } else {
            renderNormal(ms, camPos, maxAge, playerH, grad, tess);
        }

        NVRenderSystem.end();
    }

    private void renderGhost(MinecraftClient mc, MatrixStack ms, Vec3d camPos,
                             float delta, int startColor, int endColor,
                             float maxAge, float playerH) {
        Quaternionf camRot = mc.getEntityRenderDispatcher().getRotation();
        List<GhostCloudTrailRenderer.SamplePoint> samples = new ArrayList<>();
        Vec3d look = mc.player.getRotationVec(delta);
        Vec3d horz = new Vec3d(look.x, 0, look.z);
        Vec3d rear = horz.lengthSquared() > 1e-4
                ? horz.normalize().multiply(-(0.24 + ghostSize.getFloat() * 0.10f))
                : Vec3d.ZERO;

        int idx = 0;
        Iterator<TrailPoint> it = points.descendingIterator();
        while (it.hasNext()) {
            TrailPoint p = it.next();
            float age = currentFrameTime - p.time;
            if (age > maxAge) continue;
            float ratio = age / maxAge;
            float sway = (float)Math.cos(idx * 0.55f + currentFrameTime * 0.0045f) * ghostSize.getFloat() * 0.012f;
            float bob  = (float)Math.sin(idx * 0.85f + currentFrameTime * 0.0065f) * ghostSize.getFloat() * 0.016f;
            Vec3d sp   = p.pos.add(rear);
            samples.add(new GhostCloudTrailRenderer.SamplePoint(
                    sp.x + sway,
                    sp.y + playerH * 0.5f + ghostSize.getFloat() * 0.04f + bob,
                    sp.z, ratio));
            idx++;
        }
        GhostCloudTrailRenderer.render(ms, camPos, camRot, samples,
                ghostSize.getFloat(), startColor, endColor, 1.0f);
    }

    private void renderNormal(MatrixStack ms, Vec3d camPos, float maxAge,
                              float playerH, boolean grad, Tessellator tess) {
        Matrix4f matrix = ms.peek().getPositionMatrix();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

        int vertexCount = 0;

        for (TrailPoint p : points) {
            float age = currentFrameTime - p.time;
            if (age > maxAge) continue;
            float ratio = age / maxAge;
            int color = grad
                    ? EffectColorSampler.sample(
                    color1.getColor() | 0xFF000000,
                    color2.getColor() | 0xFF000000, ratio)
                    : singleColor.getColor() | 0xFF000000;
            float alpha = Math.max(0, (1f - ratio) * 0.6f);
            float x = (float)(p.pos.x - camPos.x);
            float y = (float)(p.pos.y - camPos.y);
            float z = (float)(p.pos.z - camPos.z);
            float r = EffectColorSampler.red(color);
            float g = EffectColorSampler.green(color);
            float b = EffectColorSampler.blue(color);
            buf.vertex(matrix, x, y,           z).color(r, g, b, alpha);
            buf.vertex(matrix, x, y + playerH, z).color(r, g, b, alpha);
            vertexCount += 2;
        }

        if (vertexCount > 0) {
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }
    }

    @Override
    public void onDisable() {
        points.clear();
        trailParticles.clear();
        lastPlayerPos       = null;
        cachedEnabledShapes = null;
    }
}