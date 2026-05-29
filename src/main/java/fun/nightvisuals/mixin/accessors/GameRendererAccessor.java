package fun.nightvisuals.mixin.accessors;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("fovMultiplier")
    float getMovementFovMultiplier();

    @Accessor("fovMultiplier")
    void setMovementFovMultiplier(float value);

    @Accessor("lastFovMultiplier")
    float getLastMovementFovMultiplier();

    @Accessor("lastFovMultiplier")
    void setLastMovementFovMultiplier(float value);

    @Invoker("getFov")
    float nightVisuals$invokeGetFov(Camera camera, float tickDelta, boolean changingFov);
}