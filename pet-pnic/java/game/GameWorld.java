package game;

import ai.PetAI;
import entities.*;
import enums.GameStatus;
import enums.ItemType;
import enums.PetType;
import events.EventType;
import events.GameEvent;
import objects.Station;
import objects.ChickenEgg;
import objects.WoolPile;
import java.util.*;

/**
 * The whole game simulation: the player, the pets, the stations, money and the shift clock.
 * It has no JavaFX code, so it can be run and tested without opening a window.
 * Main calls update() every frame, and calls interact(), drop(), start() and buyShopItem()
 * when the player presses keys.
 */
public class GameWorld {
    // ----- Game balance constants -----
    public static final double SHIFT_SECONDS = 90, INTERACT_RANGE = 60;
    public static final int TARGET_MONEY = 100, MAX_PETS = 4;
    public static final int EXTRA_TIME_COST = 60, PREMIUM_SUPPLIES_COST = 90, SAFETY_NET_COST = 75;
    private static final String[] NAMES = {
        "Biscuit", "Mochi", "Rex", "Luna", "Waffles", "Pickles", "Bruno", "Cleo",
        "Nacho", "Pepper", "Bandit", "Pockets", "Dolly", "Marshmallow", "Peep", "Nugget"
    };

    // ----- Everything in the shop -----
    public final Player player = new Player();
    public final List<Customer> customers = new ArrayList<>();
    public final List<Station> stations = new ArrayList<>();
    public final List<WoolPile> woolPiles = new ArrayList<>();
    public final List<ChickenEgg> eggs = new ArrayList<>();
    public final List<Bull> bulls = new ArrayList<>();
    public final Deque<GameEvent> events = new ArrayDeque<>();
    // ----- Game state that changes as you play -----
    public GameStatus status = GameStatus.READY;
    public int money;            // wallet: carries over between shifts
    public int shiftEarnings;    // accumulator: money earned this shift, compared to the goal
    public int served;           // counter: pets sent home this shift
    public int shiftNumber;
    public double timeLeft = SHIFT_SECONDS, elapsed, spawnTimer, bullSpawnTimer;
    public String tutorialMessage, shopMessage;
    // Max tracker: the best-paying guest of the shift, shown on the end-of-shift screen
    public int bestPayout;
    public String bestGuestName;
    private double woolPenaltyDebt;
    private boolean bullWarned;
    // Shop upgrades bought between shifts. "nextShift" values become active when the next shift starts.
    private int nextShiftExtraTime, nextShiftPaymentBonus, activePaymentBonus;
    private int nextShiftSafetyNets, safetyNetsAvailable;

    private final Random rng = new Random();
    private final PetAI ai = new PetAI();
    private final Station door = new Station(Station.Kind.ENTRANCE, 390, 530, 120, 70);
    private final Set<String> seenTutorialKeys = new HashSet<>();
    private double moveX, moveY;

    /** Builds the shop layout: every station's kind, position and size. */
    public GameWorld() {
        stations.add(new Station(Station.Kind.FOOD, 40, 110, 120, 70));
        stations.add(new Station(Station.Kind.TOY, 740, 110, 120, 70));
        stations.add(new Station(Station.Kind.BATH, 35, 430, 130, 74));
        stations.add(new Station(Station.Kind.BRUSH, 735, 430, 130, 74));
        stations.add(new Station(Station.Kind.MEDICINE, 385, 430, 130, 74));
        stations.add(new Station(Station.Kind.TRASH, 210, 430, 100, 74));
        stations.add(new Station(Station.Kind.MULETA, 820, 250, 26, 80));
        stations.add(new Station(Station.Kind.MULETA, 54, 250, 26, 80));
        stations.add(new Station(Station.Kind.SHELF, 230, 190, 165, 52));
        stations.add(new Station(Station.Kind.DISPLAY, 505, 190, 165, 52));
        stations.add(door);
    }

