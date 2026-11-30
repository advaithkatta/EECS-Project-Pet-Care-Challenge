package entities;

/** Anything with a position and size in the room. ROOM_TOP is where the floor starts, below the top bar. */
public abstract class Entity {
    public static final double ROOM_W = 900, ROOM_H = 600, ROOM_TOP = 70;
    public double x, y;
    public final double w, h;

    protected Entity(double x, double y, double w, double h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
    }
    public double cx() { return x + w / 2; }
    public double cy() { return y + h / 2; }
    public double distanceTo(Entity o) { return Math.hypot(cx() - o.cx(), cy() - o.cy()); }
    public boolean overlaps(Entity o) {
        return x < o.x + o.w && x + w > o.x && y < o.y + o.h && y + h > o.y;
    }
    public void clampToRoom() {
        x = Math.max(0, Math.min(ROOM_W - w, x));
        y = Math.max(ROOM_TOP, Math.min(ROOM_H - h, y));
    }
}
