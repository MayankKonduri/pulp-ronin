package pulpronin.gfx;

import javafx.scene.image.Image;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Minimal PNG encoder so screenshots can be saved without pulling in Swing/AWT image APIs.
 * Writes 8-bit RGBA, one IHDR, one IDAT and an IEND chunk.
 */
public final class PngWriter {
    private PngWriter() {
    }

    public static void write(Image image, Path file) throws IOException {
        int w = (int) image.getWidth(), h = (int) image.getHeight();
        int[] argb = Pixmap.readArgb(image);
        write(argb, w, h, file);
    }

    public static void write(int[] argb, int w, int h, Path file) throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (OutputStream os = Files.newOutputStream(file)) {
            write(argb, w, h, os);
        }
    }

    /** Encodes an image as PNG bytes in memory (used to embed PNGs inside .ico / .icns icon files). */
    public static byte[] encode(Image image) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        write(Pixmap.readArgb(image), (int) image.getWidth(), (int) image.getHeight(), bytes);
        return bytes.toByteArray();
    }

    private static void write(int[] argb, int w, int h, OutputStream os) throws IOException {
        DataOutputStream out = new DataOutputStream(os);
        out.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(ihdr);
        d.writeInt(w);
        d.writeInt(h);
        d.writeByte(8);  // bit depth
        d.writeByte(6);  // colour type RGBA
        d.writeByte(0);
        d.writeByte(0);
        d.writeByte(0);
        chunk(out, "IHDR", ihdr.toByteArray());

        ByteArrayOutputStream raw = new ByteArrayOutputStream(w * h * 4 + h);
        try (DeflaterOutputStream z = new DeflaterOutputStream(raw, new Deflater(6))) {
            byte[] row = new byte[w * 4 + 1];
            for (int y = 0; y < h; y++) {
                row[0] = 0; // filter: none
                for (int x = 0; x < w; x++) {
                    int c = argb[y * w + x];
                    int i = 1 + x * 4;
                    row[i] = (byte) (c >> 16);
                    row[i + 1] = (byte) (c >> 8);
                    row[i + 2] = (byte) c;
                    row[i + 3] = (byte) (c >>> 24);
                }
                z.write(row);
            }
        }
        chunk(out, "IDAT", raw.toByteArray());
        chunk(out, "IEND", new byte[0]);
        out.flush();
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] t = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(t);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }
}
