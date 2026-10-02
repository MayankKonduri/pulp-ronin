package pulpronin.core;

import javafx.application.Platform;
import javafx.scene.image.Image;
import pulpronin.art.BombArt;
import pulpronin.art.FruitKind;
import pulpronin.art.FruitSprites;
import pulpronin.art.MiscArt;
import pulpronin.art.SplatArt;
import pulpronin.art.WoodBoard;
import pulpronin.audio.GameAudio;
import pulpronin.gfx.Argb;
import pulpronin.gfx.Pixmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Every generated resource: fruit and bomb sprites, the wooden board, effect sprites and sounds.
 *
 * <p>Loading happens in two stages so the window can show a progress bar right away:
 * the heavy per-pixel work and sound synthesis run on a background thread, then the results are turned into
 * images on the JavaFX thread (Canvas snapshots are only allowed there).
 */
public final class Assets {
    public final Map<FruitKind, FruitSprites> fruits;
    public final BombArt bomb;
    public final MiscArt misc;
    public final Image board;
    public final Image scorch;
    public final List<Image> icons;
    public final GameAudio audio;

    private Assets(Map<FruitKind, FruitSprites> fruits, BombArt bomb, MiscArt misc, Image board, Image scorch,
                   List<Image> icons, GameAudio audio) {
        this.fruits = fruits;
        this.bomb = bomb;
        this.misc = misc;
        this.board = board;
        this.scorch = scorch;
        this.icons = icons;
        this.audio = audio;
    }

    public FruitSprites sprites(FruitKind k) {
        return fruits.get(k);
    }

    /** Background asset loader with observable progress. */
    public static final class Loader {
        private volatile double progress;
        private volatile String stage = "Sharpening the blade";

        public double progress() {
            return progress;
        }

        public String stage() {
            return stage;
        }

        /**
         * Starts loading. {@code onReady} is called on the JavaFX thread with the finished assets.
         *
         * @param boardScale pixels per logical pixel for the background (higher = sharper on big screens)
         */
        public void start(double boardScale, Consumer<Assets> onReady, Consumer<Throwable> onError) {
            Thread t = new Thread(() -> {
                try {
                    stage = "Painting fruit";
                    SplatArt.Mask[] masks = SplatArt.masks(4, 99);
                    List<FruitSprites.Raw> raws = new ArrayList<>();
                    FruitKind[] kinds = FruitKind.values();
                    for (int i = 0; i < kinds.length; i++) {
                        raws.add(FruitSprites.compute(kinds[i], masks));
                        progress = 0.05 + 0.55 * (i + 1) / kinds.length;
                    }
                    stage = "Forging bombs";
                    BombArt.Raw bombRaw = BombArt.compute();
                    MiscArt.Raw miscRaw = MiscArt.compute();
                    Pixmap scorchRaw = SplatArt.colorize(masks[1], Argb.hex(0x1a120c), 1.3);
                    progress = 0.66;
                    stage = "Planing the cutting board";
                    Pixmap boardRaw = WoodBoard.compute(boardScale);
                    progress = 0.85;
                    stage = "Tuning the koto";
                    GameAudio audio = new GameAudio();
                    audio.prepare();
                    progress = 0.95;
                    Platform.runLater(() -> {
                        try {
                            Map<FruitKind, FruitSprites> fruits = new EnumMap<>(FruitKind.class);
                            for (FruitSprites.Raw r : raws) {
                                FruitSprites s = FruitSprites.finish(r);
                                fruits.put(s.kind, s);
                            }
                            FruitSprites melon = fruits.get(FruitKind.WATERMELON);
                            List<Image> icons = List.of(MiscArt.appIcon(melon, 16), MiscArt.appIcon(melon, 32),
                                    MiscArt.appIcon(melon, 64), MiscArt.appIcon(melon, 128));
                            Assets a = new Assets(fruits, BombArt.finish(bombRaw), MiscArt.finish(miscRaw),
                                    WoodBoard.finish(boardRaw, boardScale), scorchRaw.toImage(), icons, audio);
                            progress = 1;
                            onReady.accept(a);
                        } catch (Throwable e) {
                            onError.accept(e);
                        }
                    });
                } catch (Throwable e) {
                    Platform.runLater(() -> onError.accept(e));
                }
            }, "pulp-ronin-loader");
            t.setDaemon(true);
            t.start();
        }
    }
}
