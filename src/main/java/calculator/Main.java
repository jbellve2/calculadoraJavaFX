package calculator;

import java.io.InputStream;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * Application launcher: loads the calculator FXML, builds the scene, attaches the
 * stylesheet and loads the DSEG7 7-segment font before the window is shown.
 */
public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        InputStream fontStream = Main.class.getResourceAsStream("/fonts/DSEG7Classic-Bold.ttf");
        if (fontStream != null) {
            try {
                Font.loadFont(fontStream, 12);
            } finally {
                fontStream.close();
            }
        }
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/calculator.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 420, 640);
        // The root pane collects the physical key presses (see calculator.fxml): a Scene
        // only delivers a key event while it has a focus owner, so the root takes the
        // focus before the window opens and every key typed reaches the controller.
        root.requestFocus();
        scene.getStylesheets().add(Main.class.getResource("/styles/calculator.css").toExternalForm());
        stage.setTitle("Calculadora Casio MS-80VER II");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
