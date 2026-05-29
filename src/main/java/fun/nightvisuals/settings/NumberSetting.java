package fun.nightvisuals.settings;

import net.minecraft.util.math.MathHelper;

public class NumberSetting extends Setting<Float> {
    private final float min, max, step;

    public NumberSetting(String name, float defaultValue, float min, float max, float step) {
        super(name, defaultValue, Setting.SettingType.SLIDER);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override
    public void setValue(Float value) {
        super.setValue(MathHelper.clamp(value, min, max));
    }

    @Override
    public Float getMin() { return min; }

    @Override
    public Float getMax() { return max; }

    public float getStep() { return step; }

    public float getFloat() { return getValue(); }

    public int getInt() { return getValue().intValue(); }
}