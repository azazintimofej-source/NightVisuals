package fun.nightvisuals.cache;

public final class CustomWorldAtmosphereCache {

    private static float lastR = Float.NaN;
    private static float lastG = Float.NaN;
    private static float lastB = Float.NaN;

    private CustomWorldAtmosphereCache() {
    }

    public static void applyFogColor(float r, float g, float b) {
        lastR = r;
        lastG = g;
        lastB = b;
    }

    public static float getR() { return lastR; }
    public static float getG() { return lastG; }
    public static float getB() { return lastB; }
}