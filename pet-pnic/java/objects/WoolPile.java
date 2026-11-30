package objects;

import entities.Entity;

/** Wool a sheep dropped. Costs $1 per second until it goes in the bin. */
public class WoolPile extends Entity {
    public WoolPile(double x, double y) { super(x, y, 24, 18); }
}
