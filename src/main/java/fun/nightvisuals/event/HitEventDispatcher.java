package fun.nightvisuals.event;

import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HitEventDispatcher {

    private static final Map<Integer, Long> lastHitTime = new ConcurrentHashMap<>();

    private HitEventDispatcher() {}

    public static void dispatch(Entity target, boolean crit) {
        if (target == null) return;
        if (target == MinecraftClient.getInstance().player) return;
        if (!(target instanceof LivingEntity living)) return;

        int id = living.getId();
        long now = System.currentTimeMillis();

        Long lastTime = lastHitTime.get(id);
        if (lastTime != null && now - lastTime < 10L) {
            return;
        }

        lastHitTime.put(id, now);

        EventHit event = new EventHit(living, crit);

        for (var module : ModuleManager.modules) {
            if (module.isEnabled()) {
                module.onEvent(event);
            }
        }
    }
}