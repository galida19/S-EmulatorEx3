package client.component.dashboard;

import client.component.dashboard.topBar.TopBarController;
import client.component.dashboard.users.UsersController;
import client.component.dashboard.programFunctions.ProgramFunctionsController;

import client.component.execution.MainExecutionController;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dto.HistoryRow;
import dto.UserRow;
import javafx.application.Platform;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import logic.execution.ExecutionRunDto;
import logic.function.FunctionDto;
import logic.function.ProgramFunctionDto;
import logic.program.ProgramDescription;
import okhttp3.*;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.List;

/**
 * מאחד את ה-TopBar, Users, Programs&Functions.
 * מאפשר גישה לקונטרולרים המוכללים דרך fx:include.
 */
public class DashboardController {

    private boolean isNewUser;
    private String selectedUser = null;
    @FXML private ScrollPane systemScrollPane;
    private javafx.animation.Timeline historyTimer;
    private boolean historyReqInFlight = false;
    private String historyUser = null;

    // שמות השדות חייבים להיות fx:id + "Controller"
    @FXML private TopBarController topBarController;
    @FXML private UsersController usersController;
    @FXML private ProgramFunctionsController programFunctionsController;
    private final LongProperty credits = new SimpleLongProperty(0);

    private java.util.List<HistoryRow> currentHistory;
  private MainExecutionController executionController;

    @FXML
    private void initialize() {
        if (usersController != null) {
            usersController.setMainController(this);
        }
        if (topBarController != null) {
            topBarController.setMainController(this);
        }
        if (programFunctionsController != null) {
            programFunctionsController.setMainController(this);
        }


        startHistoryAutoRefreshFor(null);
    }

    public TopBarController getTopBar()
    {
        return topBarController;
    }

    public void setExecutionController(MainExecutionController executionController) {
        this.executionController = executionController;
        if (this.executionController != null) {
            this.executionController.setMainController(this);   // <<< חשוב!
            System.out.println("[DASHBOARD] executionController wired to dashboard");
        }
    }

    public void addCredits(long delta) {
        credits.set(credits.get() + delta);
        String username = topBarController.getUserName();
        usersController.updateCredits(username, credits.get());
    }

    public void setCredits(long value) {
        credits.set(value);
        String username = topBarController.getUserName();
        usersController.updateCredits(username, credits.get());

    }

    public LongProperty creditsProperty() { return credits; }

    public void setUserName(String name) {
        if (topBarController != null) topBarController.setUserName(name);
    }

    public UsersController getUsersController() { return usersController; }
    public ProgramFunctionsController getProgramsFunctionsController() { return programFunctionsController; }
    public TopBarController getTopBarController() { return topBarController; }

    public void initializeUser(String username) {
        this.topBarController.setUserName(username);
        this.selectedUser = username;
        startHistoryAutoRefreshFor(username);

    }
        //usersController.refreshUsersNowAndHighlight(username);


//    public void startHistoryAutoRefresh() {
//        if (historyTimer != null) historyTimer.stop();
//
//        fetchHistory(selectedUser /* null => שלי */);
//
//        historyTimer = new javafx.animation.Timeline(
//                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2),
//                        e -> fetchHistory(selectedUser /* null => שלי */))
//        );
//        historyTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
//        historyTimer.play();
//    }
//
//    // אופציונלי: לעצור כשעוזבים דשבורד
//    public void stopHistoryAutoRefresh() {
//        if (historyTimer != null) {
//            historyTimer.stop();
//            historyTimer = null;
//        }
//    }

    public void onUserSelectedListener(UserRow username) {
        if (username == null) {
            selectedUser = null;
        } else {
            selectedUser = username.getName();
        }
        // רענון מיידי עכשיו; הפולינג כבר ירוץ לבד כל 2 שניות
        fetchHistory(selectedUser);
    }

//

    // === DashboardController ===


