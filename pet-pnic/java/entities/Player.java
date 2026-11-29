package entities;

import enums.ItemType;

public class Player extends Entity {
    public static final double SPEED = 300;
    public ItemType carrying = ItemType.NONE;
    public Player() { super(430, 300, 30, 30); }
}
