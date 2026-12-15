package com.cookingsim;

import com.cookingsim.gfx.Costume;

import java.util.ArrayList;
import java.util.List;

/**
 * D-Money Dance: the customer who wants five toasted breads and then plays
 * the long ending speech / dance.
 *
 * The Scratch version is a forever-loop containing a long sequence of
 * say-for-secs / wait / glide blocks. It is modelled here as a list of steps
 * executed one at a time.
 */
public class DMoney extends Entity {
    private final Assets assets;
    public final SpeechBubble bubble = new SpeechBubble();

    private final List<Step> steps = new ArrayList<>();
    private int stepIndex;
    private Step current;
    private float elapsed;
    private float glideStartX;
    private float glideStartY;
    private boolean celebrating;
    private boolean done;

    public DMoney(Assets assets) {
        this.assets = assets;
        reset();
    }

    public void reset() {
        x = 185f;
        y = -95f;
        costume = assets.dmStance;
        visible = false;
        bubble.clear();
        steps.clear();
        stepIndex = 0;
        current = null;
        elapsed = 0f;
        celebrating = false;
        done = false;
    }

    /** Called when the kitchen backdrop is entered. */
    public void intro(int order) {
        if (done) {
            return;
        }
        visible = true;
        costume = assets.dmStance;
        x = 185f;
        y = -95f;
        bubble.show(this, "I want " + order + " Toasted Bread", 0f);
    }

    public boolean isCelebrating() {
        return celebrating;
    }

    public boolean isDone() {
        return done;
    }

    /**
     * Ends the speech immediately when the stage leaves the kitchen (for
     * example on the Boardwalk transition).
     */
    public void leaveStage() {
        visible = false;
        bubble.clear();
        celebrateStop();
        done = true;
    }

    private void celebrateStop() {
        celebrating = false;
        steps.clear();
        stepIndex = 0;
        current = null;
        elapsed = 0f;
    }

    @Override
    public void update(World world, float dt) {
        bubble.update(dt);

        if (world.scene != World.Scene.KITCHEN && world.scene != World.Scene.BOARDWALK) {
            return;
        }

        if (!celebrating && !done && !world.endless && world.storyComplete()) {
            startCelebration();
        }

        if (celebrating) {
            advance(world, dt);
        }
    }

    private void startCelebration() {
        celebrating = true;
        done = false;
        stepIndex = 0;
        current = null;
        elapsed = 0f;
        bubble.clear();

        steps.clear();
        steps.add(Step.costume(assets.dmTopStand));
        steps.add(Step.say("Wow... I'm Impressed Young Sprout.", 5f));
        steps.add(Step.say("I've been on this journey...", 3f));
        steps.add(Step.say("Looking for the best bread", 3f));
        steps.add(Step.say("And today. I think I found it", 3f));
        steps.add(Step.wait(1f));
        steps.add(Step.say("Never like this,", 2f));
        steps.add(Step.say("Has someone delivered the best bread", 3f));
        steps.add(Step.say("In such blazing speeds", 2f));
        steps.add(Step.wait(2f));
        steps.add(Step.say("But I think this award goes to you young sprout", 3f));
        steps.add(Step.wait(1f));
        steps.add(Step.costume(assets.dmPopLArm));
        steps.add(Step.say("My 25 years of effort has paid off", 2f));
        steps.add(Step.say("And so has yours...", 2f));
        steps.add(Step.say("Take this money to never have to work again.", 3f));
        steps.add(Step.costume(assets.dmPopFront));
        steps.add(Step.money());
        steps.add(Step.wait(1f));
        steps.add(Step.say("You deserve the new legacy", 2f));
        steps.add(Step.glide(500f, -99f, 3f));
        steps.add(Step.finish());
    }

    private void advance(World world, float dt) {
        int guard = 0;
        while (celebrating && guard++ < 32) {
            if (current == null) {
                if (stepIndex >= steps.size()) {
                    finishCelebration();
                    return;
                }
                current = steps.get(stepIndex++);
                beginStep(world, current);
                if (current.finish) {
                    finishCelebration();
                    return;
                }
            }

            if (current.glide) {
                elapsed += dt;
                float t = current.glideSeconds <= 0f
                        ? 1f
                        : Math.min(1f, elapsed / current.glideSeconds);
                x = glideStartX + (current.glideX - glideStartX) * t;
                y = glideStartY + (current.glideY - glideStartY) * t;
                if (t >= 1f) {
                    current = null;
                    elapsed = 0f;
                }
                return;
            }

            float duration = current.saySeconds + current.waitSeconds;
            if (duration <= 0f) {
                current = null;
                elapsed = 0f;
                continue;
            }
            elapsed += dt;
            if (elapsed >= duration) {
                current = null;
                elapsed = 0f;
            } else {
                return;
            }
        }
    }

    private void beginStep(World world, Step step) {
        if (step.costume != null) {
            costume = step.costume;
        }
        if (step.say != null) {
            bubble.show(this, step.say, step.saySeconds);
        }
        if (step.money) {
            world.onMoney();
        }
        if (step.glide) {
            glideStartX = x;
            glideStartY = y;
        }
    }

    private void finishCelebration() {
        // The "move" broadcast changes costumes with no waits; the last one wins.
        costume = assets.dmPopRight;
        visible = false;
        celebrating = false;
        done = true;
        bubble.clear();
    }

    private static final class Step {
        Costume costume;
        String say;
        float saySeconds;
        float waitSeconds;
        boolean money;
        boolean glide;
        float glideX;
        float glideY;
        float glideSeconds;
        boolean finish;

        static Step costume(Costume costume) {
            Step step = new Step();
            step.costume = costume;
            return step;
        }

        static Step say(String text, float seconds) {
            Step step = new Step();
            step.say = text;
            step.saySeconds = seconds;
            return step;
        }

        static Step wait(float seconds) {
            Step step = new Step();
            step.waitSeconds = seconds;
            return step;
        }

        static Step money() {
            Step step = new Step();
            step.money = true;
            return step;
        }

        static Step glide(float x, float y, float seconds) {
            Step step = new Step();
            step.glide = true;
            step.glideX = x;
            step.glideY = y;
            step.glideSeconds = seconds;
            return step;
        }

        static Step finish() {
            Step step = new Step();
            step.finish = true;
            return step;
        }
    }
}
