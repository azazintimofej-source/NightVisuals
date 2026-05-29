package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.cache.HealthCache;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.targethud.EntityHeadRenderer;
import fun.nightvisuals.targethud.EntityModelRenderer;
import fun.nightvisuals.utils.EntityUtils;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.module.hud.TargetHUD;
import fun.nightvisuals.module.utilities.NameProtect;
import fun.nightvisuals.module.visuals.HitColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class TargetHudElement implements HudElement {
    private static final long SCOREBOARD_HEALTH_REFRESH_MS = 250L;

    private int x = 100, y = 100;
    private final Map<Integer, Long> scoreboardHealthChecks = new HashMap<>();

    private LivingEntity lastTarget = null;
    private long lastTargetTime = 0;
    private final MinecraftClient mc = MinecraftClient.getInstance();

    private float getMaxDistance() {
        var module = ModuleManager.getModule(TargetHUD.class);
        return module != null && module.isEnabled()
                ? TargetHUD.getDistance()
                : 3.0f;
    }

    private DrawContext activeContext;

    private float anim = 0f, hpAnim = 0f, delayedHpAnim = 0f, textHpAnim = 0f, maxHpAnim = 20f, damageShake = 0f;
    private long lastDamageTime = 0L;
    private float lastHpPerc = 1f;
    private static final long DELAYED_HOLD_MS = 400L;

    @Override
    public void render(DrawContext context) {
        try {
            activeContext = context;
            renderInternal(context);
        } catch (Exception e) {
            lastTarget = null;
            anim = 0f;
            resetHpAnimations();
        } finally {
            activeContext = null;
        }
    }

    private void renderInternal(DrawContext context) {
        if (!ConfigFetcher.getBool("targetHUD")) return;
        if (mc.world == null || mc.player == null) return;
        if (!mc.player.isAlive()) return;

        boolean isEditing = mc.currentScreen instanceof ChatScreen;
        LivingEntity currentTarget = isEditing ? mc.player : getTarget();

        if (currentTarget != null) {
            if (lastTarget != currentTarget) {
                resetHpAnimations();
                if (currentTarget.isAlive()) {
                    HealthCache.update(currentTarget.getId(), currentTarget.getHealth());
                    syncHpAnimations(currentTarget);
                }
            }
            lastTarget = currentTarget;
            lastTargetTime = System.currentTimeMillis();
        }

        if (lastTarget != null && lastTarget.isInvisible() && !isGlowingInvisible(lastTarget)) {
            lastTarget = null;
            anim = 0f;
            resetHpAnimations();
            return;
        }

        boolean shouldShow = false;
        if (ModuleManager.getModule(TargetHUD.class) != null
                && ModuleManager.getModule(TargetHUD.class).isEnabled()
                && lastTarget != null) {

            if (isEditing) {
                shouldShow = true;
            } else if (lastTarget == mc.player) {
                shouldShow = false;
            } else {
                shouldShow = lastTarget.isAlive() && currentTarget == lastTarget;
            }
        }

        anim = MathHelper.lerp(0.25f, anim, shouldShow ? 1.0f : 0.0f);

        if (anim < 0.01f) {
            if (!shouldShow) {
                lastTarget = null;
                resetHpAnimations();
            }
            return;
        }

        if (lastTarget == null) return;

        updateHover();

        MatrixStack matrices = context.getMatrices();

        float targetShake = lastTarget.hurtTime > 0
                ? (float) (Math.sin(lastTarget.hurtTime * 1.5f) * (lastTarget.hurtTime * 0.8f))
                : 0f;
        if (HitColor.isHit(lastTarget.getUuid())) {
            float hitAlpha = HitColor.getOverlayAlpha(lastTarget.getUuid());
            float hitShake = (float) Math.sin((1.0f - hitAlpha) * 18.0f) * (hitAlpha * 7.5f);
            if (Math.abs(hitShake) > Math.abs(targetShake)) {
                targetShake = hitShake;
            }
        }
        damageShake = MathHelper.lerp(0.15f, damageShake, TargetHUD.shake.get() ? targetShake : 0f);

        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float scaleValue = TargetHUD.size.getScale() * easeOutBack(anim) * hoverScale;
        float fAlpha = MathHelper.clamp(anim, 0, 1);

        float hudAbsX = x + damageShake;
        float hudAbsY = y + hoverLift;

        boolean isHiddenTarget = isGlowingInvisible(lastTarget);

        matrices.push();
        matrices.translate(hudAbsX, hudAbsY, 0);
        matrices.scale(scaleValue, scaleValue, 1.0f);

        drawModernBackground(matrices, 155, 50, fAlpha);
        drawInfo(context, fAlpha, 155, lastTarget, isHiddenTarget);

        matrices.pop();

        try {
            drawAvatarScreenSpace(context, lastTarget, isHiddenTarget, hudAbsX, hudAbsY, scaleValue, fAlpha);
        } catch (Exception e) {
            matrices.push();
            matrices.translate(hudAbsX, hudAbsY, 0);
            matrices.scale(scaleValue, scaleValue, 1.0f);
            drawAvatarFallback(context, fAlpha, true);
            matrices.pop();
        }
    }

    private void resetHpAnimations() {
        hpAnim = 0f;
        delayedHpAnim = 0f;
        textHpAnim = 0f;
        maxHpAnim = 0f;
        lastHpPerc = 0f;
        lastDamageTime = 0L;
    }

    private void syncHpAnimations(LivingEntity target) {
        float displayHp = getDisplayHealth(target);
        float maxHp = getMaxHealth(target);
        if (maxHp <= 0f) maxHp = 20f;

        textHpAnim = displayHp;
        maxHpAnim = maxHp;
        hpAnim = MathHelper.clamp(displayHp / maxHp, 0f, 1f);
        delayedHpAnim = hpAnim;
        lastHpPerc = hpAnim;
        lastDamageTime = 0L;
    }

    private float smoothHealth(float current, float target, float riseSpeed, float fallSpeed) {
        float speed = target > current ? riseSpeed : fallSpeed;
        return MathHelper.lerp(speed, current, target);
    }

    private boolean isGlowingInvisible(LivingEntity entity) {
        if (entity == null) return false;
        if (!entity.isInvisible()) return false;
        if (entity.hasStatusEffect(StatusEffects.GLOWING)) return true;
        try {
            for (ItemStack armor : entity.getArmorItems()) {
                if (armor != null && !armor.isEmpty()) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private LivingEntity getTarget() {
        if (mc.player == null || mc.world == null) return null;

        Vec3d eyePos = mc.player.getCameraPosVec(1.0f);
        Vec3d lookVec = mc.player.getRotationVec(1.0f);
        float maxDist = getMaxDistance();
        Vec3d traceVec = eyePos.add(lookVec.multiply(maxDist));

        LivingEntity bestEntity = null;
        float closestDist = maxDist;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == mc.player) continue;
            if (!living.isAlive()) continue;
            if (!EntityUtils.isValidTarget(living, false, true)) continue;

            Box box = living.getBoundingBox().expand(0.3);
            Optional<Vec3d> hit = box.raycast(eyePos, traceVec);

            if (hit.isPresent()) {
                float dist = (float) eyePos.distanceTo(hit.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    bestEntity = living;
                }
            }
        }
        return bestEntity;
    }

    private void drawCheckeredAvatarBackground(MatrixStack matrices, float x, float y, float size, float alpha) {
        int panelColor = ClientColor.getPanelColor();
        int r = (panelColor >> 16) & 0xFF;
        int g = (panelColor >> 8) & 0xFF;
        int b = panelColor & 0xFF;
        boolean isDarkTheme = (r + g + b) < 300;

        int baseColor = isDarkTheme ? 0x252525 : 0x2A2A2A;
        Render.roundedRect(matrices, x, y, size, size, 0, Render.reAlpha(baseColor, alpha * 0.95f));

        if (!isDarkTheme) {
            Render.roundedBorder(matrices, x, y, size, size, 4, 1f, Render.reAlpha(0x444444, alpha * 0.5f));
            return;
        }

        int squareSize = 4;
        int darkSq = Render.reAlpha(0x1E1E1E, alpha * 0.85f);
        int lightSq = Render.reAlpha(0x2D2D2D, alpha * 0.85f);

        RenderSystem.enableBlend();

        for (int row = 0; row < size / squareSize; row++) {
            for (int col = 0; col < size / squareSize; col++) {
                float sx = x + col * squareSize;
                float sy = y + row * squareSize;
                int color = ((row + col) % 2 == 0) ? darkSq : lightSq;
                Render.rect(matrices, sx, sy, squareSize, squareSize, color);
            }
        }

        Render.roundedBorder(matrices, x, y, size, size, 4, 1.2f, Render.reAlpha(0x555555, alpha * 0.6f));
    }

    private void drawAvatarFallback(DrawContext context, float fAlpha, boolean isHidden) {
        MatrixStack matrices = context.getMatrices();
        drawCheckeredAvatarBackground(matrices, 8, 8, 34, fAlpha);

        if (isHidden) {
            int qColor = Render.reAlpha(0xFFFFFF, fAlpha);

            matrices.push();
            matrices.translate(8, 8, 0);

            String q = "?";
            float w = fontNormal.getWidth(q);

            float scale = 1.6f;
            float posX = 17f - (w * scale) / 2f;
            float posY = 3f;

            matrices.translate(posX, posY, 0);
            matrices.scale(scale, scale, 1f);

            fontNormal.draw(context, q, 0, 0, qColor);
            matrices.pop();
        }
    }

    private void drawAvatarScreenSpace(DrawContext context, LivingEntity target, boolean isHidden,
                                       float hudX, float hudY, float scale, float fAlpha) {
        MatrixStack matrices = context.getMatrices();

        if (isHidden) {
            matrices.push();
            matrices.translate(hudX, hudY, 0);
            matrices.scale(scale, scale, 1.0f);
            drawAvatarFallback(context, fAlpha, true);
            matrices.pop();
            return;
        }

        if (TargetHUD.mode.getMode().equals("3D")) {
            EntityModelRenderer.render(context, target, hudX, hudY, scale, (int) (17 * scale),
                    (float) mc.mouse.getX(), (float) mc.mouse.getY(), fAlpha);
            return;
        }

        float headX = hudX + 8 * scale;
        float headY = hudY + 8 * scale;
        float headSize = 34 * scale;
        float r = 4 * scale;

        matrices.push();
        matrices.translate(hudX, hudY, 0);
        matrices.scale(scale, scale, 1.0f);
        drawCheckeredAvatarBackground(matrices, 8, 8, 34, fAlpha);
        matrices.pop();
        context.draw();

        EntityHeadRenderer.renderHead(context, target, (int) headX, (int) headY, (int) headSize);
        context.draw();

        float hitAlpha = HitColor.isHit(target.getUuid()) ? HitColor.getOverlayAlpha(target.getUuid()) : 0f;
        if (target.hurtTime > 0 || hitAlpha > 0.01f) {
            float overlayAlpha = Math.max(
                    (target.hurtTime / 10f) * 0.45f * fAlpha,
                    hitAlpha * 0.45f * fAlpha
            );
            Render.roundedRect(matrices, (int) headX, (int) headY, (int) headSize, (int) headSize, 0,
                    Render.reAlpha(0xFF0000, overlayAlpha));
        }
    }

    private float getDisplayHealth(LivingEntity target) {
        if (target == null) return 0f;

        if (target instanceof PlayerEntity) {
            float cached = HealthCache.get(target.getId(), -1f);
            if (cached >= 0f && !shouldRefreshScoreboardHealth(target.getId())) {
                return cached;
            }

            if (mc.world != null) {
                try {
                    var sb = mc.world.getScoreboard();
                    for (ScoreboardObjective objective : sb.getObjectives()) {
                        var score = sb.getScore(target, objective);
                        if (score != null) {
                            int val = score.getScore();
                            if (val > 0 && val <= 2048) {
                                HealthCache.update(target.getId(), val);
                                markScoreboardHealthCheck(target.getId());
                                return val;
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }

            markScoreboardHealthCheck(target.getId());
            if (cached >= 0f) return cached;

            return target.getHealth();
        }

        return target.getHealth();
    }

    private float getMaxHealth(LivingEntity target) {
        float actual = Math.max(target.getMaxHealth(), 1f);
        if (!(target instanceof PlayerEntity)) {
            return actual;
        }
        float cached = HealthCache.getMaxHealth(target.getId(), -1f);
        if (cached > 0f) {
            return Math.max(actual, cached);
        }
        return actual;
    }

    private void drawModernBackground(MatrixStack matrices, float w, float h, float fAlpha) {
        int accent = TargetHUD.useClientColor.get()
                ? ClientColor.getColor()
                : (TargetHUD.customHealthBarColor.get() ? TargetHUD.healthBarColor.getColor() : TargetHUD.healthBarGradientStart.getColor());
        int bgColor = TargetHUD.useClientColor.get() ? ClientColor.getPanelColor() : mix(accent, 0xFF000000, 0.78f);
        int cardColor = TargetHUD.useClientColor.get() ? ClientColor.getCardColor() : mix(accent, 0xFFFFFFFF, 0.18f);
        int finalBg = (bgColor & 0x00FFFFFF) | ((int)(255 * fAlpha * 0.95f) << 24);
        int finalCard = (cardColor & 0x00FFFFFF) | ((int)(255 * fAlpha * 0.5f) << 24);

        RenderSystem.enableBlend();
        Render.roundedRect(matrices, 0, 0, w, h, 10, finalBg);
        Render.roundedRect(matrices, -0.5f, -0.5f, w + 1, h + 1, 10.5f, finalCard);
    }

    private void drawInfo(DrawContext context, float fAlpha, float w, LivingEntity target, boolean isHiddenTarget) {
        MatrixStack matrices = context.getMatrices();

        int baseAccent = TargetHUD.customHealthBarColor.get()
                ? TargetHUD.healthBarColor.getColor()
                : (TargetHUD.useClientColor.get()
                ? ClientColor.getColor()
                : TargetHUD.healthBarGradientStart.getColor());
        int textColor = TargetHUD.useClientColor.get() ? ClientColor.getTextColor() : mix(0xFFFFFFFF, baseAccent, 0.08f);
        int baseGradientStart = TargetHUD.useClientColor.get() && !TargetHUD.customHealthBarColor.get()
                ? ClientColor.getColor()
                : TargetHUD.healthBarGradientStart.getColor();
        int baseGradientEnd = TargetHUD.useClientColor.get() && !TargetHUD.customHealthBarColor.get()
                ? ClientColor.getAccentSecondaryColor()
                : TargetHUD.healthBarGradientEnd.getColor();
        int hitAccent = TargetHUD.customHealthBarColor.get() && TargetHUD.customHitHealthBarColor.get()
                ? TargetHUD.hitHealthBarColor.getColor()
                : (TargetHUD.useClientColor.get()
                ? ClientColor.getAccentSecondaryColor()
                : baseAccent);

        String name = isHiddenTarget ? "Unknown" : NameProtect.replace(target.getName().getString());
        float nameWidth = fontNormal.getWidth(name);
        float nameScale = Math.min(0.75f, 95f / nameWidth);

        matrices.push();
        matrices.translate(50, 11, 0);
        matrices.scale(nameScale, nameScale, 1f);
        fontNormal.draw(context, name, 0, 0, Render.reAlpha(textColor, fAlpha));
        matrices.pop();

        String hpText;
        float displayHp = 0;
        float maxHp = 20f;

        if (isHiddenTarget) {
            hpText = "HP: ???";
            textHpAnim = 0f;
            hpAnim = 0f;
            delayedHpAnim = 0f;
        } else {
            displayHp = getDisplayHealth(target);
            maxHp = getMaxHealth(target);
            if (maxHp <= 0f) maxHp = 20f;

            textHpAnim = smoothHealth(textHpAnim, displayHp, 0.22f, 0.09f);
            maxHpAnim = smoothHealth(maxHpAnim, maxHp, 0.18f, 0.18f);

            hpText = String.format("HP: %.1f / %.1f", textHpAnim, maxHpAnim);
        }

        matrices.push();
        matrices.translate(50, 23, 0);
        matrices.scale(0.65f, 0.65f, 1f);
        fontSmall.draw(context, hpText, 0, 0, Render.reAlpha(textColor, fAlpha * 0.65f));
        matrices.pop();

        float barX = 50, barY = 35, barW = 95, barH = 5;
        Render.roundedRect(matrices, barX, barY, barW, barH, 2.5f,
                Render.reAlpha(0x000000, fAlpha * 0.35f));

        if (!isHiddenTarget && target.isAlive()) {
            float hpPerc = (maxHp > 0)
                    ? MathHelper.clamp(displayHp / maxHp, 0f, 1f)
                    : 0f;

            hpAnim = smoothHealth(hpAnim, hpPerc, 0.25f, 0.35f);

            long now = System.currentTimeMillis();
            if (hpPerc < lastHpPerc - 0.0005f) {
                lastDamageTime = now;
            }
            lastHpPerc = hpPerc;

            if (delayedHpAnim < hpAnim) {
                delayedHpAnim = hpAnim;
            } else {
                long sinceHit = now - lastDamageTime;
                if (sinceHit < DELAYED_HOLD_MS) {
                } else {
                    delayedHpAnim = smoothHealth(delayedHpAnim, hpAnim, 1f, 0.06f);
                }
            }

            if (delayedHpAnim > hpAnim + 0.001f) {
                Render.roundedRect(matrices, barX, barY, barW * delayedHpAnim, barH, 2.5f,
                        Render.reAlpha(0xC0C0C0, fAlpha * 0.55f));
            }

            if (hpAnim > 0.001f) {
                boolean trackedHit = TargetHUD.isRecentHit(target.getUuid());
                boolean critHit = TargetHUD.isRecentCritHit(target.getUuid());
                boolean allowHitColor = TargetHUD.customHealthBarColor.get() && TargetHUD.customHitHealthBarColor.get();
                boolean isHitNow = allowHitColor && (TargetHUD.onlyCritHitHealthBarColor.get()
                        ? critHit
                        : target.hurtTime > 0 || trackedHit);
                int accent = isHitNow ? hitAccent : baseAccent;

                if (TargetHUD.healthBarGradient.get()) {
                    Render.roundedCornerGradient(matrices,
                            barX, barY, barW * hpAnim, barH, 2.5f,
                            Render.reAlpha(baseGradientStart, fAlpha),
                            Render.reAlpha(baseGradientEnd, fAlpha),
                            Render.reAlpha(baseGradientStart, fAlpha),
                            Render.reAlpha(baseGradientEnd, fAlpha));
                    Render.roundedCornerGradient(matrices,
                            barX, barY, barW * hpAnim, barH * 0.52f, 2.5f,
                            Render.reAlpha(0xFFFFFFFF, fAlpha * 0.18f),
                            Render.reAlpha(0xFFFFFFFF, fAlpha * 0.05f),
                            Render.reAlpha(0x00FFFFFF, 0.0f),
                            Render.reAlpha(0x00FFFFFF, 0.0f));
                    if (isHitNow) {
                        Render.roundedRect(matrices, barX, barY, barW * hpAnim, barH, 2.5f,
                                Render.reAlpha(accent, fAlpha * 0.22f));
                    }
                } else {
                    Render.roundedRect(matrices, barX, barY, barW * hpAnim, barH, 2.5f,
                            Render.reAlpha(accent, fAlpha));
                }
            }
        } else if (isHiddenTarget) {
            delayedHpAnim = 1f;
            Render.roundedRect(matrices, barX, barY, barW, barH, 2.5f,
                    Render.reAlpha(0x666666, fAlpha * 0.5f));
        }
    }

    private float easeOutBack(float x) {
        return (float) (1 + 2.70158 * Math.pow(x - 1, 3) + 1.70158 * Math.pow(x - 1, 2));
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int)(155 * TargetHUD.size.getScale()); }
    @Override public int getHeight() { return (int)(50 * TargetHUD.size.getScale()); }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "TargetHUD"; }

    private int mix(int base, int accent, float factor) {
        factor = MathHelper.clamp(factor, 0f, 1f);
        int br = (base >> 16) & 0xFF;
        int bg = (base >> 8) & 0xFF;
        int bb = base & 0xFF;
        int ar = (accent >> 16) & 0xFF;
        int ag = (accent >> 8) & 0xFF;
        int ab = accent & 0xFF;
        int r = (int) (br + (ar - br) * factor);
        int g = (int) (bg + (ag - bg) * factor);
        int b = (int) (bb + (ab - bb) * factor);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private boolean shouldRefreshScoreboardHealth(int entityId) {
        Long lastCheck = scoreboardHealthChecks.get(entityId);
        return lastCheck == null || System.currentTimeMillis() - lastCheck >= SCOREBOARD_HEALTH_REFRESH_MS;
    }

    private void markScoreboardHealthCheck(int entityId) {
        scoreboardHealthChecks.put(entityId, System.currentTimeMillis());
    }
}