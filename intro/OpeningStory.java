package sugilanon.intro;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import javax.imageio.ImageIO;

/**
 * THE OPENING STORY DATA (model): the three scene pictures, their titles, captions and the nine pieces of the caption frame, all read
 * from the SugilanonOpeningStory pack that lives in the "opening" folder of this package. Loaded once and kept.
 * If anything is missing the story reports the problem once and says it is not ready; the game then simply skips the opening.
 */
final class OpeningStory {
    static final int BIG_W = 1434, BIG_H = 806;
    /** One scene of the story. */
    static final class Scene {
        final String title, caption;
        final BufferedImage image;       // the picture as drawn by the artist (1024 x 576)
        final BufferedImage big;         // the same picture made once at 1434 x 806, so the slow camera only ever has to shrink it a little (fast and smooth)
        final BufferedImage bigApol;     // the same scene with Apol instead of Bokbok (null = there is none: Bokbok's picture is used)
        Scene(String title, String caption, BufferedImage image, BufferedImage apol) {
            this.title = title; this.caption = caption; this.image = image;
            big = enlarge(image);
            bigApol = apol == null ? null : enlarge(apol);
        }

        /** The picture that shows the chosen hero. */
        BufferedImage bigFor(sugilanon.core.Gender hero) { return hero == sugilanon.core.Gender.GIRL && bigApol != null ? bigApol : big; }

        private static BufferedImage enlarge(BufferedImage src) {
            BufferedImage out = new BufferedImage(BIG_W, BIG_H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, BIG_W, BIG_H, null);
            g.dispose();
            return out;
        }
    }

    private static OpeningStory instance;
    private static boolean failed;

    final List<Scene> scenes = new ArrayList<>();
    final BufferedImage[][] frame = new BufferedImage[3][3];          // [row][column] pieces of the caption frame, 64 x 64 each

    private OpeningStory() throws IOException {
        Properties p = new Properties();
        try (InputStream in = OpeningStory.class.getResourceAsStream("opening/Story.properties")) {
            if (in == null) throw new IOException("opening/Story.properties is missing");
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        int count = Integer.parseInt(p.getProperty("scene.count", "0"));
        for (int i = 0; i < count; i++) {
            String key = "scene." + i + ".";
            String path = "opening/" + p.getProperty(key + "image");
            scenes.add(new Scene(p.getProperty(key + "title", ""), p.getProperty(key + "caption", ""), image(path), optionalImage(path.replace(".png", "_apol.png"))));
        }
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) frame[r][c] = image("opening/ui/panel_r" + r + "_c" + c + ".png");
        if (scenes.isEmpty()) throw new IOException("the story has no scenes");
    }

    /** A picture that may not exist (the Apol version of a scene): null if it is missing or unreadable. */
    private static BufferedImage optionalImage(String path) {
        try { return OpeningStory.class.getResource(path) == null ? null : image(path); }
        catch (IOException e) { return null; }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = OpeningStory.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException(path + " is missing");
            BufferedImage img = ImageIO.read(in);
            if (img == null) throw new IOException(path + " is not a picture");
            return img;
        }
    }

    /** The story, or null if it could not be loaded (reported once). */
    static synchronized OpeningStory get() {
        if (instance == null && !failed) {
            try { instance = new OpeningStory(); }
            catch (IOException | RuntimeException e) { failed = true; System.err.println("[opening] cannot show the opening story: " + e.getMessage()); }
        }
        return instance;
    }
}
