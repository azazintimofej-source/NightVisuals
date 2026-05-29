package fun.nightvisuals.settings;

import net.minecraft.util.math.MathHelper;

public class SizeSetting extends Setting<Integer> {
    private final int minLevel;
    private final int maxLevel;
    private final float minScale;
    private final float maxScale;

    public SizeSetting(String name, int defaultLevel, int minLevel, int maxLevel, float minScale, float maxScale) {
        super(name, defaultLevel, SettingType.SIZE);
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.minScale = minScale;
        this.maxScale = maxScale;
        setValue(defaultLevel);
    }

    @Override
    public void setValue(Integer value) {
        super.setValue(MathHelper.clamp(value, minLevel, maxLevel));
    }

    public int getLevel() {
        return getValue();
    }

    public void increment() {
        setValue(getValue() + 1);
    }

    public void decrement() {
        setValue(getValue() - 1);
    }

    public float getScale() {
        if (maxLevel == minLevel) return minScale;
        float progress = (getValue() - minLevel) / (float) (maxLevel - minLevel);
        if (minScale <= 0.0f || maxScale <= 0.0f) {
            return minScale + (maxScale - minScale) * progress;
        }

        float logMin = (float) Math.log(minScale);
        float logMax = (float) Math.log(maxScale);
        return (float) Math.exp(logMin + (logMax - logMin) * progress);
    }

    public float getFloat() {
        return getScale();
    }

    @Override
    public Integer getMin() {
        return minLevel;
    }

    @Override
    public Integer getMax() {
        return maxLevel;
    }
}
