package sugilanon.art;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.function.UnaryOperator;

/**
 * One picture with one or more animation frames. Every picture faces RIGHT; it is flipped when needed.
 * Pictures are drawn at 4x detail: 4 picture pixels = 1 game unit. Positions and sizes you pass in are game units.
 */
public final class Sprite {
    /** Picture pixels per game unit (the whole game is drawn at this detail). */
    public static final int PX = 4;

    private final BufferedImage[] frames;
    private final BufferedImage[] flashFrames;

    public Sprite(BufferedImage... frames) {
        this.frames = frames.clone();
        this.flashFrames = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++) flashFrames[i] = PixelArt.flash(frames[i]);
    }

    private java.util.Map<Integer, Sprite> silhouettes;

    /** A one-colour copy of this sprite (cached). Drawn slightly offset behind a monster it makes a glowing outline. */
    public synchronized Sprite silhouette(int rgb) {
        if (silhouettes == null) silhouettes = new java.util.HashMap<>();
        return silhouettes.computeIfAbsent(rgb, c -> transformed(b -> PixelArt.silhouette(b, c)));
    }

    public int getFrameCount() { return frames.length; }
    /** Size in picture pixels. */
    public int getWidth() { return frames[0].getWidth(); }
    public int getHeight() { return frames[0].getHeight(); }
    /** Size in game units. */
    public double getWidthUnits() { return frames[0].getWidth() / (double) PX; }
    public double getHeightUnits() { return frames[0].getHeight() / (double) PX; }
    public BufferedImage getFrame(int i) { return frames[Math.floorMod(i, frames.length)]; }

    /** A new Sprite made by changing every frame (colour tricks). */
    public Sprite transformed(UnaryOperator<BufferedImage> f) {
        BufferedImage[] out = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++) out[i] = f.apply(frames[i]);
        return new Sprite(out);
    }

    /** x,y = top-left corner in game units. The frame number wraps around automatically. */
    public void draw(Graphics2D g, double x, double y, int frame, boolean faceRight, boolean flashing) {
        draw(g, x, y, frame, faceRight, flashing, 1.0);
    }

    public void draw(Graphics2D g, double x, double y, int frame, boolean faceRight, boolean flashing, double scale) {
        int idx = Math.floorMod(frame, frames.length);
        BufferedImage img = flashing ? flashFrames[idx] : frames[idx];
        double u = scale / PX;
        x = Math.round(x * PX) / (double) PX;               // snap to whole picture pixels = crisp
        y = Math.round(y * PX) / (double) PX;
        AffineTransform at = new AffineTransform();
        if (faceRight) {
            at.translate(x, y);
            at.scale(u, u);
        } else {
            at.translate(x + img.getWidth() * u, y);
            at.scale(-u, u);
        }
        g.drawImage(img, at, null);
    }
}