    /** Returns true if this kind of pet can visit during the given shift. */
    public static boolean isPetUnlocked(PetType type, int shift) {
        return switch (type) {
            case DOG, CAT -> true;
            case SHEEP -> shift >= 2;
            case RACCOON -> shift >= 3;
            case CHICKEN -> shift >= 4;
        };
    }

    public static boolean canSpawnBullAtShift(int shift) {
        return shift >= 4;
    }

    /** Goals for shifts 1-5 on normal difficulty. Shift 5 is the last one. */
    private static final int[] SHIFT_GOALS = {75, 100, 125, 150, 200};
    public static final int FINAL_SHIFT = SHIFT_GOALS.length;

    /** The normal-difficulty money goal for a shift: $75, $100, $125, $150, $200. */
    public static int targetMoneyForShift(int shift) {
        int i = Math.min(Math.max(shift, 1), FINAL_SHIFT) - 1;
        return SHIFT_GOALS[i];
    }

    /** Difficulty: 1 = easy (goal -$25), 2 = normal, 3 = hard (goal +$25). */
    public int difficulty = 2;

    /** Sets the difficulty (1, 2 or 3). Only allowed on the title screen. */
    public void setDifficulty(int level) {
        if (status == GameStatus.READY && level >= 1 && level <= 3) difficulty = level;
    }

    public String difficultyName() {
        if (difficulty == 1) return "Easy";
        else if (difficulty == 3) return "Hard";
        else return "Normal";
    }

    /** This shift's goal after the difficulty adjustment. */
    public int goalForShift(int shift) {
        return targetMoneyForShift(shift) + (difficulty - 2) * 25;
    }

    /**
     * Starts the next shift: clears the shop, resets the clock, applies upgrades bought in the shop,
     * and shows a tutorial for anything newly unlocked. Does nothing once the game is lost.
     */
    public void start() {
        if (status == GameStatus.LOST) return;
        shiftNumber++;
        customers.clear(); woolPiles.clear(); eggs.clear(); bulls.clear(); events.clear();
        tutorialMessage = null;
        shopMessage = null;
        player.x = 430; player.y = 300; player.carrying = ItemType.NONE;
        shiftEarnings = 0; served = 0; elapsed = 0;
        bestPayout = 0; bestGuestName = null;
        timeLeft = SHIFT_SECONDS + nextShiftExtraTime;
        nextShiftExtraTime = 0;
        activePaymentBonus = nextShiftPaymentBonus;
        nextShiftPaymentBonus = 0;
        safetyNetsAvailable = nextShiftSafetyNets;
        nextShiftSafetyNets = 0;
        status = GameStatus.RUNNING;
        if (shiftNumber >= 2) emitTutorialOnce("unlock:bath", EventType.SERVICE_UNLOCKED,
                "Bathing is unlocked! Clean pets stay happier and healthier.");
        if (shiftNumber >= 3) emitTutorialOnce("unlock:brush", EventType.SERVICE_UNLOCKED,
                "Grooming is unlocked! Brush fluffy friends to keep them happy.");
        if (shiftNumber >= 4) emitTutorialOnce("unlock:medicine", EventType.SERVICE_UNLOCKED,
                "Medical care is unlocked! Treat the sick and keep the clinic calm.");
        if (shiftNumber >= 4) emitTutorialOnce("unlock:muleta", EventType.SERVICE_UNLOCKED,
                "The red muleta is on the wall. Use it to lure a bull out the door.");
        spawnCustomer();
        spawnTimer = 12;
        bullSpawnTimer = 18 + rng.nextDouble() * 12;
        bullWarned = false;
    }

