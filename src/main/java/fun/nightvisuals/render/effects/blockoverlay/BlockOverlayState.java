package fun.nightvisuals.render.effects.blockoverlay;

import fun.nightvisuals.module.visuals.BlockOverlay;
import net.minecraft.util.math.BlockPos;

public class BlockOverlayState {
    public float fadeAlpha = 0f;
    public BlockPos prevTarget = null;
    public long targetSwitch = 0;
    public float shaderOffsetX = 0f;
    public float shaderOffsetY = 0f;
    public float shaderOffsetZ = 0f;
    private final long startNano = System.nanoTime();

    public float getTime() {
        return (float)((System.nanoTime() - startNano) / 1_000_000_000.0) * BlockOverlay.speedVal.getFloat();
    }

    public void reset() {
        fadeAlpha = 0f;
        prevTarget = null;
        targetSwitch = 0;
    }
}