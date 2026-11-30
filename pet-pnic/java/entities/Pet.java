package entities;

import ai.PetState;
import enums.PetType;
import java.util.Random;

/**
 * A guest's pet. Its four care stats (hunger, happiness, cleanliness, health) run from 0 to 100,
 * where 100 is best, and drop over time. Each animal subclass sets its own decay rates, speeds,
 * and reactions to baths, grooming and play.
 */
public abstract class Pet extends Entity {
    public final String name;
    public final PetType type;
    public double hunger, happiness, cleanliness, health;   // 100 is best
    public PetState state = PetState.IDLE;
    public double targetX, targetY, retargetTimer;
    public double specialTimer;

    protected Pet(String name, PetType type, double size, double x, double y, Random rng) {
        super(x, y, size, size);
        this.name = name;
        this.type = type;
        this.hunger = 55 + rng.nextDouble() * 25;
        this.happiness = 55 + rng.nextDouble() * 25;
        this.cleanliness = 65 + rng.nextDouble() * 25;
        this.health = 80 + rng.nextDouble() * 20;
        this.targetX = x; this.targetY = y;
    }

    public abstract double hungerDecay();
    public abstract double happinessDecay();
    public abstract double wanderSpeed();
    public abstract double boredSpeed();
    public abstract boolean followsPlayerWhenHungry();
    /** Returns false if the pet refuses to play. */
    public abstract boolean play(Random rng);

    public void feed() { hunger = Math.min(100, hunger + 45); }
    public void bathe() {
        cleanliness = Math.min(100, cleanliness + 55);
        happiness = Math.min(100, happiness + 12);
    }

    public void groom() {
        cleanliness = Math.min(100, cleanliness + 18);
        happiness = Math.min(100, happiness + 30);
    }
    public void brush() {
        cleanliness = Math.min(100, cleanliness + 18);
        happiness = Math.min(100, happiness + 30);
    }
    public void medicate() { health = Math.min(100, health + 50); }
    public double mood() { return (hunger + happiness + cleanliness + health) / 4; }

    /**
     * Returns the name, shortened with a "." if it is longer than maxLength, so long names
     * like "Marshmallow" fit on the pet's name tag.
     */
    public String shortName(int maxLength) {
        if (name.length() <= maxLength) return name;
        return name.substring(0, maxLength - 1) + ".";
    }
}
