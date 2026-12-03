package sugilanon.core;

import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.enemy.*;
import sugilanon.player.*;
import sugilanon.art.*;
import sugilanon.menu.*;
import sugilanon.story.*;
import sugilanon.audio.*;
import sugilanon.intro.IntroScene;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JPanel;

/**
 * Game loop + screens. The game renders to a tiny 320x180 image and scales it up 3x
 * with nearest-neighbour (crisp PIXEL ART). A fixed 60 updates/second loop and a
 * double buffer keep the animation smooth.
 * DATA STRUCTURE: a Deque used as a STACK of game states (DIALOGUE sits on top of PLAYING).
 */
@SuppressWarnings({"serial", "this-escape"})
public class GamePanel extends JPanel implements Runnable, KeyListener, java.awt.event.MouseListener, java.awt.event.MouseMotionListener {
    public static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H, PX = Sprite.PX;
    private static final int FADE_FRAMES = 30;

    private enum State { SPLASH, MENU, MAP, OPTIONS, CREDITS, CHARACTER, BOOK, INTRO, PLAYING, DIALOGUE, REVEAL, MESSAGE, PAUSED, FADE, GAME_OVER, VICTORY }

    private final BufferedImage[] buffers = {
        new BufferedImage(VIEW_W * PX, VIEW_H * PX, BufferedImage.TYPE_INT_RGB),
        new BufferedImage(VIEW_W * PX, VIEW_H * PX, BufferedImage.TYPE_INT_RGB)
    };
    private volatile int front;
    private final Input input = new Input();
    private final Deque<State> states = new ArrayDeque<>();
    private final Font font = new Font(Font.MONOSPACED, Font.BOLD, 8);
    private final Menu mainMenu = new Menu("New game", "Load game", "Libro ni Lola", "Options", "Credits", "Exit");
    private final Menu optionsMenu = new Menu(MenuScreens.OPTION_ROWS);
    private boolean optionsControls;                                           // the controls list opened from the options
    private final Menu creditsMenu = new Menu("BACK");
    private final Menu pauseMenu = new Menu("RESUME", "CONTROLS", "LIBRO NI LOLA", "SAVE GAME", "RESTART AREA", "MAIN MENU");
    private World world = new World(input);
    private volatile boolean running;
    private boolean showControls;
    private String message = "";
    private int wrongFlash, fade;
    private boolean fadingOut;
    private long tick;
    private long overStart = -1;                                                   // when the game-over screen began (-1 = not showing)
    private final Hud hud = new Hud();
    private SwordReveal reveal;                                             // the Espada ni Panday gift scene (waits over the conversation)
    private LogoSplash splash = new LogoSplash();                              // the KAIRO and SUGILANON logos that open the game
    private IntroScene intro;                                                   // the comic introduction of a NEW GAME
    private StoryScene story, pendingIntro;                                  // the conversation being shown, and the area intro waiting for the fade to end
    private final java.util.Set<Integer> seenIntros = new java.util.HashSet<>();     // DATA STRUCTURE: a Set remembers which area stories were already told
    private int bookIndex;
    private boolean handShown;                                                 // is the hand cursor showing?
    private boolean bookFromPause, canLoad;
    private String saveInfo = "", toast = "";
    private int toastTimer;
    private String giftName = "", giftDesc = "";                                  // the gift card that shows for a while after a dwende's gift
    private int giftAge = -1;
    private State audioState = State.MENU;                                      // the state of the previous frame: sounds are triggered by CHANGES of state
    private int endingAge;                                                         // frames since the ending picture appeared
    private boolean won;                                                        // the final victory is on screen (homecoming music)

    /** What the Exit buttons do. (Kept as a field so it can be replaced when testing.) */
    public Runnable exitHandler = () -> System.exit(0);

