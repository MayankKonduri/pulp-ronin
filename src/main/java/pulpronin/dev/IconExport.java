package pulpronin.dev;

import javafx.scene.image.Image;
import pulpronin.art.FruitKind;
import pulpronin.art.MiscArt;
import pulpronin.core.Assets;
import pulpronin.gfx.PngWriter;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Developer tool (launch with {@code --export-icons <folder>}): renders the procedural game icon and saves it
 * in the formats desktop installers need: {@code .ico} (Windows), {@code .icns} (macOS) and {@code .png} (Linux).
 * Both icon containers simply hold PNG images, so they are easy to write by hand.
 */
public final class IconExport {
    private IconExport() {
    }

    public static void export(Assets assets, Path dir) throws IOException {
        Files.createDirectories(dir);
        var melon = assets.sprites(FruitKind.WATERMELON);
        int[] icoSizes = {16, 24, 32, 48, 64, 256};
        byte[][] ico = new byte[icoSizes.length][];
        for (int i = 0; i < icoSizes.length; i++) ico[i] = PngWriter.encode(MiscArt.appIcon(melon, icoSizes[i]));
        Files.write(dir.resolve("pulp-ronin.ico"), ico(icoSizes, ico));

        String[] icnsTypes = {"ic07", "ic08", "ic09"};
        int[] icnsSizes = {128, 256, 512};
        byte[][] icns = new byte[icnsSizes.length][];
        for (int i = 0; i < icnsSizes.length; i++) icns[i] = PngWriter.encode(MiscArt.appIcon(melon, icnsSizes[i]));
        Files.write(dir.resolve("pulp-ronin.icns"), icns(icnsTypes, icns));

        Image png = MiscArt.appIcon(melon, 256);
        PngWriter.write(png, dir.resolve("pulp-ronin.png"));
    }

    /** ICO: a little-endian directory of entries, each pointing at an embedded PNG. */
    private static byte[] ico(int[] sizes, byte[][] pngs) {
        int n = sizes.length;
        int offset = 6 + 16 * n;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        le16(out, 0);
        le16(out, 1);
        le16(out, n);
        for (int i = 0; i < n; i++) {
            out.write(sizes[i] >= 256 ? 0 : sizes[i]);
            out.write(sizes[i] >= 256 ? 0 : sizes[i]);
            out.write(0);
            out.write(0);
            le16(out, 1);
            le16(out, 32);
            le32(out, pngs[i].length);
            le32(out, offset);
            offset += pngs[i].length;
        }
        for (byte[] p : pngs) out.writeBytes(p);
        return out.toByteArray();
    }

    /** ICNS: big-endian "icns" header followed by typed chunks, each holding a PNG. */
    private static byte[] icns(String[] types, byte[][] pngs) throws IOException {
        int total = 8;
        for (byte[] p : pngs) total += 8 + p.length;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeBytes("icns");
        out.writeInt(total);
        for (int i = 0; i < pngs.length; i++) {
            out.writeBytes(types[i]);
            out.writeInt(8 + pngs[i].length);
            out.write(pngs[i]);
        }
        out.flush();
        return bytes.toByteArray();
    }

    private static void le16(ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    private static void le32(ByteArrayOutputStream out, int v) {
        le16(out, v & 0xFFFF);
        le16(out, (v >>> 16) & 0xFFFF);
    }
}
