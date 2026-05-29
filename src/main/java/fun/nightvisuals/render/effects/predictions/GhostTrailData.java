package fun.nightvisuals.render.effects.predictions;

public final class GhostTrailData {
    public final double[] x, y, z;
    public int     index;
    public boolean filled;

    public GhostTrailData(int capacity) {
        this.x = new double[capacity];
        this.y = new double[capacity];
        this.z = new double[capacity];
    }

    public int capacity() { return x.length; }
    public int size()     { return filled ? x.length : index; }

    public void append(double px, double py, double pz) {
        x[index] = px;
        y[index] = py;
        z[index] = pz;
        index = (index + 1) % x.length;
        if (index == 0) filled = true;
    }
}