    /** מפעיל פולינג היסטוריה כל 2 שניות עבור user מסוים.
     *  אם user == null נרענן את ההיסטוריה של המשתמש המחובר (שלך).
     */
    public void startHistoryAutoRefreshFor(String user) {
        // עוצרים טיימר קודם אם רץ
        stopHistoryAutoRefresh();

        this.historyUser = user; // יכול להיות null => שלי
        // רענון מיידי עכשיו
        fetchHistory(this.historyUser);

        historyTimer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2),
                        e -> fetchHistory(this.historyUser))
        );
        historyTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        historyTimer.play();
    }

    /** עצירת הפולינג (למשל בעת עזיבת מסך) */
    public void stopHistoryAutoRefresh() {
        if (historyTimer != null) {
            historyTimer.stop();
            historyTimer = null;
        }
    }

    /** מביא מהשרת את ההיסטוריה של user (או של המשתמש שלי אם null) ומעדכן את ה־UsersController */
    private void fetchHistory(String userOrNull) {
        if (historyReqInFlight) return;
        historyReqInFlight = true;

        // אם לא הועבר user – ניקח את שלי (שם המשתמש שמופיע ב־TopBar)
        String user = (userOrNull == null || userOrNull.isBlank()) ? getUserName() : userOrNull;

        String url = okhttp3.HttpUrl
                .parse(client.utils.constantsClient.ConstantsClient.HISTORY_RUN_SERVLET)
                .newBuilder()
                .addQueryParameter("username", user)
                .build()
                .toString();

        client.utils.http.HttpClientUtil.runAsync(url, new okhttp3.Callback() {
            @Override public void onFailure(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                            @org.jetbrains.annotations.NotNull java.io.IOException e) {
                historyReqInFlight = false;
            }

            @Override public void onResponse(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                             @org.jetbrains.annotations.NotNull okhttp3.Response response) throws java.io.IOException {
                try (response) {
                    if (!response.isSuccessful() || response.body() == null) return;

                    String json = response.body().string();
                    com.google.gson.Gson gson = new com.google.gson.Gson();
                    java.util.List<dto.HistoryRow> rows =
                            gson.fromJson(json, new com.google.gson.reflect.TypeToken<java.util.List<dto.HistoryRow>>(){}.getType());

                    // האם התחלף המשתמש שעבורו מציגים היסטוריה?
                    final boolean isUserChanged = !user.equals(historyUser == null ? getUserName() : historyUser);

                    javafx.application.Platform.runLater(() -> {
                        if (usersController != null) {
                            // כשמחליפים משתמש – מחליפים רשימה מלאה; אחרת מוסיפים דלתא
                            usersController.updateHistory(rows, /*isUserChanged=*/isUserChanged);
                        }
                    });
                } finally {
                    historyReqInFlight = false;
                }
            }
        });
    }


    public String getUserName() {
        return this.topBarController.getUserName();
    }



    public void initialExecutionScreen(String programName, boolean isProgram) {

        String finalUrl = HttpUrl
                .parse(ConstantsClient.DISPLAY_SERVLET)   // ← אצלך זה ConstantsClient
                .newBuilder()
                .addQueryParameter("program_name", programName) // כמו אצל חברה שלך
                .addQueryParameter("is_program", String.valueOf(isProgram))
                .build()
                .toString();

        HttpClientUtil.runAsync(finalUrl, new okhttp3.Callback() {
            @Override
            public void onFailure(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                  @org.jetbrains.annotations.NotNull java.io.IOException e) {
                // אופציונלי: להראות התראה/לכתוב ללוג
            }

            @Override
            public void onResponse(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                   @org.jetbrains.annotations.NotNull okhttp3.Response response) throws java.io.IOException {
                try (response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        return;
                    }

                    String json = response.body().string();
                    com.google.gson.Gson gson = new com.google.gson.Gson();

                    // ProgramDto ו-FunctionDto מממשים ProgramFunctionDto
                    ProgramFunctionDto programDetails;
                    if (isProgram) {
                        ProgramDescription programDto = gson.fromJson(json, ProgramDescription.class);
                        programDetails = programDto;
                    } else {
                        FunctionDto functionDto = gson.fromJson(json, FunctionDto.class);
                        programDetails = functionDto;
                    }

                    javafx.application.Platform.runLater(() -> {
                        executionController.initialProgramDetails(programDetails, isProgram);
                    });
                }
            }
        });
    }


    public void refreshUserRunCount() {
        System.out.println("refreshing user run count####################################");
        String finalUrl = okhttp3.HttpUrl
                .parse(client.utils.constantsClient.ConstantsClient.USER_RUNS_SERVLET)
                .newBuilder()
                .build()
                .toString();

        client.utils.http.HttpClientUtil.runAsync(finalUrl, new okhttp3.Callback() {
            @Override
            public void onFailure(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                  @org.jetbrains.annotations.NotNull java.io.IOException e) {
                System.out.println("[CLIENT] failed to refresh run count: " + e.getMessage()+"$$$$$$$$$$$$$$$$$$$$$$$$$$$");
            }


            @Override
            public void onResponse(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                   @org.jetbrains.annotations.NotNull okhttp3.Response response) throws java.io.IOException {
                try {
                    if (!response.isSuccessful() || response.body() == null)
                    {
                        System.out.println("[CLIENT] /user-runs failed: code=" + response.code()
                                + " msg=" + response.message()
                                + " url=" + call.request().url());
                        String raw = (response.body() != null ? response.body().string() : "<no-body>");
                        System.out.println("[CLIENT] body=" + raw);
                        return;
                    }


                    String json = response.body().string();
                    com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                    int count = obj.get("count").getAsInt();

                    javafx.application.Platform.runLater(() -> {
                        // נעדכן את טבלת המשתמשים שלך אם יש שדה כזה
                        if (usersController != null)
                            usersController.updateSingleUserCount(getUserName(), count);

                    });


                } finally { response.close(); }
            }
        });
    }


    public void updateRunsNumber(){
        String finalUrl = HttpUrl
                .parse(ConstantsClient.USERS_PAGE)
                .newBuilder()
                .build()
                .toString();

        RequestBody body = RequestBody.create("", MediaType.parse("text/plain"));



        HttpClientUtil.postAsync(finalUrl, body, new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                try {
                    if (!response.isSuccessful() || response.body() == null) {
                        return;
                    }
                } finally {
                    response.close();
                }
            }
        });
    }

    public void updateHistory() {
        UserRow selectedUser = usersController.getSelectedUser();
        String username;

        if (selectedUser == null) {
            username = this.topBarController.getUserName();
            if(this.selectedUser == null)
                isNewUser = false;
            else if(this.selectedUser.equals(username))
                isNewUser = false;
            else
                isNewUser = true;
        }
        else {
            username = selectedUser.getName();
            if(username.equals(this.topBarController.getUserName())) {
                isNewUser = false;
            }
            else
                isNewUser = true;
        }

        String finalUrl = HttpUrl
                .parse(ConstantsClient.HISTORY_RUN_SERVLET)
                .newBuilder()
                .addQueryParameter("username", username)
                .build()
                .toString();

        HttpClientUtil.runAsync(finalUrl, new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                try {
                    if (!response.isSuccessful() || response.body() == null) {
                        return;
                    }

                    String json = response.body().string();
                    Gson gson = new Gson();
                    currentHistory = gson.fromJson(json, new TypeToken<List<HistoryRow>>() {}.getType());

                    Platform.runLater(() -> {
                        usersController.updateHistory(currentHistory, isNewUser);
                    });
                } finally {
                    response.close();
                }
            }
        });
    }

    // קריאה מכפתור ה-Re-Run במסך המשתמשים
    public void onReRunButtonListener(HistoryRow selectedRun) throws IOException {
        if (selectedRun == null) return;

        final String FXML_PATH = client.utils.constantsClient.ConstantsClient.EXECUTION_FXML_RESOURCE_LOCATION;

        FXMLLoader loader = new FXMLLoader(getClass().getResource(FXML_PATH));
        ScrollPane root = loader.load();

        MainExecutionController controller = loader.getController();
        controller.setMainController(this);

        // מציב שם משתמש בפס העליון
        String userName = getUserName();
        controller.setUserName(userName);

        setExecutionController(controller);

        // זיהוי אם זו תוכנית או פונקציה
        boolean isProgram = "Program".equalsIgnoreCase(selectedRun.getProgramOrFunction());

        // שמות לתצוגה/טכני
        String originalName = selectedRun.getOriginalName(); // אם אין לך שדה כזה, השתמשי selectedRun.getName()
        if (originalName == null || originalName.isBlank()) {
            originalName = selectedRun.getName();
        }

//        // אם יש ממוצע קרדיטים לתוכנית – הזיני, אחרת 0
//        if (isProgram) {
//            // אם יש לך מתודה קיימת שמחזירה ממוצע/עלות ממוצעת – קראי לה כאן.
//            // אחרת פשוט דלגי; לא חובה לפעולת ה-ReRun.
//            controller.setAverageCredits(0);
//        } else {
//            controller.setAverageCredits(0);
//        }

        controller.setIsProgram(isProgram);
        controller.setProgramInContext(originalName);

        // טוען את פרטי התוכנית/פונקציה, ואז עושה Expand לפי ה-Degree של הריצה שנבחרה,
        // ממלא קלטים, ומעדכן ארכיטקטורה — הכול בתוך ה-ExecutionController.
        initialExecutionScreenForReRun(originalName, isProgram, selectedRun, controller);

        // פותח חלון Execution כמודאלי מעל הדאשבורד
        Stage owner = (Stage) this.systemScrollPane.getScene().getWindow();
        Stage dialog = new Stage();
        dialog.setTitle("Execution");
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(root));

        // מחביא את הדאשבורד בזמן החלון
        owner.hide();
        dialog.setOnHidden(ev -> owner.show());

        dialog.show();
    }

    // טוען את המודל המלא (Program/Function) ואז מבצע expand ל-degree של הריצה שנבחרה
    private void initialExecutionScreenForReRun(String programName,
                                                boolean isProgram,
                                                HistoryRow selectedRun,
                                                MainExecutionController controller) {
        String finalUrl = okhttp3.HttpUrl
                .parse(client.utils.constantsClient.ConstantsClient.DISPLAY_SERVLET)
                .newBuilder()
                .addQueryParameter("program_name", programName)
                .addQueryParameter("is_program", String.valueOf(isProgram))
                .build()
                .toString();

        client.utils.http.HttpClientUtil.runAsync(finalUrl, new okhttp3.Callback() {
            @Override
            public void onFailure(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                  @org.jetbrains.annotations.NotNull java.io.IOException e) {
            }

            @Override
            public void onResponse(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                   @org.jetbrains.annotations.NotNull okhttp3.Response response) throws java.io.IOException {
                try {
                    if (!response.isSuccessful() || response.body() == null) {
                        return;
                    }

                    String json = response.body().string();
                    com.google.gson.Gson gson = new com.google.gson.Gson();

                    ProgramFunctionDto programDetails;
                    if (isProgram) {
                        ProgramDescription programDto = gson.fromJson(json, ProgramDescription.class);
                        programDetails = programDto;
                    } else {
                        FunctionDto functionDto = gson.fromJson(json, FunctionDto.class);
                        programDetails = functionDto;
                    }

                    javafx.application.Platform.runLater(() -> {
                        controller.initialProgramDetailsForReRun(programDetails, isProgram, selectedRun);
                        controller.initialReRun(selectedRun);
                    });
                } finally {
                    response.close();
                }
            }
        });
    }



}

