package fun.nightvisuals.module;

import fun.nightvisuals.module.hud.*;
import fun.nightvisuals.module.render.*;
import fun.nightvisuals.module.utilities.*;
import fun.nightvisuals.module.visuals.*;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    public static final List<Module> modules = new ArrayList<>();

    public static void init() {
        modules.clear();

        register(
                FullBright.class, Zoom.class, AutoSprint.class, ItemScroller.class,
                ArmorHUD.class, TargetHUD.class, Trails.class, Potions.class,
                Watermark.class, AspectRatio.class, ClientColor.class, ItemESP.class, ItemPhysics.class,
                ChinaHat.class, Accessories.class, TargetESP.class, HitParticles.class, JumpCircles.class,
                Crosshair.class, Predictions.class, AutoRespawn.class, Cooldowns.class,
                HotKeys.class, GuiParticles.class, NoRender.class, Optimization.class,
                Animations.class, CommandRenamer.class,
                SelfTime.class, SelfWeather.class, SwingAnimation.class, HitSounds.class,
                FTHelper.class, FastSwap.class, CustomWorld.class, MoveEffects.class,
                InventoryHUD.class, HotBar.class, CooldownsHUD.class, ArrayListHUD.class, Coords.class, BlockOverlay.class,
                HitColor.class, ElytraSwap.class, AutoSwap.class, HWHelper.class, KillEffect.class,
                RWHelper.class, RWJoiner.class, NameProtect.class, SelfNametag.class, DiscordRPC.class,
                ChatHelper.class, FastEXP.class, ShiftTab.class
        );
    }

    @SafeVarargs
    private static void register(Class<? extends Module>... classes) {
        for (Class<? extends Module> clazz : classes) {
            try {
                modules.add(clazz.getDeclaredConstructor().newInstance());
                System.out.println("[ModuleManager] ✅ Registered: " + clazz.getSimpleName());
            } catch (Exception e) {
                System.out.println("[ModuleManager] ❌ Failed: " + clazz.getSimpleName()
                        + " — " + e.getClass().getSimpleName() + ": " + e.getMessage());
                if (e.getCause() != null) {
                    System.out.println("[ModuleManager]    Cause: " + e.getCause());
                }
            }
        }
    }

    public static <T extends Module> T getModule(Class<T> clazz) {
        for (Module m : modules) {
            if (clazz.isInstance(m)) {
                return clazz.cast(m);
            }
        }
        return null;
    }
}
