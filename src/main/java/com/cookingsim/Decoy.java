package com.cookingsim;

/**
 * A breadcrumb Ben can drop to lure ants away from a fresh toast.
 *
 * Decoys are deliberate distractions, so ants eating one never counts as a
 * wasted bake. Each decoy only lasts a few seconds before it is gone.
 */
public class Decoy {
    public static final float LIFETIME = 7f;

    public float x;
    public float y;
    public float life = LIFETIME;
    public boolean alive = true;

    public Decoy(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void update(float dt) {
        life -= dt;
        if (life <= 0f) {
            alive = false;
        }
    }
}
