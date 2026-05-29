package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventPacket;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin {

    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void onSendPacket(Packet<?> packet, CallbackInfo ci) {
        EventPacket event = new EventPacket(packet, true);
        EventBus.post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}