package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.LocalProjectileTracker;
import fun.nightvisuals.event.impl.EventWindowProperty;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.module.render.SelfTime;
import fun.nightvisuals.module.visuals.HitColor;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerPropertyUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {

    @Inject(method = "onGameJoin", at = @At("TAIL"))
    private void nv$onGameJoin(GameJoinS2CPacket packet, CallbackInfo ci) {
        Optimization.onWorldJoin();
    }

    @Inject(method = "onWorldTimeUpdate", at = @At("HEAD"), cancellable = true)
    private void onTimeUpdate(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        if (ModuleManager.getModule(SelfTime.class) != null && ModuleManager.getModule(SelfTime.class).isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "onScreenHandlerPropertyUpdate", at = @At("HEAD"))
    private void onPropertyUpdate(ScreenHandlerPropertyUpdateS2CPacket packet, CallbackInfo ci) {
        EventWindowProperty event = new EventWindowProperty(
                packet.getSyncId(),
                packet.getPropertyId(),
                packet.getValue()
        );
        EventBus.post(event);
    }

    @Inject(method = "onEntityStatus", at = @At("HEAD"))
    private void onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;
        if (packet.getStatus() != 2 && packet.getStatus() != 3) return;

        Entity entity = packet.getEntity(client.world);
        if (!(entity instanceof LivingEntity living) || entity == client.player) return;

        if (client.player.squaredDistanceTo(entity) > 400.0) return;

        HitColor hitColor = ModuleManager.getModule(HitColor.class);
        if (hitColor == null || !hitColor.isEnabled()) return;
        if (!ConfigFetcher.getBool("hitColor")) return;

        boolean isCrit = packet.getStatus() == 3;

        if (!LocalProjectileTracker.wasRecentlyHitByLocal(entity)) return;

        if (HitColor.onlyCrit.get() && !isCrit) return;

        HitColor.hitMap.put(living.getUuid(), new HitColor.HitInfo(System.currentTimeMillis(), isCrit));
    }
}
