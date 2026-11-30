package entities;

import enums.PetType;
import java.util.Random;

/** Gets bored fast and runs around; loves baths. Follows you when hungry. */
public class Dog extends Pet {
    public Dog(String name, double x, double y, Random rng) { super(name, PetType.DOG, 34, x, y, rng); }
    public double hungerDecay() { return 1.3; }
    public double happinessDecay() { return 1.9; }
    public double wanderSpeed() { return 70; }
    public double boredSpeed() { return 170; }
    public boolean followsPlayerWhenHungry() { return true; }
    @Override public void bathe() { cleanliness = Math.min(100, cleanliness + 70); happiness = Math.min(100, happiness + 18); }
    @Override public void groom() { cleanliness = Math.min(100, cleanliness + 24); happiness = Math.min(100, happiness + 42); }
    public boolean play(Random rng) { happiness = Math.min(100, happiness + 45); return true; }
}
