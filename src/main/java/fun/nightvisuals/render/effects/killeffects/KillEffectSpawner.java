package fun.nightvisuals.render.effects.killeffects;

import fun.nightvisuals.render.effects.KillEffectInstance;
import net.minecraft.entity.LivingEntity;

import java.awt.Color;
import java.util.List;

public final class KillEffectSpawner {

    private KillEffectSpawner() {}

    public static void spawn(
            double x, double y, double z,
            float entityHeight,
            LivingEntity entity,
            String modeName,
            boolean useGradient,
            Color singleColor,
            Color colorStart,
            Color colorEnd,
            float durationSec,
            int ghostCount,
            float ghostSize,
            float effectSize,
            float ghostRange,
            Color overlayColor,
            List<KillEffectInstance> activeEffects
    ) {
        if (entity != null) {
            if (KillEffectState.dissolveStates.containsKey(entity.getId())) return;
            if (KillEffectState.wasProcessed(entity.getId())) return;
            KillEffectState.processedKills.put(entity.getId(), System.currentTimeMillis());
        }

        Color c1 = useGradient ? colorStart : singleColor;
        Color c2 = useGradient ? colorEnd   : singleColor;
        long  dur = (long)(durationSec * 1000L);

        String effectKey = KillEffectMode.toKey(modeName);

        if (entity != null) {
            int id = entity.getId();
            double[] pos = {x, y, z};
            KillEffectState.deathPositions.putIfAbsent(id, pos);

            long dissolveDur = KillEffectMode.dissolveDurationMs(modeName, dur);
            String dissolveKey = KillEffectMode.toDissolveKey(modeName);
            KillEffectState.dissolveStates.put(id,
                    new KillEffectState.DissolveState(System.currentTimeMillis(), dissolveDur, overlayColor, dissolveKey));
        }

        activeEffects.add(new KillEffectInstance(
                x, y, z, entityHeight,
                System.currentTimeMillis(), dur,
                effectKey,
                c1, c2,
                ghostCount, effectSize, ghostSize, ghostRange, entity.getId()
        ));
    }
}