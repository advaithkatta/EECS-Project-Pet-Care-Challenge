package ai;

import entities.Entity;
import entities.Pet;
import entities.Player;
import java.util.Random;

/** Finite state machine: urgent states win over idle behavior. */
public class PetAI {
    private final Random rng = new Random();

    public void update(Pet p, Player player, double dt) {
        p.hunger = Math.max(0, p.hunger - p.hungerDecay() * dt);
        p.happiness = Math.max(0, p.happiness - p.happinessDecay() * dt);
        p.cleanliness = Math.max(0, p.cleanliness - 0.22 * dt);
        p.health = Math.max(0, p.health - 0.12 * dt);
        p.state = decide(p);

        switch (p.state) {
            case HUNGRY -> {
                if (p.followsPlayerWhenHungry()) {
                    if (p.distanceTo(player) > 70) moveToward(p, player.cx(), player.cy(), 110, dt);
                } else {
                    wander(p, p.wanderSpeed() * 1.5, dt);
                }
            }
            case BORED -> wander(p, p.boredSpeed(), dt);
            default -> wander(p, p.wanderSpeed(), dt);
        }
    }

    // Picks the pet's mood. Hunger is checked first (most urgent)
    private PetState decide(Pet p) {
        if (p.hunger < 30) {
            return PetState.HUNGRY;
        } else if (p.happiness < 25) {
            return PetState.BORED;
        } else {
            return PetState.IDLE;
        }
    }

    private void wander(Pet p, double speed, double dt) {
        p.retargetTimer -= dt;
        if (p.retargetTimer <= 0 || Math.hypot(p.targetX - p.cx(), p.targetY - p.cy()) < 5) {
            p.targetX = rng.nextDouble() * Entity.ROOM_W;
            p.targetY = Entity.ROOM_TOP + rng.nextDouble() * (Entity.ROOM_H - Entity.ROOM_TOP);
            p.retargetTimer = 1 + rng.nextDouble() * 3;
        }
        moveToward(p, p.targetX, p.targetY, speed, dt);
    }

    private void moveToward(Pet p, double tx, double ty, double speed, double dt) {
        double dx = tx - p.cx(), dy = ty - p.cy();
        double d = Math.hypot(dx, dy);
        if (d < 4) return;
        double step = Math.min(speed * dt, d);
        p.x += dx / d * step;
        p.y += dy / d * step;
        p.clampToRoom();
    }
}
