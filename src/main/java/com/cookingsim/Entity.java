package com.cookingsim;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.cookingsim.gfx.Costume;

/**
 * Base class for everything drawn in the 480x360 stage.
 * Coordinates match Scratch: origin in the center, +y up.
 */
public abstract class Entity {
    public float x;
    public float y;
    public boolean visible = true;
    protected Costume costume;
    /** Multiplied with the costume when drawing; white keeps the original colours. */
    public final Color tint = new Color(Color.WHITE);

    public Costume costume() {
        return costume;
    }

    public void setCostume(Costume costume) {
        this.costume = costume;
    }

    public float left() {
        return x - costume.originX();
    }

    public float right() {
        return left() + costume.width();
    }

    /** Top edge in stage coordinates. */
    public float top() {
        return y + costume.originY();
    }

    /** Bottom edge in stage coordinates. */
    public float bottom() {
        return top() - costume.height();
    }

    /**
     * Axis-aligned bounds overlap. Scratch uses pixel-perfect silhouettes;
     * for these simple shapes, bounds are a good, forgiving approximation.
     * Hidden sprites never collide, just like Scratch.
     */
    public boolean overlaps(Entity other) {
        if (!visible || !other.visible) {
            return false;
        }
        return right() > other.left() && left() < other.right()
                && top() > other.bottom() && bottom() < other.top();
    }

    public boolean containsPoint(float px, float py) {
        return visible && px >= left() && px <= right() && py >= bottom() && py <= top();
    }

    public void update(World world, float dt) {
    }

    public void draw(SpriteBatch batch) {
        if (visible && costume != null) {
            costume.draw(batch, x, y, tint);
        }
    }
}
