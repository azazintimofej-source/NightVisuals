package fun.nightvisuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public class GameMenuScreenMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderHead(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != null) {
            // Рисуем затемнение поверх мира (как в ванильном меню)
            context.fillGradient(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), 
                                -1072689136, -804253680);
        } else {
            // Если мира нет (главное меню), рисуем просто темный фон
            context.fillGradient(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), 
                                0xC0101010, 0xD0101010);
        }
    }
}
