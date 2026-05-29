package fun.nightvisuals.render.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import org.joml.Matrix4f;

public final class RenderMatrices {

    private static Matrix4f lastProjection;

    private RenderMatrices() {}

    public static void setLastProjection(Matrix4f projection) {
        if (projection == null) return;
        lastProjection = new Matrix4f(projection);
    }

    public static Matrix4f getLastProjectionCopy() {
        return lastProjection != null ? new Matrix4f(lastProjection) : null;
    }

    public static Matrix4f guiProjectionFallback() {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        double scale = window.getScaleFactor();
        float sw = (float) (window.getFramebufferWidth() / scale);
        float sh = (float) (window.getFramebufferHeight() / scale);
        return new Matrix4f().setOrtho(0, sw, sh, 0, 1000.0f, 3000.0f);
    }
}