    /**
     * Buys upgrade 1, 2 or 3 for the next shift. Returns false, without spending anything,
     * if the shop is closed (the shift isn't won), the item number is invalid, or the player can't afford it.
     */
    public boolean buyShopItem(int item) {
        if (status != GameStatus.WON) return false;
        int cost = switch (item) {
            case 1 -> EXTRA_TIME_COST;
            case 2 -> PREMIUM_SUPPLIES_COST;
            case 3 -> SAFETY_NET_COST;
            default -> 0;
        };
        if (cost == 0) return false;
        if (money < cost) {
            shopMessage = "Not enough money for that upgrade.";
            emit(EventType.SHOP_PURCHASE_FAILED, shopMessage);
            return false;
        }
        money -= cost;
        switch (item) {
            case 1 -> nextShiftExtraTime += 15;
            case 2 -> nextShiftPaymentBonus += 10;
            case 3 -> nextShiftSafetyNets++;
            default -> { return false; }
        }
        String purchase = switch (item) {
            case 1 -> "Extra time bought: +15 seconds next shift.";
            case 2 -> "Premium supplies bought: +10% customer payments next shift.";
            case 3 -> "Safety net bought: blocks one bull hit next shift.";
            default -> "";
        };
        shopMessage = purchase;
        emit(EventType.SHOP_PURCHASED, purchase);
        return true;
    }

    public void togglePause() {
        if (status == GameStatus.RUNNING) status = GameStatus.PAUSED;
        else if (status == GameStatus.PAUSED) {
            tutorialMessage = null;
            status = GameStatus.RUNNING;
        }
    }

    /** Sets which way the player is pushing the movement keys (-1, 0 or 1 on each axis). */
    public void setMove(double dx, double dy) { moveX = dx; moveY = dy; }

    /**
     * Advances the game by dt seconds. This is the main game loop step:
     * move the player, spawn guests and bulls, run pet behavior, send home guests whose time is up,
     * and end the shift (win or lose) when the clock reaches zero.
     */
    public void update(double dt) {
        if (status != GameStatus.RUNNING) return;
        elapsed += dt;
        timeLeft -= dt;
        movePlayer(dt);

        // New guests arrive faster as the shift goes on, up to MAX_PETS at once
        spawnTimer -= dt;
        if (spawnTimer <= 0 && customers.size() < MAX_PETS) {
            spawnCustomer();
            spawnTimer = Math.max(9, 24 - elapsed / 12) + rng.nextDouble() * 6;
        }

        if (canSpawnBullAtShift(shiftNumber) && bulls.isEmpty()) {
            bullSpawnTimer -= dt;
            // Two-second heads-up before the bull charges in
            if (!bullWarned && bullSpawnTimer <= 2 && bullSpawnTimer > 0) {
                bullWarned = true;
                emit(EventType.BULL_WARNING, "Watch out! A bull is coming in 2 seconds!");
            }
            if (bullSpawnTimer <= 0) {
                bullWarned = false;
                spawnBull();
                bullSpawnTimer = 22 + rng.nextDouble() * 18;
            }
        }

        for (Customer c : customers) ai.update(c.pet, player, dt);
        updatePetSpecials(dt);
        updateBullLogic(dt);
        updateGroundItems(dt);

        // Guests whose time is up pay based on their pet's condition and leave
        Iterator<Customer> it = customers.iterator();
        while (it.hasNext()) {
            Customer c = it.next();
            c.timeLeft -= dt;
            if (c.timeLeft <= 0) { payOut(c); it.remove(); }
        }

        // End of shift: everyone still here pays, then win if the goal was met (exactly meeting it counts)
        if (timeLeft <= 0) {
            timeLeft = 0;
            for (Customer c : customers) payOut(c);
            customers.clear();
            if (shiftEarnings >= goalForShift(shiftNumber)) {
                // Winning the last shift ends the game with the victory screen
                if (shiftNumber >= FINAL_SHIFT) status = GameStatus.VICTORY;
                else status = GameStatus.WON;
            } else {
                status = GameStatus.LOST;
            }
        }
    }

