package AAAAAAAAAA___________;

public class Ovho {

    private final String name = "Ovho";
    private int maxHealth;
    private int health;
    private int attack;
    private int defense;
    private String description;
    private final String asciiArt =
            "                                 O\n" +
            "\n" +
            "               __________\n" +
            "              /     ___    \\   \\\n" +
            "             /    /      \\     \\   \\\n" +
            "            |     |       |      |   | \n" +
            "            \\     \\ ___/     /   / \n" +
            "             \\_________/__/\n";

    public Ovho() {
        this.maxHealth = 80;
        this.health = 80;
        this.attack = 10;
        this.defense = 2;
        this.description = "Personagem Ovho: curioso e veloz.";
    }

    public Ovho(int maxHealth, int attack, int defense, String description) {
        this.maxHealth = Math.max(1, maxHealth);
        this.health = this.maxHealth;
        this.attack = Math.max(0, attack);
        this.defense = Math.max(0, defense);
        this.description = description == null ? "" : description;
    }

    public String getName() { return name; }
    public int getMaxHealth() { return maxHealth; }
    public int getHealth() { return health; }
    public void setHealth(int health) { this.health = Math.min(maxHealth, Math.max(0, health)); }
    public int getAttack() { return attack; }
    public void setAttack(int attack) { this.attack = Math.max(0, attack); }
    public int getDefense() { return defense; }
    public void setDefense(int defense) { this.defense = Math.max(0, defense); }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }
    public String getAsciiArt() { return asciiArt; }
    public boolean isAlive() { return health > 0; }

    public int takeDamage(int rawDamage) {
        int damage = Math.max(0, rawDamage - defense);
        setHealth(this.health - damage);
        return damage;
    }

    @Override
    public String toString() {
        return name + " [" + health + "/" + maxHealth + "] ATK:" + attack + " DEF:" + defense + "\n" +
                description + "\n" + asciiArt;
    }
}