package game;

import entities.Entity;
import enums.GameStatus;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import ui.GameRenderer;
import java.util.HashSet;
import java.util.Set;

/**
 * Starts the game: opens the window, turns key presses into game actions, and runs the
 * game loop (update the world, then draw it) about 60 times a second.
 */
public class Main extends Application {
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(Entity.ROOM_W, Entity.ROOM_H);
        GameWorld world = new GameWorld();
        GameRenderer renderer = new GameRenderer(canvas.getGraphicsContext2D());
        BackgroundMusic music = new BackgroundMusic();
        music.start();
        Set<KeyCode> down = new HashSet<>();

        StackPane root = new StackPane(canvas);
        root.setStyle("-fx-background-color: #263b38;");
        Scene scene = new Scene(root, Color.web("#263b38"));
        // One-press actions. A held key only triggers once; keys with no action are ignored.
        scene.setOnKeyPressed(e -> {
            KeyCode k = e.getCode();
            if (!down.add(k)) return;
            switch (k) {
                case ENTER -> {
                    if (world.status == GameStatus.READY || world.status == GameStatus.WON) world.start();
                }
                case E -> world.interact();
                case SPACE -> world.drop();
                case ESCAPE -> world.togglePause();
                case DIGIT1 -> { world.setDifficulty(1); world.buyShopItem(1); }
                case DIGIT2 -> { world.setDifficulty(2); world.buyShopItem(2); }
                case DIGIT3 -> { world.setDifficulty(3); world.buyShopItem(3); }
                case F11 -> stage.setFullScreen(!stage.isFullScreen());
                case M -> music.toggle();
                default -> { }
            }
        });
        // Click to resume from the pause or tutorial screen
        scene.setOnMouseClicked(e -> {
            if (world.status == GameStatus.PAUSED) world.togglePause();
        });
        scene.setOnKeyReleased(e -> down.remove(e.getCode()));
        stage.setOnHidden(e -> music.close());

        // Game loop. dt is capped at 0.05 s so a slow frame can't make things jump through walls.
        new AnimationTimer() {
            long last = 0;
            @Override
            public void handle(long now) {
                if (last == 0) last = now;
                double dt = Math.min(0.05, (now - last) / 1e9);
                last = now;
                double dx = (pressed(down, KeyCode.D, KeyCode.RIGHT) ? 1 : 0) - (pressed(down, KeyCode.A, KeyCode.LEFT) ? 1 : 0);
                double dy = (pressed(down, KeyCode.S, KeyCode.DOWN) ? 1 : 0) - (pressed(down, KeyCode.W, KeyCode.UP) ? 1 : 0);
                world.setMove(dx, dy);
                world.update(dt);
                renderer.pushEvents(world);
                renderer.tick(dt);
                renderer.draw(world, music.isEnabled());
            }
        }.start();

        stage.setTitle("PET PANIC!");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.show();
        // Scale the 900x600 game to fit the window without stretching it
        canvas.scaleXProperty().bind(Bindings.createDoubleBinding(
            () -> Math.min(scene.getWidth() / Entity.ROOM_W, scene.getHeight() / Entity.ROOM_H),
            scene.widthProperty(), scene.heightProperty()));
        canvas.scaleYProperty().bind(canvas.scaleXProperty());
    }

    private static boolean pressed(Set<KeyCode> down, KeyCode a, KeyCode b) {
        return down.contains(a) || down.contains(b);
    }

    public static void main(String[] args) { launch(args); }
}
