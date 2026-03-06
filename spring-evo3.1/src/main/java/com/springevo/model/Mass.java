package com.springevo.model;

public class Mass {

    public double x,  y;    // position (m)
    public double vx, vy;   // vitesse   (m/s)
    public double fx, fy;   // force accumulée (N) — réinitialisée chaque tick

    public final double mass;   // kg

    public boolean pinned = false;
    public boolean onGround = false;

    private double initialX;

    public Mass(double x, double y, double mass) {
        this.x    = x;
        this.y    = y;
        this.mass = mass;
        this.initialX = x;
    }

    public void resetForces() {
        fx = 0;
        fy = 0;
    }

    public void applyForce(double fx, double fy) {
        this.fx += fx;
        this.fy += fy;
    }

    /**
     * intégration semi-implicite d'Euler (plus stable que Euler explicite).
     *   v(t+dt) = v(t) + a*dt
     *   x(t+dt) = x(t) + v(t+dt)*dt   - utilise la nouvelle vitesse
     */
    public void integrate(double dt) {
        if (pinned) return;
        double ax = fx / mass;
        double ay = fy / mass;
        vx += ax * dt;
        vy += ay * dt;
        x  += vx * dt;
        y  += vy * dt;
    }

    public void applyAirDamping(double factor) {
        vx *= factor;
        vy *= factor;
    }

    public Vec2 velocity()  { return new Vec2(vx, vy); }
    public Vec2 position()  { return new Vec2(x, y); }

    public double displacementX() { return x - initialX; }

    public Mass copy() {
        Mass m = new Mass(x, y, mass);
        m.vx       = vx;
        m.vy       = vy;
        m.fx       = fx;
        m.fy       = fy;
        m.pinned   = pinned;
        m.initialX = initialX;
        return m;
    }

    @Override
    public String toString() {
        return String.format("Mass{pos=(%.2f,%.2f) vel=(%.2f,%.2f) m=%.1f}",
            x, y, vx, vy, mass);
    }
}
