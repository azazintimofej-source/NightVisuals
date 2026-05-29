package fun.nightvisuals.mixin;

import fun.nightvisuals.cache.HealthCache;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityAttributesS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ClientPlayNetworkHandler.class)
public class MixinNetworkHandler {

    @Inject(method = "onEntityTrackerUpdate", at = @At("TAIL"))
    private void onEntityTrackerUpdate(EntityTrackerUpdateS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        Entity entity = mc.world.getEntityById(packet.id());
        if (!(entity instanceof LivingEntity living)) return;
        if (living == mc.player) return;

        List<DataTracker.SerializedEntry<?>> entries = packet.trackedValues();
        if (entries == null) return;

        for (DataTracker.SerializedEntry<?> entry : entries) {
            if (entry.id() == 8) {
                Object value = entry.value();
                if (value instanceof Float hp && hp > 0) {
                    HealthCache.update(living.getId(), hp);
                }
                break;
            }
        }
    }

    @Inject(method = "onHealthUpdate", at = @At("TAIL"))
    private void onHealthUpdate(HealthUpdateS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        HealthCache.update(mc.player.getId(), packet.getHealth());
        cacheMaxHealth(mc.player);
    }

    @Inject(method = "onEntityAttributes", at = @At("TAIL"))
    private void onEntityAttributes(EntityAttributesS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        Entity entity = mc.world.getEntityById(packet.getEntityId());
        if (!(entity instanceof LivingEntity living)) return;

        var inst = living.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (inst != null) {
            float maxHp = (float) inst.getValue();
            if (maxHp > 0) {
                HealthCache.updateMaxHealth(living.getId(), maxHp);
            }
        }
    }

    private void cacheMaxHealth(LivingEntity entity) {
        try {
            var attrInstance = entity.getAttributeInstance(EntityAttributes.MAX_HEALTH);
            if (attrInstance != null) {
                float maxHp = (float) attrInstance.getValue();
                if (maxHp > 0) {
                    HealthCache.updateMaxHealth(entity.getId(), maxHp);
                }
            }
        } catch (Exception ignored) {}
    }
}