package fun.nightvisuals.render.color;

public final class AnimatedColor {

    private int   current;
    private int   target;
    private float speed;

    public AnimatedColor(int initial) {
        this(initial, 0.15f);
    }

    public AnimatedColor(int initial, float speed) {
        this.current = initial;
        this.target  = initial;
        this.speed   = speed;
    }

    public void setTarget(int color) {
        this.target = color;
    }

    public void set(int color) {
        this.current = color;
        this.target  = color;
    }

    public void tick() {
        current = ColorUtils.lerp(current, target, speed);
    }

    public int get() {
        return current;
    }

    public int getTarget() { return target; }

    public AnimatedColor withSpeed(float speed) {
        this.speed = speed;
        return this;
    }
}