    public GamePanel() {
        setPreferredSize(new Dimension(VIEW_W * PX * GameConfig.WINDOW_PERCENT / 100, VIEW_H * PX * GameConfig.WINDOW_PERCENT / 100));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);                                                  // the mouse: hovering highlights, clicking acts (see Pointer)
        addMouseMotionListener(this);
        Pointer.use(input);
        states.push(State.MENU);
        states.push(State.SPLASH);                                                // the opening logos play first, then the main menu
        refreshSaveInfo();
        EventBus bus = EventBus.get();                                            // OBSERVER: the panel only listens; it does not poll anybody
        bus.subscribe(EventBus.GameEvent.REWARD_RECEIVED, payload -> {
            String name = payload instanceof sugilanon.player.Reward ? ((sugilanon.player.Reward) payload).getName() : String.valueOf(payload);
            if (world != null && world.getPlayer().hasPandaySword() && "Espada ni Panday".equals(name)) { reveal = new SwordReveal(); showToast("RECEIVED: " + name.toUpperCase()); }
            else if (payload instanceof sugilanon.player.Reward) { giftName = name; giftDesc = ((sugilanon.player.Reward) payload).getDescription(); giftAge = 0; }       // the gift card
            else showToast("RECEIVED: " + name.toUpperCase());
        });
        bus.subscribe(EventBus.GameEvent.ENEMY_DISCOVERED, name -> { showToast("NEW PAGE IN LIBRO NI LOLA: " + name); GameAudio.play(Cue.BOOK_DISCOVER); });
    }

    private void refreshSaveInfo() {
        canLoad = SaveGame.exists() && SaveGame.savedArea() >= 0;
        saveInfo = canLoad ? SaveGame.describe() : "";
    }

    private void showToast(String text) { toast = text; toastTimer = 200; }

    public void start() {
        GameAudio.init();                                        // starts the mixer and loads the sounds in the background
        running = true;
        requestFocusInWindow();
        Thread t = new Thread(this, "game-loop");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void run() {
        final double ns = 1_000_000_000.0 / 60.0;
        long last = System.nanoTime();
        double acc = 0;
        while (running) {
            long now = System.nanoTime();
            acc += (now - last) / ns;
            last = now;
            if (acc > 5) acc = 5;                      // never spiral after a stall
            boolean updated = false;
            while (acc >= 1) {
                try { update(); } catch (RuntimeException ex) { report("update", ex); }      // one bad frame must never freeze the whole game
                acc--; updated = true;
            }
            if (updated) {
                try { render(); } catch (RuntimeException ex) { report("render", ex); }
            }
            LockSupport.parkNanos(Math.max((long) ((1 - acc) * ns), 1_000_000L));
        }
    }

    private final java.util.Set<String> reported = new java.util.HashSet<>();

    /** Prints a problem once (not 60 times a second) and lets the game carry on. */
    private void report(String where, RuntimeException ex) {
        StackTraceElement at = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0] : null;
        if (reported.add(where + ex + at)) {
            System.err.println("[Sugilanon] problem in " + where + " (the game keeps running):");
            ex.printStackTrace();
        }
    }

    // ------------------------------------------------------------ state helpers
    private void swap(State s) { states.pop(); states.push(s); input.clearPressed(); }
    private void push(State s) { states.push(s); input.clearPressed(); }
    private void pop() { states.pop(); input.clearPressed(); }
    private void goTo(State s) { states.clear(); states.push(s); input.clearPressed(); }

    /** Moves the cursor of a menu. Returns the chosen item number, or -1 if nothing was chosen yet. */
    private int navigate(Menu m) {
        if (input.consume(KeyEvent.VK_UP) | input.consume(KeyEvent.VK_W)) { m.up(); GameAudio.play(Cue.UI_MOVE); }
        if (input.consume(KeyEvent.VK_DOWN) | input.consume(KeyEvent.VK_S)) { m.down(); GameAudio.play(Cue.UI_MOVE); }
        if (input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) {
            GameAudio.play(Cue.UI_CONFIRM);
            return m.getSelected();
        }
        return -1;
    }

    // ------------------------------------------------------------ update
    public void update() {
        tick++;
        updateAudio();
        if (wrongFlash > 0) wrongFlash--;
        if (toastTimer > 0) toastTimer--;
        if (giftAge >= 0 && ++giftAge > GiftCard.FRAMES) giftAge = -1;
        if (tick % 60 == 0 && states.peek() == State.MENU) refreshSaveInfo();
        int loose = Pointer.process();                                         // the mouse answers the hotspots of the last drawn frame
        boolean hand = Pointer.overSpot();
        if (hand != handShown) { setCursor(java.awt.Cursor.getPredefinedCursor(hand ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR)); handShown = hand; }
        if (loose != 0) {                                                      // a click that hit no button
            if (states.peek() == State.PLAYING) Pointer.press(loose == 1 ? KeyEvent.VK_J : loose == 3 ? KeyEvent.VK_U : KeyEvent.VK_3);   // left = attack, right = slash wave, middle = holy burst
            else if (loose == 3) Pointer.press(KeyEvent.VK_ESCAPE);                                                               // right click = back
        }
        switch (states.peek()) {
            case SPLASH:
                if (splash == null || splash.update(input)) { splash = null; pop(); }               // the main menu is waiting underneath
                break;
            case MAP:
                if (input.consume(KeyEvent.VK_M) | input.consume(KeyEvent.VK_ESCAPE) | input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) { GameAudio.play(Cue.BOOK_PAGE); pop(); }
                break;
            case MENU:
                updateMenu();
                break;
            case OPTIONS:
                updateOptions();
                break;
            case CREDITS:
                if (input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_ESCAPE) | input.consume(KeyEvent.VK_SPACE)) {
                    GameAudio.play(Cue.UI_BACK);
                    swap(State.MENU);
                }
                break;
            case CHARACTER:
                updateCharacter();
                break;
            case BOOK:
                updateBook();
                break;
            case INTRO:
                if (intro == null || intro.update(input)) {                    // true = the comic is over (or was skipped)
                    intro = null;
                    world = new World(input);
                    world.loadLevel(GameConfig.START_LEVEL);                   // the chosen hero is read from GameSettings
                    swap(State.PLAYING);                                       // swap clears the keys: nothing leaks into the game
                }
                break;
            case PLAYING:
                updatePlaying();
                break;
            case DIALOGUE:
                updateDialogue();
                break;
            case REVEAL:
                if (reveal == null || reveal.update(input)) { reveal = null; pop(); }
                break;
            case MESSAGE:
                if (input.consume(KeyEvent.VK_ENTER) || input.consume(KeyEvent.VK_ESCAPE)) pop();
                break;
            case PAUSED:
                updatePaused();
                break;
            case FADE:
                updateFade();
                break;
            case GAME_OVER:
                if (input.consume(KeyEvent.VK_ESCAPE)) { goTo(State.MENU); break; }
                if (input.consume(KeyEvent.VK_ENTER)) { world.loadLevel(world.getLevelNumber()); swap(State.PLAYING); }
                break;
            case VICTORY:
                endingAge++;
                if ((input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) && (endingAge > 70 || TitleArt.get() == null)) {
                    GameAudio.play(Cue.UI_CONFIRM);                          // "Return to title"
                    world = new World(input);
                    goTo(State.MENU);
                }
                break;
        }
    }

    // ------------------------------------------------------------ audio director
    /**
     * Decides every frame which music and air belong to the screen, how loud they are, and plays the one-shot sounds that belong to a
     * CHANGE of screen (a sound is played once, on the frame the screen changes, never every frame).
     */
    private void updateAudio() {
        State now = states.peek();
        State was = audioState;
        audioState = now;
        boolean inGame = now == State.PLAYING || now == State.MAP || now == State.DIALOGUE || now == State.REVEAL || now == State.MESSAGE || now == State.PAUSED || now == State.FADE || now == State.GAME_OVER;
        if (now == State.MENU) won = false;
        if (won) GameAudio.enterHomecoming();
        else if (now == State.SPLASH) { if (splash != null && splash.titleMusicNow()) GameAudio.enterTitle(); }          // silence while KAIRO shows, music with SUGILANON
        else if (now == State.INTRO) GameAudio.music(Track.TITLE);              // the opening story keeps the title music; it chooses its own air for each scene
        else if (inGame || (now == State.BOOK && bookFromPause)) GameAudio.enterArea(world.getLevelNumber());
        else GameAudio.enterTitle();
        GameAudio.duck(now == State.PAUSED ? 0.3 : now == State.MAP ? 0.6 : now == State.GAME_OVER ? 0.2 : (now == State.DIALOGUE || now == State.REVEAL) ? 0.55 : 1.0);
        if (inGame) GameAudio.setListener(world.getPlayer().getCenterX(), world.getPlayer().getCenterY());

        if (now == was) return;
        if (now == State.DIALOGUE && was != State.REVEAL) GameAudio.play(Cue.DIALOGUE_OPEN);
        else if (now == State.PAUSED) GameAudio.play(Cue.UI_CONFIRM);
        else if (was == State.PAUSED && now == State.PLAYING) GameAudio.play(Cue.UI_BACK);
        else if (now == State.GAME_OVER) GameAudio.play(Cue.PLAYER_DEFEAT);
        else if (was == State.GAME_OVER && now == State.PLAYING) GameAudio.play(Cue.RESPAWN);
        else if (now == State.FADE && fadingOut) GameAudio.play(Cue.LEVEL_COMPLETE);          // the hero steps into the portal
    }

    private void updateMenu() {
        int choice = navigate(mainMenu);
        if (choice == 0) { IntroScene.prepareAsync(); swap(State.CHARACTER); }              // NEW GAME: first choose the hero (the cartoons are prepared meanwhile)
        else if (choice == 1) loadSavedGame();
        else if (choice == 2) { bookIndex = 0; bookFromPause = false; swap(State.BOOK); }
        else if (choice == 3) { optionsMenu.setSelected(0); optionsControls = false; swap(State.OPTIONS); }
        else if (choice == 4) swap(State.CREDITS);
        else if (choice == 5) exitHandler.run();
    }

    /** LOAD GAME: continue from the last area that was saved, with the same hero and items. */
    private void loadSavedGame() {
        refreshSaveInfo();
        if (!canLoad) { wrongFlash = 30; GameAudio.play(Cue.UI_ERROR); return; }
        World w = new World(input);
        Gender g = SaveGame.load(w.getPlayer());
        if (g == null) { wrongFlash = 30; GameAudio.play(Cue.UI_ERROR); return; }
        GameSettings.setGender(g);
        world = w;
        world.loadLevel(SaveGame.savedArea());
        swap(State.PLAYING);
        showToast("GAME LOADED");
    }

    private void updateBook() {
        int n = Bestiary.total(), cols = MenuBook.getColumns();
        if (input.consume(KeyEvent.VK_LEFT) | input.consume(KeyEvent.VK_A)) { bookIndex = (bookIndex + n - 1) % n; GameAudio.play(Cue.BOOK_PAGE); }
        if (input.consume(KeyEvent.VK_RIGHT) | input.consume(KeyEvent.VK_D)) { bookIndex = (bookIndex + 1) % n; GameAudio.play(Cue.BOOK_PAGE); }
        if (input.consume(KeyEvent.VK_UP) | input.consume(KeyEvent.VK_W)) { bookIndex = (bookIndex - cols + n) % n; GameAudio.play(Cue.BOOK_PAGE); }
        if (input.consume(KeyEvent.VK_DOWN) | input.consume(KeyEvent.VK_S)) { bookIndex = (bookIndex + cols) % n; GameAudio.play(Cue.BOOK_PAGE); }
        if (input.consume(KeyEvent.VK_ESCAPE) | input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) {
            GameAudio.play(Cue.UI_BACK);
            if (bookFromPause) pop(); else swap(State.MENU);
        }
    }

    private void updateOptions() {
        if (optionsControls) {
            if (input.consume(KeyEvent.VK_ESCAPE) | input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) { optionsControls = false; GameAudio.play(Cue.UI_BACK); }
            return;
        }
        if (input.consume(KeyEvent.VK_ESCAPE)) { swap(State.MENU); return; }
        int sel = optionsMenu.getSelected();
        int step = (input.consume(KeyEvent.VK_RIGHT) | input.consume(KeyEvent.VK_D) ? 1 : 0) - (input.consume(KeyEvent.VK_LEFT) | input.consume(KeyEvent.VK_A) ? 1 : 0);
        if (step != 0) {                                                           // left / right changes the chosen option
            if (sel == 0) GameSettings.setSoundOn(step > 0);
            else if (sel == 1) GameSettings.setMusicVolume(Math.round((GameSettings.getMusicVolume() + step * 0.1) * 20) / 20.0);
            else if (sel == 2) GameSettings.setSfxVolume(Math.round((GameSettings.getSfxVolume() + step * 0.1) * 20) / 20.0);
            else if (sel == 3) GameSettings.setShakeOn(step > 0);
            else if (sel == 4) GameSettings.setLightingOn(step > 0);
            GameAudio.play(Cue.UI_MOVE);
        }
        int choice = navigate(optionsMenu);
        if (choice == 0) GameSettings.setSoundOn(!GameSettings.isSoundOn());
        else if (choice == 3) GameSettings.setShakeOn(!GameSettings.isShakeOn());
        else if (choice == 4) GameSettings.setLightingOn(!GameSettings.isLightingOn());
        else if (choice == 5) optionsControls = true;
        else if (choice == 6) swap(State.MENU);
        GameAudio.applyVolumes();
    }

    private void updateCharacter() {
        if (input.consume(KeyEvent.VK_LEFT) | input.consume(KeyEvent.VK_A)) {
            GameSettings.setGender(Gender.BOY);
            GameAudio.play(Cue.UI_MOVE);
        }
        if (input.consume(KeyEvent.VK_RIGHT) | input.consume(KeyEvent.VK_D)) {
            GameSettings.setGender(Gender.GIRL);
            GameAudio.play(Cue.UI_MOVE);
        }
        if (input.consume(KeyEvent.VK_ESCAPE)) { swap(State.MENU); return; }
        if (input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) {
            GameAudio.play(Cue.UI_CONFIRM);
            intro = new IntroScene();                            // hero chosen: the comic introduction plays before Level 0
            swap(State.INTRO);
        }
    }

    private void updatePaused() {
        if (showControls) {
            if (input.consume(KeyEvent.VK_ESCAPE) | input.consume(KeyEvent.VK_ENTER) | input.consume(KeyEvent.VK_SPACE)) {
                showControls = false;
            }
            return;
        }
        if (input.consume(KeyEvent.VK_ESCAPE)) { pop(); return; }
        int choice = navigate(pauseMenu);
        if (choice == 0) {
            pop();
        } else if (choice == 1) {
            showControls = true;
        } else if (choice == 2) {
            bookIndex = 0;
            bookFromPause = true;
            push(State.BOOK);
        } else if (choice == 3) {
            boolean ok = SaveGame.save(world.getLevelNumber(), GameSettings.getGender(), world.getPlayer());
            GameAudio.play(ok ? Cue.CHECKPOINT : Cue.UI_ERROR);
            showToast(ok ? "GAME SAVED - YOU WILL RESTART THIS AREA" : "COULD NOT SAVE THE GAME");
        } else if (choice == 4) {
            world.loadLevel(world.getLevelNumber());
            pop();
        } else if (choice == 5) {
            world = new World(input);
            goTo(State.MENU);
        }
    }

    private void updatePlaying() {
        world.update();
        boolean talk = input.consume(KeyEvent.VK_E);
        boolean esc = input.consume(KeyEvent.VK_ESCAPE);
        boolean openMap = input.consume(KeyEvent.VK_M);
        if (!world.getPlayer().isAlive()) {
            swap(State.GAME_OVER);
        } else if (world.isLevelComplete()) {
            fadingOut = true;
            fade = 0;
            swap(State.FADE);
        } else if (openMap) {
            GameAudio.play(Cue.BOOK_PAGE);
            push(State.MAP);                                                       // the map: the game waits while Bokbok reads it
        } else if (esc) {
            pauseMenu.setSelected(0);
            showControls = false;
            push(State.PAUSED);
        } else if (world.hasBossTalk()) {                                              // the boss and the hero speak (encounter, half health, defeat)
            story = StoryScripts.bossTalk(world.pollBossTalk(), world.getLevelNumber());
            push(State.DIALOGUE);
        } else if (talk && world.isNearDwende()) {
            boolean firstTime = world.getPlayer().getStats().get(StatType.TALK) == 0;
            world.getPlayer().getStats().add(StatType.TALK);
            story = StoryScripts.dwendeTalk(world, firstTime);                      // a real conversation, not a message box
            push(State.DIALOGUE);
        }
    }

    private void updateDialogue() {
        if (reveal != null) { push(State.REVEAL); return; }                      // a great gift interrupts the talk
        if (story == null || story.update(input)) {                              // true = the scene has faded away
            story = null;
            pop();
        }
    }

    private void updateFade() {
        if (fadingOut) {
            fade++;
            if (fade >= FADE_FRAMES) {
                if (world.getLevelNumber() >= LevelData.FINAL_LEVEL) {
                    fade = 0;
                    swap(State.VICTORY);
                    won = true; endingAge = 0;                                                            // the ending: homecoming sound, then homecoming music
                    GameAudio.play(Cue.HOMECOMING);
                    story = StoryScripts.epilogue();                                       // Lola says goodbye before the victory box
                    push(State.DIALOGUE);
                } else {
                    world.loadLevel(world.getLevelNumber() + 1);
                    fadingOut = false;
                    int lv = world.getLevelNumber();
                    if (seenIntros.add(lv)) pendingIntro = StoryScripts.areaIntro(lv);       // Set.add is false if the story was already told
                    SaveGame.save(world.getLevelNumber(), GameSettings.getGender(), world.getPlayer());     // autosave at the start of every new area
                    showToast("AUTOSAVED");
                    GameAudio.play(Cue.CHECKPOINT);
                }
            }
        } else {
            fade--;
            if (fade <= 0) {
                fade = 0;
                swap(State.PLAYING);
                if (pendingIntro != null) { story = pendingIntro; pendingIntro = null; push(State.DIALOGUE); }     // Lola tells the story of the new area
            }
        }
    }

    // ------------------------------------------------------------ render
    public void render() {
        int back = 1 - front;
        Graphics2D g = buffers[back].createGraphics();
        g.scale(PX, PX);                                         // everything below is drawn in game units
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(font);
        State s = states.peek();
        Pointer.begin();
        if (s != State.GAME_OVER) overStart = -1;
        boolean inWorld = !(s == State.SPLASH || s == State.MENU || s == State.OPTIONS || s == State.CREDITS || s == State.CHARACTER || s == State.INTRO || s == State.VICTORY || (s == State.BOOK && !bookFromPause));
        UiKit.setDread(inWorld ? world.getLevelNumber() / (double) Math.max(1, sugilanon.world.LevelData.FINAL_LEVEL) : 1.0);     // bright at first, darker and scarier with every level
        if (s == State.SPLASH) { if (splash != null) splash.draw(g); }
        else if (s == State.MENU) MenuScreens.drawMain(g, mainMenu, tick, canLoad, saveInfo, Bestiary.count(), Bestiary.total());
        else if (s == State.BOOK) MenuBook.draw(g, bookIndex, tick, i -> { if (bookIndex != i) { bookIndex = i; GameAudio.play(Cue.BOOK_PAGE); } });
        else if (s == State.OPTIONS) MenuScreens.drawOptions(g, optionsMenu, tick, optionsControls);
        else if (s == State.CREDITS) MenuScreens.drawCredits(g, creditsMenu, tick);
        else if (s == State.CHARACTER) MenuScreens.drawCharacter(g, tick);
        else if (s == State.INTRO) { if (intro != null) intro.draw(g); }
        else if (s == State.VICTORY && TitleArt.get() != null) {            // the ending picture: the village, Lola, and the way back to the title
            TitleArt.get().drawEnding(g, tick, endingAge, TitleArt.get().endingCaption());
            if (endingAge < 45) { g.setColor(new Color(0, 0, 0, 255 - 255 * endingAge / 45)); g.fillRect(0, 0, VIEW_W, VIEW_H); }
        }
        else {
            world.draw(g);
            if (s != State.DIALOGUE && s != State.REVEAL) drawHud(g);
            if (s == State.REVEAL && reveal != null) reveal.draw(g, tick);
            if (s == State.DIALOGUE && story != null) story.draw(g, tick);
            if (s == State.MESSAGE) drawBox(g, message);
            if (s == State.MAP) MapScreen.draw(g, world, tick);
            if (s == State.PAUSED) MenuScreens.drawPause(g, pauseMenu, showControls, tick, world);
            if (s == State.GAME_OVER) drawGameOver(g);
            if (s == State.VICTORY) drawBox(g, hero("THE KAPRE IS DEFEATED!\n\nBokbok survived the night and now\nbelieves in the creatures of Sugilanon.\n\nPress ENTER to return to the main menu"));   // (only if the ending picture is missing)
            if (giftAge >= 0 && s != State.FADE && s != State.REVEAL && s != State.GAME_OVER) GiftCard.draw(g, giftName, giftDesc, giftAge, tick);
            if (toastTimer > 0 && s != State.FADE && s != State.REVEAL) drawToast(g);
            if (s == State.FADE) {
                g.setColor(new Color(0, 0, 0, Math.max(0, Math.min(255, 255 * fade / FADE_FRAMES))));
                g.fillRect(0, 0, VIEW_W, VIEW_H);
            }
        }
        if (s == State.SPLASH || s == State.INTRO || s == State.REVEAL || s == State.MESSAGE || s == State.VICTORY || s == State.MAP || (s == State.DIALOGUE && story != null && !story.getSession().isChoice())) Pointer.anywhere(KeyEvent.VK_ENTER);
        Pointer.end();
        g.dispose();
        front = back;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        BufferedImage img = buffers[front];
        boolean sameSize = getWidth() == img.getWidth() && getHeight() == img.getHeight();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                sameSize ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(img, 0, 0, getWidth(), getHeight(), null);
        Toolkit.getDefaultToolkit().sync();     // smoother animation on Linux
    }

    /** A short message in a framed box at the top of the screen (saved, new page ...). */
    private void drawToast(Graphics2D g) {
        double a = Math.min(1.0, Math.min(toastTimer / 30.0, (200 - toastTimer) / 14.0));
        double ps = 0.8, tw = MenuFont.width(toast, ps, 1.4), w = tw + 28, h = 12, x = (VIEW_W - w) / 2.0, y = 4 - (1 - a) * 12;
        java.awt.Composite keep = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, a))));
        g.setColor(new Color(0, 0, 0, 100)); g.fill(new java.awt.geom.Rectangle2D.Double(x + 0.6, y + 1.0, w, h));
        for (double k = 0; k < h; k += 0.5) { g.setColor(new Color(16 + (int) (8 * k / h), 10, 14, 228)); g.fill(new java.awt.geom.Rectangle2D.Double(x, y + k, w, 0.55)); }
        g.setColor(new Color(8, 5, 6)); g.fill(new java.awt.geom.Rectangle2D.Double(x - 0.7, y - 0.7, w + 1.4, 0.7)); g.fill(new java.awt.geom.Rectangle2D.Double(x - 0.7, y + h, w + 1.4, 0.7));
        g.setColor(new Color(255, 232, 160)); g.fill(new java.awt.geom.Rectangle2D.Double(x, y, w, 0.6));
        g.setColor(new Color(150, 106, 52)); g.fill(new java.awt.geom.Rectangle2D.Double(x, y + h - 0.6, w, 0.6));
        for (int side = 0; side < 2; side++) {
            double dx = side == 0 ? x + 6 : x + w - 6;
            java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(dx, y + 3.2); d.lineTo(dx + 2.4, y + 6); d.lineTo(dx, y + 8.8); d.lineTo(dx - 2.4, y + 6); d.closePath();
            g.setColor(new Color(236, 186, 92)); g.fill(d);
        }
        g.setComposite(keep);
        MenuFont.draw(g, toast, (VIEW_W - tw) / 2.0 + 0.5, y + 3.4 + 0.5, ps, new Color(0, 0, 0, (int) (200 * a)), 1.4);
        MenuFont.draw(g, toast, (VIEW_W - tw) / 2.0, y + 3.4, ps, new Color(255, 214, 120, (int) (255 * a)), 1.4);
    }

    // ------------------------------------------------------------ text helpers
    private void text(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(Color.BLACK);
        g.drawString(s, x + 1, y + 1);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    private void centered(Graphics2D g, String s, int y, Color c) {
        int w = g.getFontMetrics().stringWidth(s);
        text(g, s, (VIEW_W - w) / 2, y, c);
    }

    /** Word-wraps text (also honours '\n'). Returns the next free y. */
    private int wrapped(Graphics2D g, String s, int x, int y, int maxW, Color c) {
        FontMetrics fm = g.getFontMetrics();
        for (String para : s.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(test) > maxW && line.length() > 0) {
                    text(g, line.toString(), x, y, c);
                    y += 10;
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(test);
                }
            }
            text(g, line.toString(), x, y, c);
            y += 10;
        }
        return y;
    }

    private void drawBox(Graphics2D g, String s) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, VIEW_W, VIEW_H);
        MenuStyle.plate(g, 20, 24, VIEW_W - 40, VIEW_H - 48, "message-box", false, tick, true);
        for (double k = 0; k < VIEW_H - 54; k += 1) { g.setColor(new Color(8, 5, 8, 110)); g.fill(new java.awt.geom.Rectangle2D.Double(23, 27 + k, VIEW_W - 46, 1.05)); }
        wrapped(g, s, 32, 42, VIEW_W - 64, new Color(238, 228, 204));
    }

    /** The screen of defeat: the edges bleed, a skull looks out of a carved frame and the way on is written below it. */
    private void drawGameOver(Graphics2D g) {
        if (overStart < 0) overStart = tick;
        GameOverScreen.draw(g, tick - overStart, tick, GameSettings.getGender(), world.getLevelNumber(), world.getLevel().getName(), world.getPlayer().getLevel());
    }

    /** Story texts say "Bokbok"; swap in the name of the hero that was chosen. */
    private static String hero(String s) { return s.replace("Bokbok", GameSettings.getGender().getLabel()); }

    // ------------------------------------------------------------ in-game HUD
    private void drawHud(Graphics2D g) {
        hud.draw(g, world, states.peek() == State.PLAYING, tick);

        if (world.getBanner() > 0 && states.peek() != State.FADE && states.peek() != State.PAUSED)
            AreaBanner.draw(g, world.getLevelNumber(), world.getLevel().getName(), World.BANNER_FRAMES - world.getBanner());
    }


    // ------------------------------------------------------------ keys
    // ------------------------------------------------------------ the mouse (game units: the picture is stretched over the whole panel)
    private double unitX(java.awt.event.MouseEvent e) { return e.getX() * (double) VIEW_W / Math.max(1, getWidth()); }
    private double unitY(java.awt.event.MouseEvent e) { return e.getY() * (double) VIEW_H / Math.max(1, getHeight()); }
    @Override public void mouseMoved(java.awt.event.MouseEvent e) { Pointer.moved(unitX(e), unitY(e)); }
    @Override public void mouseDragged(java.awt.event.MouseEvent e) { Pointer.dragged(unitX(e), unitY(e)); }
    @Override public void mousePressed(java.awt.event.MouseEvent e) { requestFocusInWindow(); Pointer.clicked(unitX(e), unitY(e), e.getButton()); }
    @Override public void mouseReleased(java.awt.event.MouseEvent e) { Pointer.released(); }
    @Override public void mouseClicked(java.awt.event.MouseEvent e) { }
    @Override public void mouseEntered(java.awt.event.MouseEvent e) { }
    @Override public void mouseExited(java.awt.event.MouseEvent e) { Pointer.moved(-10, -10); }

    @Override public void keyPressed(KeyEvent e) { input.press(e.getKeyCode()); }
    @Override public void keyReleased(KeyEvent e) { input.release(e.getKeyCode()); }
    @Override public void keyTyped(KeyEvent e) { }
}
