package fun.nightvisuals.mixin.accessors;

import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FeatureRenderer.class)
public interface FeatureRendererAccessor {
    @Accessor("context")
    FeatureRendererContext<?, ?> getContext();
}