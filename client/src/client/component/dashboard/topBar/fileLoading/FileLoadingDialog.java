package client.component.dashboard.topBar.fileLoading;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * תיבת דיאלוג פשוטה שמציגה התקדמות בזמן טעינת קובץ,
 * עם זמן תצוגה מינימלי ופייד עדין כדי שלא ייעלם מהר מדי.
 */
public class FileLoadingDialog {

    private final Stage stage;
    private final Label statusLabel;
    private final ProgressIndicator progressIndicator;

    // מוסיפים מינימום זמן תצוגה
    private static final long MIN_SHOW_MS = 1100;
    private long shownAtMs = 0;

    public FileLoadingDialog(Window owner, String title) {
        stage = new Stage();
        stage.setTitle(title);
        stage.initModality(Modality.WINDOW_MODAL);
        if (owner != null)
            stage.initOwner(owner);
        stage.setResizable(false);

        progressIndicator = new ProgressIndicator();
        progressIndicator.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
        progressIndicator.setPrefSize(50, 50);

        statusLabel = new Label("Preparing...");
        statusLabel.setWrapText(true);

        HBox content = new HBox(15, progressIndicator, statusLabel);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(15));

        VBox root = new VBox(content);
        root.setPadding(new Insets(10));
        root.setAlignment(Pos.CENTER);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        Scene scene = new Scene(root, 350, 120);
        stage.setScene(scene);
        scene.getRoot().setOpacity(0);
    }

    /** מציג את הדיאלוג */
    public void show() {
        Platform.runLater(() -> {
            shownAtMs = System.currentTimeMillis();
            stage.show();
            FadeTransition fadeIn = new FadeTransition(Duration.millis(150), stage.getScene().getRoot());
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
    }

    /** משנה את הודעת הטעינה הראשית */
    public void startLoading(String message) {
        Platform.runLater(() -> {
            statusLabel.setText(message);
            progressIndicator.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
        });
    }

    /** מציג הודעת הצלחה */
    public void finishSuccess(String message) {
        Platform.runLater(() -> {
            progressIndicator.setProgress(1.0);
            statusLabel.setText("✅ " + message);
        });
    }

    /** מציג הודעת שגיאה */
    public void finishError(String message) {
        Platform.runLater(() -> {
            progressIndicator.setProgress(0);
            statusLabel.setText("❌ " + message);
            //Alert alert = new Alert(Alert.AlertType.ERROR);
            //alert.setHeaderText("Error");
            //alert.setContentText(message);
            //alert.initOwner(stage);
            //alert.show();
        });
    }

    /** סוגר את הדיאלוג (עם כיבוד זמן תצוגה מינימלי ופייד אאוט עדין) */
    public void close() {
        Platform.runLater(() -> {
            long elapsed = System.currentTimeMillis() - shownAtMs;
            long delay = Math.max(0, MIN_SHOW_MS - elapsed);

            PauseTransition waitMin = new PauseTransition(Duration.millis(delay));
            waitMin.setOnFinished(e -> {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(120), stage.getScene().getRoot());
                fadeOut.setFromValue(1);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(ev -> stage.close());
                fadeOut.play();
            });
            waitMin.play();
        });
    }
}
