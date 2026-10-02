package pulpronin.gfx;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

import java.util.stream.IntStream;

/**
 * A plain array of ARGB pixels that procedural painters write into. Rows are rendered in parallel,
 * then the result is uploaded once into a JavaFX {@link WritableImage} that the GPU can draw quickly.
 */
public final class Pixmap {
    /** Computes the straight-alpha ARGB colour of one pixel. Must be thread-safe. */
    @FunctionalInterface
    public interface Shader {
        int shade(int x, int y);
    }

    public final int width;
    public final int height;
    public final int[] pixels;

    public Pixmap(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    /** Renders a whole image by evaluating the shader for every pixel, using all CPU cores. */
    public static Pixmap render(int width, int height, Shader shader) {
        Pixmap pm = new Pixmap(width, height);
        IntStream.range(0, height).parallel().forEach(y -> {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                pm.pixels[row + x] = shader.shade(x, y);
            }
        });
        return pm;
    }

    /** Uploads the (straight alpha) pixels into a new image. */
    public WritableImage toImage() {
        WritableImage img = new WritableImage(width, height);
        img.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return img;
    }

    /** Wraps already premultiplied pixels into an image. */
    public static WritableImage fromPremultiplied(int[] px, int width, int height) {
        WritableImage img = new WritableImage(width, height);
        img.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbPreInstance(), px, 0, width);
        return img;
    }

    /** Reads an image back into premultiplied ARGB (ideal for correct bilinear resampling). */
    public static int[] readPremultiplied(Image img) {
        int w = (int) img.getWidth(), h = (int) img.getHeight();
        int[] px = new int[w * h];
        img.getPixelReader().getPixels(0, 0, w, h, PixelFormat.getIntArgbPreInstance(), px, 0, w);
        return px;
    }

    /** Reads an image back into straight (non-premultiplied) ARGB. */
    public static int[] readArgb(Image img) {
        int w = (int) img.getWidth(), h = (int) img.getHeight();
        int[] px = new int[w * h];
        img.getPixelReader().getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), px, 0, w);
        return px;
    }
}
