package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.*;

@ModuleRegister(name = "Optimization", description = "Повышает производительность игры", category = Module.Category.UTILITIES)
public class Optimization extends Module {

    public static BooleanSetting particles = new BooleanSetting("Без частиц", false);
    public static BooleanSetting clouds = new BooleanSetting("Без облаков", true);
    public static BooleanSetting entityShadows = new BooleanSetting("Без теней сущностей", true);


    public static BooleanSetting entityCulling = new BooleanSetting("Оптимизация сущностей", false);
    public static BooleanSetting hardMode = new BooleanSetting("Жёсткая оптимизация", false);
    public static NumberSetting maxRenderedEntities = new NumberSetting("Макс. рендер", 40.0f, 10.0f, 150.0f, 5.0f);
    public static NumberSetting entityCullingThreshold = new NumberSetting("Порог сущностей", 25.0f, 5.0f, 100.0f, 5.0f);
    public static BooleanSetting cullBehind = new BooleanSetting("Скрывать за спиной", true);
    public static NumberSetting cullBehindDistance = new NumberSetting("Мин. дистанция скрытия", 8.0f, 3.0f, 32.0f, 1.0f);
    public static BooleanSetting skipDistantFeatures = new BooleanSetting("Упрощать дальних", true);
    public static NumberSetting featureSkipDistance = new NumberSetting("Дистанция упрощения", 14.0f, 4.0f, 48.0f, 1.0f);
    public static BooleanSetting skipArmorStands = new BooleanSetting("Скрывать стойки для брони", true);
    public static BooleanSetting skipNametags = new BooleanSetting("Скрывать дальние неймтеги", true);
    public static NumberSetting nametagDistance = new NumberSetting("Дистанция неймтегов", 10.0f, 4.0f, 32.0f, 1.0f);
    public static BooleanSetting skipPassiveDistant = new BooleanSetting("Скрывать дальних пассивных", false);
    public static NumberSetting passiveDistance = new NumberSetting("Дистанция пассивных", 32.0f, 16.0f, 48.0f, 2.0f);
    public static BooleanSetting skipDistantEquipment = new BooleanSetting("Без экипировки дальних", true);
    public static NumberSetting equipmentDistance = new NumberSetting("Дистанция экипировки", 20.0f, 8.0f, 48.0f, 2.0f);

    public static BooleanSetting reducedChunkUpdates = new BooleanSetting("Реже обновлять чанки", true);
    public static BooleanSetting noBlockBreakParticles = new BooleanSetting("Без частиц разрушения", false);
    public static BooleanSetting lowAnimations = new BooleanSetting("Упрощённые анимации", false);
    public static BooleanSetting noFallingBlocks = new BooleanSetting("Без падающих блоков", false);
    public static BooleanSetting noEnchantGlint = new BooleanSetting("Без блеска зачарований", false);

    public static BooleanSetting sprintOptimization = new BooleanSetting("Оптимизация спринта", false);
    public static BooleanSetting noSprintParticles = new BooleanSetting("Без частиц спринта", true);
    public static BooleanSetting noSprintFov = new BooleanSetting("Без FOV спринта", true);
    public static BooleanSetting noSprintBobbing = new BooleanSetting("Без тряски камеры", true);

    public static BooleanSetting jumpOptimization = new BooleanSetting("Оптимизация прыжка", false);
    public static BooleanSetting noJumpParticles = new BooleanSetting("Без частиц приземления", true);
    public static BooleanSetting noJumpFov = new BooleanSetting("Без FOV прыжка", true);
    public static BooleanSetting noJumpBobbing = new BooleanSetting("Без тряски при посадке", true);
    public static BooleanSetting noFallParticles = new BooleanSetting("Без частиц падения", true);

    public static BooleanSetting blockTargetOptimization = new BooleanSetting("Оптимизация наводки", false);
    public static BooleanSetting noBlockOutline = new BooleanSetting("Без обводки блока", true);
    public static BooleanSetting skipDistantOutline = new BooleanSetting("Без дальней обводки", false);
    public static NumberSetting outlineMaxDistance = new NumberSetting("Макс. дистанция обводки", 4.0f, 1.0f, 6.0f, 0.5f);

