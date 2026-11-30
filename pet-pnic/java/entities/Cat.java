package entities;

import enums.PetType;
import java.util.Random;

/** Hates baths, and refuses the toy about a third of the time. */
public class Cat extends Pet {
    public Cat(String name, double x, double y, Random rng) { super(name, PetType.CAT, 28, x, y, rng); }
    public double hungerDecay() { return 1.5; }
    public double happinessDecay() { return 1.0; }
    public double wanderSpeed() { return 45; }
    public double boredSpeed() { return 30; }
    public boolean followsPlayerWhenHungry() { return false; }
    @Override public void bathe() {
        cleanliness = Math.min(100, cleanliness + 60);
        happiness = Math.max(0, happiness - 25);
        health = Math.max(0, health - 5);
    }
    @Override public void groom() {
        cleanliness = Math.min(100, cleanliness + 12);
        happiness = Math.min(100, happiness + 28);
    }
    public boolean play(Random rng) {
        if (rng.nextDouble() < 0.35) return false;
        happiness = Math.min(100, happiness + 50);
        return true;
    }
}
