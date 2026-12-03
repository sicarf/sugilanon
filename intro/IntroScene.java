package sugilanon.intro;

import sugilanon.audio.Cue;
import sugilanon.audio.GameAudio;
import sugilanon.audio.Track;
import sugilanon.core.GameSettings;
import sugilanon.core.Input;
import sugilanon.core.Pointer;
import sugilanon.menu.MenuFont;
import sugilanon.menu.MenuStyle;
import sugilanon.menu.Plates;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * THE OPENING STORY (controller + view). Three illustrated scenes, one after another: Bokbok's village, the glowing balete, the
 * unfamiliar forest. Each picture drifts and zooms slowly (the "Ken Burns" camera), pictures cross-fade into each other, and a
 * woodland caption frame slides up and types the story. The art and the words come from the SugilanonOpeningStory pack
 * (OpeningStory loads them). The player moves on with SPACE / ENTER, goes back with LEFT and skips with ESC (after a question).
 * GamePanel uses three calls: update(input), draw(g) and close(); the game starts (Level 0) when update() returns true.
 */
public final class IntroScene {
    private static final double DT = 1.0 / 60, K = 320.0 / 1024.0;          // K = game units per picture pixel (the game view is 320 x 180 units)
    private static final int LOCK_FRAMES = 14;                              // keys are ignored for a moment after every change: one press never skips two things
    private static final Font FACE = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
    private static final Graphics2D MEASURE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
    private static final Track[] AIR = { Track.DAY_AIR, Track.NIGHT_AIR, Track.CAVE_AIR };
    /** The camera of each scene: zoom at the start and the end, and the point looked at (fractions of the picture) at the start and the end. */
    private static final double[][] CAMERA = { { 1.00, 1.09, 0.50, 0.52, 0.40, 0.55 }, { 1.00, 1.12, 0.50, 0.55, 0.60, 0.58 }, { 1.12, 1.00, 0.35, 0.65, 0.50, 0.50 } };

    private enum Phase { SHOW, ENDING }

    private final OpeningStory story = OpeningStory.get();
    private int index, previous = -1, lock, typedBlip;
    private double sceneT, fadeIn = 1, crossfade = 1, typed, endFade;
    private int soundsDone;                                                  // bit flags: which one-time sounds of this scene were played
    private Phase phase = Phase.SHOW;
    private boolean askSkip, finished, skipped, closed;
    private long tick;
    private final List<String> lines = new ArrayList<>();
    private int linesFor = -1;
    private float captionSize = 6.25f;

    public IntroScene() { this(true); }

    /** @param withAudio kept for the tests: sounds are played through GameAudio, which stays silent when it has no sound card */
    public IntroScene(boolean withAudio) {
        prepareAsync();
        startScene(0);
    }

    /** Loads the story pictures on a background thread (call early, e.g. when the hero is being chosen). */
    public static void prepareAsync() {
        Thread th = new Thread(OpeningStory::get, "opening-story-loader");
        th.setDaemon(true);
        th.start();
    }

    // ------------------------------------------------------------------ the story text for the chosen hero
    private String text(String s) { return GameSettings.getGender().tell(s); }

    // ------------------------------------------------------------------ scenes
    private void startScene(int i) {
        if (story == null) return;
        if (i != index) { previous = index; crossfade = 0; }
        index = Math.max(0, Math.min(story.scenes.size() - 1, i));
        sceneT = 0; typed = 0; typedBlip = 0; soundsDone = 0; linesFor = -1; lock = LOCK_FRAMES;
        GameAudio.ambience(AIR[Math.min(index, AIR.length - 1)]);
        if (i != 0 || tick > 0) GameAudio.play(Cue.BOOK_PAGE);                    // turning the page
    }

    private void beginEnding(boolean wasSkipped) {
        if (phase == Phase.ENDING) return;
        skipped = wasSkipped;
        phase = Phase.ENDING;
        endFade = 0;
        askSkip = false;
    }