    public static BooleanSetting movementOptimization = new BooleanSetting("Оптимизация движения", false);
    public static BooleanSetting noStepParticles = new BooleanSetting("Без частиц шагов", true);
    public static BooleanSetting noMovementBobbing = new BooleanSetting("Без тряски при ходьбе", false);
    public static BooleanSetting reducedPushChecks = new BooleanSetting("Реже проверять столкновения", true);
    public static BooleanSetting noWaterSplash = new BooleanSetting("Без брызг воды", true);
    public static BooleanSetting noSoulSpeedParticles = new BooleanSetting("Без частиц Soul Speed", true);

    public static BooleanSetting entityTargetOptimization = new BooleanSetting("Оптимизация цели", false);
    public static BooleanSetting noCritParticles = new BooleanSetting("Без частиц крита", true);
    public static BooleanSetting noEnchantHitParticles = new BooleanSetting("Без частиц зачарований", true);
    public static BooleanSetting noHurtAnimation = new BooleanSetting("Без анимации урона дальних", true);
    public static NumberSetting hurtAnimationDistance = new NumberSetting("Дистанция анимации урона", 16.0f, 4.0f, 48.0f, 2.0f);
    public static BooleanSetting noDeathAnimation = new BooleanSetting("Без анимации смерти дальних", true);
    public static NumberSetting deathAnimationDistance = new NumberSetting("Дистанция анимации смерти", 20.0f, 4.0f, 48.0f, 2.0f);

    public static BooleanSetting blockInteractOptimization = new BooleanSetting("Оптимизация блоков", false);
    public static BooleanSetting noBreakParticles = new BooleanSetting("Без частиц ломания", true);
    public static BooleanSetting noHitParticles = new BooleanSetting("Без частиц ударов", true);
    public static BooleanSetting noCrackOverlay = new BooleanSetting("Без трещин на блоке", false);

    public static BooleanSetting tabOptimization = new BooleanSetting("Оптимизация таба", false);
    public static BooleanSetting limitTabPlayers = new BooleanSetting("Лимит игроков", true);
    public static NumberSetting maxTabPlayers = new NumberSetting("Макс. игроков в табе", 40.0f, 10.0f, 80.0f, 5.0f);
    public static BooleanSetting noTabHeads = new BooleanSetting("Без голов в табе", true);
    public static BooleanSetting noTabPing = new BooleanSetting("Без иконки пинга", false);
    public static BooleanSetting cacheTabNames = new BooleanSetting("Кэш имён", true);

    public static BooleanSetting loadOptimization = new BooleanSetting("Оптимизация загрузки", false);
    public static BooleanSetting fastChunkLoad = new BooleanSetting("Быстрая загрузка чанков", true);
    public static BooleanSetting skipInitialEntities = new BooleanSetting("Пропуск entity при загрузке", true);
    public static BooleanSetting noLoadParticles = new BooleanSetting("Без частиц при загрузке", true);
    public static NumberSetting loadGracePeriod = new NumberSetting("Время загрузки (сек)", 5.0f, 2.0f, 15.0f, 1.0f);

    private static int nearbyEntityCount = 0;
    private static long lastWhitelistUpdate = 0;
    private static boolean crowdedMode = false;
    private static final Set<Integer> renderWhitelist = new HashSet<>();
    private static int targetedEntityId = -1;

    private static double cachedLookX = 0;
    private static double cachedLookZ = 0;
    private static double cachedPlayerX = 0;
    private static double cachedPlayerZ = 0;

    private static long worldJoinTime = 0;
    private static boolean isLoading = false;
    private static long lastTabCacheTime = 0;
    private static List<net.minecraft.client.network.PlayerListEntry> cachedTabEntries = null;
    private static int pushCheckCounter = 0;
    private static boolean wasInAir = false;
    private static int airTicks = 0;

