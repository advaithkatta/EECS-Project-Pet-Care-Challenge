package ui;

import ai.PetState;
import entities.Bull;
import entities.Entity;
import entities.Pet;
import entities.Player;
import enums.GameStatus;
import enums.ItemType;
import enums.PetType;
import game.Customer;
import game.GameWorld;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import objects.ChickenEgg;
import objects.Station;
import objects.WoolPile;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws one frame of the game on the canvas: the room, stations, pets, player, top bar (HUD),
 * pop-up notices, and the full-screen overlays (title, pause, tutorial, shop, game over).
 * It only reads the GameWorld and never changes it.
 */
public class GameRenderer {
    private static final int NOTICE_MAX_CHARS = 46;    // what fits in a notice box at 13px
    private static final int OVERLAY_MAX_CHARS = 70;   // what fits on one overlay line at 16px
    private static final int NAME_TAG_MAX_CHARS = 9;   // what fits on a pet's name tag beside the price

    private static final Color[] PRODUCT_COLORS = {
        Color.web("#e99554"), Color.web("#e4ca67"), Color.web("#72b9a2"),
        Color.web("#8b9ec9"), Color.web("#d78391")
    };
    private static final Color FOOD_COLOR = Color.web("#e99b45");
    private static final Color FUN_COLOR = Color.web("#e66c87");
    private static final Color CLEAN_COLOR = Color.web("#55a9c2");
    private static final Color HEALTH_COLOR = Color.web("#59a875");
    private static final Color TIME_COLOR = Color.web("#e4bd4d");

    private static class Notice {
        final String text;
        double ttl;
        Notice(String text, double ttl) { this.text = text; this.ttl = ttl; }
    }

    private final GraphicsContext g;
    private final List<Notice> notices = new ArrayList<>();

    public GameRenderer(GraphicsContext g) { this.g = g; }

    /** Turns new game events into notices on the right side (newest 5 kept, each shown 4 seconds). */
    public void pushEvents(GameWorld w) {
        while (!w.events.isEmpty()) {
            String text = TextHelper.shorten(w.events.poll().text(), NOTICE_MAX_CHARS);
            notices.add(new Notice(text, 4));
            if (notices.size() > 5) notices.remove(0);
        }
    }

    /** Counts down each notice's time on screen and removes expired ones. */
    public void tick(double dt) {
        notices.forEach(n -> n.ttl -= dt);
        notices.removeIf(n -> n.ttl <= 0);
    }

    /** Draws a full frame, back to front, so later things appear on top. */
    public void draw(GameWorld w, boolean musicEnabled) {
        drawRoom();
        for (Station s : w.stations) drawStation(s, w);
        for (ChickenEgg egg : w.eggs) drawEgg(egg);
        for (WoolPile wool : w.woolPiles) drawWool(wool);
        for (Customer c : w.customers) drawPet(c, w);
        for (Bull bull : w.bulls) drawBull(bull);
        drawPlayer(w.player);
        drawHud(w, musicEnabled);
        drawNotices();
        drawOverlay(w);
    }

    // ----- Room and stations -----

