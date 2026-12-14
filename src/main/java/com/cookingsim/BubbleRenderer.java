package com.cookingsim;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;

/** Draws the rounded white say-bubble with a tail pointing at its speaker. */
public class BubbleRenderer {
    private static final float MAX_TEXT_WIDTH = 190f;
    private static final float PADDING = 8f;

    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    private float bubbleX;
    private float bubbleY;
    private float bubbleWidth;
    private float bubbleHeight;
    private float tailX;

    public BubbleRenderer(BitmapFont font) {
        this.font = font;
    }

    private boolean measure(SpeechBubble bubble) {
        if (bubble == null || bubble.text() == null || bubble.speaker() == null) {
            return false;
        }
        Entity speaker = bubble.speaker();

        layout.setText(font, bubble.text(), Color.BLACK, MAX_TEXT_WIDTH, Align.left, true);

        bubbleWidth = Math.min(MAX_TEXT_WIDTH, layout.width) + PADDING * 2f;
        bubbleHeight = layout.height + PADDING * 2f;
        bubbleX = speaker.x - bubbleWidth / 2f;
        bubbleY = speaker.top() + 10f;

        bubbleX = Math.max(-238f, Math.min(238f - bubbleWidth, bubbleX));
        if (bubbleY + bubbleHeight > 178f) {
            bubbleY = speaker.bottom() - bubbleHeight - 10f;
        }
        bubbleY = Math.max(-178f, bubbleY);

        tailX = Math.max(bubbleX + 12f, Math.min(bubbleX + bubbleWidth - 12f, speaker.x));
        return true;
    }

    public void drawShape(ShapeRenderer shapes, SpeechBubble bubble) {
        if (!measure(bubble)) {
            return;
        }
        Entity speaker = bubble.speaker();
        float tipY = Math.min(speaker.top() + 2f, bubbleY - 2f);

        roundedRect(shapes, bubbleX - 2f, bubbleY - 2f, bubbleWidth + 4f, bubbleHeight + 4f, 7f, Color.BLACK);
        shapes.setColor(Color.BLACK);
        shapes.triangle(tailX - 9f, bubbleY + 1f, tailX + 9f, bubbleY + 1f, speaker.x, tipY);

        roundedRect(shapes, bubbleX, bubbleY, bubbleWidth, bubbleHeight, 7f, Color.WHITE);
        shapes.setColor(Color.WHITE);
        shapes.triangle(tailX - 6f, bubbleY + 1f, tailX + 6f, bubbleY + 1f, speaker.x, tipY + 3f);
    }

    public void drawText(SpriteBatch batch, SpeechBubble bubble) {
        if (!measure(bubble)) {
            return;
        }
        font.setColor(Color.BLACK);
        font.draw(batch, layout, bubbleX + PADDING, bubbleY + bubbleHeight - PADDING);
    }

    private void roundedRect(ShapeRenderer shapes, float x, float y, float width, float height,
                             float radius, Color color) {
        shapes.setColor(color);
        shapes.rect(x + radius, y, width - radius * 2f, height);
        shapes.rect(x, y + radius, width, height - radius * 2f);
        shapes.circle(x + radius, y + radius, radius, 12);
        shapes.circle(x + width - radius, y + radius, radius, 12);
        shapes.circle(x + radius, y + height - radius, radius, 12);
        shapes.circle(x + width - radius, y + height - radius, radius, 12);
    }
}
