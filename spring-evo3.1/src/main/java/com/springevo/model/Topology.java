package com.springevo.model;

import java.util.Arrays;

public final class Topology {

    private final double[] posX;
    private final double[] posY;

    private final int[] springA;
    private final int[] springB;

    private final boolean[] isMuscle;

    private final String name;

    private final String color;

    private final int geneCount;

    public Topology(double[] posX, double[] posY,
                    int[] springA, int[] springB, boolean[] isMuscle,
                    String name, String color) {
        this.posX      = Arrays.copyOf(posX,     posX.length);
        this.posY      = Arrays.copyOf(posY,     posY.length);
        this.springA   = Arrays.copyOf(springA,  springA.length);
        this.springB   = Arrays.copyOf(springB,  springB.length);
        this.isMuscle  = Arrays.copyOf(isMuscle, isMuscle.length);
        this.name      = name;
        this.color     = color;

        int cnt = 0;
        for (boolean m : isMuscle) if (m) cnt++;
        this.geneCount = cnt;
    }

    public int    massCount()          { return posX.length;            }
    public int    springCount()        { return springA.length;         }
    public int    geneCount()          { return geneCount;              }
    public double posX(int i)          { return posX[i];                }
    public double posY(int i)          { return posY[i];                }
    public int    springA(int i)       { return springA[i];             }
    public int    springB(int i)       { return springB[i];             }
    public boolean isMuscle(int i)     { return isMuscle[i];           }
    public String  getName()           { return name;                   }
    public String  getColor()          { return color;                  }

    @Override
    public String toString() {
        return String.format("Topology{%s, masses=%d, springs=%d, muscles=%d}",
            name, massCount(), springCount(), geneCount);
    }
}
