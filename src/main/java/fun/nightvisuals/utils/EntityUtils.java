package fun.nightvisuals.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public class EntityUtils {

    public static boolean isVisibleInvisible(LivingEntity entity) {
        if (!entity.isInvisible()) return true;

        for (ItemStack armor : entity.getArmorItems()) {
            if (!armor.isEmpty()) return true;
        }

        return false;
    }

    public static boolean isVisibleInvisible(LivingEntity entity, boolean ignoreGlow) {
        if (!entity.isInvisible()) return true;

        if (!ignoreGlow && entity.isGlowing()) return true;

        for (ItemStack armor : entity.getArmorItems()) {
            if (!armor.isEmpty()) return true;
        }

        return false;
    }

    public static boolean hasLineOfSight(LivingEntity entity) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return false;

        Vec3d eyes = mc.player.getCameraPosVec(1.0f);
        Vec3d target = entity.getPos().add(0, entity.getHeight() * 0.5, 0);

        BlockHitResult result = mc.world.raycast(new RaycastContext(
                eyes,
                target,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                mc.player
        ));

        return result.getType() == HitResult.Type.MISS;
    }

    public static boolean isValidTarget(LivingEntity entity, boolean allowWalls, boolean checkVisibility) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity == null) return false;

        if (entity == mc.player) return false;
        if (!entity.isAlive() || entity.getHealth() <= 0) return false;

        if (checkVisibility && !isVisibleInvisible(entity)) {
            return false;
        }

        if (!allowWalls && !hasLineOfSight(entity)) {
            return false;
        }

        return true;
    }

    public static boolean isValidTarget(LivingEntity entity, boolean allowWalls, boolean checkVisibility, boolean ignoreGlow) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity == null) return false;

        if (entity == mc.player) return false;
        if (!entity.isAlive() || entity.getHealth() <= 0) return false;

        if (checkVisibility && !isVisibleInvisible(entity, ignoreGlow)) {
            return false;
        }

        if (!allowWalls && !hasLineOfSight(entity)) {
            return false;
        }

        return true;
    }
}