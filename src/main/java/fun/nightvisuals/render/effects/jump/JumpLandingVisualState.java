package fun.nightvisuals.render.effects.jump;

import fun.nightvisuals.module.visuals.JumpCircles;
import fun.nightvisuals.render.color.EffectColorSampler;

public record JumpLandingVisualState(
        float progress,
        int color,
        float red, float green, float blue, float alpha,
        float radius
) {
    public static JumpLandingVisualState create(JumpCircles module, JumpCircleRenderState circle) {
        float progress = (float)(System.currentTimeMillis() - circle.getStartTime()) / module.lifeTime.getInt();

        String mode = module.mode.getMode();
        float baseRadius = module.radius.getFloat();

        int color = module.useGradient.get()
                ? EffectColorSampler.sample(module.colorStart.getColor(), module.colorEnd.getColor(), progress)
                : module.singleColor.getColor();

        return new JumpLandingVisualState(
                progress,
                color,
                EffectColorSampler.red(color),
                EffectColorSampler.green(color),
                EffectColorSampler.blue(color),
                resolveAlpha(mode, progress),
                resolveRadius(mode, baseRadius, progress)
        );
    }

    private static float resolveRadius(String mode, float baseRadius, float progress) {
        if (mode.equals("Волна")) {
            return baseRadius * (float)(1.0 - Math.pow(1.0 - progress, 4));
        }
        return baseRadius * progress;
    }

    private static float resolveAlpha(String mode, float progress) {
        if (mode.equals("Волна")) {
            return (float) Math.sin(progress * Math.PI) * 0.8f;
        }
        return 1.0f - progress;
    }

    public boolean expired() {
        return progress > 1.0f;
    }
}