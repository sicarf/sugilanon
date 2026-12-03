package sugilanon.enemy;

/** FACTORY: turns a map letter into the right Enemy subclass. Returns an Enemy (polymorphism). */
public final class EnemyFactory {
    private EnemyFactory() { }

    public static Enemy create(char c, double x, double y) {
        switch (c) {
            case 'A': return new Aswang(x, y);
            case 'G': return new Ghost(x, y);
            case 'X': return new Tiktik(x, y);
            case 'B': return new BaboyRamo(x, y);
            case 'T': return new Tikbalang(x, y);
            case 'Y': return new TikbalangBoss(x, y);
            case 'M': return new Manananggal(x, y);
            case 'K': return new Kapre(x, y);
            case 'S': return new TrainingDummy(x, y);
            default:  return null;
        }
    }
}
