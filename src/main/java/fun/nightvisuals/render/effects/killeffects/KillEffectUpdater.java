package fun.nightvisuals.render.effects.killeffects;

import fun.nightvisuals.cache.HitTargetCache;
import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventKillEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class KillEffectUpdater {

    private KillEffectUpdater() {}

    public static void tick(boolean onlyPlayers) {
        KillEffectState.tick();

        HitTargetCache.tick((entity, x, y, z, entityHeight) -> {
            if (entity == null) return;
            if (onlyPlayers && !(entity instanceof PlayerEntity)) return;
            if (KillEffectState.dissolveStates.containsKey(entity.getId())) return;
            EventBus.post(new EventKillEntity(entity, x, y, z, entityHeight));
        });
    }

    public static boolean onHit(LivingEntity target, boolean onlyPlayers) {
        if (onlyPlayers && !(target instanceof PlayerEntity)) return false;
        if (KillEffectState.dissolveStates.containsKey(target.getId())) return false;
        if (KillEffectState.wasProcessed(target.getId())) return false;
        HitTargetCache.register(target);
        return true;
    }
}