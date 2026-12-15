package com.cookingsim.gfx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * A Scratch costume: a texture plus the metrics Scratch uses to place it.
 * All sizes are in stage units (the 480x360 Scratch world), not pixels.
 */
public final class Costume {
    private final Texture texture;
    private final float naturalWidth;
    private final float naturalHeight;
    private final float rotationCenterX;
    private final float rotationCenterY;
    private final float scale;

    /**
     * @param rotationCenterX rotation center measured from the left edge, at 100% size
     * @param rotationCenterY rotation center measured from the top edge, at 100% size
     * @param scale           Scratch "size" percentage as a multiplier (1.0 = 100%)
     */
    public Costume(Texture texture, float naturalWidth, float naturalHeight,
                   float rotationCenterX, float rotationCenterY, float scale) {
        this.texture = texture;
        this.naturalWidth = naturalWidth;
        this.naturalHeight = naturalHeight;
        this.rotationCenterX = rotationCenterX;
        this.rotationCenterY = rotationCenterY;
        this.scale = scale;
    }

    public float width() {
        return naturalWidth * scale;
    }

    public float height() {
        return naturalHeight * scale;
    }

    /** Distance from the sprite's left edge to its rotation center. */
    public float originX() {
        return rotationCenterX * scale;
    }

    /** Distance from the sprite's top edge down to its rotation center. */
    public float originY() {
        return rotationCenterY * scale;
    }

    /**
     * Draws the costume so that the sprite position (x, y) lands on the
     * costume's rotation center, matching Scratch's placement.
     */
    public void draw(SpriteBatch batch, float x, float y) {
        batch.draw(texture,
                x - originX(),
                y - (height() - originY()),
                width(), height());
    }

    /** Same placement as {@link #draw(SpriteBatch, float, float)} but tinted. */
    public void draw(SpriteBatch batch, float x, float y, Color tint) {
        batch.setColor(tint);
        draw(batch, x, y);
        batch.setColor(Color.WHITE);
    }

    /**
     * Draws the costume squashed or stretched around its rotation center.
     * Used for Ben's walk wobble without touching the original art.
     */
    public void drawScaled(SpriteBatch batch, float x, float y, float scaleX, float scaleY) {
        float width = width() * scaleX;
        float height = height() * scaleY;
        batch.draw(texture,
                x - originX() * scaleX,
                y - (height() - originY()) * scaleY,
                width, height);
    }
}
