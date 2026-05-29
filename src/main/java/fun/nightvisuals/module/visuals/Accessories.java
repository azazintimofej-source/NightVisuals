package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.effects.accessories.Accessory;
import fun.nightvisuals.render.effects.accessories.AccessoryContext;
import fun.nightvisuals.render.effects.accessories.AccessoryManager;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@ModuleRegister(
        name = "Accessories",
        description = "2D-аксессуары на игроке",
        category = Module.Category.VISUALS
)
public class Accessories extends Module {

    public final BooleanSetting onlySelf = new BooleanSetting("Только я", true);
    public final NumberSetting  scale    = new NumberSetting("Размер",      1.0f, 0.5f, 2.0f, 0.01f);
    public final NumberSetting  yOffset  = new NumberSetting("Смещение Y",  0.0f, -0.5f, 0.5f, 0.01f);

    public Accessories() {
        AccessoryManager.init();
        addSettings(onlySelf, scale, yOffset);
        for (Accessory accessory : AccessoryManager.getAccessories()) {
            addSettings(accessory.getSetting());
        }
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("accessories")) return;
        if (event instanceof EventRender3D e) {
            handleRender(e);
        }
    }

    private void handleRender(EventRender3D e) {
        if (mc.world == null || mc.player == null) return;

        boolean anyEnabled = false;
        for (Accessory a : AccessoryManager.getAccessories()) {
            if (a.isEnabled()) { anyEnabled = true; break; }
        }
        if (!anyEnabled) return;

        boolean firstPerson = e.isFirstPerson();
        // Важно: брать миллисекунды по модулю, иначе огромное значение теряет точность
        // во float и анимации «застывают». Период кратен 360° для непрерывного вращения.
        float time = (float) ((System.currentTimeMillis() % 3_600_000L) / 1000.0);

        NVRenderSystem.RenderState saved = NVRenderSystem.saveState();
        NVRenderSystem.begin3D(NVRenderSystem.BlendMode.NORMAL);
        try {
            if (onlySelf.get()) {
                if (!firstPerson) {
                    renderForPlayer(mc.player, e, time);
                }
            } else {
                for (AbstractClientPlayerEntity player : mc.world.getPlayers()) {
                    if (player == mc.player && firstPerson) continue;
                    renderForPlayer(player, e, time);
                }
            }
        } finally {
            NVRenderSystem.end();
            saved.restore();
        }
    }

    private void renderForPlayer(net.minecraft.entity.player.PlayerEntity player,
                                 EventRender3D e, float time) {
        if (player == null) return;

        float delta = e.getPartialTicks();
        Vec3d cam = e.getCameraPos();
        MatrixStack matrices = e.getMatrixStack();

        Vec3d pos = player.getLerpedPos(delta);
        Box box = player.getBoundingBox();
        double height = box.maxY - box.minY;
        double off = yOffset.getFloat();
        double feetY = pos.y + off;
        double headY = pos.y + height + off;

        float bodyYaw = net.minecraft.util.math.MathHelper.lerpAngleDegrees(
                delta, player.prevBodyYaw, player.bodyYaw);
        float headYaw = net.minecraft.util.math.MathHelper.lerpAngleDegrees(
                delta, player.prevHeadYaw, player.headYaw);
        float headPitch = player.getPitch(delta);

        float s = scale.getFloat();
        AccessoryContext ctx = new AccessoryContext(matrices, cam, player,
                pos.x, pos.z, feetY, headY, time, s, bodyYaw, headYaw, headPitch);

        for (Accessory accessory : AccessoryManager.getAccessories()) {
            if (!accessory.isEnabled()) continue;
            ctx.appearValue = accessory.appearProgress();
            accessory.render(ctx);
        }
    }
}