    /** Back wall, floor tiles with paw prints, the shop sign and windows. */
    private void drawRoom() {
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#f5f0d8")), new Stop(1, Color.web("#d9e8d0"))));
        g.fillRect(0, Entity.ROOM_TOP, Entity.ROOM_W, 78);
        g.setFill(Color.web("#a8c6b5"));
        g.fillRect(0, 146, Entity.ROOM_W, 8);
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#f4e8cc")), new Stop(1, Color.web("#e8dcc0"))));
        g.fillRect(0, 154, Entity.ROOM_W, Entity.ROOM_H - 154);

        g.setStroke(Color.rgb(126, 111, 83, 0.18));
        g.setLineWidth(1);
        for (int x = 0; x <= Entity.ROOM_W; x += 60) g.strokeLine(x, 154, x, Entity.ROOM_H);
        for (int y = 154; y <= Entity.ROOM_H; y += 42) g.strokeLine(0, y, Entity.ROOM_W, y);
        for (int row = 0, y = 175; y < Entity.ROOM_H; row++, y += 42) {
            int offset = row % 2 == 0 ? 0 : 30;
            for (int x = offset; x < Entity.ROOM_W; x += 60) drawPawPrint(x + 12, y + 9, 0.28);
        }

        g.setFill(Color.web("#d46552"));
        g.fillRoundRect(360, 82, 180, 43, 12, 12);
        g.setFill(Color.web("#fff4d5"));
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 18));
        g.fillText("PAWS & CO.", 450, 110);
        g.setFill(Color.web("#e4f3e9"));
        g.fillRoundRect(12, 82, 115, 44, 8, 8);
        g.fillRoundRect(773, 82, 115, 44, 8, 8);
        g.setStroke(Color.web("#8aa99c"));
        g.setLineWidth(3);
        g.strokeRoundRect(12, 82, 115, 44, 8, 8);
        g.strokeRoundRect(773, 82, 115, 44, 8, 8);
        g.setStroke(Color.web("#a4bcae"));
        g.setLineWidth(2);
        g.strokeLine(69, 83, 69, 125);
        g.strokeLine(830, 83, 830, 125);
        g.setFill(Color.web("#7f9d8e"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("OPEN", 69, 139);
        g.fillText("OPEN", 830, 139);
    }

    private void drawPawPrint(double x, double y, double opacity) {
        g.setFill(Color.rgb(131, 117, 91, opacity));
        g.fillOval(x + 5, y + 7, 11, 9);
        g.fillOval(x, y, 5, 6);
        g.fillOval(x + 6, y - 3, 5, 6);
        g.fillOval(x + 13, y, 5, 6);
        g.fillOval(x + 18, y + 5, 5, 6);
    }

    /** Draws a station. Locked ones are grey with a padlock and the shift they unlock on. */
    private void drawStation(Station s, GameWorld w) {
        boolean locked = s.isInteractable() && !w.isUnlocked(s.kind);
        if (s.kind == Station.Kind.SHELF) {
            drawShelf(s);
            return;
        }
        if (s.kind == Station.Kind.DISPLAY) {
            drawDisplay(s);
            return;
        }
        if (s.kind == Station.Kind.ENTRANCE) {
            drawEntrance(s);
            return;
        }
        if (s.kind == Station.Kind.MULETA) {
            drawMuleta(s);
            return;
        }

        Color accent = switch (s.kind) {
            case FOOD -> FOOD_COLOR;
            case TOY -> FUN_COLOR;
            case BATH, BRUSH -> CLEAN_COLOR;
            case MEDICINE -> HEALTH_COLOR;
            case TRASH -> Color.web("#627c70");
            default -> Color.web("#9a9a9a");
        };
        g.setFill(Color.rgb(57, 57, 47, 0.18));
        g.fillRoundRect(s.x + 3, s.y + 7, s.w, s.h, 15, 15);
        g.setFill(locked ? Color.web("#a9b0a9") : accent);
        g.fillRoundRect(s.x, s.y, s.w, s.h, 15, 15);
        if (s.kind == Station.Kind.BRUSH && !locked) {
            g.setFill(FUN_COLOR);
            g.fillRoundRect(s.x + s.w - 11, s.y, 11, s.h, 5, 5);
        }
        g.setFill(Color.rgb(255, 255, 255, 0.24));
        g.fillRoundRect(s.x + 5, s.y + 5, s.w - 10, 9, 8, 8);
        g.setFill(Color.web("#fff9e9"));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 13));
        g.setTextAlign(TextAlignment.CENTER);
        String label = switch (s.kind) {
            case FOOD -> "FOOD BAR";
            case TOY -> "TOY SHOP";
            case BATH -> "BATH TIME";
            case BRUSH -> "GROOMING";
            case MEDICINE -> "MEDICARE";
            case TRASH -> "WOOL BIN";
            default -> "";
        };
        g.fillText(label, s.x + s.w / 2, s.y + 30);
        drawStationIcon(s, locked);
        if (locked) {
            int shift = switch (s.kind) {
                case BATH -> 2;
                case BRUSH -> 3;
                case MEDICINE -> 4;
                default -> 1;
            };
            g.setFill(Color.web("#283c3a"));
            g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
            g.fillText("SHIFT " + shift, s.x + s.w / 2, s.y + s.h - 7);
        }
    }

    private void drawStationIcon(Station s, boolean locked) {
        double cx = s.x + s.w / 2;
        double cy = s.y + 52;
        if (locked) {
            g.setStroke(Color.web("#42524c"));
            g.setLineWidth(3);
            g.strokeRoundRect(cx - 6, cy - 5, 12, 11, 3, 3);
            g.strokeOval(cx - 4, cy - 11, 8, 10);
            return;
        }
        switch (s.kind) {
            case FOOD -> {
                g.setFill(Color.web("#fff0c7"));
                g.fillOval(cx - 22, cy - 10, 44, 18);
                g.setFill(Color.web("#a95f35"));
                g.fillOval(cx - 15, cy - 6, 8, 7);
                g.fillOval(cx - 3, cy - 7, 9, 8);
                g.fillOval(cx + 10, cy - 5, 7, 6);
            }
            case TOY -> {
                g.setFill(FUN_COLOR);
                g.fillOval(cx - 18, cy - 11, 20, 20);
                g.setFill(Color.web("#f4b24f"));
                g.fillOval(cx + 2, cy - 8, 16, 16);
                g.setStroke(Color.web("#fff1c8"));
                g.setLineWidth(2);
                g.strokeLine(cx - 15, cy - 1, cx - 1, cy - 1);
            }
            case BATH -> {
                g.setFill(Color.web("#ddf8f6"));
                g.fillRoundRect(cx - 24, cy - 8, 48, 16, 8, 8);
                g.setStroke(Color.web("#fff9e9"));
                g.setLineWidth(3);
                g.strokeArc(cx - 5, cy - 26, 18, 19, 20, 140, javafx.scene.shape.ArcType.OPEN);
            }
            case BRUSH -> {
                g.setFill(Color.web("#fff0d3"));
                g.fillRoundRect(cx - 20, cy - 12, 40, 13, 7, 7);
                g.setStroke(Color.web("#fff0d3"));
                g.setLineWidth(2);
                for (int i = -14; i <= 14; i += 7) g.strokeLine(cx + i, cy - 12, cx + i, cy - 18);
            }
            case MEDICINE -> {
                g.setFill(Color.web("#f4ffef"));
                g.fillRoundRect(cx - 7, cy - 13, 14, 27, 4, 4);
                g.setFill(Color.web("#60a97a"));
                g.fillRect(cx - 2, cy - 8, 4, 17);
                g.fillRect(cx - 7, cy - 2, 14, 4);
            }
            case TRASH -> {
                g.setFill(Color.web("#d5e0d1"));
                g.fillRoundRect(cx - 15, cy - 8, 30, 18, 4, 4);
                g.setFill(Color.web("#425a4f"));
                g.fillRoundRect(cx - 18, cy - 12, 36, 5, 3, 3);
                g.setStroke(Color.web("#627c70"));
                g.setLineWidth(2);
                g.strokeLine(cx - 7, cy - 4, cx - 7, cy + 6);
                g.strokeLine(cx, cy - 4, cx, cy + 6);
                g.strokeLine(cx + 7, cy - 4, cx + 7, cy + 6);
            }
            default -> { }
        }
    }

    private void drawShelf(Station s) {
        g.setFill(Color.rgb(62, 49, 37, 0.18));
        g.fillRoundRect(s.x + 4, s.y + 6, s.w, s.h, 8, 8);
        g.setFill(Color.web("#9e6945"));
        g.fillRoundRect(s.x, s.y, s.w, s.h, 8, 8);
        g.setFill(Color.web("#c48b5e"));
        g.fillRoundRect(s.x + 5, s.y + 5, s.w - 10, s.h - 13, 5, 5);
        for (int i = 0; i < 5; i++) {
            double x = s.x + 13 + i * 28;
            g.setFill(PRODUCT_COLORS[i]);
            g.fillRoundRect(x, s.y + 12, 17, 26, 4, 4);
            g.setFill(Color.rgb(255, 255, 255, 0.5));
            g.fillRect(x + 4, s.y + 16, 9, 3);
        }
        g.setFill(Color.web("#fff0d9"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("PET SUPPLIES", s.x + s.w / 2, s.y + s.h - 4);
    }

    private void drawDisplay(Station s) {
        g.setFill(Color.rgb(57, 57, 47, 0.18));
        g.fillRoundRect(s.x + 4, s.y + 6, s.w, s.h, 9, 9);
        g.setFill(Color.web("#527d78"));
        g.fillRoundRect(s.x, s.y, s.w, s.h, 9, 9);
        g.setFill(Color.web("#d9f0e2"));
        g.fillRoundRect(s.x + 5, s.y + 5, s.w - 10, s.h - 15, 6, 6);
        g.setFill(Color.web("#d87865"));
        g.fillOval(s.x + 18, s.y + 12, 23, 18);
        g.setFill(Color.web("#f1cb69"));
        g.fillOval(s.x + 69, s.y + 12, 20, 18);
        g.setFill(Color.web("#7ca4bf"));
        g.fillOval(s.x + 117, s.y + 12, 25, 18);
        g.setFill(Color.web("#fff5dc"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("ADOPTION DISPLAY", s.x + s.w / 2, s.y + s.h - 3);
    }

    private void drawEntrance(Station s) {
        g.setFill(Color.rgb(47, 56, 49, 0.18));
        g.fillRoundRect(s.x + 5, s.y + 7, s.w, s.h, 12, 12);
        g.setFill(Color.web("#719a8b"));
        g.fillRoundRect(s.x, s.y, s.w, s.h, 12, 12);
        g.setFill(Color.web("#d7f0e7"));
        g.fillRoundRect(s.x + 9, s.y + 8, s.w - 18, s.h - 15, 7, 7);
        g.setStroke(Color.web("#89aa9e"));
        g.setLineWidth(3);
        g.strokeLine(s.x + s.w / 2, s.y + 9, s.x + s.w / 2, s.y + s.h - 8);
        g.setFill(Color.web("#f4c968"));
        g.fillOval(s.x + s.w / 2 - 3, s.y + s.h / 2, 6, 6);
        g.setFill(Color.web("#fff5dc"));
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("FRONT DOOR", s.x + s.w / 2, s.y + s.h + 12);
    }

    // ----- Pets and other moving things -----

    /**
     * Draws a pet with its name tag above it. The tag shows the price and one bar per care stat
     * unlocked this shift, plus how much time the guest has left.
     */
    private void drawPet(Customer c, GameWorld w) {
        Pet p = c.pet;
        double cx = p.cx();
        double base = p.y + p.h;
        double tagY = Math.max(Entity.ROOM_TOP + 4, p.y - 101);
        g.setFill(Color.rgb(255, 250, 234, 0.96));
        g.fillRoundRect(cx - 59, tagY, 118, 103, 9, 9);
        g.setStroke(Color.web("#d2c8a9"));
        g.setLineWidth(1);
        g.strokeRoundRect(cx - 59, tagY, 118, 103, 9, 9);
        g.setFill(Color.web("#35433d"));
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 10));
        g.fillText(p.shortName(NAME_TAG_MAX_CHARS) + "  $" + c.payment, cx, tagY + 12);

        double xStart = cx - 52;
        int row = 0;
        statusBar(xStart, tagY + 17 + row * 13, "FOOD", p.hunger / 100, FOOD_COLOR);
        row++;
        statusBar(xStart, tagY + 17 + row * 13, "FUN", p.happiness / 100, FUN_COLOR);
        row++;
        if (w.shiftNumber >= 2) {
            statusBar(xStart, tagY + 17 + row * 13, "CLEAN", p.cleanliness / 100, CLEAN_COLOR);
            row++;
        }
        if (w.shiftNumber >= 3) {
            statusBar(xStart, tagY + 17 + row * 13, "GROOM", Math.max(p.cleanliness, p.happiness) / 100.0, Color.web("#c895d5"));
            row++;
        }
        if (w.shiftNumber >= 4) {
            statusBar(xStart, tagY + 17 + row * 13, "HEALTH", p.health / 100, HEALTH_COLOR);
            row++;
        }
        statusBar(xStart, tagY + 17 + row * 13, "TIME", c.timeLeft / c.totalTime, TIME_COLOR);

        g.setFill(Color.rgb(58, 52, 43, 0.16));
        g.fillOval(cx - 23, base - 2, 46, 10);
        switch (p.type) {
            case DOG -> drawDog(cx, base, Color.web("#d99352"), Color.web("#a96338"));
            case CAT -> drawCat(cx, base, Color.web("#abb1b8"), Color.web("#737b87"));
            case RACCOON -> drawRaccoon(cx, base);
            case SHEEP -> drawSheep(cx, base);
            case CHICKEN -> drawChicken(cx, base);
        }
        if (p.state != PetState.IDLE) {
            g.setFill(Color.web("#fff4dc"));
            g.fillRoundRect(cx - 34, base + 15, 68, 17, 8, 8);
            g.setFill(Color.web("#ae4e45"));
            g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 10));
            g.fillText(p.state.name() + "!", cx, base + 27);
        }
    }

    private void drawRaccoon(double cx, double base) {
        Color fur = Color.web("#92989b");
        Color dark = Color.web("#45494d");
        g.setStroke(dark);
        g.setLineWidth(7);
        g.beginPath();
        g.moveTo(cx + 16, base - 21);
        g.bezierCurveTo(cx + 39, base - 42, cx + 37, base - 5, cx + 22, base - 9);
        g.stroke();
        g.setStroke(fur);
        g.setLineWidth(3);
        g.strokeLine(cx + 24, base - 29, cx + 31, base - 22);
        g.strokeLine(cx + 28, base - 16, cx + 34, base - 11);
        g.setFill(fur);
        g.fillOval(cx - 20, base - 32, 40, 29);
        g.fillRoundRect(cx - 14, base - 13, 7, 15, 4, 4);
        g.fillRoundRect(cx + 8, base - 13, 7, 15, 4, 4);
        g.fillOval(cx - 16, base - 49, 32, 31);
        g.fillOval(cx - 18, base - 53, 12, 12);
        g.fillOval(cx + 6, base - 53, 12, 12);
        g.setFill(Color.web("#d39b8e"));
        g.fillOval(cx - 14, base - 51, 6, 6);
        g.fillOval(cx + 8, base - 51, 6, 6);
        g.setFill(dark);
        g.fillOval(cx - 15, base - 42, 30, 13);
        g.setFill(Color.WHITE);
        g.fillOval(cx - 9, base - 40, 5, 6);
        g.fillOval(cx + 4, base - 40, 5, 6);
        g.setFill(Color.web("#272c31"));
        g.fillOval(cx - 7, base - 38, 3, 4);
        g.fillOval(cx + 6, base - 38, 3, 4);
        g.fillOval(cx - 3, base - 30, 6, 4);
        g.setStroke(Color.web("#f4d36d"));
        g.setLineWidth(3);
        g.strokeLine(cx - 10, base - 19, cx + 10, base - 19);
        g.setFill(Color.web("#f4d36d"));
        g.fillOval(cx - 3, base - 18, 6, 6);
    }

    private void drawBull(Bull bull) {
        double cx = bull.cx();
        double cy = bull.cy();
        g.setFill(Color.rgb(52, 46, 38, 0.2));
        g.fillOval(cx - 18, cy + 18, 36, 10);
        g.setFill(Color.web("#7b4e37"));
        g.fillOval(cx - 15, cy - 16, 30, 24);
        g.setFill(Color.web("#d3a663"));
        g.fillOval(cx - 18, cy - 21, 36, 18);
        g.setFill(Color.web("#6e4332"));
        g.fillOval(cx - 18, cy - 20, 10, 8);
        g.fillOval(cx + 8, cy - 20, 10, 8);
        g.setFill(Color.web("#e4d3b7"));
        g.fillOval(cx - 9, cy - 13, 17, 12);
        g.setFill(Color.web("#2e2a2d"));
        g.fillOval(cx - 5, cy - 11, 4, 4);
        g.fillOval(cx + 5, cy - 11, 4, 4);
        g.setStroke(Color.web("#2e2a2d"));
        g.setLineWidth(2);
        g.strokeLine(cx - 4, cy - 4, cx + 4, cy - 4);
        g.setStroke(Color.web("#3f3127"));
        g.setLineWidth(4);
        g.strokeLine(cx - 18, cy + 9, cx - 24, cy + 17);
        g.strokeLine(cx + 18, cy + 9, cx + 24, cy + 17);
        g.strokeLine(cx - 12, cy + 18, cx - 11, cy + 26);
        g.strokeLine(cx + 12, cy + 18, cx + 11, cy + 26);
        g.setFill(Color.web("#7b4e37"));
        g.fillOval(cx - 20, cy - 18, 8, 10);
        g.fillOval(cx + 12, cy - 18, 8, 10);
        g.setFill(Color.web("#d3a663"));
        g.fillOval(cx - 28, cy - 2, 10, 12);
        g.fillOval(cx + 18, cy - 2, 10, 12);
        g.setFill(Color.web("#f6dba5"));
        g.fillOval(cx + 6, cy + 3, 9, 9);
        g.setFill(Color.web("#f6dba5"));
        g.fillOval(cx - 15, cy + 3, 9, 9);
    }

    private void drawSheep(double cx, double base) {
        Color wool = Color.web("#fff3dc");
        Color face = Color.web("#d9aa91");
        g.setFill(wool);
        g.fillOval(cx - 22, base - 35, 44, 31);
        g.fillOval(cx - 20, base - 43, 17, 18);
        g.fillOval(cx - 9, base - 49, 19, 20);
        g.fillOval(cx + 4, base - 42, 17, 18);
        g.fillRoundRect(cx - 14, base - 12, 7, 15, 4, 4);
        g.fillRoundRect(cx + 7, base - 12, 7, 15, 4, 4);
        g.setFill(face);
        g.fillOval(cx - 13, base - 45, 26, 28);
        g.fillOval(cx - 18, base - 41, 10, 9);
        g.fillOval(cx + 8, base - 41, 10, 9);
        g.setFill(Color.web("#fffdf5"));
        g.fillOval(cx - 8, base - 37, 5, 7);
        g.fillOval(cx + 3, base - 37, 5, 7);
        g.setFill(Color.web("#3d3b3a"));
        g.fillOval(cx - 6, base - 35, 2.5, 4);
        g.fillOval(cx + 5, base - 35, 2.5, 4);
        g.fillOval(cx - 2, base - 26, 4, 3);
        g.setStroke(Color.web("#a8816d"));
        g.setLineWidth(1.3);
        g.strokeArc(cx - 4, base - 25, 8, 6, 205, 130, javafx.scene.shape.ArcType.OPEN);
        g.setStroke(Color.web("#e5bf74"));
        g.setLineWidth(3);
        g.strokeLine(cx - 10, base - 19, cx + 10, base - 19);
        g.setFill(Color.web("#e5bf74"));
        g.fillOval(cx - 3, base - 18, 6, 6);
    }

    private void drawChicken(double cx, double base) {
        Color feather = Color.web("#f6cf62");
        g.setFill(feather);
        g.fillOval(cx - 18, base - 38, 36, 34);
        g.fillOval(cx - 13, base - 49, 27, 27);
        g.setFill(Color.web("#e9b64e"));
        g.fillOval(cx - 12, base - 29, 15, 12);
        g.setFill(Color.web("#fff9e9"));
        g.fillOval(cx - 8, base - 41, 6, 8);
        g.fillOval(cx + 3, base - 41, 6, 8);
        g.setFill(Color.web("#43372e"));
        g.fillOval(cx - 6, base - 38, 3, 5);
        g.fillOval(cx + 5, base - 38, 3, 5);
        g.setFill(Color.web("#ee8e4f"));
        g.beginPath();
        g.moveTo(cx - 3, base - 32);
        g.lineTo(cx + 8, base - 29);
        g.lineTo(cx - 3, base - 26);
        g.closePath();
        g.fill();
        g.setFill(Color.web("#d95d54"));
        g.fillOval(cx - 7, base - 54, 7, 9);
        g.fillOval(cx - 1, base - 58, 8, 12);
        g.fillOval(cx + 5, base - 53, 7, 8);
        g.setStroke(Color.web("#ee8e4f"));
        g.setLineWidth(2);
        g.strokeLine(cx - 7, base - 6, cx - 8, base - 1);
        g.strokeLine(cx + 7, base - 6, cx + 8, base - 1);
    }

    private void drawEgg(ChickenEgg egg) {
        double cx = egg.cx();
        double cy = egg.cy();
        g.setFill(Color.rgb(54, 45, 34, 0.2));
        g.fillOval(cx - 10, cy + 7, 21, 7);
        g.save();
        g.translate(cx, cy);
        g.rotate(-12);
        g.setFill(Color.web("#fff4d8"));
        g.fillOval(-8, -12, 16, 24);
        g.setStroke(Color.web("#c39b60"));
        g.setLineWidth(1.3);
        g.strokeOval(-8, -12, 16, 24);
        if (egg.hatchTimer < 7) {
            g.setStroke(Color.web("#b8824d"));
            g.setLineWidth(1.5);
            g.strokeLine(-4, -2, 0, 1);
            g.strokeLine(0, 1, -3, 5);
            g.strokeLine(0, 1, 4, -1);
        }
        g.restore();
        g.setFill(Color.web("#8a6040"));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 8));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("EGG", cx, cy + 3);
    }

    private void drawWool(WoolPile wool) {
        double x = wool.x;
        double y = wool.y;
        g.setFill(Color.rgb(54, 45, 34, 0.16));
        g.fillOval(x + 2, y + 12, 24, 7);
        g.setFill(Color.web("#fff4dd"));
        g.fillOval(x, y + 6, 14, 12);
        g.fillOval(x + 7, y + 2, 14, 15);
        g.fillOval(x + 14, y + 7, 12, 11);
        g.setStroke(Color.web("#cdbd9f"));
        g.setLineWidth(1);
        g.strokeOval(x + 7, y + 2, 14, 15);
        g.setFill(Color.web("#5b6355"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 7));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("E", x + 13, y + 14);
    }

    private void drawMuleta(Station s) {
        g.setFill(Color.rgb(62, 40, 28, 0.15));
        g.fillRoundRect(s.x + 3, s.y + 8, s.w, s.h, 8, 8);
        g.setFill(Color.web("#d83d3d"));
        g.fillRoundRect(s.x, s.y, s.w, s.h, 8, 8);
        g.setFill(Color.web("#f8d8d8"));
        g.fillRoundRect(s.x + 6, s.y + 10, s.w - 12, s.h - 20, 6, 6);
        g.setFill(Color.web("#b91f2d"));
        g.fillRoundRect(s.x + 12, s.y + 18, s.w - 24, (s.h - 32) / 2, 4, 4);
        g.setFill(Color.web("#fff6f4"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 7));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("MULETA", s.x + s.w / 2, s.y + s.h - 8);
    }

    private void drawDog(double cx, double base, Color fur, Color shade) {
        g.setStroke(shade);
        g.setLineWidth(5);
        g.beginPath();
        g.moveTo(cx + 15, base - 24);
        g.bezierCurveTo(cx + 30, base - 38, cx + 29, base - 18, cx + 24, base - 18);
        g.stroke();
        g.setFill(fur);
        g.fillOval(cx - 21, base - 33, 42, 30);
        g.setFill(shade);
        g.fillRoundRect(cx - 16, base - 12, 8, 15, 4, 4);
        g.fillRoundRect(cx + 7, base - 12, 8, 15, 4, 4);
        g.fillOval(cx - 14, base - 47, 31, 29);
        g.fillOval(cx - 20, base - 43, 11, 19);
        g.fillOval(cx + 11, base - 43, 11, 19);
        g.setFill(fur);
        g.fillOval(cx - 19, base - 46, 12, 20);
        g.fillOval(cx + 10, base - 46, 12, 20);
        g.setFill(Color.web("#f4d0aa"));
        g.fillOval(cx - 9, base - 34, 24, 13);
        g.setFill(Color.web("#352d2b"));
        g.fillOval(cx - 3, base - 34, 8, 6);
        g.setFill(Color.WHITE);
        g.fillOval(cx - 8, base - 43, 5, 6);
        g.fillOval(cx + 5, base - 43, 5, 6);
        g.setFill(Color.web("#302d2a"));
        g.fillOval(cx - 6, base - 41, 3, 4);
        g.fillOval(cx + 7, base - 41, 3, 4);
        g.setStroke(Color.web("#7b4241"));
        g.setLineWidth(1.5);
        g.strokeArc(cx - 3, base - 32, 11, 8, 205, 130, javafx.scene.shape.ArcType.OPEN);
        g.setFill(Color.web("#e66e73"));
        g.fillRoundRect(cx - 15, base - 20, 29, 4, 2, 2);
        g.setFill(Color.web("#f5ce61"));
        g.fillOval(cx - 2, base - 18, 6, 7);
    }

    private void drawCat(double cx, double base, Color fur, Color shade) {
        g.setStroke(shade);
        g.setLineWidth(5);
        g.beginPath();
        g.moveTo(cx + 16, base - 17);
        g.bezierCurveTo(cx + 34, base - 13, cx + 28, base - 35, cx + 22, base - 29);
        g.stroke();
        g.setFill(fur);
        g.fillOval(cx - 20, base - 31, 40, 28);
        g.fillRoundRect(cx - 14, base - 13, 7, 15, 4, 4);
        g.fillRoundRect(cx + 8, base - 13, 7, 15, 4, 4);
        g.fillOval(cx - 17, base - 48, 34, 32);
        g.beginPath();
        g.moveTo(cx - 17, base - 40);
        g.lineTo(cx - 15, base - 58);
        g.lineTo(cx - 3, base - 48);
        g.closePath();
        g.fill();
        g.beginPath();
        g.moveTo(cx + 17, base - 40);
        g.lineTo(cx + 15, base - 58);
        g.lineTo(cx + 3, base - 48);
        g.closePath();
        g.fill();
        g.setFill(Color.web("#dc9e9b"));
        g.beginPath();
        g.moveTo(cx - 14, base - 45);
        g.lineTo(cx - 14, base - 53);
        g.lineTo(cx - 7, base - 48);
        g.closePath();
        g.fill();
        g.beginPath();
        g.moveTo(cx + 14, base - 45);
        g.lineTo(cx + 14, base - 53);
        g.lineTo(cx + 7, base - 48);
        g.closePath();
        g.fill();
        g.setFill(Color.web("#d8bd8c"));
        g.fillOval(cx - 12, base - 38, 9, 12);
        g.fillOval(cx + 3, base - 38, 9, 12);
        g.setFill(Color.web("#39534b"));
        g.fillOval(cx - 9, base - 36, 3, 8);
        g.fillOval(cx + 6, base - 36, 3, 8);
        g.setFill(Color.web("#d77a84"));
        g.fillOval(cx - 2, base - 29, 5, 4);
        g.setStroke(shade);
        g.setLineWidth(1);
        g.strokeLine(cx - 3, base - 25, cx - 14, base - 23);
        g.strokeLine(cx + 3, base - 25, cx + 14, base - 23);
        g.strokeLine(cx - 3, base - 23, cx - 13, base - 19);
        g.strokeLine(cx + 3, base - 23, cx + 13, base - 19);
        g.setStroke(Color.web("#e8b55e"));
        g.setLineWidth(4);
        g.strokeLine(cx - 12, base - 19, cx + 12, base - 19);
        g.setFill(Color.web("#f7d16b"));
        g.fillOval(cx - 3, base - 18, 6, 6);
    }

    /** A labeled bar of 5 segments. pct (0 to 1) fills whole segments, and the last one partly. */
    private void statusBar(double x, double y, String label, double pct, Color color) {
        double labelWidth = 31;
        double segmentWidth = 13;
        double segmentHeight = 8;
        double gap = 2;
        double fill = Math.max(0, Math.min(1, pct));

        g.setFill(Color.web("#24312d"));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 7));
        g.setTextAlign(TextAlignment.LEFT);
        g.fillText(label, x, y + 7);
        for (int i = 0; i < 5; i++) {
            double segmentX = x + labelWidth + i * (segmentWidth + gap);
            g.setFill(Color.web("#d7d2c2"));
            g.fillRoundRect(segmentX, y, segmentWidth, segmentHeight, 3, 3);
            if (fill >= (i + 1) / 5.0) {
                g.setFill(color);
                g.fillRoundRect(segmentX, y, segmentWidth, segmentHeight, 3, 3);
            } else if (fill > i / 5.0) {
                g.setFill(color);
                g.fillRoundRect(segmentX, y, segmentWidth * (fill * 5 - i), segmentHeight, 3, 3);
            }
        }
    }

    private void drawPlayer(Player pl) {
        double cx = pl.cx();
        double y = pl.y;
        g.setFill(Color.rgb(45, 50, 45, 0.2));
        g.fillOval(cx - 21, y + pl.h - 1, 42, 10);
        g.setStroke(Color.web("#344a58"));
        g.setLineWidth(5);
        g.strokeLine(cx - 7, y + 28, cx - 9, y + 40);
        g.strokeLine(cx + 7, y + 28, cx + 9, y + 40);
        g.setStroke(Color.web("#f0bd91"));
        g.setLineWidth(4);
        g.strokeLine(cx - 11, y + 18, cx - 18, y + 27);
        g.strokeLine(cx + 11, y + 18, cx + 18, y + 25);
        g.setFill(Color.web("#e46f58"));
        g.fillRoundRect(cx - 13, y + 14, 26, 20, 8, 8);
        g.setFill(Color.web("#f0bd91"));
        g.fillOval(cx - 10, y + 1, 20, 20);
        g.setFill(Color.web("#513b36"));
        g.fillOval(cx - 11, y, 22, 9);
        g.fillOval(cx - 11, y + 4, 5, 8);
        g.setFill(Color.web("#27343a"));
        g.fillOval(cx - 5, y + 10, 2.5, 3);
        g.fillOval(cx + 3, y + 10, 2.5, 3);
        g.setStroke(Color.web("#98564a"));
        g.setLineWidth(1.2);
        g.strokeArc(cx - 3, y + 12, 7, 5, 205, 130, javafx.scene.shape.ArcType.OPEN);
        g.setFill(Color.web("#f7d36f"));
        g.fillRoundRect(cx - 8, y + 20, 16, 12, 4, 4);
        if (pl.carrying != ItemType.NONE) {
            g.setFill(itemColor(pl.carrying));
            g.fillRoundRect(cx + 12, y - 1, 75, 20, 9, 9);
            if (pl.carrying == ItemType.BRUSH) {
                g.setFill(FUN_COLOR);
                g.fillRoundRect(cx + 78, y - 1, 9, 20, 8, 8);
            }
            g.setFill(Color.web("#35433d"));
            g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(pl.carrying.name(), cx + 49, y + 12);
        }
    }

    private Color itemColor(ItemType item) {
        return switch (item) {
            case FOOD -> FOOD_COLOR;
            case TOY -> FUN_COLOR;
            case BRUSH -> CLEAN_COLOR;
            case BATH -> CLEAN_COLOR;
            case MEDICINE -> HEALTH_COLOR;
            case WOOL -> Color.web("#fff4dd");
            case MULETA -> Color.web("#d83d3d");
            case NONE -> Color.web("#fff7e2");
        };
    }

    // ----- Top bar, notices and overlays -----

    /** The top bar: shift number, clock, money and goal, carried item, pet count, key hints. */
    private void drawHud(GameWorld w, boolean musicEnabled) {
        g.setFill(Color.web("#263b38"));
        g.fillRect(0, 0, Entity.ROOM_W, Entity.ROOM_TOP);
        g.setFill(Color.web("#3d5a50"));
        g.fillRect(0, 65, Entity.ROOM_W, 5);
        g.setFill(Color.web("#f5cf68"));
        g.fillRoundRect(16, 15, 69, 39, 10, 10);
        g.setFill(Color.web("#2a403a"));
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 10));
        g.fillText("SHIFT", 50, 29);
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 15));
        g.fillText(String.valueOf(Math.max(1, w.shiftNumber)), 50, 46);

        int t = (int) Math.ceil(w.timeLeft);
        g.setFill(Color.WHITE);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 16));
        g.fillText(String.format("%d:%02d", t / 60, t % 60), 100, 30);
        g.setFill(Color.web("#c8d8ce"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("SHIFT CLOCK", 100, 48);
        g.setFill(Color.web("#172623"));
        g.fillRoundRect(154, 19, 174, 18, 8, 8);
        g.setStroke(Color.web("#f5cf68"));
        g.setLineWidth(2);
        g.strokeRoundRect(154, 19, 174, 18, 8, 8);
        double pct = Math.max(0, Math.min(1, w.timeLeft / GameWorld.SHIFT_SECONDS));
        g.setFill(pct < 0.25 ? Color.web("#f16b59") : Color.web("#7bd4a8"));
        g.fillRoundRect(157, 22, 168 * pct, 12, 6, 6);

        g.setFill(Color.web("#f5cf68"));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 17));
        g.fillText("$" + w.money, 359, 31);
        g.setFill(Color.web("#c8d8ce"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("EARN $" + w.shiftEarnings + "/$" + w.goalForShift(Math.max(1, w.shiftNumber)), 350, 48);
        g.setFill(Color.web("#516c60"));
        g.fillRoundRect(425, 17, 1.5, 38, 1, 1);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 11));
        g.fillText("CARRY", 444, 28);
        g.setFill(itemColor(w.player.carrying));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 13));
        g.fillText(w.player.carrying == ItemType.NONE ? "EMPTY" : w.player.carrying.name(), 444, 47);
        g.setFill(Color.web("#516c60"));
        g.fillRoundRect(596, 17, 1.5, 38, 1, 1);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 11));
        g.fillText("PETS " + w.customers.size() + "/" + GameWorld.MAX_PETS, 615, 29);
        g.setFill(Color.web("#c8d8ce"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("E: CARE / PICKUP   SPACE: DROP", 615, 47);
        g.setFill(Color.web("#f5cf68"));
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 10));
        g.fillText("M  MUSIC " + (musicEnabled ? "ON" : "OFF"), 805, 31);
        g.setFill(Color.web("#c8d8ce"));
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 9));
        g.fillText("WASD / ARROWS", 805, 48);
    }

    private void drawNotices() {
        g.setTextAlign(TextAlignment.RIGHT);
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 13));
        double y = 89;
        for (Notice n : notices) {
            g.setFill(Color.rgb(38, 59, 56, Math.min(0.94, n.ttl)));
            g.fillRoundRect(Entity.ROOM_W - 355, y - 15, 337, 24, 9, 9);
            g.setFill(Color.rgb(255, 250, 234, Math.min(1, n.ttl)));
            g.fillText(n.text, Entity.ROOM_W - 28, y + 1);
            y += 29;
        }
    }

    /** Darkens the screen and shows the right message for every state except RUNNING. */
    private void drawOverlay(GameWorld w) {
        if (w.status == GameStatus.RUNNING) return;
        g.setFill(Color.rgb(24, 39, 36, 0.83));
        g.fillRect(0, 0, Entity.ROOM_W, Entity.ROOM_H);
        g.setFill(Color.web("#fff5dc"));
        g.setTextAlign(TextAlignment.CENTER);
        if (w.status == GameStatus.PAUSED && w.tutorialMessage != null) {
            title("NEW MECHANIC!", 220);
            // Long tutorial messages are wrapped so they don't run off the screen
            double y = 290;
            for (String text : TextHelper.wrap(w.tutorialMessage, OVERLAY_MAX_CHARS)) {
                line(text, y);
                y += 28;
            }
            line("Click to get back to work and keep the shop running.", y + 22);
            return;
        }
        switch (w.status) {
            case READY -> {
                title("PET PANIC!", 196);
                line("Run the shop, care for every guest, and earn $" + w.goalForShift(1) + " this shift.", 258);
                line("Only dogs and cats are available in shift 1. Later shifts unlock sheep, raccoons, and chickens.", 291);
                line("WASD / arrows move   E interact   SPACE drop   ESC pause   M music", 324);
                line("Raccoons swipe fun. Pick up sheep wool with E and drop it in the wool bin.", 357);
                line("Avoid chicken eggs: they hatch if ignored, or cost $25 if you step on them.", 390);
                line("Bath unlocks shift 2, brush shift 3, medicine and the muleta unlock at shift 4.", 423);
                line("Difficulty: " + w.difficultyName() + "   (press 1 Easy, 2 Normal, 3 Hard)", 455);
                line("Press ENTER to start shift 1", 485);
            }
            case PAUSED -> { title("PAUSED", 275); line("Click to get back to work", 330); }
            case WON -> {
                title("SHIFT COMPLETE!", 170);
                drawShop(w);
            }
            case VICTORY -> {
                title("YOU WIN!", 205);
                line("You beat all " + GameWorld.FINAL_SHIFT + " shifts on " + w.difficultyName() + "!", 270);
                line("Last shift: earned $" + w.shiftEarnings + " of $" + w.goalForShift(w.shiftNumber)
                        + "   Wallet: $" + w.money, 310);
                line("Thanks for running the pet shop!", 350);
            }
            case LOST -> {
                title("GAME OVER", 205);
                line("Shift " + w.shiftNumber + "   Earned $" + w.shiftEarnings + " of $"
                        + w.goalForShift(w.shiftNumber), 275);
                line("You missed the goal. The shop is closed.", 330);
            }
            default -> { }
        }
    }

    /** The end-of-shift summary and upgrade shop. */
    private void drawShop(GameWorld w) {
        String summary = "Shift " + w.shiftNumber + "   Earned $" + w.shiftEarnings + " of $"
                + w.goalForShift(w.shiftNumber) + "   Pets served: " + w.served;
        if (w.bestGuestName != null) summary += "   Top guest: " + w.bestGuestName + " ($" + w.bestPayout + ")";
        line(summary, 218);
        line("Wallet: $" + w.money + "     SHOP - buy upgrades for your next shift", 262);
        line("1  Extra time +15 seconds  -  $" + GameWorld.EXTRA_TIME_COST, 318);
        line("2  Premium supplies +10% payments  -  $" + GameWorld.PREMIUM_SUPPLIES_COST, 354);
        line("3  Safety net blocks one bull hit  -  $" + GameWorld.SAFETY_NET_COST, 390);
        if (w.shopMessage != null) line(w.shopMessage, 424);
        line("Press ENTER to start the next shift", 456);
    }

    private void title(String s, double y) {
        g.setFont(Font.font("Avenir Next", FontWeight.EXTRA_BOLD, 48));
        g.fillText(s, Entity.ROOM_W / 2, y);
    }

    private void line(String s, double y) {
        g.setFont(Font.font("Avenir Next", FontWeight.BOLD, 16));
        g.fillText(s, Entity.ROOM_W / 2, y);
    }
}
