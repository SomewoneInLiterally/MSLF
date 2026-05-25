package AAAAAAAAAA___________;
public class Fred {

    private final String name = "Fred";
    private int maxHealth;
    private int health;
    private int attack;
    private int defense;
    private String description;
    private final String asciiArt =
            "                                                             `_/\\\\_`\n" +
            "\n" +
            "\n" +
            "                                                                      _\n" +
            "                                                 ___ _          _|-*      ___ _\n" +
            "                                                 |___|_\\\\       / | \\\\       |___|_\\\\\n" +
            "                                                                /  |  \\\\\n" +
            "                                                               /    \\\\  \\\\\n" +
            "                                                         ___/      \\\\_\\\\__\n" +
            "                                                        /___________\\\\_\\\\\n";

    public Fred() {
        this.maxHealth = 100;
        this.health = 100;
        this.attack = 12;
        this.defense = 4;
        this.description = "Personagem Fred: resistente e valente.";
    }

    public Fred(int maxHealth, int attack, int defense, String description) {
        this.maxHealth = Math.max(1, maxHealth);
        this.health = this.maxHealth;
        this.attack = Math.max(0, attack);
        this.defense = Math.max(0, defense);
        this.description = description == null ? "" : description;
    }

    public String getName() {
        return name;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        this.health = Math.min(maxHealth, Math.max(0, health));
    }

    public int getAttack() {
        return attack;
    }

    public void setAttack(int attack) {
        this.attack = Math.max(0, attack);
    }

    public int getDefense() {
        return defense;
    }

    public void setDefense(int defense) {
        this.defense = Math.max(0, defense);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public String getAsciiArt() {
        return asciiArt;
    }

    public boolean isAlive() {
        return health > 0;
    }

    /**
     * Fred recebe dano; a defesa reduz o dano recebido.
     * Retorna o dano efetivo aplicado.
     */
    public int takeDamage(int rawDamage) {
        int damage = Math.max(0, rawDamage - defense);
        setHealth(this.health - damage);
        return damage;
    }

    /**
     * Fred ataca outro Fred-like target; retorna o dano infligido.
     */
    public int attack(Fred target) {
        if (target == null || !this.isAlive()) return 0;
        int dealt = target.takeDamage(this.attack);
        return dealt;
    }

    @Override
    public String toString() {
        return name + " [" + health + "/" + maxHealth + "] ATK:" + attack + " DEF:" + defense + "\n" +
                description + "\n" + asciiArt;
    }
}
