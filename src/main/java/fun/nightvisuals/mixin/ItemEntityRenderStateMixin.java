package fun.nightvisuals.mixin;

import fun.nightvisuals.accessor.ItemEntityRenderStateAccessor;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements ItemEntityRenderStateAccessor {
    @Unique
    private boolean nightvisuals_onGround = false;

    @Override
    public boolean nightvisuals_isOnGround() {
        return nightvisuals_onGround;
    }

    @Override
    public void nightvisuals_setOnGround(boolean value) {
        nightvisuals_onGround = value;
    }
}