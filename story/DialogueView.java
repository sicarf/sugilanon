package sugilanon.story;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.art.*;
import sugilanon.menu.MenuFont;
import sugilanon.menu.MenuStyle;
import sugilanon.menu.UiKit;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * THE LOOK OF A CONVERSATION (the "V" of the model-view split: it only draws what DialogueSession tells it).
 * Like a story game: black bars slide in, the world dims, the two speakers stand on the stage (the one who is talking is bright
 * and bounces a little, the other one is shaded), and the words appear letter by letter in a framed box with a name plate.
 * When a riddle is asked the answers appear as buttons on the right while the hero steps out of the picture.
 */
final class DialogueView {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final double BOX_X = 10, BOX_W = 300, BOX_H = 58, BOX_Y = 106;
    private static final Font BODY = new Font(Font.MONOSPACED, Font.BOLD, 7), SMALL = new Font(Font.MONOSPACED, Font.BOLD, 5), OPTION = new Font(Font.MONOSPACED, Font.BOLD, 6);

    private double intro, outro, partnerBright = 1, heroBright = 0.5, heroOut, choiceIn;
    private final double[] slide = new double[4];
    private String wrappedFor = "";
    private List<String> wrapped = new ArrayList<>();

    // ------------------------------------------------------------------ animation values (called once per game frame)
    void update(DialogueSession s, boolean ending) {
        intro = Math.min(1, intro + 0.07);
        if (ending) outro = Math.min(1, outro + 1.0 / 18);
        boolean heroTalks = s.getSpeaker() == Speaker.HERO;
        partnerBright += ((heroTalks ? 0.5 : 1.0) - partnerBright) * 0.18;
        heroBright += ((heroTalks ? 1.0 : 0.5) - heroBright) * 0.18;
        heroOut += ((s.isChoice() ? 1.0 : 0.0) - heroOut) * 0.14;                                   // the hero steps aside while a riddle is answered
        choiceIn += ((s.isChoice() && !s.isTyping() ? 1.0 : 0.0) - choiceIn) * 0.2;
        for (int i = 0; i < 4; i++) slide[i] += ((i == s.getSelected() ? 1.0 : 0.0) - slide[i]) * 0.22;
    }

    // ------------------------------------------------------------------ helpers
    private static double ease(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    /** Greedy word wrapping: puts as many words on a line as fit. (An ALGORITHM, O(n) over the words.) */
    private static List<String> wrap(String text, FontMetrics fm, double maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && fm.stringWidth(test) > maxWidth) { lines.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(test);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    private static void shadowText(Graphics2D g, String s, double x, double y, Color c) {
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(s, (float) (x + 0.7), (float) (y + 0.7));
        g.setColor(c);
        g.drawString(s, (float) x, (float) y);
    }

    // ------------------------------------------------------------------ the whole picture
    void draw(Graphics2D g, DialogueSession s, long tick) {
        double in = ease(intro) * (1 - ease(outro));
        if (in <= 0.001) return;
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        Font oldFont = g.getFont();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        rect(g, new Color(2, 4, 10, (int) (185 * in)), 0, 0, VIEW_W, VIEW_H);                         // the world dims
        double bar = 11 * in;                                                                         // black cinema bars slide in
        rect(g, Color.BLACK, 0, 0, VIEW_W, bar);
        rect(g, Color.BLACK, 0, VIEW_H - bar, VIEW_W, bar);

        double baseline = BOX_Y + 4;
        drawPartner(g, s, tick, in, baseline);
        drawHero(g, s, tick, in, baseline);
        if (s.isChoice()) drawChoices(g, s, in);
        drawBox(g, s, tick, in);

        g.setFont(oldFont);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA != null ? oldAA : RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp != null ? oldInterp : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private void shade(Graphics2D g, Sprite sp, double x, double y, int frame, boolean right, double scale, double bright) {
        if (bright >= 0.98) return;
        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) ((1 - bright) * 0.7)));
        sp.silhouette(0x05060C).draw(g, x(x), y, frame, right, false, scale);
        g.setComposite(oc);
    }