    /**
     * The E key. What it does depends on what the player holds and what is nearby:
     * carrying wool -> throw it in the bin; carrying an item -> use it on the nearest pet;
     * empty-handed -> pick up wool, the muleta, or an item from a station.
     * Impossible actions (locked stations, nothing in range) do nothing or explain why.
     */
    public void interact() {
        if (status != GameStatus.RUNNING) return;
        if (player.carrying == ItemType.WOOL) {
            Station station = nearestStation();
            if (station != null && station.kind == Station.Kind.TRASH) {
                player.carrying = ItemType.NONE;
                emit(EventType.WOOL_DISPOSED, "Wool tossed in the bin");
            }
            return;
        }
        if (player.carrying != ItemType.NONE) {
            Pet target = nearestPet();
            if (target != null) useItemOn(target);
            return;
        }
        WoolPile wool = nearestWool();
        if (wool != null) {
            woolPiles.remove(wool);
            player.carrying = ItemType.WOOL;
            emit(EventType.WOOL_PICKED, "Wool picked up. Take it to the bin!");
            return;
        }
        Station s = nearestStation();
        if (s == null) return;
        if (s.kind == Station.Kind.TRASH) return;
        if (s.kind == Station.Kind.MULETA) {
            if (shiftNumber < 4) {
                emit(EventType.SERVICE_UNLOCKED, "The red muleta unlocks on shift 4.");
                return;
            }
            if (player.carrying == ItemType.NONE) {
                player.carrying = ItemType.MULETA;
                emit(EventType.MULETA_PICKED, "You grabbed the red muleta from the wall.");
            }
            return;
        }
        if (!isUnlocked(s.kind)) {
            int unlockShift = switch (s.kind) {
                case BATH -> 2;
                case BRUSH -> 3;
                case MEDICINE -> 4;
                default -> 1;
            };
            emit(EventType.SERVICE_UNLOCKED, "Available from shift " + unlockShift);
            return;
        }
        player.carrying = switch (s.kind) {
            case FOOD -> ItemType.FOOD;
            case TOY -> ItemType.TOY;
            case BATH -> ItemType.BATH;
            case BRUSH -> ItemType.BRUSH;
            case MEDICINE -> ItemType.MEDICINE;
            default -> ItemType.NONE;
        };
        if (player.carrying != ItemType.NONE) emit(EventType.ITEM_PICKED, "Picked up " + player.carrying.name().toLowerCase());
    }

    /** The Space key: drops what the player holds. Dropped wool lands back on the floor. */
    public void drop() {
        if (status != GameStatus.RUNNING || player.carrying == ItemType.NONE) return;
        if (player.carrying == ItemType.WOOL) {
            woolPiles.add(new WoolPile(player.cx() - 12, player.cy() - 9));
        }
        player.carrying = ItemType.NONE;
    }

    /** Each special pet's trick: raccoons steal fun, sheep drop wool, chickens lay eggs. */
    private void updatePetSpecials(double dt) {
        for (Customer c : customers) {
            if (c.pet instanceof Raccoon raccoon) {
                raccoon.specialTimer -= dt;
                if (raccoon.specialTimer <= 0) {
                    Pet target = nearestOtherPet(raccoon);
                    if (target != null && raccoon.distanceTo(target) <= 82) {
                        double stolen = raccoon.stealFunFrom(target);
                        if (stolen > 0) emit(EventType.RACCOON_STOLE,
                                raccoon.name + " stole " + target.name + "'s fun!");
                    }
                    raccoon.specialTimer = 4.5;
                }
            } else if (c.pet instanceof Sheep sheep && sheep.tickWoolTimer(dt, rng)) {
                woolPiles.add(new WoolPile(sheep.cx() - 12, sheep.y + sheep.h - 12));
                emitTutorialOnce("wool:drop", EventType.WOOL_DROPPED,
                        "A sheep dropped wool! Pick it up and toss it in the bin. Each second a wool pile costs $1.");
            } else if (c.pet instanceof Chicken chicken && chicken.tickEggTimer(dt, rng)) {
                eggs.add(new ChickenEgg(chicken.cx() - 10, chicken.y + chicken.h - 9, 20));
                emitTutorialOnce("egg:warn", EventType.EGG_LAID,
                        "An egg has been laid! Stepping on it costs $25 and hatching is messy.");
            }
        }
    }

