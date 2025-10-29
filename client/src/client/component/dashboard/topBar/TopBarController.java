package client.component.dashboard.topBar;


import client.component.dashboard.DashboardController;
import client.component.dashboard.topBar.fileLoading.FileLoadingDialog;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;
import com.google.gson.Gson;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import logic.loading.LoadResult;
import okhttp3.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

/**
 * Controller for the top bar section in the Dashboard.
 * Handles user name display, file loading, and credits management.
 */
public class TopBarController {

    private DashboardController mainController;
    private static Path lastDir = null;

    // === FXML Elements ===
    @FXML private Label userNameLbl;
    @FXML private TextField fileTextField;
    @FXML private Label availableCreditsLbl;
    @FXML private TextField chargeCreditsTextF;
    @FXML private Button loadFileBtn;
    @FXML private Button chargeCreditsBtn;

    // === Initialization ===
    @FXML
    private void initialize() {
        availableCreditsLbl.setText("0");
        //userNameLbl.setText("Guest");  // אפשר לעדכן מבחוץ אח"כ
    }

    public void setMainController(DashboardController mainController) {
        this.mainController = mainController;
        availableCreditsLbl.textProperty().bind(mainController.creditsProperty().asString());
        chargeCreditsTextF.setTextFormatter(integerFormatter());
    }

    public void setFileTextField(String text) {
        fileTextField.setText(text);
    }

    private TextFormatter<String> integerFormatter() {
        UnaryOperator<TextFormatter.Change> filter = change -> {
            String newText = change.getControlNewText();
            if (newText.matches("\\d*")) return change;
            return null;
        };
        return new TextFormatter<>(filter);
    }



    @FXML
    private void onLoadFileBtnListener() {
        File file = pickXmlFile();
        if (file == null) return;

        if (!file.getName().toLowerCase().endsWith(".xml")) {
            showError("Please choose an XML file.");
            return;
        }
        if (file.length() == 0) {
            showError("Selected file is empty.");
            return;
        }

        FileLoadingDialog progress = new FileLoadingDialog(
                fileTextField.getScene().getWindow(), "Loading Program"
        );
        progress.show();
        progress.startLoading("Uploading…");

        RequestBody fileBody = RequestBody.create(
                file, MediaType.parse("application/xml")
        );
        RequestBody form = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", file.getName(), fileBody)
                .build();

        Request req = new Request.Builder()
                .url(ConstantsClient.LOAD_FILE_PAGE)
                .post(form)
                .build();

        HttpClientUtil.getClient().newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // 🔹 שינוי 2: להציג שגיאה ואז לסגור (יכבד זמן מינימום + פייד אאוט)
                Platform.runLater(() -> {
                    progress.finishError("Network error: " + e.getMessage());
                    progress.close();
                });
            }

            @Override
            public void onResponse(Call call, Response resp) throws IOException {
                try (resp) {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (!resp.isSuccessful()) {
                        Platform.runLater(() -> {
                            progress.finishError("HTTP " + resp.code() + (body.isEmpty() ? "" : " – " + body));
                            progress.close();
                        });
                        return;
                    }

                    LoadResult report = new Gson().fromJson(body, LoadResult.class);

                    Platform.runLater(() -> {
                        if (report != null && report.isSuccess()) {
                            fileTextField.setText(file.getAbsolutePath());
                            progress.finishSuccess("Loaded successfully.");
                            progress.close();
                        } else {
                            String msg = (report != null ? report.getMessage() : "Invalid server response");
                            progress.finishError(msg);
                            progress.close();
                        }
                    });
                }
            }
        });
    }


    private File pickXmlFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select program XML file");
        fc.getExtensionFilters().setAll(
                new FileChooser.ExtensionFilter("XML files (*.xml)", "*.xml")
        );
        if (lastDir != null && Files.isDirectory(lastDir)) {
            fc.setInitialDirectory(lastDir.toFile());
        }

        File chosen = fc.showOpenDialog(userNameLbl.getScene().getWindow());
        if (chosen != null) {
            lastDir = chosen.toPath().getParent();
        }
        return chosen;
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }


    @FXML void onChargeCreditsBtnListener(ActionEvent event) {
        String chargeCredits = chargeCreditsTextF.getText();
        if(chargeCredits!=null && !chargeCredits.equals("")) {
            long chargeCreditsNumber = Long.parseLong(chargeCredits);
            this.mainController.addCredits(chargeCreditsNumber);
        }
        chargeCreditsTextF.clear();
    }

    // === Utility methods (optional) ===

    /** לעדכון שם המשתמש מבחוץ (למשל אחרי לוגין) */
    public void setUserName(String name) {
        userNameLbl.setText(name);
    }

    /** לעדכון הקרדיטים מבחוץ */
    public void setAvailableCredits(int credits) {
        availableCreditsLbl.setText(String.valueOf(credits));
    }

    /** לקבלת סך הקרדיטים הנוכחי */
    public int getAvailableCredits() {
        try {
            return Integer.parseInt(availableCreditsLbl.getText());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public String getUserName() {
        return this.userNameLbl.getText();
    }

}