package fun.nightvisuals.render.effects.accessories;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Рисует текстурированный 2D-спрайт (billboard), всегда повёрнутый к камере.
 * Используется для отрисовки PNG-аксессуаров на игроке.
 */
public final class SpriteRenderer {

    private SpriteRenderer() {}

    /**
     * @param stack   мировой MatrixStack (камера в начале координат)
     * @param cam     позиция камеры в мире
     * @param x,y,z   мировая позиция центра спрайта
     * @param tex     текстура PNG
     * @param width   ширина в блоках
     * @param height  высота в блоках
     * @param rollDeg поворот вокруг оси «к камере» (для вращающихся аксессуаров)
     * @param argb    цвет-тинт (0xFFFFFFFF — без изменения цвета текстуры)
     */
    public static void draw(MatrixStack stack, Vec3d cam,
                            double x, double y, double z,
                            Identifier tex, float width, float height,
                            float rollDeg, int argb) {
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        float a = ((argb >> 24) & 0xFF) / 255f;

        stack.push();
        stack.translate(x - cam.x, y - cam.y, z - cam.z);
        stack.multiply(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180f + rollDeg));

        Matrix4f m = stack.peek().getPositionMatrix();
        float hw = width / 2f;
        float hh = height / 2f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        buf.vertex(m, -hw, -hh, 0f).texture(0f, 0f).color(r, g, b, a);
        buf.vertex(m, -hw, hh, 0f).texture(0f, 1f).color(r, g, b, a);
        buf.vertex(m, hw, hh, 0f).texture(1f, 1f).color(r, g, b, a);
        buf.vertex(m, hw, -hh, 0f).texture(1f, 0f).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        stack.pop();
    }
}