    /**
     * Moves each bull. It chases the player if they hold the muleta, otherwise the nearest pet,
     * otherwise heads for the door. Hitting a pet costs $40 unless a safety net blocks it.
     * Leaving through the door is free if it followed the muleta, otherwise it costs $25.
     * (Nested loops: for each bull, check every customer for a collision.)
     */
    private void updateBullLogic(double dt) {
        boolean followingMuleta = player.carrying == ItemType.MULETA;
        Iterator<Bull> bullIt = bulls.iterator();
        while (bullIt.hasNext()) {
            Bull bull = bullIt.next();
            Pet target = followingMuleta ? null : nearestPetToBull(bull);
            if (followingMuleta) {
                bull.chargeToward(player.cx(), player.cy(), 180, dt);
            } else if (target != null) {
                bull.chargeToward(target.cx(), target.cy(), 150, dt);
            } else {
                bull.chargeToward(door.x + door.w / 2, door.y + door.h / 2, 110, dt);
            }
            boolean protectedHit = false;
            Iterator<Customer> customerIt = customers.iterator();
            while (customerIt.hasNext()) {
                Customer customer = customerIt.next();
                if (bull.overlaps(customer.pet)) {
                    if (safetyNetsAvailable > 0) {
                        safetyNetsAvailable--;
                        bullIt.remove();
                        emit(EventType.BULL_CHARGED, "Your safety net blocked the bull's charge.");
                        protectedHit = true;
                    } else {
                        customerIt.remove();
                        loseMoney(40);
                        emit(EventType.BULL_CHARGED, customer.pet.name + " was trampled by the bull! -$40");
                    }
                    break;
                }
            }
            if (protectedHit) continue;
            double doorDx = Math.max(0, Math.max(door.x - bull.x, bull.x + bull.w - (door.x + door.w)));
            double doorDy = Math.max(0, Math.max(door.y - bull.y, bull.y + bull.h - (door.y + door.h)));
            double doorDistance = Math.hypot(doorDx, doorDy);
            if (doorDistance <= 40) {
                bullIt.remove();
                if (followingMuleta) {
                    emit(EventType.BULL_ESCAPED, "The bull followed the muleta out the front door!");
                } else {
                    loseMoney(25);
                    emit(EventType.BULL_CHARGED, "The bull busted through the door! You lost $25.");
                }
            }
        }
    }

