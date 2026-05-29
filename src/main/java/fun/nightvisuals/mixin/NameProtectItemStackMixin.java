package fun.nightvisuals.mixin;

import fun.nightvisuals.utils.TextUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ItemStack.class)
public class NameProtectItemStackMixin {

    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void nv$protectItemName(CallbackInfoReturnable<Text> cir) {
        Text original = cir.getReturnValue();
        Text replaced = TextUtils.replaceText(original);
        if (replaced != original) {
            cir.setReturnValue(replaced);
        }
    }

    @Inject(method = "getTooltip", at = @At("RETURN"), cancellable = true)
    private void nv$protectItemTooltip(CallbackInfoReturnable<List<Text>> cir) {
        List<Text> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) return;

        boolean changed = false;
        List<Text> replaced = new ArrayList<>(original.size());
        for (Text line : original) {
            Text replacedLine = TextUtils.replaceText(line);
            replaced.add(replacedLine);
            if (replacedLine != line) {
                changed = true;
            }
        }

        if (changed) {
            cir.setReturnValue(replaced);
        }
    }
}
