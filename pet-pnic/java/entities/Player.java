package entities;

import enums.ItemType;

/** The shop worker you control. Can carry one item at a time. */
public class Player extends Entity {
    public static final double SPEED = 300;
    public ItemType carrying = ItemType.NONE;
    public Player() { super(430, 300, 30, 30); }
}
