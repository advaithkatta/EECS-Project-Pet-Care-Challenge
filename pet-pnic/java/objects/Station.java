package objects;

import entities.Entity;

/** A fixed piece of furniture. Most are solid; some give the player an item. */
public class Station {
    public enum Kind { FOOD, TOY, BATH, BRUSH, MEDICINE, TRASH, ENTRANCE, SHELF, DISPLAY, MULETA }
    public final Kind kind;
    public final double x, y, w, h;

    public Station(Kind kind, double x, double y, double w, double h) {
        this.kind = kind; this.x = x; this.y = y; this.w = w; this.h = h;
    }
    public boolean isSolid() { return kind != Kind.ENTRANCE; }
    public boolean isInteractable() {
        return kind != Kind.ENTRANCE && kind != Kind.SHELF && kind != Kind.DISPLAY;
    }
    public boolean overlaps(Entity e) {
        return e.x < x + w && e.x + e.w > x && e.y < y + h && e.y + e.h > y;
    }
    public double distanceTo(Entity e) {
        double nx = Math.max(x, Math.min(x + w, e.cx()));
        double ny = Math.max(y, Math.min(y + h, e.cy()));
        return Math.hypot(e.cx() - nx, e.cy() - ny);
    }
}
