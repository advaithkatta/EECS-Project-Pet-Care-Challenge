package objects;

import entities.Entity;

/** An egg on the floor. Hatches when hatchTimer reaches 0. */
public class ChickenEgg extends Entity {
    public double hatchTimer;

    public ChickenEgg(double x, double y, double hatchTimer) {
        super(x, y, 20, 24);
        this.hatchTimer = hatchTimer;
    }
}
