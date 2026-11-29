package game;

import entities.Pet;

public class Customer {
    public final Pet pet;
    public final int payment;
    public final double totalTime;
    public double timeLeft;

    public Customer(Pet pet, int payment, double totalTime) {
        this.pet = pet; this.payment = payment; this.totalTime = totalTime; this.timeLeft = totalTime;
    }
}
