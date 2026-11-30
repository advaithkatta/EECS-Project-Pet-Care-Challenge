package entities;

/** A bull that wanders in from shift 4 and charges at pets. */
public class Bull extends Entity {
    public boolean lured;
    public boolean escaped;

    public Bull(double x, double y) {
        super(x, y, 42, 42);
    }

    public void chargeToward(double tx, double ty, double speed, double dt) {
        double dx = tx - cx();
        double dy = ty - cy();
        double dist = Math.hypot(dx, dy);
        if (dist < 1) return;
        double step = Math.min(speed * dt, dist);
        x += (dx / dist) * step;
        y += (dy / dist) * step;
        clampToRoom();
    }
}
