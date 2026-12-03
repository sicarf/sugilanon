package sugilanon.menu;

/** The list of choices of a menu and which one is selected. (How it looks is decided by MenuScreens.) */
public class Menu {
    private final String[] items;
    private int selected;

    public Menu(String... items) { this.items = items.clone(); }

    public void up() { selected = (selected + items.length - 1) % items.length; }
    public void down() { selected = (selected + 1) % items.length; }
    public int size() { return items.length; }
    public String getItem(int i) { return items[i]; }
    public int getSelected() { return selected; }
    public void setSelected(int i) { selected = Math.max(0, Math.min(i, items.length - 1)); }
    public void setItem(int i, String text) { if (i >= 0 && i < items.length) items[i] = text; }
}