    private static double x(double v) { return v; }

    private void groundShadow(Graphics2D g, double cx, double y, double w, double alpha) {
        g.setColor(new Color(0, 0, 0, (int) (110 * alpha)));
        g.fill(new Ellipse2D.Double(cx - w / 2, y - 1.5, w, 3.4));
    }

    /** The one the hero is talking to (Dwende or Lola), standing on the left. */
    private void drawPartner(Graphics2D g, DialogueSession s, long tick, double in, double baseline) {
        Speaker p = s.getPartner();
        CreatureSheet cs = CreatureSheet.get(p.getSheet());
        if (cs == null) return;
        boolean talking = s.getSpeaker() == p, typing = talking && s.isTyping();
        String clip;
        if (p == Speaker.LOLA) clip = typing ? "talk" : (talking && s.getMood() == Mood.HAPPY) ? "wave" : "idle";
        else clip = talking ? p.clipFor(s.getMood()) : "idle";
        CreatureSheet.Clip c = cs.clip(clip) != null ? cs.clip(clip) : cs.clip("idle");
        int frame = c.loop ? c.frameAt((int) (tick / 1)) : c.frameAt(s.getMoodAge());
        double scale = p == Speaker.DWENDE ? 3.7 : 3.6, cx = 74 - (1 - in) * 70;
        double bob = typing ? -Math.abs(Math.sin(tick * 0.45)) * 1.4 : Math.sin(tick * 0.05) * 0.3;
        double top = baseline - 16 * scale + cs.getFootPadUnits() * scale + bob;
        groundShadow(g, cx, baseline, 34 * (scale / 4), in * partnerBright);
        Sprite sp = cs.getSprite();
        sp.draw(g, cx - 8 * scale, top, frame, true, false, scale);
        shade(g, sp, cx - 8 * scale, top, frame, true, scale, partnerBright);
    }