    private Pet nearestOtherPet(Pet source) {
        Pet best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Customer c : customers) {
            if (c.pet == source) continue;
            double distance = source.distanceTo(c.pet);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = c.pet;
            }
        }
        return best;
    }

    private Pet nearestPetToBull(Bull bull) {
        Pet best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Customer c : customers) {
            double distance = bull.distanceTo(c.pet);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = c.pet;
            }
        }
        return best;
    }

    /**
     * Wool on the floor costs $1 per pile every 2 seconds (tracked in woolPenaltyDebt so fractions add up).
     * Eggs cost $25 if stepped on, and hatch into a new chicken guest if left alone.
     */
    private void updateGroundItems(double dt) {
        if (woolPiles.isEmpty()) {
            woolPenaltyDebt = 0;
        } else {
            woolPenaltyDebt += woolPiles.size() * dt / 2.0;
            while (woolPenaltyDebt >= 1.0) {
                loseMoney(1);
                woolPenaltyDebt -= 1.0;
            }
        }

        Iterator<ChickenEgg> it = eggs.iterator();
        while (it.hasNext()) {
            ChickenEgg egg = it.next();
            if (egg.overlaps(player)) {
                loseMoney(25);
                it.remove();
                emit(EventType.EGG_STOMPED, "SQUISH! Chicken egg: -$25");
                continue;
            }
            egg.hatchTimer -= dt;
            if (egg.hatchTimer <= 0) {
                Chicken chick = new Chicken("Peep", egg.x - 4, egg.y - 5, rng);
                customers.add(new Customer(chick, 20, 72));
                it.remove();
                emit(EventType.EGG_HATCHED, "An egg hatched into a new chicken!");
            }
        }
    }

    /** Uses the carried item on a pet. Every item is used up, even when a cat refuses the toy. */
    private void useItemOn(Pet p) {
        switch (player.carrying) {
            case FOOD -> {
                p.feed();
                player.carrying = ItemType.NONE;
                emit(EventType.PET_FED, p.name + " munches happily");
            }
            case TOY -> {
                if (p.play(rng)) emit(EventType.PET_PLAYED, p.name + " loves the toy");
                else emit(EventType.PLAY_REFUSED, p.name + " refuses to play. Try again!");
                player.carrying = ItemType.NONE;
            }
            case BATH -> {
                p.bathe();
                player.carrying = ItemType.NONE;
                emit(EventType.PET_BATHED, p.name + " got a bath");
            }
            case BRUSH -> {
                p.groom();
                player.carrying = ItemType.NONE;
                emit(EventType.PET_BRUSHED, p.name + " loves the brushing");
            }
            case MEDICINE -> {
                p.medicate();
                player.carrying = ItemType.NONE;
                emit(EventType.PET_TREATED, p.name + " got medical care");
            }
            default -> { }
        }
    }

    /** Returns true if the station can be used this shift. */
    public boolean isUnlocked(Station.Kind kind) {
        return switch (kind) {
            case BATH -> shiftNumber >= 2;
            case BRUSH -> shiftNumber >= 3;
            case MEDICINE -> shiftNumber >= 4;
            case MULETA -> shiftNumber >= 4;
            default -> true;
        };
    }

    /**
     * Pays for a guest. The payment is the full price times the average of the care bars that are
     * unlocked this shift, plus any premium supplies bonus. A neglected pet can pay $0.
     */
    private void payOut(Customer c) {
        double conditionTotal = c.pet.hunger + c.pet.happiness;
        int bars = 2;
        if (shiftNumber >= 2) {
            conditionTotal += c.pet.cleanliness;
            bars++;
        }
        if (shiftNumber >= 3) {
            conditionTotal += Math.max(c.pet.cleanliness, c.pet.happiness);
            bars++;
        }
        if (shiftNumber >= 4) {
            conditionTotal += c.pet.health;
            bars++;
        }
        double conditionPercent = conditionTotal / bars;
        int pay = (int) Math.round(c.payment * conditionPercent / 100.0
                * (100 + activePaymentBonus) / 100.0);
        money += pay;
        shiftEarnings += pay;
        served++;
        trackBestGuest(c.pet.name, pay);
        emit(EventType.CUSTOMER_PICKUP, pay > 0
                ? c.pet.name + " went home happy: +$" + pay
                : c.pet.name + "'s owner is furious: $0");
    }

    /**
     * Max tracker: remembers the best-paying guest of the shift.
     * A tie goes to the name that comes first alphabetically (compareTo), so the result never
     * depends on which pet happened to leave first.
     */
    public void trackBestGuest(String petName, int pay) {
        boolean higherPay = pay > bestPayout;
        boolean tieButEarlierName = pay == bestPayout && bestGuestName != null
                && petName.compareTo(bestGuestName) < 0;
        if (bestGuestName == null || higherPay || tieButEarlierName) {
            bestPayout = pay;
            bestGuestName = petName;
        }
    }

    /** Removes money, but never below $0. Losses also count against this shift's earnings. */
    private void loseMoney(int amount) {
        int loss = Math.min(money, amount);
        money -= loss;
        shiftEarnings = Math.max(0, shiftEarnings - loss);
    }

    /** A new guest arrives at the front door with a random pet, price and deadline. */
    private void spawnCustomer() {
        double px = door.x + door.w / 2 - 15, py = door.y + 10;
        String name = pickUnusedName();
        Pet pet = createPetForShift(name, px, py);
        int pay = 30 + 5 * rng.nextInt(7);
        double deadline = 55 + rng.nextDouble() * 25;
        customers.add(new Customer(pet, pay, deadline));
        emit(EventType.CUSTOMER_ARRIVED, "A " + pet.type.name().toLowerCase() + " named " + name + " arrived");
    }

    /**
     * Picks a random name that no pet in the shop is using, so two guests are never both "Luna"
     * and messages always say which pet they mean. Gives up after a fixed number of tries.
     */
    private String pickUnusedName() {
        String name = NAMES[rng.nextInt(NAMES.length)];
        int attempts = 0;
        while (isNameTaken(name) && attempts < NAMES.length) {
            name = NAMES[rng.nextInt(NAMES.length)];
            attempts++;
        }
        return name;
    }

    /** Returns true if a pet currently in the shop already has this name. */
    public boolean isNameTaken(String name) {
        for (Customer c : customers) {
            if (c.pet.name.equals(name)) return true;
        }
        return false;
    }

    /** Chooses a random pet type from the ones unlocked this shift. */
    private Pet createPetForShift(String name, double x, double y) {
        if (shiftNumber <= 1) {
            return rng.nextBoolean() ? new Dog(name, x, y, rng) : new Cat(name, x, y, rng);
        }
        List<PetType> unlocked = new ArrayList<>();
        unlocked.add(PetType.DOG); unlocked.add(PetType.CAT);
        if (isPetUnlocked(PetType.SHEEP, shiftNumber)) unlocked.add(PetType.SHEEP);
        if (isPetUnlocked(PetType.RACCOON, shiftNumber)) unlocked.add(PetType.RACCOON);
        if (isPetUnlocked(PetType.CHICKEN, shiftNumber)) unlocked.add(PetType.CHICKEN);
        PetType chosen = unlocked.get(rng.nextInt(unlocked.size()));
        return switch (chosen) {
            case DOG -> new Dog(name, x, y, rng);
            case CAT -> new Cat(name, x, y, rng);
            case SHEEP -> new Sheep(name, x, y, rng);
            case RACCOON -> new Raccoon(name, x, y, rng);
            case CHICKEN -> new Chicken(name, x, y, rng);
        };
    }

    private void spawnBull() {
        Bull bull = new Bull(20 + rng.nextDouble() * 40, 150 + rng.nextDouble() * 260);
        bulls.add(bull);
        emitTutorialOnce("bull:spawn", EventType.BULL_SPAWNED,
                "A wild bull is loose! Grab the red muleta from the wall and guide it out the door.");
    }

    /**
     * Moves the player, one axis at a time, so they slide along a station instead of sticking to it.
     * Diagonal movement is normalized so it isn't faster than straight movement.
     */
    private void movePlayer(double dt) {
        double len = Math.hypot(moveX, moveY);
        if (len == 0) return;
        double vx = moveX / len * Player.SPEED * dt, vy = moveY / len * Player.SPEED * dt;
        player.x += vx; player.clampToRoom();
        if (blocked()) player.x -= vx;
        player.y += vy; player.clampToRoom();
        if (blocked()) player.y -= vy;
    }

    private boolean blocked() {
        for (Station s : stations) if (s.isSolid() && s.overlaps(player)) return true;
        return false;
    }

    // ----- "Nearest thing" searches: each keeps the closest match within INTERACT_RANGE (a min tracker) -----

    private Pet nearestPet() {
        Pet best = null; double bd = INTERACT_RANGE;
        for (Customer c : customers) {
            double d = c.pet.distanceTo(player);
            if (d < bd) { bd = d; best = c.pet; }
        }
        return best;
    }

    private Station nearestStation() {
        Station best = null; double bd = INTERACT_RANGE;
        for (Station s : stations) {
            if (!s.isInteractable()) continue;
            double d = s.distanceTo(player);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    private WoolPile nearestWool() {
        WoolPile best = null;
        double bestDistance = INTERACT_RANGE;
        for (WoolPile wool : woolPiles) {
            double distance = wool.distanceTo(player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = wool;
            }
        }
        return best;
    }

    /**
     * Sends a notice, and the first time this key is seen, also pauses the game
     * with a "NEW MECHANIC!" explanation.
     */
    private void emitTutorialOnce(String key, EventType t, String text) {
        events.add(new GameEvent(t, text));
        if (seenTutorialKeys.add(key)) {
            tutorialMessage = text;
            status = GameStatus.PAUSED;
        }
    }

    private void emit(EventType t, String text) { events.add(new GameEvent(t, text)); }
}
