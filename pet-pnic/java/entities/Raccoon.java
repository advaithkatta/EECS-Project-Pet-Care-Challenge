package entities;

import enums.PetType;
import java.util.Random;

/** Steals fun from the nearest pet every few seconds. */
public class Raccoon extends Pet {
    public Raccoon(String name, double x, double y, Random rng) {
        super(name, PetType.RACCOON, 32, x, y, rng);
        specialTimer = 2 + rng.nextDouble() * 2;
    }

    public double stealFunFrom(Pet target) {
        double stolen = Math.min(18, target.happiness);
        target.happiness -= stolen;
        happiness = Math.min(100, happiness + stolen);
        return stolen;
    }

    @Override public void bathe() {
        cleanliness = Math.min(100, cleanliness + 40);
        happiness = Math.max(0, happiness - 12);
    }
    @Override public void groom() {
        cleanliness = Math.min(100, cleanliness + 15);
        happiness = Math.min(100, happiness + 25);
    }

    public double hungerDecay() { return 1.4; }
    public double happinessDecay() { return 1.3; }
    public double wanderSpeed() { return 58; }
    public double boredSpeed() { return 80; }
    public boolean followsPlayerWhenHungry() { return false; }
    public boolean play(Random rng) { happiness = Math.min(100, happiness + 38); return true; }
}
