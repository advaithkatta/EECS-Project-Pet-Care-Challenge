package game;

import static org.junit.jupiter.api.Assertions.*;

import entities.Bull;
import entities.Dog;
import events.EventType;
import enums.GameStatus;
import enums.ItemType;
import enums.PetType;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import objects.ChickenEgg;
import objects.Station;
import objects.WoolPile;
import org.junit.jupiter.api.Test;
import ui.TextHelper;

class GameWorldProgressionTest {

    // ----- Unlocks and progression -----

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
    void shopHasExactlyOneMuletaOnTheWall() {
        GameWorld world = new GameWorld();
        long muletas = world.stations.stream().filter(station -> station.kind == Station.Kind.MULETA).count();
        assertEquals(1, muletas);
    }

    // ----- Bull -----

    @Test
    void bullSpawnsWhenItsTimerRunsOutAndShowsATutorial() {
        GameWorld world = new GameWorld();
        world.status = GameStatus.RUNNING;
        world.shiftNumber = 4;
        world.spawnTimer = 100;
        world.bullSpawnTimer = 0.1;

        world.update(0.2);

        assertEquals(1, world.bulls.size());
        assertTrue(world.events.stream().anyMatch(event -> event.type() == EventType.BULL_SPAWNED));
        assertEquals(GameStatus.PAUSED, world.status);   // first bull pauses for the tutorial
    }

