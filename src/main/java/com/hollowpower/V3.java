package com.hollowpower;

/** Chhoto vector class (Minecraft er Vec3 er upor nirbhor na kore, jate version bodlaleo kaj kore). */
public final class V3 {
    public static final V3 ZERO = new V3(0, 0, 0);

    public final double x, y, z;

    public V3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public V3 add(V3 o) { return new V3(x + o.x, y + o.y, z + o.z); }

    public V3 add(double dx, double dy, double dz) { return new V3(x + dx, y + dy, z + dz); }

    public V3 sub(V3 o) { return new V3(x - o.x, y - o.y, z - o.z); }

    public V3 scale(double s) { return new V3(x * s, y * s, z * s); }

    public V3 lerp(V3 o, double t) { return new V3(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t); }

    public V3 cross(V3 o) { return new V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }

    public double length() { return Math.sqrt(x * x + y * y + z * z); }

    public double dist(V3 o) { return sub(o).length(); }

    public V3 normalized() {
        double l = length();
        return l < 1.0E-9 ? this : scale(1.0 / l);
    }
}