    public Optimization() {
        hardMode.setVisible(entityCulling::get);
        entityCullingThreshold.setVisible(entityCulling::get);
        maxRenderedEntities.setVisible(() -> entityCulling.get() && hardMode.get());
        cullBehind.setVisible(entityCulling::get);
        cullBehindDistance.setVisible(() -> entityCulling.get() && cullBehind.get());
        skipDistantFeatures.setVisible(() -> entityCulling.get() && hardMode.get());
        featureSkipDistance.setVisible(() -> entityCulling.get() && hardMode.get() && skipDistantFeatures.get());
        skipArmorStands.setVisible(() -> entityCulling.get() && hardMode.get());
        skipNametags.setVisible(() -> entityCulling.get() && hardMode.get());
        nametagDistance.setVisible(() -> entityCulling.get() && hardMode.get() && skipNametags.get());
        skipPassiveDistant.setVisible(entityCulling::get);
        passiveDistance.setVisible(() -> entityCulling.get() && skipPassiveDistant.get());
        skipDistantEquipment.setVisible(entityCulling::get);
        equipmentDistance.setVisible(() -> entityCulling.get() && skipDistantEquipment.get());
        reducedChunkUpdates.setVisible(entityCulling::get);
        noBlockBreakParticles.setVisible(entityCulling::get);
        lowAnimations.setVisible(entityCulling::get);
        noFallingBlocks.setVisible(entityCulling::get);

        noSprintParticles.setVisible(sprintOptimization::get);
        noSprintFov.setVisible(sprintOptimization::get);
        noSprintBobbing.setVisible(sprintOptimization::get);

        noJumpParticles.setVisible(jumpOptimization::get);
        noJumpFov.setVisible(jumpOptimization::get);
        noJumpBobbing.setVisible(jumpOptimization::get);
        noFallParticles.setVisible(jumpOptimization::get);

        noBlockOutline.setVisible(blockTargetOptimization::get);
        skipDistantOutline.setVisible(blockTargetOptimization::get);
        outlineMaxDistance.setVisible(() -> blockTargetOptimization.get() && skipDistantOutline.get());

        noStepParticles.setVisible(movementOptimization::get);
        noMovementBobbing.setVisible(movementOptimization::get);
        reducedPushChecks.setVisible(movementOptimization::get);
        noWaterSplash.setVisible(movementOptimization::get);
        noSoulSpeedParticles.setVisible(movementOptimization::get);

        noCritParticles.setVisible(entityTargetOptimization::get);
        noEnchantHitParticles.setVisible(entityTargetOptimization::get);
        noHurtAnimation.setVisible(entityTargetOptimization::get);
        hurtAnimationDistance.setVisible(() -> entityTargetOptimization.get() && noHurtAnimation.get());
        noDeathAnimation.setVisible(entityTargetOptimization::get);
        deathAnimationDistance.setVisible(() -> entityTargetOptimization.get() && noDeathAnimation.get());

        noBreakParticles.setVisible(blockInteractOptimization::get);
        noHitParticles.setVisible(blockInteractOptimization::get);
        noCrackOverlay.setVisible(blockInteractOptimization::get);

        limitTabPlayers.setVisible(tabOptimization::get);
        maxTabPlayers.setVisible(() -> tabOptimization.get() && limitTabPlayers.get());
        noTabHeads.setVisible(tabOptimization::get);
        noTabPing.setVisible(tabOptimization::get);
        cacheTabNames.setVisible(tabOptimization::get);

        fastChunkLoad.setVisible(loadOptimization::get);
        skipInitialEntities.setVisible(loadOptimization::get);
        noLoadParticles.setVisible(loadOptimization::get);
        loadGracePeriod.setVisible(loadOptimization::get);

        addSettings(particles, clouds, entityShadows,
                entityCulling, hardMode, maxRenderedEntities, entityCullingThreshold,
                cullBehind, cullBehindDistance, skipDistantFeatures, featureSkipDistance,
                skipArmorStands, skipNametags, nametagDistance,
                skipPassiveDistant, passiveDistance, skipDistantEquipment, equipmentDistance,
                reducedChunkUpdates, noBlockBreakParticles, lowAnimations, noFallingBlocks, noEnchantGlint,
                sprintOptimization, noSprintParticles, noSprintFov, noSprintBobbing,
                jumpOptimization, noJumpParticles, noJumpFov, noJumpBobbing, noFallParticles,
                blockTargetOptimization, noBlockOutline, skipDistantOutline, outlineMaxDistance,
                movementOptimization, noStepParticles, noMovementBobbing, reducedPushChecks, noWaterSplash, noSoulSpeedParticles,
                entityTargetOptimization, noCritParticles, noEnchantHitParticles,
                noHurtAnimation, hurtAnimationDistance, noDeathAnimation, deathAnimationDistance,
                blockInteractOptimization, noBreakParticles, noHitParticles, noCrackOverlay,
                tabOptimization, limitTabPlayers, maxTabPlayers, noTabHeads, noTabPing, cacheTabNames,
                loadOptimization, fastChunkLoad, skipInitialEntities, noLoadParticles, loadGracePeriod);
    }

