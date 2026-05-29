package fun.nightvisuals.render.effects.accessories;

import fun.nightvisuals.settings.BooleanSetting;
import net.minecraft.util.Identifier;

/**
 * Базовый класс 2D-аксессуара (PNG-спрайт), который рисуется на игроке.
 *
 * <p>Каждый аксессуар хранит собственный переключатель {@link BooleanSetting} —
 * его состояние автоматически сохраняется через {@code ConfigManager}.</p>
 *
 * <p>Отрисовка идёт billboard-спрайтами через {@link SpriteRenderer}: текстура
 * {@link #texture} всегда повёрнута к камере, поэтому выглядит как качественный 2D-арт.</p>
 */
public abstract class Accessory {

    private final String name;
    private final String description;
    private final Identifier texture;
    private final int texW;
    private final int texH;
    private final BooleanSetting enabled;

    private static final long APPEAR_MS = 480L;
    private boolean wasEnabled = false;
    private long enabledAtMs = 0L;

    protected Accessory(String name, String description, Identifier texture, int texW, int texH) {
        this.name = name;
        this.description = description;
        this.texture = texture;
        this.texW = texW;
        this.texH = texH;
        this.enabled = new BooleanSetting(name, false);
    }

    /** Отрисовка одного кадра аксессуара в мировых координатах. */
    public abstract void render(AccessoryContext ctx);

    /**
     * Прогресс анимации «врубления» 0..1: при включении плавно нарастает за {@link #APPEAR_MS}.
     * Вызывать один раз за кадр перед {@link #render(AccessoryContext)}.
     */
    public float appearProgress() {
        boolean en = enabled.get();
        long now = System.currentTimeMillis();
        if (en && !wasEnabled) enabledAtMs = now;
        wasEnabled = en;
        if (!en) return 0f;
        float p = (now - enabledAtMs) / (float) APPEAR_MS;
        return p < 0f ? 0f : (p > 1f ? 1f : p);
    }

    public boolean isEnabled() { return enabled.get(); }

    public void setEnabled(boolean value) { enabled.set(value); }

    public void toggle() { enabled.set(!enabled.get()); }

    /** Настройка-переключатель — отдаётся модулю для сохранения и показа в панели. */
    public BooleanSetting getSetting() { return enabled; }

    public String getName() { return name; }

    public String getDescription() { return description; }

    /** Текстура-превью для GUI и отрисовки. */
    public Identifier getTexture() { return texture; }

    /** Кэшированная объёмная геометрия (силуэт) текстуры для 2.5D-отрисовки. */
    public VoxelSpriteRenderer.Mesh getMesh() { return VoxelSpriteRenderer.mesh(texture); }

    public int getTexW() { return texW; }

    public int getTexH() { return texH; }
}
