package fun.nightvisuals.targethud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.LivingEntity;
import org.joml.Quaternionf;

public class EntityModelRenderer {
    private static final float MODEL_Z_LAYER = 1200.0f;

    public static void render(DrawContext context, LivingEntity entity, float x, float y, float scale, int size, float mouseX, float mouseY, float alpha) {
        if (entity == null || context == null) return;

        try {
            context.getMatrices().push();
            context.getMatrices().translate(0.0f, 0.0f, MODEL_Z_LAYER);

            int renderX = (int) (x + (8 + 17) * scale);
            int renderY = (int) (y + (8 + 30) * scale);

            float lookX = renderX - mouseX;
            float lookY = renderY - 20 * scale - mouseY;

            float angleX = (float) Math.atan(lookX / 40.0f);
            float angleY = (float) Math.atan(lookY / 40.0f);

            Quaternionf bodyRotation = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf headRotation = new Quaternionf().rotateX(angleY * 20.0f * ((float) Math.PI / 180f));
            bodyRotation.mul(headRotation);

            InventoryScreen.drawEntity(
                    context,
                    renderX - (int) (size * 0.5f), renderY - size,
                    renderX + (int) (size * 0.5f), renderY,
                    size,
                    0.0625f,
                    mouseX, mouseY,
                    entity
            );
            context.draw();
            context.getMatrices().pop();
        } catch (Exception e) {
            // Игнорируем ошибки рендера
        }
    }
}
