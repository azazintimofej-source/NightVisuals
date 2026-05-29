package fun.nightvisuals.optimization;

import fun.nightvisuals.mixin.accessors.PersistentProjectileEntityAccessor;
import fun.nightvisuals.render.effects.GhostCloudTrailRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public final class PredictionsTrailOptimization {

    private final Set<UUID> movingProjectiles = new HashSet<>();
    private final List<ProjectileEntity> activeProjectiles = new ArrayList<>();
    private final Map<UUID, List<GhostCloudTrailRenderer.SamplePoint>> ghostTrails = new HashMap<>();

    public void collectProjectiles(Iterable<Entity> entities, Predicate<ProjectileEntity> filter) {
        movingProjectiles.clear();
        activeProjectiles.clear();

        for (Entity entity : entities) {
            if (!(entity instanceof ProjectileEntity projectile)) {
                continue;
            }
            if (!filter.test(projectile)) {
                continue;
            }

            activeProjectiles.add(projectile);
            if (isProjectileMoving(projectile)) {
                movingProjectiles.add(projectile.getUuid());
            }
        }
    }

    private boolean isProjectileMoving(ProjectileEntity projectile) {
        if (projectile.isOnGround() || projectile.horizontalCollision || projectile.verticalCollision) {
            return false;
        }

        double speedSq = projectile.getVelocity().lengthSquared();
        if (projectile instanceof PersistentProjectileEntity) {
            if (((PersistentProjectileEntityAccessor) projectile).nightVisuals$isInGround()) {
                return false;
            }
            return speedSq > 0.0001;
        }
        return speedSq > 0.0002;
    }

    public Set<UUID> movingProjectiles() {
        return movingProjectiles;
    }

    public List<ProjectileEntity> activeProjectiles() {
        return activeProjectiles;
    }

    public Map<UUID, List<GhostCloudTrailRenderer.SamplePoint>> beginGhostTrails() {
        ghostTrails.clear();
        return ghostTrails;
    }
}
