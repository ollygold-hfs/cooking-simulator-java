package com.cookingsim;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * A kitchen ant with one job: reach unattended food before Ben delivers it.
 * Ants prefer the nearest breadcrumb decoy if one is on the floor, otherwise
 * they swarm the freshest toast. They give up as soon as the toast is carried,
 * burnt or delivered, and scurry off the stage.
 */
public class Ant {
    private final Toast target;
    private final float speed;
    private final float legPhaseOffset;

    public float x;
    public float y;
    public boolean alive = true;

    private float heading;
    private float legPhase;
    private float wobbleTime;
    private float pause;
    private boolean leaving;
    private float leaveX;
    private float leaveY;

    public Ant(Toast target, float x, float y, float speed, float legPhaseOffset) {
        this.target = target;
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.legPhaseOffset = legPhaseOffset;
        this.heading = (float) Math.atan2(target.y - y, target.x - x);
    }

    public void update(World world, float dt) {
        legPhase += dt * 22f;

        if (pause > 0f) {
            pause -= dt;
            if (pause <= 0f) {
                startLeaving();
            }
            return;
        }

        if (!leaving) {
            Decoy decoy = world.lureFor(x, y);
            if (decoy != null) {
                if (moveToward(decoy.x, decoy.y, dt)) {
                    world.antsEatDecoy(decoy);
                    pause = 0.6f;
                }
            } else if (!target.alive || !target.visible || target.attached || target.burnt) {
                startLeaving();
            } else if (moveToward(target.x, target.y, dt)) {
                world.antsEatToast(target);
                pause = 0.7f;
            }
        }

        if (leaving) {
            float dx = leaveX - x;
            float dy = leaveY - y;
            heading = (float) Math.atan2(dy, dx);
            x += (float) Math.cos(heading) * speed * 1.8f * dt;
            y += (float) Math.sin(heading) * speed * 1.8f * dt;
            if (Math.abs(dx) < 10f && Math.abs(dy) < 10f) {
                alive = false;
            }
        }
    }

    /** Walks toward a point; returns true when it has arrived. */
    private boolean moveToward(float targetX, float targetY, float dt) {
        float dx = targetX - x;
        float dy = targetY - y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance <= 7f) {
            return true;
        }

        heading = (float) Math.atan2(dy, dx);
        wobbleTime += dt;
        float wobble = (float) Math.sin(wobbleTime * 8f) * 0.45f;
        float vx = (float) Math.cos(heading) - (float) Math.sin(heading) * wobble;
        float vy = (float) Math.sin(heading) + (float) Math.cos(heading) * wobble;
        x += vx * speed * dt;
        y += vy * speed * dt;
        return false;
    }

    /** Clicked by the player: squash it on the spot. */
    public void squash(World world) {
        if (!alive) {
            return;
        }
        alive = false;
        world.spawnSquash(x, y);
    }

    private void startLeaving() {
        if (leaving) {
            return;
        }
        leaving = true;
        leaveX = x >= 0f ? 270f : -270f;
        leaveY = y >= 0f ? 200f : -200f;
    }

    public void draw(ShapeRenderer shapes) {
        float dirX = (float) Math.cos(heading);
        float dirY = (float) Math.sin(heading);
        float perpX = -dirY;
        float perpY = dirX;

        // Legs first so the body covers their roots.
        shapes.setColor(0.32f, 0.17f, 0.08f, 1f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                float along = (i - 1) * 1.8f;
                float baseX = x + dirX * along;
                float baseY = y + dirY * along;
                float swing = (float) Math.sin(legPhase + i * 1.9f
                        + (side > 0 ? 0f : 1.1f) + legPhaseOffset) * 0.9f;
                float tipX = baseX + perpX * side * 3.4f + dirX * (1.4f + swing);
                float tipY = baseY + perpY * side * 3.4f + dirY * (1.4f + swing);
                shapes.rectLine(baseX, baseY, tipX, tipY, 0.5f);
            }
        }

        float headX = x + dirX * 3.4f;
        float headY = y + dirY * 3.4f;
        shapes.rectLine(headX, headY,
                headX + dirX * 2.8f + perpX * 1.6f,
                headY + dirY * 2.8f + perpY * 1.6f, 0.35f);
        shapes.rectLine(headX, headY,
                headX + dirX * 2.8f - perpX * 1.6f,
                headY + dirY * 2.8f - perpY * 1.6f, 0.35f);

        shapes.setColor(0.23f, 0.12f, 0.06f, 1f);
        shapes.circle(x - dirX * 3.6f, y - dirY * 3.6f, 2.7f, 12);
        shapes.circle(x, y, 1.9f, 12);
        shapes.circle(headX, headY, 1.7f, 12);
    }
}
