package client.component.login;

import client.component.dashboard.DashboardController;
import client.component.execution.topBar.TopBarController;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;

import java.io.IOException;

public class LoginController {

    @FXML
    public TextField userNameTextField;

    @FXML
    public Label errorMessageLabel;
    @FXML private Button loginButton;

    private final StringProperty errorMessageProperty = new SimpleStringProperty();

    private volatile boolean loginInFlight = false;


    @FXML
    public void initialize() {
        errorMessageLabel.textProperty().bind(errorMessageProperty);
        Platform.runLater(() -> {
            Stage stage = (Stage) userNameTextField.getScene().getWindow();
            stage.sizeToScene();
        });

    }


    @FXML
    private void loginButtonClicked(ActionEvent event) {
        if (loginInFlight) return;

        final String userName = userNameTextField.getText() == null
                ? "" : userNameTextField.getText().trim();

        if (userName.isEmpty()) {
            errorMessageProperty.set("User name is empty. You can't login with empty user name");
            return;
        }

        // בדקי שה-URL באמת מלא ותקין (http/https+host+port)
        final String finalUrl = HttpUrl.parse(ConstantsClient.LOGIN_PAGE)
                .newBuilder()
                .addQueryParameter("username", userName)
                .build()
                .toString();

        loginInFlight = true;
        loginButton.setDisable(true);
        errorMessageProperty.set("");

        HttpClientUtil.runAsync(finalUrl, new okhttp3.Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Platform.runLater(() -> {
                    errorMessageProperty.set("Network error: " + e.getMessage());
                    loginButton.setDisable(false);
                    loginInFlight = false;
                });
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) {
                String body = "";
                try {
                    body = (response.body() != null) ? response.body().string() : "";
                    final boolean ok = response.isSuccessful();
                    final int code = response.code();
                    final String errorMsg = !ok ? ("HTTP " + code + (body.isEmpty() ? "" : " – " + body)) : "";

                    Platform.runLater(() -> {
                        if (!ok) {
                            errorMessageProperty.set("Something went wrong: " + errorMsg);
                            loginButton.setDisable(false);
                            loginInFlight = false;
                            return;
                        }

                        // הצלחה
                        errorMessageProperty.set("Login Successful");
                        try {
                            switchToDashBoard(userName); // ראי מימוש למטה
                        } catch (Exception ex) {
                            ex.printStackTrace(); // תראי למה נפל
                            errorMessageProperty.set("Navigation failed: " + ex.getMessage());
                            loginButton.setDisable(false);
                            loginInFlight = false;
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        errorMessageProperty.set("Response handling error: " + ex.getMessage());
                        loginButton.setDisable(false);
                        loginInFlight = false;
                    });
                } finally {
                    response.close(); // תמיד לסגור
                }
            }
        });
    }

    private void switchToDashBoard(String userName) throws IOException {
        // טוען את ה-FXML של הדשבורד
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/client/component/dashboard/dashboard.fxml")
        );
        Parent root = loader.load();

        // אם את רוצה להעביר את שם המשתמש לקונטרולר של הדשבורד
        DashboardController controller = loader.getController();
        controller.initializeUser(userName);


        // קחי את ה-Stage הנוכחי
        Stage stage = (Stage) loginButton.getScene().getWindow();


        // יוצרת סצנה חדשה לפי הגודל שמוגדר ב-FXML עצמו
        Scene scene = new Scene(root);
        stage.setScene(scene);

        // מיישם CSS וגודל אוטומטי לפי התוכן
        root.applyCss();
        root.autosize();
        stage.sizeToScene();  // ⚡ מתאים את הגודל לפי ה-FXML
        stage.setHeight(600);
        stage.centerOnScreen(); // מציב את החלון במרכז המסך
        stage.setResizable(true);

        stage.setOnCloseRequest(e -> Platform.exit());

        stage.show();
        stage.setTitle("Dashboard");
        controller.getTopBar().setFileTextField("No program file was loaded in the system");
    }




}
