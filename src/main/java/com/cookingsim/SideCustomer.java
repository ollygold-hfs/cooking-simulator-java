package com.cookingsim;

/**
 * The second customer waiting in the kitchen.
 *
 * Reuses D-Money's rig with a purple palette tint so the original artwork
 * style stays intact. Both customers order at the same time; toasts can be
 * delivered to either one, which turns each bake into a small routing decision.
 *
 * The order is shown with small toast icons instead of a second speech bubble,
 * so the screen never fills up with overlapping text.
 */
public class SideCustomer extends Entity {
    public int orderTarget;
    public int delivered;

    public SideCustomer(Assets assets) {
        costume = assets.dmPopStand;
        reset();
    }

    public void begin(int order) {
        orderTarget = order;
        delivered = 0;
        visible = true;
    }

    public boolean needsMore() {
        return delivered < orderTarget;
    }

    public int remaining() {
        return Math.max(0, orderTarget - delivered);
    }

    public void reset() {
        x = -175f;
        y = 30f;
        visible = false;
        orderTarget = 0;
        delivered = 0;
        tint.set(0.9f, 0.62f, 1f, 1f);
    }

    @Override
    public void update(World world, float dt) {
        if (world.scene != World.Scene.KITCHEN || !visible) {
            return;
        }
        // A tiny idle sway so the second customer does not look frozen.
        x = -175f + (float) Math.sin(world.clock * 1.6f) * 1.2f;
    }
}