    /** The hero, standing on the right and looking at the partner. He steps out of the picture while a riddle is being answered. */
    private void drawHero(Graphics2D g, DialogueSession s, long tick, double in, double baseline) {
        Gender who = GameSettings.getGender();
        HeroSheet sheet = SpriteBank.heroSheet(who);
        if (sheet == null) return;
        boolean talking = s.getSpeaker() == Speaker.HERO, typing = talking && s.isTyping();
        Sprite sp = SpriteBank.player(who, 0);
        int frame = sheet.getIdle() + (int) (tick / 9) % 4;
        double scale = 3.5, cx = 246 + (1 - in) * 70 + heroOut * 80;
        double bob = typing ? -Math.abs(Math.sin(tick * 0.45)) * 1.4 : 0;
        double top = baseline - sheet.getFeetRow() / 4.0 * scale + bob;
        double alpha = 1 - heroOut;
        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.02, alpha)));
        groundShadow(g, cx, baseline, 30, in * heroBright * alpha);
        sp.draw(g, cx - 8 * scale, top, frame, false, false, scale);
        shade(g, sp, cx - 8 * scale, top, frame, false, scale, heroBright);
        g.setComposite(oc);
    }

    /** The answers of a riddle: four bronze plates on the right. The chosen one warms to amber and its number lights up. */
    private void drawChoices(Graphics2D g, DialogueSession s, double in) {
        List<String> options = s.getChoices();
        double a = ease(choiceIn) * in;
        if (a <= 0.01) return;
        double x0 = 162 + (1 - a) * 40, y0 = 32, w = 144, h = 13.2, gap = 2.4;
        Composite keep = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, a))));
        double ph = options.size() * (h + gap) + 14;
        for (double k = 0; k < ph; k += 1) rect(g, new Color(8, 6, 10, (int) (190 - 40 * k / ph)), x0 - 8, y0 - 12 + k, w + 16, 1.05);              // the glass behind the heading and the plates
        rect(g, new Color(176, 130, 66, 220), x0 - 8, y0 - 12, w + 16, 0.6); rect(g, new Color(120, 82, 40, 220), x0 - 8, y0 - 12 + ph, w + 16, 0.6);
        MenuFont.draw(g, "WHICH ONE IS IT?", x0, y0 - 8, 0.72, new Color(255, 214, 120), 1.6);
        rect(g, new Color(176, 130, 66, 120), x0, y0 - 0.6, w, 0.4);
        for (int i = 0; i < options.size(); i++) {
            double y = y0 + 2 + i * (h + gap), sl = slide[i], x = x0 + sl * 3;
            boolean sel = i == s.getSelected(), wrong = sel && s.getWrongShake() > 0;
            final int oi = i;
            sugilanon.core.Pointer.hot(x0, y, w, h, () -> { if (s.getSelected() != oi) s.move(oi - s.getSelected()); }, () -> s.choose(oi));
            double e = MenuStyle.plate(g, x, y, w, h, "ans" + i, sel, (long) (sl * 100), true);
            if (wrong) { g.setColor(new Color(170, 20, 28, 120)); g.fill(new Rectangle2D.Double(x, y, w, h - 2)); }
            double body = h - 2.0, ty = y + (body - MenuFont.GLYPH_H * 0.8) / 2 + 0.2;
            double cw = 8, cx = x + 3.5, cy = y + (body - 7.4) / 2;                                                       // the number on a little bronze cap
            rect(g, new Color(0, 0, 0, 150), cx - 0.5, cy - 0.5, cw + 1, 8.4);
            rect(g, new Color(176, 130, 66), cx, cy, cw, 7.4); rect(g, new Color(255, 232, 160), cx, cy, cw, 0.6);
            rect(g, e > 0.5 ? new Color(255, 214, 120) : new Color(60, 42, 34), cx + 0.7, cy + 0.7, cw - 1.4, 5.4);
            MenuFont.draw(g, String.valueOf(i + 1), cx + 2.4, cy + 1.2, 0.7, e > 0.5 ? new Color(60, 30, 4) : new Color(255, 214, 120), 1);
            Color tc = new Color((int) (214 + 41 * e), (int) (224 - 10 * e), (int) (240 - 120 * e));
            MenuFont.draw(g, options.get(i).toUpperCase(), x + 15, ty, 0.8, new Color(0, 0, 0, 200), 1.7);
            MenuFont.draw(g, options.get(i).toUpperCase(), x + 14.4, ty - 0.5, 0.8, tc, 1.7);
        }
        g.setComposite(keep);
    }

    /** The framed text box with the name plate, the letters and the little bouncing arrow. */
    private void drawBox(Graphics2D g, DialogueSession s, long tick, double in) {
        double shake = s.getWrongShake() > 0 ? Math.sin(s.getWrongShake() * 1.9) * 1.8 : 0;
        double x = BOX_X + shake, y = BOX_Y + (1 - in) * 24, w = BOX_W, h = BOX_H;
        double al = in;
        Color gold = new Color(236, 196, 110);
        Composite keepA = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, al))));
        MenuStyle.plate(g, x, y, w, h, "dialogue-box", false, tick, true);                                // smoked glass in a bronze frame, like the menus
        for (double k = 0; k < h - 5; k += 1) rect(g, new Color(8, 5, 8, (int) (120 - 40 * k / h)), x + 1.5, y + 1.5 + k, w - 3, 1.05);   // a darker well so the words are easy to read
        g.setComposite(keepA);

        // ---- the name plate: a bronze tab on the top edge of the box, with a diamond in the colour of the speaker
        Speaker sp = s.getSpeaker();
        String name = sp.displayName().toUpperCase();
        Color sc = sp.getColor();
        double nps = 0.85, pw = MenuFont.width(name, nps, 1.8) + 26, px = x + 12, py = y - 7.5, ph = 10;
        Composite keepB = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, al))));
        rect(g, new Color(0, 0, 0, 120), px + 0.6, py + 1.0, pw, ph);
        rect(g, new Color(8, 5, 6), px - 0.7, py - 0.7, pw + 1.4, ph + 0.7);
        for (double k = 0; k < ph; k += 0.5) rect(g, new Color(64 - (int) (24 * k / ph), 42 - (int) (16 * k / ph), 28 - (int) (10 * k / ph)), px, py + k, pw, 0.55);
        rect(g, new Color(255, 232, 160), px, py, pw, 0.6); rect(g, new Color(176, 130, 66), px, py + ph - 0.7, pw, 0.7);
        rect(g, new Color(176, 130, 66), px, py, 0.6, ph); rect(g, new Color(176, 130, 66), px + pw - 0.6, py, 0.6, ph);
        Path2D.Double dia = new Path2D.Double(); dia.moveTo(px + 7, py + 2.2); dia.lineTo(px + 10.2, py + 5); dia.lineTo(px + 7, py + 7.8); dia.lineTo(px + 3.8, py + 5); dia.closePath();
        g.setColor(new Color(8, 5, 6)); g.setStroke(new java.awt.BasicStroke(1.3f)); g.draw(dia); g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(sc); g.fill(dia);
        g.setComposite(keepB);
        MenuFont.draw(g, name, px + 14.4, py + 2.2, nps, new Color(0, 0, 0, (int) (200 * al)), 1.8);
        MenuFont.draw(g, name, px + 14, py + 1.8, nps, new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), (int) (255 * al)), 1.8);
        g.setFont(BODY);
        FontMetrics fm = g.getFontMetrics();

        // ---- what was said before (small and faint), then the words appearing
        g.setFont(SMALL);
        if (!s.getPreviousText().isEmpty()) {
            String prev = s.getPreviousText();
            FontMetrics sf = g.getFontMetrics();
            while (sf.stringWidth(prev) > w - 24 && prev.length() > 8) prev = prev.substring(0, prev.length() - 4) + "...";
            shadowText(g, prev, x + 12, y + 8.5, new Color(150, 164, 190, (int) (150 * al)));
        }
        g.setFont(BODY);
        fm = g.getFontMetrics();
        if (!wrappedFor.equals(s.getFullText())) { wrappedFor = s.getFullText(); wrapped = wrap(wrappedFor, fm, w - 26); }
        int visible = s.getVisibleText().length(), used = 0;
        double ty = y + 19;
        Color textColor = sp == Speaker.HERO ? new Color(206, 234, 255, (int) (255 * al)) : new Color(244, 244, 250, (int) (255 * al));
        for (String line : wrapped) {
            if (used >= visible) break;
            String shown = line.substring(0, Math.min(line.length(), visible - used));
            shadowText(g, shown, x + 12, ty, textColor);
            used += line.length() + 1;                                                                  // +1 = the space that was cut at the wrap
            ty += 9.2;
        }
        if (!s.isTyping() && !s.isChoice()) {                                                            // a little gold arrow: "press to go on"
            double bob = Math.sin(tick * 0.16) * 1.3;
            Path2D.Double tri = new Path2D.Double();
            tri.moveTo(x + w - 17, y + h - 12 + bob); tri.lineTo(x + w - 9, y + h - 12 + bob); tri.lineTo(x + w - 13, y + h - 6.5 + bob); tri.closePath();
            g.setColor(new Color(255, 190, 80, (int) (60 * al))); g.fill(new Ellipse2D.Double(x + w - 20, y + h - 15 + bob, 14, 11));
            g.setColor(new Color(40, 24, 8, (int) (230 * al))); g.setStroke(new java.awt.BasicStroke(1.4f)); g.draw(tri); g.setStroke(new java.awt.BasicStroke(1f));
            g.setColor(new Color(255, 214, 120, (int) (255 * al)));
            g.fill(tri);
        }
    }
}
