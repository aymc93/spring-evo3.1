package com.springevo.physics;

public final class PhysicsConfig {

    private final double gravity;
    private final double groundY;


    private final double groundFriction;
    private final double groundRestitution;

    private final double springStiffness;
    private final double springDamping;

    private final double timeStep;
    private final double airDamping;

    private final double settleTime;
    private final double evalDuration;

    private final double pointMass;

    private PhysicsConfig(Builder b) {
        this.gravity           = b.gravity;
        this.groundY           = b.groundY;
        this.groundFriction    = b.groundFriction;
        this.groundRestitution = b.groundRestitution;
        this.springStiffness   = b.springStiffness;
        this.springDamping     = b.springDamping;
        this.timeStep          = b.timeStep;
        this.airDamping        = b.airDamping;
        this.settleTime        = b.settleTime;
        this.evalDuration      = b.evalDuration;
        this.pointMass         = b.pointMass;
    }

    public static PhysicsConfig defaults() { return new Builder().build(); }

    public int settleSteps()  { return (int)(settleTime  / timeStep); }
    public int evalSteps()    { return (int)(evalDuration / timeStep); }
    public int totalSteps()   { return settleSteps() + evalSteps(); }

    public double getGravity()           { return gravity;           }
    public double getGroundY()           { return groundY;           }
    public double getGroundFriction()    { return groundFriction;    }
    public double getGroundRestitution() { return groundRestitution; }
    public double getSpringStiffness()   { return springStiffness;   }
    public double getSpringDamping()     { return springDamping;     }
    public double getTimeStep()          { return timeStep;          }
    public double getAirDamping()        { return airDamping;        }
    public double getSettleTime()        { return settleTime;        }
    public double getEvalDuration()      { return evalDuration;      }
    public double getPointMass()         { return pointMass;         }

    public static class Builder {
        private double gravity           = -9.81;
        private double groundY           =  0.0;
        private double groundFriction    =  0.65;   // friction sol
        private double groundRestitution =  0.08;   // presque inélastique
        private double springStiffness   = 650.0;   // N/m
        private double springDamping     =  14.0;   // N·s/m
        private double timeStep          =  1.0 / 120.0;  // 120 Hz
        private double airDamping        =  0.9988;  // par step
        private double settleTime        =  1.0;    // 1 s de stabilisation
        private double evalDuration      =  8.0;    // 8 s d'évaluation
        private double pointMass         =  0.5;    // kg

        public Builder gravity(double v)           { gravity = v;           return this; }
        public Builder groundFriction(double v)    { groundFriction = v;    return this; }
        public Builder groundRestitution(double v) { groundRestitution = v; return this; }
        public Builder springStiffness(double v)   { springStiffness = v;   return this; }
        public Builder springDamping(double v)     { springDamping = v;     return this; }
        public Builder timeStep(double v)          { timeStep = v;          return this; }
        public Builder airDamping(double v)        { airDamping = v;        return this; }
        public Builder settleTime(double v)        { settleTime = v;        return this; }
        public Builder evalDuration(double v)      { evalDuration = v;      return this; }
        public Builder pointMass(double v)         { pointMass = v;         return this; }

        public PhysicsConfig build()               { return new PhysicsConfig(this); }
    }
}
