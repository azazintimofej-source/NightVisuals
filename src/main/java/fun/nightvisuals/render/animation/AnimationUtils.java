package fun.nightvisuals.render.animation;

public final class AnimationUtils {

    private AnimationUtils() {}

    public static final class Spring {
        private float value;
        private float target;
        private float velocity;
        private final float stiffness;
        private final float damping;
        private long lastMS;

        public Spring(float stiffness, float damping) {
            this(0f, stiffness, damping);
        }

        public Spring(float initial, float stiffness, float damping) {
            this.value     = initial;
            this.target    = initial;
            this.stiffness = stiffness;
            this.damping   = damping;
            this.velocity  = 0f;
            this.lastMS    = System.currentTimeMillis();
        }

        public static Spring bouncy() { return new Spring(120f, 11f); }

        public static Spring spring() { return new Spring(80f, 9f); }

        public static Spring smooth() { return new Spring(140f, 18f); }

        public static Spring snappy() { return new Spring(250f, 22f); }

        public void update() {
            long now = System.currentTimeMillis();
            float dt = Math.min((now - lastMS) / 1000f, 0.064f);
            lastMS = now;

            int steps   = Math.max(1, (int)(dt / 0.008f));
            float subDt = dt / steps;

            for (int i = 0; i < steps; i++) {
                float force = stiffness * (target - value) - damping * velocity;
                velocity += force * subDt;
                value    += velocity * subDt;
            }

            if (Math.abs(target - value) < 0.0003f && Math.abs(velocity) < 0.001f) {
                value    = target;
                velocity = 0f;
            }
        }

        public float getValue()  { return value; }
        public float getTarget() { return target; }

        public float getSmoothValue() {
            float t = clamp01(value);
            return t * t * (3f - 2f * t);
        }

        public void setTarget(float target) { this.target = target; }

        public void setValue(float value) {
            this.value    = value;
            this.velocity = 0f;
        }

        public boolean isSettled() {
            return Math.abs(target - value) < 0.0003f && Math.abs(velocity) < 0.001f;
        }
    }

    public static final class Timer {
        private float elapsed;
        private final float duration;
        private final boolean looping;

        public Timer(float durationSeconds) { this(durationSeconds, false); }

        public Timer(float durationSeconds, boolean looping) {
            this.duration = durationSeconds;
            this.looping  = looping;
        }

        public void update(float delta) {
            elapsed += delta;
            if (looping && elapsed >= duration) elapsed -= duration;
            else elapsed = Math.min(elapsed, duration);
        }

        public float getProgress() { return duration > 0 ? clamp01(elapsed / duration) : 1f; }
        public boolean isDone()    { return elapsed >= duration; }
        public void reset()        { elapsed = 0; }
        public float getElapsed()  { return elapsed; }
    }

    public static float linear(float t) { return t; }

    public static float easeInQuad(float t)  { return t * t; }
    public static float easeOutQuad(float t) { return t * (2 - t); }
    public static float easeInOutQuad(float t) {
        return t < 0.5f ? 2 * t * t : -1 + (4 - 2 * t) * t;
    }

    public static float easeInCubic(float t)  { return t * t * t; }
    public static float easeOutCubic(float t) { float u = 1 - t; return 1 - u * u * u; }
    public static float easeInOutCubic(float t) {
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }

    public static float easeInQuart(float t)  { return t * t * t * t; }
    public static float easeOutQuart(float t) { float u = 1 - t; return 1 - u * u * u * u; }

    public static float easeInExpo(float t) {
        return t == 0 ? 0 : (float) Math.pow(2, 10 * t - 10);
    }
    public static float easeOutExpo(float t) {
        return t == 1 ? 1 : 1 - (float) Math.pow(2, -10 * t);
    }

    public static float easeInSine(float t) {
        return 1 - (float) Math.cos(t * Math.PI / 2);
    }
    public static float easeOutSine(float t) {
        return (float) Math.sin(t * Math.PI / 2);
    }
    public static float easeInOutSine(float t) {
        return -(float)(Math.cos(Math.PI * t) - 1) / 2;
    }

    public static float easeOutElastic(float t) {
        if (t == 0 || t == 1) return t;
        return (float)(Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI / 3)) + 1);
    }

    public static float easeOutBack(float t) {
        final float c1 = 1.70158f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    public static float easeOutBounce(float t) {
        final float n1 = 7.5625f, d1 = 2.75f;
        if      (t < 1 / d1)       { return n1 * t * t; }
        else if (t < 2 / d1)       { t -= 1.5f / d1;   return n1 * t * t + 0.75f; }
        else if (t < 2.5f / d1)    { t -= 2.25f / d1;  return n1 * t * t + 0.9375f; }
        else                        { t -= 2.625f / d1; return n1 * t * t + 0.984375f; }
    }

    public static float smoothStep(float t) {
        t = clamp01(t);
        return t * t * (3 - 2 * t);
    }

    public static float smootherStep(float t) {
        t = clamp01(t);
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    public static float sin01(float time, float speed) {
        return 0.5f + 0.5f * (float) Math.sin(time * speed);
    }

    public static float sin(float time, float speed) {
        return (float) Math.sin(time * speed);
    }

    public static float lerp(float a, float b, float t)      { return a + (b - a) * t; }
    public static float clamp01(float v)                      { return Math.max(0f, Math.min(1f, v)); }
    public static float clamp(float v, float min, float max)  { return Math.max(min, Math.min(max, v)); }

    public static float progress(long startMs, long durationMs) {
        return clamp01((float)(System.currentTimeMillis() - startMs) / durationMs);
    }
}