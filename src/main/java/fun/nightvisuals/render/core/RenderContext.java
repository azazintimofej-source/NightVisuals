package fun.nightvisuals.render.core;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class RenderContext {

    private final MatrixStack stack;
    @Nullable
    private final DrawContext drawContext;

    public RenderContext(MatrixStack stack) {
        this.stack = stack;
        this.drawContext = null;
    }

    public RenderContext(DrawContext drawContext) {
        this.stack = drawContext.getMatrices();
        this.drawContext = drawContext;
    }

    public MatrixStack getMatrixStack() { return stack; }

    public Matrix4f getMatrix() { return stack.peek().getPositionMatrix(); }

    @Nullable
    public DrawContext getDrawContext() { return drawContext; }

    public void push()  { stack.push(); }
    public void pop()   { stack.pop();  }

    public void translate(float x, float y, float z) { stack.translate(x, y, z); }
    public void translate(float x, float y)           { stack.translate(x, y, 0); }

    public void scale(float x, float y, float z) { stack.scale(x, y, z); }
    public void scale(float s)                    { stack.scale(s, s, 1f); }

    public void rotateZ(float degrees) {
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
    }

    public void rotateX(float degrees) {
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(degrees));
    }

    public void rotateY(float degrees) {
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(degrees));
    }

    public void rotateAround(float cx, float cy, float degrees) {
        translate(cx, cy);
        rotateZ(degrees);
        translate(-cx, -cy);
    }

    public void scaleAround(float cx, float cy, float s) {
        translate(cx, cy);
        scale(s, s, 1f);
        translate(-cx, -cy);
    }

    public void isolated(Runnable body) {
        stack.push();
        try   { body.run(); }
        finally { stack.pop(); }
    }

    public void at(float x, float y, Runnable body) {
        stack.push();
        try {
            stack.translate(x, y, 0);
            body.run();
        } finally {
            stack.pop();
        }
    }

    public void scaled(float cx, float cy, float scale, Runnable body) {
        stack.push();
        try {
            stack.translate(cx, cy, 0);
            stack.scale(scale, scale, 1f);
            stack.translate(-cx, -cy, 0);
            body.run();
        } finally {
            stack.pop();
        }
    }

    public void rotated(float cx, float cy, float degrees, Runnable body) {
        stack.push();
        try {
            stack.translate(cx, cy, 0);
            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
            stack.translate(-cx, -cy, 0);
            body.run();
        } finally {
            stack.pop();
        }
    }

    public static RenderContext of(MatrixStack ms) {
        return new RenderContext(ms);
    }

    public static RenderContext of(DrawContext ctx) {
        return new RenderContext(ctx);
    }
}