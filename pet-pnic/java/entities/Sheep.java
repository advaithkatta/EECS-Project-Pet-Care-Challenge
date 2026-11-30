package entities;

import enums.PetType;
import java.util.Random;

/** Drops wool on the floor every so often. Loves grooming. */
public class Sheep extends Pet {
    public Sheep(String name, double x, double y, Random rng) {
        super(name, PetType.SHEEP, 34, x, y, rng);
        specialTimer = 5 + rng.nextDouble() * 4;
    }

    public boolean tickWoolTimer(double dt, Random rng) {
        specialTimer -= dt;
        if (specialTimer > 0) return false;
        specialTimer = 13 + rng.nextDouble() * 7;
        return true;
    }

    @Override public void bathe() {
        cleanliness = Math.min(100, cleanliness + 65);
        happiness = Math.max(0, happiness - 10);
    }
    @Override public void groom() {
        cleanliness = Math.min(100, cleanliness + 18);
        happiness = Math.min(100, happiness + 50);
    }

    public double hungerDecay() { return 1.1; }
    public double happinessDecay() { return 1.2; }
    public double wanderSpeed() { return 42; }
    public double boredSpeed() { return 58; }
    public boolean followsPlayerWhenHungry() { return true; }
    public boolean play(Random rng) { happiness = Math.min(100, happiness + 35); return true; }
}
