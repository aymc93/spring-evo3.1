package com.springevo.physics;

import com.springevo.model.Creature;
import com.springevo.model.Mass;
import com.springevo.model.Spring;

public class PhysicsWorld {

    private final PhysicsConfig config;
    private Terrain terrain = null;
    private Wind    wind    = Wind.NONE;

    public PhysicsWorld(PhysicsConfig config) {
        this.config = config;
    }

    public void setTerrain(Terrain t) { this.terrain = t; }
    public void setWind(Wind w)       { this.wind    = (w != null) ? w : Wind.NONE; }

    public void step(Creature creature, double simTime) {
        Mass[]   masses  = creature.masses;
        Spring[] springs = creature.springs;

        // 1. Reset forces
        for (Mass m : masses) m.resetForces();

        // 2. Gravité
        double g = config.getGravity();
        for (Mass m : masses) {
            if (!m.pinned) m.applyForce(0, g * m.mass);
        }

        // 3. Vent
        if (wind.isActive()) {
            double wx = wind.forceX(simTime);
            for (Mass m : masses) {
                if (!m.pinned) m.applyForce(wx * m.mass, 0);
            }
        }

        // 4. Forces ressorts/muscles
        for (Spring s : springs) s.applyForces(masses, simTime);

        // 5. Intégration + amortissement air
        double dt      = config.getTimeStep();
        double damping = config.getAirDamping();

        for (Mass m : masses) {
            m.integrate(dt);
            m.applyAirDamping(damping);
            m.onGround = false;
        }

        // 6. Collisions avec le sol (terrain ou plat)
        double restitution = config.getGroundRestitution();
        double friction    = config.getGroundFriction();

        for (Mass m : masses) {
            double groundY = (terrain != null)
                ? config.getGroundY() + terrain.getHeight(m.x)
                : config.getGroundY();

            if (m.y <= groundY) {
                m.y        = groundY;
                m.onGround = true;

                if (terrain != null && !terrain.isFlat()) {
                    double[] normal  = terrain.getNormal(m.x);
                    double nx = normal[0], ny = normal[1];

                    double vn = m.vx * nx + m.vy * ny;
                    if (vn < 0) {
                        m.vx -= (1 + restitution) * vn * nx;
                        m.vy -= (1 + restitution) * vn * ny;
                    }

                    double tx = ny, ty = -nx;   // tangente = rotation 90° de la normale
                    double vt = m.vx * tx + m.vy * ty;
                    double frictionFactor = friction * dt * 60.0;
                    m.vx -= frictionFactor * vt * tx;
                    m.vy -= frictionFactor * vt * ty;
                } else {
                    if (m.vy < 0) m.vy = -m.vy * restitution;
                    m.vx *= (1.0 - friction * dt * 60.0);
                }
            }
        }
    }

    public double stepN(Creature creature, double startTime, int nSteps) {
        double dt = config.getTimeStep();
        double t  = startTime;
        for (int i = 0; i < nSteps; i++) { step(creature, t); t += dt; }
        return t;
    }

    public PhysicsConfig getConfig()  { return config;  }
    public Terrain       getTerrain() { return terrain; }
    public Wind          getWind()    { return wind;    }
}
