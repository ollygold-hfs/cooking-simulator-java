package com.cookingsim;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * One short-lived visual effect: crumbs, dust, smoke or ant splats.
 *
 * Purely cosmetic, so it never touches the simulation state. Particles are
 * drawn with ShapeRenderer after the floor and before the sprites so they
 * always sit on top of the backdrop.
 */
public class Particle {
    public float x;
    public float y;
    public float velocityX;
    public float velocityY;
    public float size;
    public float life;
    public float gravity;
    public float red;
    public float green;
    public float blue;
    public float alpha;
    public boolean alive = true;

    Particle(float x, float y, float velocityX, float velocityY, float size,
             float life, float gravity, float red, float green, float blue, float alpha) {
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.size = size;
        this.life = life;
        this.gravity = gravity;
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
    }

    public void update(float dt) {
        life -= dt;
        if (life <= 0f) {
            alive = false;
            return;
        }
        velocityY -= gravity * dt;
        x += velocityX * dt;
        y += velocityY * dt;
        size = Math.max(0.35f, size - dt * 1.4f);
    }

    public void draw(ShapeRenderer shapes) {
        float fade = Math.min(1f, life * 2.5f);
        shapes.setColor(red, green, blue, alpha * fade);
        shapes.circle(x, y, size, 8);
    }
}