    // ------------------------------------------------------------------ one game frame
    /** Returns true when the opening is over and the game may begin. */
    public boolean update(Input in) {
        tick++;
        if (finished) return true;
        if (story == null) {                                                     // the pictures are missing: never block the game
            if (OpeningStory.get() == null) { finished = true; return true; }
            return false;
        }
        boolean confirm = in.consume(KeyEvent.VK_ENTER) | in.consume(KeyEvent.VK_SPACE) | in.consume(KeyEvent.VK_RIGHT);
        boolean back = in.consume(KeyEvent.VK_LEFT) | in.consume(KeyEvent.VK_A);
        boolean esc = in.consume(KeyEvent.VK_ESCAPE);
        boolean yes = in.consume(KeyEvent.VK_Y);
        in.clearPressed();
        if (lock > 0) { lock--; confirm = back = esc = yes = false; }

        if (phase == Phase.ENDING) {
            endFade += DT / (skipped ? 0.5 : 0.9);
            if (endFade >= 1.05) { finished = true; return true; }
            return false;
        }
        if (askSkip) {                                                           // "skip the opening?" question
            if (confirm || yes) { beginEnding(true); lock = LOCK_FRAMES; }
            else if (esc || back) { askSkip = false; lock = LOCK_FRAMES; }
            return false;
        }
        if (esc) { askSkip = true; lock = LOCK_FRAMES; return false; }

        sceneT += DT;
        fadeIn = Math.max(0, fadeIn - DT / 1.0);
        crossfade = Math.min(1, crossfade + DT / 0.9);
        updateText();
        scenesSounds();
        if (back && index > 0) { startScene(index - 1); return false; }
        if (confirm) {
            int len = text(story.scenes.get(index).caption).length();
            if (typed < len) { typed = len; lock = 6; }                           // first press: show all the words
            else if (index + 1 < story.scenes.size()) startScene(index + 1);       // second press: the next picture
            else beginEnding(false);                                             // after the last picture: begin the game
        }
        return false;
    }

    private void updateText() {
        if (sceneT < 0.7) return;                                                // the frame slides up first
        int len = text(story.scenes.get(index).caption).length();
        if (typed < len) {
            double before = typed;
            char last = typed >= 1 ? text(story.scenes.get(index).caption).charAt((int) typed - 1) : ' ';
            double speed = (last == '.' || last == '!' || last == '?') ? 0.35 : last == ',' ? 0.7 : 1.5;     // small pauses at punctuation
            typed = Math.min(len, typed + speed);
            if ((int) typed / 4 > (int) before / 4) GameAudio.play(Cue.DIALOGUE_BLIP);
        }
    }

    /** Sounds that belong to one moment of a scene (each plays once). */
    private void scenesSounds() {
        if ((soundsDone & 1) == 0 && sceneT >= 0.7) { soundsDone |= 1; GameAudio.play(Cue.DIALOGUE_OPEN); }
        if (index == 1 && (soundsDone & 2) == 0 && sceneT >= 4.2) { soundsDone |= 2; GameAudio.play(Cue.PORTAL_OPEN); }      // the passage opens under the roots
        if (index == 2 && (soundsDone & 4) == 0 && sceneT >= 0.3) { soundsDone |= 4; GameAudio.play(Cue.RESPAWN); }          // he wakes up
    }

    // ------------------------------------------------------------------ drawing
    private static double smooth(double v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }

