package game;

import static org.junit.jupiter.api.Assertions.*;

import entities.Bull;
import entities.Dog;
import events.EventType;
import enums.GameStatus;
import enums.ItemType;
import enums.PetType;
import java.lang.reflect.Method;
import java.util.Random;
import objects.Station;
import objects.WoolPile;
import org.junit.jupiter.api.Test;

class GameWorldProgressionTest {
    @Test
    void firstShiftContainsOnlyDogsAndCats() {
        assertTrue(GameWorld.isPetUnlocked(PetType.DOG, 1));
        assertTrue(GameWorld.isPetUnlocked(PetType.CAT, 1));
        assertFalse(GameWorld.isPetUnlocked(PetType.RACCOON, 1));
        assertFalse(GameWorld.isPetUnlocked(PetType.SHEEP, 1));
        assertFalse(GameWorld.isPetUnlocked(PetType.CHICKEN, 1));
    }

    @Test
    void laterShiftsUnlockMoreAnimals() {
        assertTrue(GameWorld.isPetUnlocked(PetType.SHEEP, 2));
        assertTrue(GameWorld.isPetUnlocked(PetType.RACCOON, 3));
        assertTrue(GameWorld.isPetUnlocked(PetType.CHICKEN, 4));
        assertFalse(GameWorld.isPetUnlocked(PetType.CHICKEN, 3));
    }

    @Test
    void bullsAppearOnlyInLaterShifts() {
        assertFalse(GameWorld.canSpawnBullAtShift(3));
        assertTrue(GameWorld.canSpawnBullAtShift(4));
        assertTrue(GameWorld.canSpawnBullAtShift(6));
    }

    @Test
    void muletasAreAvailableOnBothSides() {
        GameWorld world = new GameWorld();

        assertEquals(2, world.stations.stream().filter(station -> station.kind == Station.Kind.MULETA).count());
    }

    @Test
    void bullWarningAppearsTwoSecondsBeforeSpawn() {
        GameWorld world = new GameWorld();
        world.status = GameStatus.RUNNING;
        world.shiftNumber = 4;
        world.spawnTimer = 100;
        world.bullSpawnTimer = 2.1;

        world.update(0.2);

        assertTrue(world.bulls.isEmpty());
        assertTrue(world.events.stream().anyMatch(event -> event.type() == EventType.BULL_WARNING));
    }

    @Test
    void bullAlternatesBetweenDashingAndResting() {
        Bull bull = new Bull(100, 100);

        bull.chargeToward(300, 100, 100, 0.5);
        double afterDashX = bull.x;
        bull.chargeToward(300, 100, 100, 0.2);
        double afterDashEndX = bull.x;
        bull.chargeToward(300, 100, 100, 0.2);

        assertTrue(afterDashX > 100);
        assertEquals(afterDashX, afterDashEndX, 0.001);
        assertEquals(afterDashX, bull.x, 0.001);
    }

    @Test
    void woolLeftOnGroundCostsMoneyEveryTwoSeconds() throws Exception {
        GameWorld world = new GameWorld();
        world.start();
        world.money = 10;
        world.woolPiles.add(new WoolPile(100, 100));

        world.update(1.0);
        assertEquals(10, world.money);
        world.update(1.0);
        assertEquals(9, world.money);
    }

    @Test
    void eachMissingCareBarSectionReducesPaymentByItsShareOfFullCost() throws Exception {
        GameWorld world = new GameWorld();
        world.shiftNumber = 1;
        Dog dog = new Dog("Rex", 100, 100, new Random(2));
        dog.hunger = 80;
        dog.happiness = 100;
        dog.cleanliness = 100;
        dog.health = 100;
        Customer customer = new Customer(dog, 100, 60);
        Method payOut = GameWorld.class.getDeclaredMethod("payOut", Customer.class);
        payOut.setAccessible(true);

        payOut.invoke(world, customer);

        assertEquals(90, world.money);
        assertEquals(90, world.shiftEarnings);
    }

    @Test
    void shiftGoalIncreasesAndShopUpgradesCarryIntoNextShift() {
        GameWorld world = new GameWorld();
        assertEquals(75, GameWorld.targetMoneyForShift(1));
        assertEquals(100, GameWorld.targetMoneyForShift(2));
        assertEquals(200, GameWorld.targetMoneyForShift(5));
        world.status = GameStatus.WON;
        world.money = GameWorld.EXTRA_TIME_COST + 20;

        assertTrue(world.buyShopItem(1));
        assertEquals(20, world.money);
        world.start();

        assertEquals(15, world.timeLeft - GameWorld.SHIFT_SECONDS);
        assertEquals(20, world.money);
    }

    @Test
    void premiumSuppliesIncreaseNextShiftCustomerPayments() throws Exception {
        GameWorld world = new GameWorld();
        world.status = GameStatus.WON;
        world.money = GameWorld.PREMIUM_SUPPLIES_COST;
        assertTrue(world.buyShopItem(2));
        world.start();

        Dog dog = new Dog("Rex", 100, 100, new Random(3));
        dog.hunger = dog.happiness = dog.cleanliness = dog.health = 100;
        Method payOut = GameWorld.class.getDeclaredMethod("payOut", Customer.class);
        payOut.setAccessible(true);
        payOut.invoke(world, new Customer(dog, 100, 60));

        assertEquals(110, world.shiftEarnings);
    }

    @Test
    void missingShiftGoalEndsGameAndPreventsStartingAnotherShift() {
        GameWorld world = new GameWorld();
        world.shiftNumber = 1;
        world.shiftEarnings = 74;
        world.status = GameStatus.RUNNING;
        world.timeLeft = 0;
        world.spawnTimer = 100;

        world.update(0.01);
        assertEquals(74, world.shiftEarnings);
        assertEquals(GameStatus.LOST, world.status);

        world.start();
        assertEquals(1, world.shiftNumber);
        assertFalse(world.buyShopItem(1));
    }

    @Test
    void woolTutorialOnlyShowsOnceAndExplainsThePenalty() throws Exception {
        GameWorld world = new GameWorld();
        Method emitTutorialOnce = GameWorld.class.getDeclaredMethod("emitTutorialOnce", String.class, EventType.class, String.class);
        emitTutorialOnce.setAccessible(true);

        emitTutorialOnce.invoke(world, "wool:drop", EventType.WOOL_DROPPED,
                "A sheep dropped wool! Pick it up and toss it in the bin. Each second a wool pile costs $1.");
        String firstMessage = world.tutorialMessage;

        emitTutorialOnce.invoke(world, "wool:drop", EventType.WOOL_DROPPED,
                "A sheep dropped wool! Pick it up and toss it in the bin. Each second a wool pile costs $1.");

        assertTrue(firstMessage.contains("$1"));
        assertEquals(firstMessage, world.tutorialMessage);
    }

    @Test
    void bullFollowsMuletaCarrierInsteadOfTargetingPets() {
        GameWorld world = new GameWorld();
        world.status = GameStatus.RUNNING;
        world.shiftNumber = 4;
        world.spawnTimer = 100;
        world.player.x = 600;
        world.player.y = 300;
        world.player.carrying = ItemType.MULETA;
        world.customers.add(new Customer(new Dog("Rex", 100, 300, new Random(1)), 40, 100));
        Bull bull = new Bull(300, 300);
        world.bulls.add(bull);
        double initialX = bull.x;

        world.update(0.1);

        assertTrue(bull.x > initialX);
    }
}