    public static void onWorldJoin() {
        worldJoinTime = System.currentTimeMillis();
        isLoading = true;
        cachedTabEntries = null;
        lastTabCacheTime = 0;
        renderWhitelist.clear();
        nearbyEntityCount = 0;
        crowdedMode = false;
    }

    public static void updateLoadingState() {
        if (!loadOptimization.get()) { isLoading = false; return; }
        if (!isLoading) return;
        long elapsed = System.currentTimeMillis() - worldJoinTime;
        if (elapsed > (long) (loadGracePeriod.getFloat() * 1000)) isLoading = false;
    }

    public static boolean isWorldLoading() { return loadOptimization.get() && isLoading; }
    public static boolean shouldSkipEntityDuringLoad() { return isWorldLoading() && skipInitialEntities.get(); }
    public static boolean shouldSkipParticlesDuringLoad() { return isWorldLoading() && noLoadParticles.get(); }

    public static int getMaxTabPlayers() {
        if (!tabOptimization.get() || !limitTabPlayers.get()) return 80;
        return Math.round(maxTabPlayers.getFloat());
    }

    public static boolean shouldSkipTabHeads() { return tabOptimization.get() && noTabHeads.get(); }
    public static boolean shouldSkipTabPing() { return tabOptimization.get() && noTabPing.get(); }
    public static boolean shouldCacheTabNames() { return tabOptimization.get() && cacheTabNames.get(); }

    public static List<net.minecraft.client.network.PlayerListEntry> getCachedTabEntries(
            List<net.minecraft.client.network.PlayerListEntry> original) {
        if (!tabOptimization.get() || !cacheTabNames.get()) return original;
        long now = System.currentTimeMillis();
        if (cachedTabEntries == null || now - lastTabCacheTime > 500) {
            lastTabCacheTime = now;
            cachedTabEntries = new ArrayList<>(original);
        }
        return cachedTabEntries;
    }

    public static void resetTabCache() { cachedTabEntries = null; lastTabCacheTime = 0; }

    public static boolean shouldSkipBreakParticles() { return blockInteractOptimization.get() && noBreakParticles.get(); }
    public static boolean shouldSkipHitParticles() { return blockInteractOptimization.get() && noHitParticles.get(); }
    public static boolean shouldSkipCrackOverlay() { return blockInteractOptimization.get() && noCrackOverlay.get(); }

    public static boolean shouldSkipCritParticles() { return entityTargetOptimization.get() && noCritParticles.get(); }
    public static boolean shouldSkipEnchantHitParticles() { return entityTargetOptimization.get() && noEnchantHitParticles.get(); }

    public static boolean shouldSkipHurtAnimation(Entity entity) {
        if (!entityTargetOptimization.get() || !noHurtAnimation.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity == mc.player) return false;
        if (entity.getId() == targetedEntityId) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        float dist = hurtAnimationDistance.getFloat();
        return distSq > dist * dist;
    }

    public static boolean shouldSkipDeathAnimation(Entity entity) {
        if (!entityTargetOptimization.get() || !noDeathAnimation.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || entity == mc.player) return false;
        if (entity.getId() == targetedEntityId) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        float dist = deathAnimationDistance.getFloat();
        return distSq > dist * dist;
    }

    public static boolean shouldSkipStepParticles() { return movementOptimization.get() && noStepParticles.get(); }

