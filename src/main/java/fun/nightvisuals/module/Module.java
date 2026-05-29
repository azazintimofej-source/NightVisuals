package fun.nightvisuals.module;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.Setting;
import net.minecraft.client.MinecraftClient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class Module {
    public final MinecraftClient mc = MinecraftClient.getInstance();

    private String name;
    private String description;
    private Category category;

    private boolean enabled;
    private boolean persistedEnabled;
    private int key;
    private boolean keyHolding = false;

    private final AnimationUtils.Spring toggleAnimation = AnimationUtils.Spring.smooth();
    public final List<Setting<?>> settings = new ArrayList<>();

    public enum Category {
        VISUALS("Visuals"),
        RENDER("Render"),
        UTILITIES("Utilities"),
        HUD("HUD"),
        CONFIGS("CONFIGS");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }
        public String getDisplayName() { return displayName; }
    }

    public Module() {
        ModuleRegister ann = this.getClass().getAnnotation(ModuleRegister.class);
        if (ann != null) {
            this.name = ann.name();
            this.description = ann.description();
            this.category = ann.category();
        } else {
            this.name = this.getClass().getSimpleName();
            this.description = "No description";
            this.category = Category.VISUALS;
        }
    }

    public void onEvent(Event event) {}
    public void onTick() {}
    public void onEnable() {}
    public void onDisable() {}

    public void toggle() {
        restoreEnabledState(!persistedEnabled);
    }

    public void setEnabled(boolean enabled) {
        persistedEnabled = enabled;
        applyEnabledState(enabled);
    }

    public void setRuntimeEnabled(boolean enabled) {
        applyEnabledState(enabled);
    }

    public void restoreEnabledState(boolean enabled) {
        persistedEnabled = enabled;
        applyEnabledState(enabled);
    }

    private void applyEnabledState(boolean enabled) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            if (enabled) onEnable();
            else onDisable();
        }
    }

    public void addSettings(Setting<?>... settings) {
        this.settings.addAll(Arrays.asList(settings));
    }

    public String getSuffix() {
        return settings.stream()
                .filter(s -> s instanceof ModeSetting)
                .map(s -> ((ModeSetting) s).getMode())
                .findFirst()
                .orElse(null);
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public boolean isPersistedEnabled() { return persistedEnabled; }
    public List<Setting<?>> getSettings() { return settings; }
    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }
    public boolean isKeyHolding() { return keyHolding; }
    public void setKeyHolding(boolean keyHolding) { this.keyHolding = keyHolding; }
}