    @Test
    void bullMovesTowardItsTargetWithoutOvershooting() {
        Bull bull = new Bull(100, 100);       // center is (121, 121)

        bull.chargeToward(321, 121, 100, 0.5); // 100 px/s for 0.5 s = 50 px
        assertEquals(150, bull.x, 0.001);

        bull.chargeToward(321, 121, 1000, 1);  // far more than the distance left: stops on the target
        assertEquals(321, bull.cx(), 0.001);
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

    // ----- Money -----

    @Test
    void woolLeftOnGroundCostsMoneyEachSecond() {
        GameWorld world = new GameWorld();
        world.start();
        world.money = 10;
        world.woolPiles.add(new WoolPile(100, 100));

        world.update(1.0);

        assertEquals(9, world.money);
    }

    @Test
    void moneyNeverGoesBelowZero() {
        GameWorld world = new GameWorld();
        world.start();
        world.money = 10;
        // An egg right under the player costs $25, but the player only has $10
        world.eggs.add(new ChickenEgg(world.player.x, world.player.y, 20));

        world.update(0.01);

        assertEquals(0, world.money);
        assertEquals(0, world.shiftEarnings);
        assertTrue(world.eggs.isEmpty());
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

        payOut(world, new Customer(dog, 100, 60));

        assertEquals(90, world.money);
        assertEquals(90, world.shiftEarnings);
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
        payOut(world, new Customer(dog, 100, 60));

        assertEquals(110, world.shiftEarnings);
    }

    // ----- Win / lose -----

    @Test
    void exactlyMeetingTheGoalWinsTheShift() {
        GameWorld world = new GameWorld();
        world.shiftNumber = 1;
        world.shiftEarnings = GameWorld.targetMoneyForShift(1);   // exactly $100
        world.status = GameStatus.RUNNING;
        world.timeLeft = 0;
        world.spawnTimer = 100;

        world.update(0.01);

        assertEquals(GameStatus.WON, world.status);
    }

    @Test
    void missingShiftGoalEndsGameAndPreventsStartingAnotherShift() {
        GameWorld world = new GameWorld();
        world.shiftNumber = 1;
        world.shiftEarnings = 99;   // one dollar short
        world.status = GameStatus.RUNNING;
        world.timeLeft = 0;
        world.spawnTimer = 100;

        world.update(0.01);
        assertEquals(99, world.shiftEarnings);
        assertEquals(GameStatus.LOST, world.status);

        world.start();
        assertEquals(1, world.shiftNumber);
        assertFalse(world.buyShopItem(1));
    }

    // ----- Shop and invalid actions -----

    @Test
    void shiftGoalIncreasesAndShopUpgradesCarryIntoNextShift() {
        GameWorld world = new GameWorld();
        assertEquals(100, GameWorld.targetMoneyForShift(1));
        assertEquals(150, GameWorld.targetMoneyForShift(2));
        world.status = GameStatus.WON;
        world.money = GameWorld.EXTRA_TIME_COST + 20;

        assertTrue(world.buyShopItem(1));
        assertEquals(20, world.money);
        world.start();

        assertEquals(15, world.timeLeft - GameWorld.SHIFT_SECONDS);
        assertEquals(20, world.money);
    }

    @Test
    void cannotBuyAnUpgradeWithoutEnoughMoney() {
        GameWorld world = new GameWorld();
        world.status = GameStatus.WON;
        world.money = GameWorld.SAFETY_NET_COST - 1;   // $1 short

        assertFalse(world.buyShopItem(3));
        assertEquals(GameWorld.SAFETY_NET_COST - 1, world.money);
        assertEquals("Not enough money for that upgrade.", world.shopMessage);
    }

    @Test
    void invalidShopItemNumbersAreRejected() {
        GameWorld world = new GameWorld();
        world.status = GameStatus.WON;
        world.money = 1000;

        assertFalse(world.buyShopItem(0));
        assertFalse(world.buyShopItem(4));
        assertEquals(1000, world.money);
    }

    @Test
    void shopIsClosedDuringAShift() {
        GameWorld world = new GameWorld();
        world.start();
        world.money = 1000;

        assertFalse(world.buyShopItem(1));
        assertEquals(1000, world.money);
    }

    @Test
    void lockedStationExplainsWhenItUnlocksInsteadOfGivingAnItem() {
        GameWorld world = new GameWorld();
        world.start();                         // shift 1: bath is locked
        world.events.clear();
        world.player.x = 80;                    // standing just above the bath station
        world.player.y = 395;

        world.interact();

        assertEquals(ItemType.NONE, world.player.carrying);
        assertTrue(world.events.stream().anyMatch(e -> e.text().equals("Available from shift 2")));
    }

    @Test
    void interactDoesNothingWhilePaused() {
        GameWorld world = new GameWorld();
        world.start();
        world.player.x = 85;                    // next to the food bar
        world.player.y = 185;
        world.togglePause();

        world.interact();

        assertEquals(ItemType.NONE, world.player.carrying);
    }

    @Test
    void woolTutorialOnlyShowsOnceAndExplainsThePenalty() throws Exception {
        GameWorld world = new GameWorld();
        Method emitTutorialOnce = GameWorld.class.getDeclaredMethod("emitTutorialOnce", String.class, EventType.class, String.class);
        emitTutorialOnce.setAccessible(true);
        String message = "A sheep dropped wool! Pick it up and toss it in the bin. Each second a wool pile costs $1.";

        emitTutorialOnce.invoke(world, "wool:drop", EventType.WOOL_DROPPED, message);
        String firstMessage = world.tutorialMessage;
        world.tutorialMessage = null;
        emitTutorialOnce.invoke(world, "wool:drop", EventType.WOOL_DROPPED, message);

        assertTrue(firstMessage.contains("$1"));
        assertNull(world.tutorialMessage);   // second time: no tutorial
    }

    // ----- Names and text (String methods) -----

    @Test
    void petsInTheShopNeverShareAName() {
        GameWorld world = new GameWorld();
        world.start();
        for (int i = 0; i < 3; i++) {           // force guests to arrive until the shop is full
            world.spawnTimer = 0;
            world.update(0.001);
        }

        Set<String> names = new HashSet<>();
        for (Customer c : world.customers) names.add(c.pet.name);
        assertEquals(GameWorld.MAX_PETS, world.customers.size());
        assertEquals(world.customers.size(), names.size());
        assertTrue(world.isNameTaken(world.customers.get(0).pet.name));
        assertFalse(world.isNameTaken("Nobody"));
    }

    @Test
    void bestGuestIsTheHighestPayerAndTiesGoToTheEarlierName() {
        GameWorld world = new GameWorld();
        world.trackBestGuest("Pepper", 30);
        world.trackBestGuest("Rex", 45);
        world.trackBestGuest("Luna", 20);
        assertEquals("Rex", world.bestGuestName);
        assertEquals(45, world.bestPayout);

        world.trackBestGuest("Bruno", 45);      // same pay, "Bruno" comes before "Rex"
        assertEquals("Bruno", world.bestGuestName);
        world.trackBestGuest("Waffles", 45);    // same pay, but "Waffles" comes after "Bruno"
        assertEquals("Bruno", world.bestGuestName);
    }

    @Test
    void longPetNamesAreShortenedForTheNameTag() {
        Dog shortName = new Dog("Rex", 0, 0, new Random(1));
        Dog longName = new Dog("Marshmallow", 0, 0, new Random(1));

        assertEquals("Rex", shortName.shortName(9));
        assertEquals("Marshmal.", longName.shortName(9));
        assertEquals(9, longName.shortName(9).length());
    }

    @Test
    void longMessagesWrapAtSpaces() {
        List<String> lines = TextHelper.wrap("one two three four five", 9);

        assertEquals(List.of("one two", "three", "four five"), lines);
        for (String line : lines) assertTrue(line.length() <= 9);
        assertEquals(List.of("abcdefghi", "jk"), TextHelper.wrap("abcdefghijk", 9));   // no space: hard cut
        assertEquals(List.of("short"), TextHelper.wrap("short", 9));
    }

    @Test
    void noticesAreShortenedWithAnEllipsis() {
        assertEquals("fits", TextHelper.shorten("fits", 10));
        assertEquals("abcdefg...", TextHelper.shorten("abcdefghijklmnop", 10));
    }

    /** Calls the private payOut method, which pays for one guest. */
    private static void payOut(GameWorld world, Customer customer) throws Exception {
        Method payOut = GameWorld.class.getDeclaredMethod("payOut", Customer.class);
        payOut.setAccessible(true);
        payOut.invoke(world, customer);
    }
}