    public static boolean shouldSkipMovementBobbing() {
        if (!movementOptimization.get() || !noMovementBobbing.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.getVelocity().horizontalLength() > 0.01;
    }

    public static boolean shouldSkipPushCheck() {
        if (!movementOptimization.get() || !reducedPushChecks.get()) return false;
        pushCheckCounter++;
        return (pushCheckCounter % 3 != 0);
    }

    public static boolean shouldSkipWaterSplash() { return movementOptimization.get() && noWaterSplash.get(); }
    public static boolean shouldSkipSoulSpeedParticles() { return movementOptimization.get() && noSoulSpeedParticles.get(); }

    public static boolean shouldSkipBlockOutline() { return blockTargetOptimization.get() && noBlockOutline.get(); }

    public static boolean shouldSkipDistantOutline() {
        if (!blockTargetOptimization.get() || !skipDistantOutline.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.crosshairTarget == null) return false;
        if (mc.crosshairTarget.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) return false;
        double distSq = mc.crosshairTarget.getPos().squaredDistanceTo(mc.player.getCameraPosVec(1.0f));
        float maxDist = outlineMaxDistance.getFloat();
        return distSq > maxDist * maxDist;
    }

    public static boolean shouldSkipSprintParticles() { return sprintOptimization.get() && noSprintParticles.get(); }
    public static boolean shouldSkipSprintFov() { return sprintOptimization.get() && noSprintFov.get(); }

    public static boolean shouldSkipSprintBobbing() {
        if (!sprintOptimization.get() || !noSprintBobbing.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.isSprinting();
    }

    public static boolean shouldSkipLandingParticles() { return jumpOptimization.get() && noJumpParticles.get(); }
    public static boolean shouldSkipFallParticles() { return jumpOptimization.get() && noFallParticles.get(); }

    public static boolean shouldSkipJumpFov() {
        if (!jumpOptimization.get() || !noJumpFov.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && !mc.player.isOnGround();
    }

    public static boolean shouldSkipJumpBobbing() {
        if (!jumpOptimization.get() || !noJumpBobbing.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        if (!mc.player.isOnGround()) {
            wasInAir = true;
            airTicks = 0;
            return true;
        } else if (wasInAir) {
            airTicks++;
            if (airTicks > 5) { wasInAir = false; airTicks = 0; return false; }
            return true;
        }
        return false;
    }

    public static void onFrameStart() {
        updateLoadingState();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        targetedEntityId = mc.targetedEntity != null ? mc.targetedEntity.getId() : -1;

        float yaw = mc.player.getYaw() * ((float) Math.PI / 180f);
        cachedLookX = -Math.sin(yaw);
        cachedLookZ = Math.cos(yaw);
        cachedPlayerX = mc.player.getX();
        cachedPlayerZ = mc.player.getZ();

        long now = System.nanoTime();
        if (now - lastWhitelistUpdate > 200_000_000L) {
            lastWhitelistUpdate = now;
            rebuildWhitelist();
        }
    }

    public static boolean shouldSkipEntity(Entity entity) {
        if (!entityCulling.get()) return false;

        if (shouldSkipEntityDuringLoad() && !(entity instanceof PlayerEntity)) return true;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return false;
        if (entity == mc.player) return false;
        if (entity.getId() == targetedEntityId) return false;
        if (entity instanceof LivingEntity living && living.hurtTime > 0) return false;

        if (entity instanceof LivingEntity living && living.isInvisible() && !living.isGlowing()) {
            if (!(entity instanceof PlayerEntity)) {
                if (!(entity instanceof ArmorStandEntity && entity.hasCustomName())) return true;
            }
        }

        if (entity instanceof LivingEntity living && living.isDead()) {
            if (entity.squaredDistanceTo(mc.player) > 16 * 16) return true;
        }

        double distSq = entity.squaredDistanceTo(mc.player);
        if (distSq > 48 * 48 && !(entity instanceof PlayerEntity)) return true;

        if (shouldSkipPassiveDistant(entity)) return true;

        if (!crowdedMode) return false;

        if (cullBehind.get()) {
            float minDist = cullBehindDistance.getFloat();
            if (distSq > minDist * minDist && isEntityBehindCached(entity)) return true;
        }

        if (!hardMode.get()) return false;

        if (skipArmorStands.get() && entity instanceof ArmorStandEntity && !entity.hasCustomName()) return true;

        return !renderWhitelist.contains(entity.getId());
    }

    public static boolean shouldSkipPassiveDistant(Entity entity) {
        if (!entityCulling.get() || !skipPassiveDistant.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        if (entity instanceof PlayerEntity) return false;
        if (entity.getId() == targetedEntityId) return false;
        if (entity.hasCustomName()) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        float dist = passiveDistance.getFloat();
        if (distSq < dist * dist) return false;
        if (entity instanceof LivingEntity living && living.hurtTime > 0) return false;
        return true;
    }

    public static boolean shouldSkipDistantEquipment(Entity entity) {
        if (!entityCulling.get() || !skipDistantEquipment.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        if (entity.getId() == targetedEntityId) return false;
        if (entity instanceof PlayerEntity) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        float dist = equipmentDistance.getFloat();
        return distSq > dist * dist;
    }

    public static boolean shouldSkipFeatures(Entity entity) {
        if (entityCulling.get() && skipDistantFeatures.get() && crowdedMode && hardMode.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && entity.getId() != targetedEntityId) {
                double distSq = entity.squaredDistanceTo(mc.player);
                float skipDist = featureSkipDistance.getFloat();
                if (distSq > skipDist * skipDist) return true;
            }
        }
        return shouldSkipDistantEquipment(entity);
    }

    public static boolean shouldSkipShadow(Entity entity) {
        if (!entityCulling.get() || !crowdedMode) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        double threshold = hardMode.get() ? 3 * 3 : 5 * 5;
        return distSq > threshold;
    }

    public static boolean shouldSkipNametag(Entity entity) {
        if (!entityCulling.get() || !skipNametags.get()) return false;
        if (!crowdedMode || !hardMode.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        if (entity.getId() == targetedEntityId) return false;
        double distSq = entity.squaredDistanceTo(mc.player);
        float dist = nametagDistance.getFloat();
        return distSq > dist * dist;
    }

    public static boolean shouldSkipItemEntity(Entity entity) {
        if (!entityCulling.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        return entity.squaredDistanceTo(mc.player) > 24 * 24;
    }

    public static boolean shouldSkipXPOrb(Entity entity) {
        if (!entityCulling.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        return entity.squaredDistanceTo(mc.player) > 16 * 16;
    }

    public static boolean shouldSkipBlockEntity(double x, double y, double z) {
        if (!entityCulling.get()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;
        double dx = x - mc.player.getX();
        double dy = y - mc.player.getY();
        double dz = z - mc.player.getZ();
        return dx * dx + dy * dy + dz * dz > 40 * 40;
    }

    public static boolean isCrowdedMode() { return crowdedMode; }
    public static int getNearbyEntityCount() { return nearbyEntityCount; }

    private static void rebuildWhitelist() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            nearbyEntityCount = 0;
            crowdedMode = false;
            renderWhitelist.clear();
            return;
        }

        Vec3d playerPos = mc.player.getPos();
        List<EntityDist> entities = new ArrayList<>();

        for (Entity entity : mc.world.getEntities()) {
            if (entity == mc.player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            double distSq = entity.squaredDistanceTo(playerPos.x, playerPos.y, playerPos.z);
            entities.add(new EntityDist(entity.getId(), distSq, entity instanceof PlayerEntity));
        }

        nearbyEntityCount = entities.size();
        crowdedMode = nearbyEntityCount >= Math.round(entityCullingThreshold.getFloat());

        if (!crowdedMode || !hardMode.get()) {
            renderWhitelist.clear();
            return;
        }

        entities.sort((a, b) -> {
            if (a.entityId == targetedEntityId && b.entityId != targetedEntityId) return -1;
            if (b.entityId == targetedEntityId && a.entityId != targetedEntityId) return 1;
            if (a.isPlayer && !b.isPlayer) return -1;
            if (b.isPlayer && !a.isPlayer) return 1;
            return Double.compare(a.distSq, b.distSq);
        });

        int maxRender = Math.round(maxRenderedEntities.getFloat());
        renderWhitelist.clear();
        for (int i = 0; i < Math.min(maxRender, entities.size()); i++) {
            renderWhitelist.add(entities.get(i).entityId);
        }
    }

    private static boolean isEntityBehindCached(Entity entity) {
        double dx = entity.getX() - cachedPlayerX;
        double dz = entity.getZ() - cachedPlayerZ;
        return dx * cachedLookX + dz * cachedLookZ < -0.3;
    }

    private record EntityDist(int entityId, double distSq, boolean isPlayer) {}
}
