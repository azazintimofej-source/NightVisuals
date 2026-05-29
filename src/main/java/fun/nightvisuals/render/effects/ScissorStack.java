package fun.nightvisuals.render.effects;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

public final class ScissorStack {

    private ScissorStack() {}

    private static final Deque<long[]> STACK = new ArrayDeque<>();

    public static void push(double x, double y, double w, double h) {
        double scale      = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int fbHeight      = MinecraftClient.getInstance().getWindow().getFramebufferHeight();

        int sx = (int)(x * scale);
        int sy = (int)(fbHeight - (y + h) * scale);
        int sw = (int)(w * scale);
        int sh = (int)(h * scale);

        if (!STACK.isEmpty()) {
            long[] prev = STACK.peek();
            int ix1 = Math.max(sx,              (int) prev[0]);
            int iy1 = Math.max(sy,              (int) prev[1]);
            int ix2 = Math.min(sx + sw,         (int)(prev[0] + prev[2]));
            int iy2 = Math.min(sy + sh,         (int)(prev[1] + prev[3]));
            sx = ix1; sy = iy1;
            sw = Math.max(0, ix2 - ix1);
            sh = Math.max(0, iy2 - iy1);
        }

        STACK.push(new long[]{sx, sy, sw, sh});
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(sx, sy, sw, sh);
    }

    public static void pop() {
        if (STACK.isEmpty()) return;
        STACK.pop();

        if (STACK.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            long[] prev = STACK.peek();
            GL11.glScissor((int)prev[0], (int)prev[1], (int)prev[2], (int)prev[3]);
        }
    }

    public static boolean isActive() {
        return !STACK.isEmpty();
    }

    public static void with(double x, double y, double w, double h, Runnable body) {
        push(x, y, w, h);
        try   { body.run(); }
        finally { pop(); }
    }
}