package fun.nightvisuals.render.effects.predictions;

import fun.nightvisuals.module.visuals.Predictions;
import fun.nightvisuals.render.effects.ProjectileImpactMarkerRenderer;
import fun.nightvisuals.render.effects.ProjectilePathRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.registry.tag.FluidTags;

import java.util.ArrayList;
import java.util.List;

public final class PredictionsSimulator {
    private PredictionsSimulator() {}

    public static boolean renderForHand(MinecraftClient mc, Predictions module,
                                        Hand hand, float tickDelta) {
        ItemStack stack = hand == Hand.MAIN_HAND
                ? mc.player.getMainHandStack()
                : mc.player.getOffHandStack();
        if (stack.isEmpty()) return false;

        Item item = stack.getItem();
        double speed, gravity, drag;

        if (item instanceof BowItem || item instanceof CrossbowItem) {
            if (!module.drawArrows.get()) return false;
            if (item instanceof BowItem) {
                if (!mc.player.isUsingItem() || mc.player.getActiveHand() != hand) return false;
                int useTicks = mc.player.getItemUseTime();
                float pull = (float) useTicks / 20.0f;
                pull = (pull * pull + pull * 2.0f) / 3.0f;
                if (pull > 1.0f) pull = 1.0f;
                if (pull < 0.1f) return false;
                speed = pull * 3.0;
            } else {
                if (!CrossbowItem.isCharged(stack)) return false;
                speed = 3.15;
            }
            gravity = 0.05; drag = 0.99;
        } else if (item instanceof EnderPearlItem) {
            if (!module.drawPearls.get()) return false;
            speed = 1.5; gravity = 0.03; drag = 0.99;
        } else if (item instanceof TridentItem) {
            if (!module.drawTridents.get()) return false;
            if (!mc.player.isUsingItem() || mc.player.getActiveHand() != hand) return false;
            int useTicks = mc.player.getItemUseTime();
            float pull = Math.min(1.0f, (float) useTicks / 10.0f);
            speed = 1.0 + (pull * 2.0);
            gravity = 0.05; drag = 0.99;
        } else if (item instanceof ThrowablePotionItem) {
            if (!module.drawPotions.get()) return false;
            speed = 0.5; gravity = 0.05; drag = 0.99;
        } else if (item instanceof SnowballItem || item instanceof EggItem) {
            if (!module.drawOthers.get()) return false;
            speed = 1.5; gravity = 0.03; drag = 0.99;
        } else {
            return false;
        }

        if (item instanceof CrossbowItem) {
            var enchantmentLookup = mc.world.getRegistryManager()
                    .getOrThrow(RegistryKeys.ENCHANTMENT);
            RegistryEntry<Enchantment> multishot = enchantmentLookup
                    .getOrThrow(Enchantments.MULTISHOT);
            if (EnchantmentHelper.getLevel(multishot, stack) > 0) {
                simulate(mc, module, item, speed, gravity, drag, tickDelta, hand, -10f);
                simulate(mc, module, item, speed, gravity, drag, tickDelta, hand,   0f);
                simulate(mc, module, item, speed, gravity, drag, tickDelta, hand,  10f);
                return true;
            }
        }

        simulate(mc, module, item, speed, gravity, drag, tickDelta, hand, 0f);
        return true;
    }

    private static void simulate(MinecraftClient mc, Predictions module,
                                 Item item, double speed, double gravity, double drag,
                                 float tickDelta, Hand hand, float yawOffset) {
        Camera camera = mc.gameRenderer.getCamera();
        Vec3d eyePos  = camera.getPos();
        float yaw     = mc.player.getYaw(tickDelta) + yawOffset;
        float pitch   = mc.player.getPitch(tickDelta);
        if (item instanceof ThrowablePotionItem) pitch -= 20.0f;

        Vec3d lookVec  = getRotationVec(pitch, yaw);
        Vec3d pos      = eyePos.add(lookVec.multiply(0.16));
        Vec3d motion   = lookVec.multiply(speed);

        List<Vec3d> points = new ArrayList<>(150);
        HitResult   finalHit = null;

        for (int i = 0; i < 150; i++) {
            points.add(pos);
            Vec3d nextPos = pos.add(motion);

            HitResult hit = mc.world.raycast(new RaycastContext(
                    pos, nextPos,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    mc.player));

            if (hit.getType() != HitResult.Type.MISS) {
                points.add(hit.getPos());
                finalHit = hit;
                break;
            }

            BlockPos bp      = BlockPos.ofFloored(pos);
            boolean inWater  = mc.world.getFluidState(bp).isIn(FluidTags.WATER);
            boolean inLava   = mc.world.getFluidState(bp).isIn(FluidTags.LAVA);

            double cd = drag;
            if (inWater) {
                cd = (item instanceof BowItem || item instanceof CrossbowItem) ? 0.6
                        : (item instanceof TridentItem) ? 0.99 : 0.8;
            } else if (inLava) {
                cd = 0.5;
            }

            pos    = nextPos;
            motion = motion.multiply(cd).subtract(0, gravity, 0);
        }

        float[] colStart = module.lerpColor(0f);
        float[] colEnd   = module.lerpColor(1f);
        ProjectilePathRenderer.render(points, camera,
                t -> lerpFloats(colStart, colEnd, t));

        if (finalHit instanceof BlockHitResult blockHit && !points.isEmpty()) {
            ProjectileImpactMarkerRenderer.renderBlockMarker(
                    points.get(points.size() - 1),
                    camera.getPos(), blockHit,
                    colEnd[0], colEnd[1], colEnd[2]);
        }
    }

    private static float[] lerpFloats(float[] a, float[] b, float t) {
        return new float[]{
                a[0] + (b[0] - a[0]) * t,
                a[1] + (b[1] - a[1]) * t,
                a[2] + (b[2] - a[2]) * t
        };
    }

    private static Vec3d getRotationVec(float pitch, float yaw) {
        float pitchRad = pitch * MathHelper.RADIANS_PER_DEGREE;
        float yawRad   = yaw   * MathHelper.RADIANS_PER_DEGREE;
        float cosYaw   = MathHelper.cos(-yawRad - (float) Math.PI);
        float sinYaw   = MathHelper.sin(-yawRad - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitchRad);
        float sinPitch = MathHelper.sin(-pitchRad);
        return new Vec3d(sinYaw * cosPitch, sinPitch, cosYaw * cosPitch);
    }
}