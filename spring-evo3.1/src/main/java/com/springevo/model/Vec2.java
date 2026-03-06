package com.springevo.model;


public record Vec2(double x, double y) {

    public static final Vec2 ZERO = new Vec2(0, 0);
    public static final Vec2 UP   = new Vec2(0, 1);
    public static final Vec2 DOWN = new Vec2(0, -1);

    public Vec2 add(Vec2 o)        { return new Vec2(x + o.x, y + o.y); }
    public Vec2 sub(Vec2 o)        { return new Vec2(x - o.x, y - o.y); }
    public Vec2 scale(double s)    { return new Vec2(x * s,   y * s);   }
    public Vec2 negate()           { return new Vec2(-x, -y);           }
    public Vec2 addScaled(Vec2 o, double s) { return new Vec2(x + o.x*s, y + o.y*s); }

    public double dot(Vec2 o)      { return x * o.x + y * o.y; }
    public double normSq()         { return x*x + y*y; }
    public double norm()           { return Math.sqrt(normSq()); }

    public Vec2 normalize() {
        double n = norm();
        return n > 1e-9 ? scale(1.0 / n) : ZERO;
    }

    public double distanceTo(Vec2 o) { return sub(o).norm(); }

    public Vec2 lerp(Vec2 other, double t) {
        return new Vec2(x + (other.x - x) * t, y + (other.y - y) * t);
    }

    @Override
    public String toString() { return String.format("(%.3f, %.3f)", x, y); }
}
