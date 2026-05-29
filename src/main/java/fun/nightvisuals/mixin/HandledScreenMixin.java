package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventItemDrag;
import fun.nightvisuals.event.impl.EventMouseRelease;
import fun.nightvisuals.utils.IMixinHandledScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin<T extends ScreenHandler> implements IMixinHandledScreen {

    @Shadow protected Slot focusedSlot;

    @Invoker("onMouseClick")
    public abstract void invokeOnMouseClick(Slot slot, int invSlot, int clickData, SlotActionType actionType);

    @Override
    public Slot getHoveredSlot() {
        return this.focusedSlot;
    }

    @Override
    public void handleSlotClick(Slot slot, int slotId, int button, SlotActionType actionType) {
        this.invokeOnMouseClick(slot, slotId, button, actionType);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0 || !Screen.hasShiftDown()) return;
        if (focusedSlot == null || !focusedSlot.hasStack()) return;

        EventItemDrag event = new EventItemDrag(focusedSlot);
        EventBus.post(event);
        if (event.isCancelled()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void onMouseReleased(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0) EventBus.post(new EventMouseRelease(button));
    }
}