    private void drawScene(Graphics2D g, int i, double t, double alpha) {
        BufferedImage img = story.scenes.get(i).bigFor(GameSettings.getGender());               // Bokbok's picture or Apol's
        double[] c = CAMERA[Math.min(i, CAMERA.length - 1)];
        double e = Math.min(1, t / 16.0);                                         // the camera moves slowly for 16 seconds, then rests
        double z = c[0] + (c[1] - c[0]) * e, fx = c[2] + (c[4] - c[2]) * e, fy = c[3] + (c[5] - c[3]) * e;
        double sw = img.getWidth() / z, sh = img.getHeight() / z;
        double sx = Math.max(0, Math.min(img.getWidth() - sw, fx * img.getWidth() - sw / 2)), sy = Math.max(0, Math.min(img.getHeight() - sh, fy * img.getHeight() - sh / 2));
        if (alpha < 1) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, alpha)));
        g.drawImage(img, 0, 0, 320, 180, (int) Math.round(sx), (int) Math.round(sy), (int) Math.round(sx + sw), (int) Math.round(sy + sh), null);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private static double width(String s, double size) {
        FontMetrics fm = MEASURE.getFontMetrics(FACE.deriveFont((float) (size * 24)));
        return fm.stringWidth(s) / 24.0;
    }

    private static List<String> wrap(String text, double size, double maxW) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : text.split("\\s+")) {
            String cand = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && width(cand, size) > maxW) { out.add(line); line = word; } else line = cand;
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    /** One piece of the frame stretched over a rectangle given in picture pixels. */
    private void piece(Graphics2D g, BufferedImage img, double x0, double y0, double x1, double y1) {
        java.awt.geom.AffineTransform at = new java.awt.geom.AffineTransform();
        at.translate(x0 * K, y0 * K);
        at.scale((x1 - x0) * K / img.getWidth(), (y1 - y0) * K / img.getHeight());
        g.drawImage(img, at, null);
    }

    /** The woodland frame made of the pack's nine pieces: corners and edges 64 pixels, the middle stretched. (x, y, w, h in picture pixels) */
    private void drawFrame(Graphics2D g, double x, double y, double w, double h) {
        double[] cw = { 64, w - 128, 64 }, ch = { 64, h - 128, 64 };
        double px = x;
        for (int c = 0; c < 3; c++) {
            double py = y;
            for (int r = 0; r < 3; r++) {
                piece(g, story.frame[r][c], px, py, px + cw[c], py + ch[r]);
                py += ch[r];
            }
            px += cw[c];
        }
    }

    public void draw(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setColor(Color.BLACK);
        g.fill(new Rectangle2D.Double(0, 0, 320, 180));
        if (story != null && index >= 0) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (crossfade < 1 && previous >= 0) drawScene(g, previous, 99, 1);
            drawScene(g, index, sceneT, smooth(crossfade));
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawCaption(g);
            if (askSkip) drawSkipQuestion(g); else drawSkipChip(g);
        }
        double black = Math.max(fadeIn, phase == Phase.ENDING ? endFade : 0);
        if (black > 0) { g.setColor(new Color(0, 0, 0, (int) (255 * Math.min(1, black)))); g.fill(new Rectangle2D.Double(0, 0, 320, 180)); }
        g.dispose();
    }

    private void text(Graphics2D g, String s, double xPx, double yPx, double sizePx, int style, Color col) {
        g.setFont(FACE.deriveFont(style, (float) (sizePx * K)));
        g.setColor(new Color(0, 0, 0, 150));
        g.drawString(s, (float) (xPx * K + 0.35), (float) (yPx * K + 0.35));
        g.setColor(col);
        g.drawString(s, (float) (xPx * K), (float) (yPx * K));
    }

    // ------------------------------------------------------------------ the new look: bronze and glass, like the rest of the game
    private static void ur(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
        java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(cx, cy - r); d.lineTo(cx + r, cy); d.lineTo(cx, cy + r); d.lineTo(cx - r, cy); d.closePath();
        g.setColor(c); g.fill(d);
    }

    /** A plate of smoked glass with a bronze lip, thin sides and diamond studs (units). */
    private static void glass(Graphics2D g, double x, double y, double w, double h, int alpha) {
        ur(g, new Color(0, 0, 0, 110), x + 0.7, y + 1.2, w, h);
        for (double k = 0; k < h; k += 0.5) ur(g, new Color(14 + (int) (10 * k / h), 9, 13, alpha), x, y + k, w, 0.55);
        ur(g, new Color(8, 5, 6), x - 0.7, y - 0.7, w + 1.4, 0.7); ur(g, new Color(8, 5, 6), x - 0.7, y + h, w + 1.4, 0.7); ur(g, new Color(8, 5, 6), x - 0.7, y, 0.7, h); ur(g, new Color(8, 5, 6), x + w, y, 0.7, h);
        ur(g, new Color(255, 232, 160), x, y, w, 0.6); ur(g, new Color(150, 106, 52), x, y + h - 0.6, w, 0.6);
        ur(g, new Color(176, 130, 66, 170), x, y, 0.5, h); ur(g, new Color(176, 130, 66, 170), x + w - 0.5, y, 0.5, h);
        ur(g, new Color(236, 186, 92, 70), x + 2.4, y + 2.4, w - 4.8, 0.35); ur(g, new Color(236, 186, 92, 70), x + 2.4, y + h - 2.8, w - 4.8, 0.35);
        for (double[] c : new double[][] { { x, y }, { x + w, y }, { x, y + h }, { x + w, y + h } }) diamond(g, c[0], c[1], 1.9, new Color(255, 214, 120));
    }

    /** A key on a small bronze cap, followed by what it does. Returns the x after it. */
    private static double hint(Graphics2D g, String key, String label, double x, double y, boolean bright) {
        double kw = MenuFont.width(key, 0.55, 1.0) + 4.4;
        ur(g, new Color(0, 0, 0, 160), x - 0.5, y - 0.5, kw + 1, 7.6);
        ur(g, new Color(176, 130, 66), x, y, kw, 6.6); ur(g, new Color(255, 232, 160), x, y, kw, 0.6); ur(g, new Color(60, 42, 34), x + 0.6, y + 0.6, kw - 1.2, 4.4);
        MenuFont.draw(g, key, x + 2.2, y + 1.3, 0.55, new Color(255, 214, 120), 1.0);
        MenuFont.draw(g, label, x + kw + 2.4, y + 1.3, 0.55, bright ? new Color(238, 244, 214) : new Color(190, 204, 186), 1.2);
        return x + kw + 2.4 + MenuFont.width(label, 0.55, 1.2) + 7;
    }

    private void drawCaption(Graphics2D g0) {
        double rise = smooth((sceneT - 0.2) / 0.6);
        if (rise <= 0) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(0, (1 - rise) * 34);                                         // the plate slides up from the bottom edge
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) rise));
        OpeningStory.Scene sc = story.scenes.get(index);
        double px = 8, py = 128, pw = 304, ph = 46;
        glass(g, px, py, pw, ph, 224);
        // the title tab on the top edge, and the little diamonds that count the scenes
        String title = text(sc.title).toUpperCase();
        double tw = MenuFont.width(title, 0.8, 1.6) + 24, tx = px + 12, ty = py - 7.5;
        ur(g, new Color(0, 0, 0, 120), tx + 0.6, ty + 1.0, tw, 10);
        ur(g, new Color(8, 5, 6), tx - 0.7, ty - 0.7, tw + 1.4, 10.7);
        for (double k = 0; k < 10; k += 0.5) ur(g, new Color(64 - (int) (24 * k / 10), 42 - (int) (16 * k / 10), 28 - (int) (10 * k / 10)), tx, ty + k, tw, 0.55);
        ur(g, new Color(255, 232, 160), tx, ty, tw, 0.6); ur(g, new Color(176, 130, 66), tx, ty + 9.3, tw, 0.7);
        diamond(g, tx + 7, ty + 5, 2.6, new Color(236, 186, 92));
        MenuFont.draw(g, title, tx + 14.4, ty + 2.3, 0.8, new Color(0, 0, 0, 200), 1.6);
        MenuFont.draw(g, title, tx + 14, ty + 1.9, 0.8, new Color(255, 232, 160), 1.6);
        int n = story.scenes.size();
        for (int i = 0; i < n; i++) {
            double dx = px + pw - 10 - (n - 1 - i) * 6.4, dy = py + 6.4;
            diamond(g, dx, dy, i == index ? 2.6 : 1.8, i == index ? new Color(255, 214, 120) : new Color(120, 96, 60));
        }
        String full = text(sc.caption);
        if (linesFor != index) {                                                 // wrap once per scene; shrink the letters until three lines are enough
            double size = 19;
            List<String> w = wrap(full, size * K, 920 * K);
            while (w.size() > 3 && size > 12) { size -= 1; w = wrap(full, size * K, 920 * K); }
            lines.clear(); lines.addAll(w); captionSize = (float) size; linesFor = index;
        }
        int shown = (int) typed, pos = 0;
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            String l = lines.get(i);
            int cnt = Math.max(0, Math.min(l.length(), shown - pos));
            if (cnt > 0) text(g, l.substring(0, cnt), 40, 457 + i * 24, captionSize, Font.PLAIN, new Color(244, 240, 224));
            pos += l.length() + 1;
        }
        boolean done = typed >= full.length();
        double hy = py + ph - 9;
        double hx = hint(g, "ENTER", done ? "NEXT" : "SHOW ALL", px + 9, hy, done);
        hx = hint(g, "LEFT", "BACK", hx, hy, false);
        hint(g, "ESC", "SKIP", hx, hy, false);
        MenuFont.draw(g, (index + 1) + " OF " + n, px + pw - 9 - MenuFont.width((index + 1) + " OF " + n, 0.55, 1.2), hy + 1.3, 0.55, new Color(190, 204, 186), 1.2);
        if (done) {                                                              // a gold arrow bobbing: "press to go on"
            double bob = Math.sin(tick * 0.16) * 1.2, ax = px + pw - 14, ay = py + ph - 19 + bob;
            java.awt.geom.Path2D.Double ar = new java.awt.geom.Path2D.Double(); ar.moveTo(ax - 3.4, ay); ar.lineTo(ax + 3.4, ay); ar.lineTo(ax, ay + 4.4); ar.closePath();
            g.setColor(new Color(255, 190, 80, 60)); g.fill(new java.awt.geom.Ellipse2D.Double(ax - 6, ay - 2, 12, 9));
            g.setColor(new Color(40, 24, 8)); g.setStroke(new BasicStroke(1.4f)); g.draw(ar); g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(255, 214, 120)); g.fill(ar);
        }
        g.dispose();
    }

    /** The small SKIP chip in the corner (a click opens the question). */
    private void drawSkipChip(Graphics2D g) {
        double w = 36, h = 10.5, x = 320 - w - 6, y = 5;
        Pointer.key(x, y, w, h, KeyEvent.VK_ESCAPE);
        glass(g, x, y, w, h, 190);
        MenuFont.draw(g, "SKIP", x + 5, y + 2.6, 0.7, new Color(236, 224, 196), 1.6);
        double ax = x + w - 7;
        java.awt.geom.Path2D.Double ar = new java.awt.geom.Path2D.Double(); ar.moveTo(ax, y + 2.8); ar.lineTo(ax + 2.8, y + 5.2); ar.lineTo(ax, y + 7.6); ar.closePath();
        ur(g, new Color(255, 214, 120), ax + 3, y + 2.8, 0.9, 4.8);
        g.setColor(new Color(255, 214, 120)); g.fill(ar);
    }

    private void drawSkipQuestion(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        ur(g, new Color(0, 0, 0, 175), 0, 0, 320, 180);
        double w = 190, h = 70, x = (320 - w) / 2, y = (180 - h) / 2;
        glass(g, x, y, w, h, 232);
        MenuFont.drawCentered(g, "SKIP THE OPENING STORY?", 160, y + 9, 0.95, new Color(255, 232, 160), new Color(0, 0, 0, 200), 1.7);
        ur(g, new Color(176, 130, 66, 150), 160 - 50, y + 21.5, 100, 0.5);
        double bw = 78, bh = 15, by = y + 30;
        Pointer.key(x + 10, by, bw, bh, KeyEvent.VK_ENTER);
        Pointer.key(x + w - 10 - bw, by, bw, bh, KeyEvent.VK_ESCAPE);
        MenuStyle.button(g, x + 10, by, bw, bh, "YES, SKIP", true, tick, 0.8, 1.8, true);
        MenuStyle.button(g, x + w - 10 - bw, by, bw, bh, "KEEP WATCHING", false, tick, 0.7, 1.4, true);
        hint(g, "ENTER", "YES", x + 28, y + h - 12, true);
        hint(g, "ESC", "STAY", x + w - 66, y + h - 12, true);
        g.dispose();
    }

    // ------------------------------------------------------------------ closing
    public void close() { closed = true; }

    /** Jumps straight to a scene (tests). */
    public void startAt(int scene) { fadeIn = 0; index = -1; previous = -1; startScene(scene); crossfade = 1; }

    public int getPanelIndex() { return index; }
    public int getPanelCount() { return story == null ? 0 : story.scenes.size(); }
    public boolean isSkipped() { return skipped; }
    public boolean isFinished() { return finished; }
}
