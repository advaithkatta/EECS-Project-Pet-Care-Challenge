package entities;

import enums.PetType;
import java.util.Random;

/** Lays eggs that cost $25 if stepped on, or hatch into a new guest. */
public class Chicken extends Pet {
    public Chicken(String name, double x, double y, Random rng) {
        super(name, PetType.CHICKEN, 28, x, y, rng);
        specialTimer = 12 + rng.nextDouble() * 7;
    }

    public boolean tickEggTimer(double dt, Random rng) {
        specialTimer -= dt;
        if (specialTimer > 0) return false;
        specialTimer = 20 + rng.nextDouble() * 8;
        return true;
    }

    @Override public void bathe() {
        cleanliness = Math.min(100, cleanliness + 35);
        happiness = Math.max(0, happiness - 20);
    }
    @Override public void groom() {
        cleanliness = Math.min(100, cleanliness + 12);
        happiness = Math.min(100, happiness + 18);
    }

    public double hungerDecay() { return 1.7; }
    public double happinessDecay() { return 1.1; }
    public double wanderSpeed() { return 62; }
    public double boredSpeed() { return 72; }
    public boolean followsPlayerWhenHungry() { return true; }
    public boolean play(Random rng) { happiness = Math.min(100, happiness + 40); return true; }
}
