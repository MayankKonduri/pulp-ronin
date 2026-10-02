package pulpronin.gfx;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/**
 * Stylised text drawing: soft drop shadow, thick outline and (optionally gradient) fill, which keeps
 * text readable on top of the busy wooden background. Also draws text bent around a circle for the
 * sliceable menu rings.
 */
public final class TextFx {
    private static final Color SHADOW = Color.rgb(0, 0, 0, 0.45);

    private TextFx() {
    }

    /** Draws centred text with outline and a drop shadow in the current transform. */
    public static void draw(GraphicsContext gc, String text, double x, double y, Font font,
                            Paint fill, Color outline, double outlineWidth, double shadowOffset) {
        gc.setFont(font);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        if (shadowOffset > 0) {
            gc.setFill(SHADOW);
            gc.setStroke(SHADOW);
            gc.setLineWidth(outlineWidth);
            if (outlineWidth > 0) gc.strokeText(text, x + shadowOffset * 0.6, y + shadowOffset);
            gc.fillText(text, x + shadowOffset * 0.6, y + shadowOffset);
        }
        if (outlineWidth > 0 && outline != null) {
            gc.setStroke(outline);
            gc.setLineWidth(outlineWidth);
            gc.strokeText(text, x, y);
        }
        gc.setFill(fill);
        gc.fillText(text, x, y);
    }

    /** Same as {@link #draw} but left aligned. */
    public static void drawLeft(GraphicsContext gc, String text, double x, double y, Font font,
                                Paint fill, Color outline, double outlineWidth, double shadowOffset) {
        gc.setFont(font);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.CENTER);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        if (shadowOffset > 0) {
            gc.setFill(SHADOW);
            gc.setStroke(SHADOW);
            gc.setLineWidth(outlineWidth);
            if (outlineWidth > 0) gc.strokeText(text, x + shadowOffset * 0.6, y + shadowOffset);
            gc.fillText(text, x + shadowOffset * 0.6, y + shadowOffset);
        }
        if (outlineWidth > 0 && outline != null) {
            gc.setStroke(outline);
            gc.setLineWidth(outlineWidth);
            gc.strokeText(text, x, y);
        }
        gc.setFill(fill);
        gc.fillText(text, x, y);
    }

    /** Same as {@link #draw} but right aligned. */
    public static void drawRight(GraphicsContext gc, String text, double x, double y, Font font,
                                 Paint fill, Color outline, double outlineWidth, double shadowOffset) {
        double w = Fonts.width(font, text);
        drawLeft(gc, text, x - w, y, font, fill, outline, outlineWidth, shadowOffset);
    }

    /**
     * Draws text bent along a circle. With {@code top=true} the text runs clockwise along the upper arc;
     * otherwise it runs along the lower arc but stays upright and readable left-to-right.
     * The current transform must have its origin at the circle centre (view.local(...)).
     */
    public static void arcText(GraphicsContext gc, View view, double cx, double cy, String text, double radius,
                               boolean top, Font font, Paint fill, Color outline, double outlineW, double spacing) {
        int n = text.length();
        double[] widths = new double[n];
        double total = 0;
        for (int i = 0; i < n; i++) {
            widths[i] = Fonts.width(font, String.valueOf(text.charAt(i)));
            total += widths[i] + (i < n - 1 ? spacing : 0);
        }
        double span = total / radius;
        double acc = 0;
        gc.setFont(font);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        for (int i = 0; i < n; i++) {
            double mid = (acc + widths[i] / 2) / radius;
            double a, rot;
            if (top) {
                a = -Math.PI / 2 - span / 2 + mid;
                rot = a + Math.PI / 2;
            } else {
                a = Math.PI / 2 + span / 2 - mid;
                rot = a - Math.PI / 2;
            }
            double x = cx + Math.cos(a) * radius, y = cy + Math.sin(a) * radius;
            view.local(gc, x, y, rot);
            String ch = String.valueOf(text.charAt(i));
            if (outline != null && outlineW > 0) {
                gc.setStroke(outline);
                gc.setLineWidth(outlineW);
                gc.strokeText(ch, 0, 0);
            }
            gc.setFill(fill);
            gc.fillText(ch, 0, 0);
            acc += widths[i] + spacing;
        }
    }
}
