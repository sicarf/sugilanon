package sugilanon.entity;

import sugilanon.world.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** The portal to the next area. Stays sealed until EVERY enemy in the level is defeated. */
public class Portal extends Entity {
    private boolean open;
    private int age;

    public Portal(double x, double y) { super(x, y, 16, 28, 1); }

    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }

    @Override public int getDrawOrder() { return 1; }

    @Override
    public void update(World world) {
        age++;
        if (open && age % 3 == 0) {
            double a = age * 0.2;
            world.getParticles().sparkle(getCenterX() + Math.cos(a) * 9, getCenterY() + Math.sin(a) * 15, new Color(200, 160, 255));
        }
        if (open && age % 20 == 0) world.getParticles().ring(getCenterX(), getCenterY(), new Color(190, 140, 255), 14, 20);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        double x = getX() - camX, y = getY(), w = getWidth(), h = getHeight();
        double cx = x + w / 2, cy = y + h / 2;
        // stone frame
        g.setColor(new Color(58, 56, 70));
        g.fill(new Ellipse2D.Double(x - 3, y - 3, w + 6, h + 6));
        g.setColor(new Color(86, 84, 100));
        g.setStroke(new BasicStroke(0.8f));
        g.draw(new Arc2D.Double(x - 3, y - 3, w + 6, h + 6, 40, 110, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        if (open) {
            double pulse = Math.sin(age * 0.1);
            g.setColor(new Color(120, 60, 200, 210));
            g.fill(new Ellipse2D.Double(x - 1, y - 1, w + 2, h + 2));
            g.setColor(new Color(70, 40, 160));
            g.fill(new Ellipse2D.Double(x + 1.5, y + 1.5, w - 3, h - 3));
            g.setColor(new Color(170, 225, 255, 230));
            g.fill(new Ellipse2D.Double(x + 3.5 - pulse * 0.4, y + 4 - pulse * 0.6, w - 7 + pulse * 0.8, h - 8 + pulse * 1.2));
            g.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 0; k < 4; k++) {                                       // swirling light arms
                double start = age * 3.2 + k * 90;
                g.setColor(new Color(255, 255, 255, 190 - k * 25));
                g.draw(new Arc2D.Double(x + 2.5 + k * 0.8, y + 3 + k * 1.6, w - 5 - k * 1.6, h - 6 - k * 3.2, start, 62, Arc2D.OPEN));
            }
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(255, 255, 255, 220));
            g.fill(new Ellipse2D.Double(cx - 1.8, cy - 3.5, 3.6, 7));
        } else {
            g.setColor(new Color(22, 20, 32));
            g.fill(new Ellipse2D.Double(x + 1.2, y + 1.2, w - 2.4, h - 2.4));
            g.setColor(new Color(40, 36, 56));
            g.fill(new Ellipse2D.Double(x + 3, y + 4, w - 6, h - 8));
            for (int k = 0; k < 6; k++) {                                       // glowing red seals
                double a = k * Math.PI / 3 + 0.3, glow = 0.5 + 0.5 * Math.sin(age * 0.08 + k);
                g.setColor(new Color(220, 40, 40, (int) (110 + 120 * glow)));
                g.fill(new Rectangle2D.Double(cx + Math.cos(a) * (w / 2 - 1.5) - 0.7, cy + Math.sin(a) * (h / 2 - 2) - 0.7, 1.4, 1.4));
            }
            g.setColor(new Color(170, 30, 30));
            g.fill(new Rectangle2D.Double(cx - 3.5, cy - 0.7, 7, 1.4));
            g.fill(new Rectangle2D.Double(cx - 0.7, cy - 3.5, 1.4, 7));
        }
    }
}
