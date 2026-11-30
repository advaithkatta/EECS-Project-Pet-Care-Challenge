package game;

import entities.Pet;

/** A guest's visit: their pet, the full price they'll pay, and how long until they pick it up. */
public class Customer {
    public final Pet pet;
    public final int payment;
    public final double totalTime;
    public double timeLeft;

    public Customer(Pet pet, int payment, double totalTime) {
        this.pet = pet; this.payment = payment; this.totalTime = totalTime; this.timeLeft = totalTime;
    }
}
