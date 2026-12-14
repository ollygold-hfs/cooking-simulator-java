package com.cookingsim;

/** The oven / electric stove. Owns the bake timer and spawns the toast batch. */
public class Oven extends Entity {
    public Oven(Assets assets) {
        costume = assets.oven;
        x = -67.682198f;
        y = 94.779225f;
        visible = false;
    }

    public void reset() {
        visible = false;
    }

    @Override
    public void update(World world, float dt) {
        if (world.scene != World.Scene.KITCHEN) {
            return;
        }

        // The Scratch script starts cooking once "put in oven" is 1
        // (armed by the "bread ready" broadcast).
        if (world.ovenArmed && world.breadInOven && !world.ovenCooking) {
            world.ovenArmed = false;
            world.ovenCooking = true;
            world.ovenTimer = 5f;
        }

        if (world.ovenCooking) {
            // Original: wait 0.05s, subtract 0.1 from a 5.0 timer.
            // At 30 ticks/s that is a rate of 1.5 timer units per second.
            world.ovenTimer -= dt * 1.5f;
            if (world.ovenTimer < 0f) {
                world.ovenTimer = 5f;
                world.ovenCooking = false;
                world.finishBaking();
            }
        }
    }
}
