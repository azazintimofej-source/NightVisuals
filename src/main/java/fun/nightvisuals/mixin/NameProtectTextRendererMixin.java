package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.NameProtect;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextRenderer.class)
public class NameProtectTextRendererMixin {

    @ModifyVariable(
            method = "draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private Text modifyDrawText(Text text) {
        return replaceTextIfNeeded(text);
    }

    @ModifyVariable(
            method = "draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;IIZ)I",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private Text modifyDrawTextFull(Text text) {
        return replaceTextIfNeeded(text);
    }

    // String версия
    @ModifyVariable(
            method = "draw(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private String modifyDrawString(String text) {
        if (text == null) return null;
        return NameProtect.replace(text);
    }

    @ModifyVariable(
            method = "getWidth(Ljava/lang/String;)I",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private String modifyGetWidthString(String text) {
        if (text == null) return null;
        return NameProtect.replace(text);
    }

    @ModifyVariable(
            method = "getWidth(Lnet/minecraft/text/StringVisitable;)I",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private StringVisitable modifyGetWidthStringVisitable(StringVisitable text) {
        if (text instanceof Text t) {
            return replaceTextIfNeeded(t);
        }
        return text;
    }

    private static Text replaceTextIfNeeded(Text text) {
        if (text == null) return null;
        NameProtect np = ModuleManager.getModule(NameProtect.class);
        if (np == null || !np.isEnabled()) return text;

        String original = text.getString();
        String realName = NameProtect.getRealName();
        if (realName == null || realName.isEmpty()) return text;

        String stripped = NameProtect.stripFormatting(original);
        if (!stripped.toLowerCase().contains(realName.toLowerCase())) return text;

        if (text instanceof net.minecraft.text.MutableText mutable) {
            net.minecraft.text.MutableText result = fun.nightvisuals.utils.TextUtils.replaceInText(mutable.copy());
            if (result != null) return result;
        }

        String fakeName = NameProtect.customName.get() ? NameProtect.name.getValue() : "nightvisuals.fun";
        String replacedClean = stripped.replaceAll("(?i)" + java.util.regex.Pattern.quote(realName), fakeName);

        net.minecraft.text.Style colorStyle = text.getStyle();
        for (Text sibling : text.getSiblings()) {
            if (sibling.getStyle().getColor() != null) {
                String sibStr = NameProtect.stripFormatting(sibling.getString());
                if (realName.toLowerCase().contains(sibStr.toLowerCase()) ||
                        sibStr.toLowerCase().contains(realName.substring(0, Math.min(4, realName.length())).toLowerCase())) {
                    colorStyle = sibling.getStyle();
                    break;
                }
            }
        }

        return Text.literal(replacedClean).setStyle(colorStyle);
    }
}