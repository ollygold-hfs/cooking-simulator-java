package com.cookingsim;

/** A Scratch-style "say" bubble attached to one entity. */
public class SpeechBubble {
    private Entity speaker;
    private String text;
    private float remaining;
    private boolean timed;

    public Entity speaker() {
        return speaker;
    }

    public String text() {
        return text;
    }

    public boolean visible() {
        return text != null;
    }

    /**
     * @param seconds how long the bubble stays up; 0 or less means "until cleared"
     */
    public void show(Entity speaker, String text, float seconds) {
        this.speaker = speaker;
        this.text = text;
        this.timed = seconds > 0f;
        this.remaining = seconds;
    }

    public void clear() {
        speaker = null;
        text = null;
        timed = false;
        remaining = 0f;
    }

    public void update(float dt) {
        if (text != null && timed) {
            remaining -= dt;
            if (remaining <= 0f) {
                clear();
            }
        }
    }
}
