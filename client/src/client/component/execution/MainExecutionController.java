package client.component.execution;

import client.component.dashboard.DashboardController;
import client.component.execution.debugger.DebuggerController;
import client.component.execution.instructions.InstructionsController;
import client.component.execution.topBar.TopBarController;
import client.utils.ArchitectureType;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;
import com.google.gson.Gson;
import dto.DebugProgramRequest;
import dto.HistoryRequestDto;
import dto.RunProgramRequest;
import javafx.animation.Animation;
import javafx.animation.RotateTransition;
import javafx.application.Platform;
import javafx.beans.property.LongProperty;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.*;
import javafx.util.Duration;
import logic.debug.DebugContextDto;
import logic.engine.engineV3.EngineV3;
import logic.engine.engineV3.SystemEngineV3;
import logic.execution.ExecutionRunDto;
import logic.function.FunctionDto;
import logic.function.ProgramFunctionDto;
import logic.loading.LoadResult;
import logic.program.ProgramDescription;
import okhttp3.*;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static client.utils.Util.getCost;
import static client.utils.Util.wideAlert;

public class MainExecutionController {


    private final EngineV3 engine = new SystemEngineV3();
    private DebugContextDto debugContext = new DebugContextDto();
    private long[] originalVars = new long[0];

    private String currentFilePath;
    private ProgramFunctionDto currentProgram;
    private String programInContext;
    private boolean isProgram;
    private DashboardController mainController;
    private double averageCredits;


    @FXML
    private TopBarController topBarExecutionController;
    @FXML
    private InstructionsController instructionsController;
    @FXML
    private DebuggerController debuggerController;
   // @FXML
    //private HistoryController historyController;

    @FXML
    public void initialize() {

        if (topBarExecutionController != null) {
            topBarExecutionController.setMainController(this);
            topBarExecutionController.setFilePath("");
            topBarExecutionController.resetForNewProgram();
        }
        if (instructionsController != null) {
            instructionsController.setMainController(this);
        }
        if (debuggerController != null) {
            debuggerController.setMainController(this);
        }

    }


    public LongProperty creditsProperty() { return this.mainController.creditsProperty(); }

    public void setUserName(String userName) {
        this.topBarExecutionController.setUserName(userName);
    }


    public void setMainController(DashboardController mainController) {
        this.mainController = mainController;
        this.topBarExecutionController.bindCredits();
    }

    public void setAverageCredits(double averageCredits) {
        this.averageCredits = averageCredits;
    }

    /*public void openFileDialog(Window owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select program file");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("XML files", "*.xml"),
                new FileChooser.ExtensionFilter("All files", "*.*")
        );
        File chosen = fc.showOpenDialog(owner);
        if (chosen != null) {
            // היה: loadProgramFromPath(chosen.getAbsolutePath());
            loadProgramFromPathAsync(chosen.getAbsolutePath(), owner);
        }
    }*/


    /*public void loadProgramFromPath(String fileName) {
        if (fileName == null || fileName.isBlank()) return;

        Path path = Paths.get(fileName);
        LoadResult res = engine.loadProgramDetails(path);
        if (res == null || !res.isSuccess()) {
            new Alert(Alert.AlertType.ERROR,
                    "Load failed for:\n" + fileName
            ).showAndWait();
            return;
        }

        currentProgram = engine.displayProgram();
        currentFilePath = fileName;

        applyLoadedProgram(currentProgram, currentFilePath);

    }

    // === עזר: עדכון ה-UI אחרי טעינה מוצלחת ===
    private void applyLoadedProgram(ProgramFunctionDto program, String filePath) {

        if (instructionsController != null) {
            instructionsController.displayProgram(currentProgram);
            instructionsController.clearHighlights();
        }

        if (topBarController != null) {
            topBarController.setFilePath(filePath);
            topBarController.resetForNewProgram();
            topBarController.setFixedMaxDegree(safeGetInt(currentProgram, "getMaxDegree"));
            topBarController.setCurrentDegree(safeGetInt(currentProgram, "getDegree"));
            List<String> names = engine.getProgramOrFunctionNames();
            //topBarController.updateProgramOrFunctionOptions(names);
            topBarController.updateHighlightOptions(currentProgram);
        }

        if (debuggerController != null) {
            debuggerController.setProgram(currentProgram);
        }

       /* if (historyController != null) {
            historyController.clearVariablesData();
            historyController.clearHistoryData();
        }*/



//    public void applyDegree(int targetDegree) {
//        ProgramFunctionDto updated = engine.expand(targetDegree);
//
//        if (updated == null) return;
//
//        if (instructionsController != null) {
//            instructionsController.displayProgram(updated);
//
//        }
//        if (topBarExecutionController != null) {
//            topBarExecutionController.updateHighlightOptions(updated);
//            //debuggerController.setProgram(updated);
//            topBarExecutionController.setCurrentDegree(safeGetInt(updated, "getDegree"));
//        }
//    }

    public void btnExpandListener(int degreeToExpand) {
        callExpandOrCollapse(degreeToExpand);
    }

    public void btnCollapseListener(int degreeToCollapseTo) {
        callExpandOrCollapse(degreeToCollapseTo);
    }

    private void callExpandOrCollapse(int targetDegree) {
        // הגנות בסיס
        if (programInContext == null || programInContext.isBlank()) {
            new Alert(Alert.AlertType.ERROR, "No program/function in context.").showAndWait();
            return;
        }

        // חשוב: השתמשי בשמות הפרמטרים שהסרבלט מצפה להם בפועל
        String url = okhttp3.HttpUrl
                .parse(client.utils.constantsClient.ConstantsClient.EXPAND_SERVLET)
                .newBuilder()
                .addQueryParameter("program_name", programInContext)           // לא מה-Constants כדי למנוע חוסר תאום
                .addQueryParameter("is_program", String.valueOf(isProgram))
                .addQueryParameter("degree_of_expand", String.valueOf(targetDegree))
                .build()
                .toString();

        System.out.println("[EXPAND] url=" + url);
        System.out.println("[EXPAND] programInContext=" + programInContext +
                ", isProgram=" + isProgram + ", targetDegree=" + targetDegree);

        client.utils.http.HttpClientUtil.runAsync(url, new okhttp3.Callback() {
            @Override
            public void onFailure(okhttp3.Call call, java.io.IOException e) {
                javafx.application.Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Expand request failed: " + e.getMessage()).showAndWait()
                );
            }

            @Override
            public void onResponse(okhttp3.Call call, okhttp3.Response response) throws java.io.IOException {
                try {
                    String body = (response.body() != null) ? response.body().string() : null;

                    if (!response.isSuccessful() || body == null || body.isBlank()) {
                        String msg = "Expand failed: " + response.code();
                        if (body != null && !body.isBlank()) {
                            msg += "\n" + body; // לראות את שגיאת השרת
                        }
                        final String finalMsg = msg;
                        javafx.application.Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR, finalMsg).showAndWait()
                        );
                        return;
                    }


                    System.out.println("[CLIENT JSON] " + body);

                    com.google.gson.JsonObject obj =
                            com.google.gson.JsonParser.parseString(body).getAsJsonObject();
                    System.out.println("[CLIENT JSON KEYS] " + obj.keySet());


                    com.google.gson.Gson gson = new com.google.gson.Gson();
                    logic.function.ProgramFunctionDto expanded;
                    if (isProgram) {
                        expanded = gson.fromJson(body, logic.program.ProgramDescription.class);
                    } else {
                        expanded = gson.fromJson(body, logic.function.FunctionDto.class);
                    }

                    System.out.println(expanded.getProgramName());
                    for(int i =0; i< expanded.getAllTypeVariablesInOrder().size(); i++) {
                        System.out.println(expanded.getAllTypeVariablesInOrder().get(i));
                    }


                    javafx.application.Platform.runLater(() -> {
                        // UI updates
                        if (instructionsController != null) {
                            instructionsController.clearHighlights();
                            instructionsController.clearSelection();
                            instructionsController.displayProgram(expanded);
                        }
                        if (topBarExecutionController != null) {
                            topBarExecutionController.setCurrentDegree(safeGetInt(expanded, "getDegree"));
                            topBarExecutionController.updateHighlightOptions(expanded);
                        }
                        if (debuggerController != null) {
                            debuggerController.setProgram(expanded);
                        }
                        currentProgram = expanded;
                    });
                } finally {
                    response.close();
                }
            }
        });
    }


    public String getCurrentFilePath() {
        return currentFilePath;
    }

    private int safeGetInt(Object dto, String getterName) {
        try {
            Method m = dto.getClass().getMethod(getterName);
            Object v = m.invoke(dto);
            return (v instanceof Number) ? ((Number) v).intValue() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private String safeGetString(Object dto, String getterName) {
        try {
            Method m = dto.getClass().getMethod(getterName);
            Object v = m.invoke(dto);
            return (v != null) ? v.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    public void onHighlightChangedListener(String selected) {
        if (instructionsController == null) return;
        if (selected == null || selected.isBlank()) {
            instructionsController.clearHighlights();
        } else {
            instructionsController.clearSelection();
            instructionsController.setHighlightInTable(selected);
        }
    }

//    public void btnRun(boolean isDebugg, Map<String, Long> inputsMap, long... inputs)
//    {
//        instructionsController.clearSelection();
//        originalVars = inputs;
//
//        int degreeOfRun = topBarExecutionController.getCurrentDegree();
//        if(!isDebugg) {
//            ExecutionRunDto result= engine.runProgram(degreeOfRun, inputsMap, inputs);
//            if(result!=null){
//                debuggerController.updateRunResultInTable(result);
//                List<ExecutionRunDto> programFunctionRunHistory = engine.getProgramFunctionRunHistory();
//               // historyController.updateHistoryRunTable(programFunctionRunHistory);
//            }
//        }
//        else{//debugg
//            DebugContextDto ctx= engine.startDebug(degreeOfRun,inputs,inputsMap);
//            debugContext = ctx;
//            debuggerController.initialStartOfDebuggingButtons();
//            debuggerController.updateDebugResultInTable(ctx);
//            long currInstructionToHighlight = ctx.getPreviousInstructionNumber();
//            instructionsController.highlightLine((int) currInstructionToHighlight);
//            long nextInstruction =  ctx.getNextInstructionNumber();
//            if(nextInstruction == 0)
//            {
//                engine.addProgramRunToHistory(debugContext,degreeOfRun);
//                List<ExecutionRunDto> programRunHistory = engine.getProgramFunctionRunHistory();
//                //historyController.updateHistoryRunTable(programRunHistory);
//            }
//        }
//    }


    public void btnRun(boolean isDebugg, Map<String, Long> inputsMap, long... inputs) {
        Map<String, Long> safeOriginal = (inputsMap != null) ? inputsMap : java.util.Collections.emptyMap();
        long[] safeInputs = (inputs != null) ? inputs : new long[0];

        instructionsController.clearSelection();
        originalVars = inputs;

        int degreeOfRun   = topBarExecutionController.getCurrentDegree();
        long currentCredits = topBarExecutionController.getCredits();
        String ar         = debuggerController.getArchitecture();
        long archCost     = getCost(ar);

        long newCredits = currentCredits - archCost;
        mainController.setCredits(newCredits);
        updateUsedCredits((int) archCost);

        Gson gson = new Gson();

        if (!isDebugg) {
            // === ריצה רגילה ===
            System.out.println("[CLIENT] originalInputs=" + safeOriginal + ", inputs=" + java.util.Arrays.toString(safeInputs));

            RunProgramRequest runRequest = new RunProgramRequest(
                    newCredits,            // לאחר חיוב ארכיטקטורה
                    programInContext,
                    isProgram,
                    degreeOfRun,
                    safeOriginal,
                    safeInputs,
                    ar
            );

            String json = gson.toJson(runRequest);
            RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
            String finalUrl = HttpUrl.parse(ConstantsClient.REGULAR_RUN_SERVLET).newBuilder().build().toString();

            Stage runningDialog = showRunningDialog();

            HttpClientUtil.postAsync(finalUrl, body, new Callback() {
                @Override public void onFailure(@NotNull Call call, @NotNull IOException e) {
                    Platform.runLater(() -> {
                        if (runningDialog.isShowing()) runningDialog.close();
                        new Alert(Alert.AlertType.ERROR, "Failed to connect to server.").showAndWait();
                    });
                }

                @Override public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                    try {
                        String raw = (response.body() != null) ? response.body().string() : null;
                        if (!response.isSuccessful() || raw == null) {
                            Platform.runLater(() -> {
                                if (runningDialog.isShowing()) runningDialog.close();
                                new Alert(Alert.AlertType.ERROR, "Run failed.").showAndWait();
                            });
                            return;
                        }

                        ExecutionRunDto result = gson.fromJson(raw, ExecutionRunDto.class);

                        Platform.runLater(() -> {
                            if (runningDialog.isShowing()) runningDialog.close();
                            if (result != null) {
                                // עדכון טבלת ה־Variables וה־Cycles
                                debuggerController.updateRunResultInTable(result);

                                // מחייבים רק את ה"cycles" שבוצעו בפועל
                                long cur = topBarExecutionController.getCredits();
                                long after = cur - result.getCycles();
                                mainController.setCredits(after);
                                updateUsedCredits((int) result.getCycles());
                                if (isProgram) {
                                    averageCredits = result.getAverageCredits();
                                }
                                if (!result.isRunSuccess()) {
                                    wideAlert(Alert.AlertType.ERROR,
                                            "Insufficient Credits",
                                            "Execution stopped",
                                            "You don’t have enough credits to complete this execution, so it was stopped.")
                                            .showAndWait();
                                    debuggerController.checkBtnRunOnCreditAndArchitecture();
                                }

                                if (mainController != null) {
                                    mainController.updateRunsNumber();
                                    mainController.updateHistory();
                                }

                                debuggerController.checkBtnRunOnCreditAndArchitecture();
                            }
                        });
                    } finally {
                        response.close();
                    }
                }
            });

        } else {
            // === התחלת דיבאג: לאחר שבוצעה בדיקת יתרה וחיוב ארכיטקטורה ===
            debuggerController.initialStartOfDebuggingButtons();

            DebugProgramRequest debugRequest = new DebugProgramRequest(
                    newCredits,                // לאחר חיוב ארכיטקטורה
                    programInContext,
                    isProgram,
                    degreeOfRun,
                    debugContext,
                    inputsMap,
                    inputs,
                    ar
            );

            String json = gson.toJson(debugRequest);
            RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
            String finalUrl = HttpUrl
                    .parse(ConstantsClient.DEBUG_RUN_SERVLET)
                    .newBuilder()
                    .addQueryParameter("is_initial_debug", "true")
                    .build()
                    .toString();

            HttpClientUtil.postAsync(finalUrl, body, new Callback() {
                @Override public void onFailure(@NotNull Call call, @NotNull IOException e) {
                    Platform.runLater(() ->
                            new Alert(Alert.AlertType.ERROR, "Failed to connect to server.").showAndWait()
                    );
                }

                @Override public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                    try {
                        String raw = (response.body() != null) ? response.body().string() : null;
                        if (!response.isSuccessful() || raw == null || raw.isBlank()) {
                            final int code = response.code();
                            final String msg  = response.message();
                            Platform.runLater(() ->
                                    new Alert(Alert.AlertType.ERROR, "Debug request failed (" + code + "): " + msg).showAndWait()
                            );
                            return;
                        }

                        DebugContextDto ctx = gson.fromJson(raw, DebugContextDto.class);
                        debugContext = ctx;

                        Platform.runLater(() -> {
                            debuggerController.updateDebugResultInTable(ctx);
                            if (mainController != null) mainController.refreshUserRunCount();

                            long nextInstruction = ctx.getNextInstructionNumber();
                            if (nextInstruction > 0) instructionsController.highlightLine((int) (nextInstruction - 1));
                            else instructionsController.highlightLine(-1);

                            if (ctx.isFinished()) {
                                if (mainController != null) {
                                    mainController.updateRunsNumber();
                                    mainController.updateHistory();
                                }
                            }
                        });
                    } finally {
                        response.close();
                    }
                }
            });
        }
    }



    private Stage showRunningDialog() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Execution in progress...");

        // רקע מעוגל עם אפקט שקוף
        VBox vbox = new VBox(18);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(25));
        vbox.setStyle(
                "-fx-background-color: rgba(255,255,255,0.85);" +  // לבן שקוף
                        "-fx-background-radius: 20;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 20, 0.3, 0, 4);"
        );

        // אינדיקטור מסתובב
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(70, 70);

        // כיתוב
        Label label = new Label("Running program...");
        label.setStyle(
                "-fx-font-family: 'Segoe UI';" +
                        "-fx-font-size: 16px;" +
                        "-fx-text-fill: #333333;"
        );


        RotateTransition spin = new RotateTransition(Duration.seconds(2), spinner);
        spin.setByAngle(360);
        spin.setCycleCount(Animation.INDEFINITE);
        spin.play();

        vbox.getChildren().addAll(spinner, label);

        Scene scene = new Scene(vbox, 320, 180);
        scene.setFill(Color.TRANSPARENT);

        // אם אתה רוצה שהתצוגה תיראה "חלק מהאפליקציה" (רקע מטושטש מאחור)
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setScene(scene);

        // אי אפשר לסגור באמצע
        dialog.setOnCloseRequest(Event::consume);

        // מציג את החלון ומחזיר
        dialog.show();

        return dialog;
    }



    public void btnStepOverListener() {
        if (debugContext == null) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Start Debug first (no active debug session).").showAndWait();
            return;
        }

        instructionsController.clearSelection();
        final int degreeOfRun = topBarExecutionController.getCurrentDegree();
        long currentCredits = this.topBarExecutionController.getCredits();
        String ar = debuggerController.getArchitecture();

        Gson gson = new Gson();
        Map<String, Long> safeMap = java.util.Collections.emptyMap();
        long[] safeInputs = (originalVars != null) ? originalVars : new long[0];

        DebugProgramRequest req = new DebugProgramRequest(currentCredits,
                programInContext,
                isProgram,
                degreeOfRun,
                debugContext,
                safeMap,
                safeInputs, ar
        );

        String json = gson.toJson(req);
        RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
        String url = HttpUrl
                .parse(ConstantsClient.DEBUG_RUN_SERVLET)
                .newBuilder()
                .addQueryParameter("is_initial_debug", "false")
                .build()
                .toString();

        HttpClientUtil.postAsync(url, body, new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Step Over failed: " + e.getMessage()).showAndWait());
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                try {
                    String raw = (response.body() != null) ? response.body().string() : null;
                    if (!response.isSuccessful() || raw == null || raw.isBlank()) {
                        final int code = response.code();
                        final String msg = response.message();
                        Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR,
                                        "Step Over HTTP " + code + ": " + msg).showAndWait());
                        return;
                    }

                    DebugContextDto ctx = gson.fromJson(raw, DebugContextDto.class);

                    if (ctx == null) {
                        Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR,
                                        "Step Over: invalid JSON response.").showAndWait());
                        return;
                    }

                    debugContext = ctx;
                    boolean isEnoughCredits = ctx.isSuccess();


                    Platform.runLater(() -> {
                        if (!isEnoughCredits) {
                            wideAlert(Alert.AlertType.ERROR,
                                    "Insufficient Credits",
                                    "Debug stopped",
                                    "You don’t have enough credits to complete this execution, so it was stopped.")
                                    .showAndWait();
                        }
                        else {
                            debuggerController.updateDebugResultInTable(ctx);
                            long next = ctx.getNextInstructionNumber();
                            long prev = ctx.getPreviousInstructionNumber();

                            if (next > 0) {
                                instructionsController.highlightLine((int) (next - 1));
                            } else if (prev > 0) {
                                instructionsController.highlightLine(-1);
                            } else {
                                instructionsController.clearHighlights();
                            }
                            long currentCredits = topBarExecutionController.getCredits();
                            debuggerController.markVariablesChanged(ctx.getChangedVariableNames());
                            long newCredits = currentCredits - debugContext.getCurrentInstructionsCycles();
                            mainController.setCredits(newCredits);
                            updateUsedCredits(debugContext.getCurrentInstructionsCycles());
                        }
                        long next = ctx.getNextInstructionNumber();
                        if (next == 0 || !isEnoughCredits) {
                            if (mainController != null) {
                                mainController.updateHistory();
                                mainController.updateRunsNumber();
                                debuggerController.restoreIdleButtons();
                            }
                            if(isProgram)
                                averageCredits = ctx.getAverageCredits();
                            debuggerController.checkBtnRunOnCreditAndArchitecture();
                        }
                    });

                } finally {
                    response.close();
                }
            }
        });
    }



//    public void btnStepBackListener()
//    {
//        DebugContextDto ctx = engine.stepBack();
//        instructionsController.clearSelection();
//        debugContext = ctx;
//        debuggerController.updateDebugResultInTable(ctx);
//        long prevLine = ctx.getPreviousInstructionNumber();
//        long nextInsNum = ctx.getNextInstructionNumber();
//        instructionsController.highlightLine((int) nextInsNum-1);
//
//        List<String> changedVariable = ctx.getChangedVariableNames();
//        debuggerController.markVariablesChanged(changedVariable);
//    }

    public void btnStopListener() {
        if (debugContext == null) {
            new Alert(Alert.AlertType.INFORMATION, "No active debug session to stop.").showAndWait();
            return;
        }

        String url = HttpUrl
                .parse(ConstantsClient.DEBUG_RUN_SERVLET)
                .newBuilder()
                .addQueryParameter("action", "stop")
                .build()
                .toString();

        RequestBody empty = RequestBody.create(new byte[0], MediaType.get("application/json; charset=utf-8"));

        HttpClientUtil.postAsync(url, empty, new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Stop failed: " + e.getMessage()).showAndWait());
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                try {
                    if (!response.isSuccessful()) {
                        Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR, "Stop HTTP " + response.code()).showAndWait());
                        return;
                    }
                    Platform.runLater(() -> {
                        // ניקוי UI

                        if(isProgram)
                            averageCredits = debugContext.getAverageCredits();

                        instructionsController.highlightLine(-1);
                        debuggerController.markVariablesChanged(null);
                        debuggerController.restoreIdleButtons();
                        debuggerController.checkBtnRunOnCreditAndArchitecture();
                        debugContext = null;

                        // רענון מסכים
                        if (mainController != null) {
                            mainController.updateHistory();
                            mainController.updateRunsNumber();
                        }

                    });
                } finally {
                    response.close();
                }
            }
        });
    }


    //
    public void btnResumeListener() {
        if (debugContext == null) {
            new Alert(Alert.AlertType.INFORMATION, "Start Debug first (no active session).").showAndWait();
            return;
        }

        int degreeOfRun = topBarExecutionController.getCurrentDegree();
        String ar = debuggerController.getArchitecture();
        long credits = topBarExecutionController.getCredits();
        Gson gson = new Gson();

        Map<String, Long> safeMap = java.util.Collections.emptyMap();
        long[] safeInputs = (originalVars != null) ? originalVars : new long[0];

        DebugProgramRequest req = new DebugProgramRequest(credits,
                programInContext,
                isProgram,
                degreeOfRun,
                debugContext,   // הקונטקסט הנוכחי
                safeMap,
                safeInputs,
                ar
        );

        String json = gson.toJson(req);
        RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));

        String url = HttpUrl
                .parse(ConstantsClient.DEBUG_RUN_SERVLET)
                .newBuilder()
                .build()
                .toString();  // בלי is_initial_debug ⇒ ה־servlet עושה resume

        HttpClientUtil.postAsync(url, body, new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Resume failed: " + e.getMessage()).showAndWait());
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                try {
                    String raw = (response.body() != null) ? response.body().string() : null;
                    if (!response.isSuccessful() || raw == null || raw.isBlank()) {
                        Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR,
                                        "Resume failed (HTTP " + response.code() + ")").showAndWait());
                        return;
                    }

                    DebugContextDto ctx = gson.fromJson(raw, DebugContextDto.class);

                    if (ctx == null) {
                        Platform.runLater(() ->
                                new Alert(Alert.AlertType.ERROR, "Resume: invalid JSON response.").showAndWait());
                        return;
                    }

                    debugContext = ctx;
                    boolean isEnoughCredits = ctx.isSuccess();

                    Platform.runLater(() -> {
                        if(!isEnoughCredits) {
                            wideAlert(Alert.AlertType.ERROR,
                                    "Insufficient Credits",
                                    "Resume stopped",
                                    "You don’t have enough credits to complete this execution, so it was stopped.")
                                    .showAndWait();

                            debuggerController.restoreIdleButtons();
                        }

                        debuggerController.updateDebugResultInTable(ctx);
                        debuggerController.markVariablesChanged(null);
                        long currentCredits = topBarExecutionController.getCredits();

                        long next = ctx.getNextInstructionNumber();
                        if (next == 0) {
                            // השרת כבר הוסיף להיסטוריה בסיום ה-resume → רק לרענן UI
                            instructionsController.highlightLine(-1);
                            debuggerController.restoreIdleButtons();
                            debugContext = null;

                            if (mainController != null) {
                                mainController.updateRunsNumber();
                                mainController.updateHistory();
                            }
                        } else {
                            instructionsController.highlightLine((int) (next - 1));
                        }
                        if(isProgram)
                            averageCredits = ctx.getAverageCredits();
                        debuggerController.checkBtnRunOnCreditAndArchitecture();
                    });
                } finally {
                    response.close();
                }
            }
        });
    }




//    public void btnReRunListener(ExecutionRunDto run){
//        int selectdDegree = run.getExpansionDegree();
//        debuggerController.setProgram(null);
//        instructionsController.highlightLine(-1);
//        long[] inputs = run.getInputs();
//        topBarExecutionController.setCurrentDegree(selectdDegree);
//        applyDegree(selectdDegree);
//        List<String> inputString = currentProgram.getInputNames();
//        Map<String,Long> originalInputsInMap = new HashMap<String, Long>();
//        int i = 0;
//        for(String inputName : inputString){
//            originalInputsInMap.put(inputName,inputs[i]);
//            i++;
//        }
//        debuggerController.applyInputs(originalInputsInMap);
//    }

    // === טעינה אסינכרונית עם ProgressBar ו-Cancel ===
   /* public void loadProgramFromPathAsync(String fileName, Window owner) {
        if (fileName == null || fileName.isBlank()) return;
        final Path path = Paths.get(fileName);

        // ה-Task שרץ ברקע
        javafx.concurrent.Task<LoadResult> task = new javafx.concurrent.Task<>() {
            @Override
            protected LoadResult call() throws Exception {
                updateMessage("Loading…");
                // מצב indeterminate
                updateProgress(-1, 1);

                // עיכוב קטן “מזויף” ~1.6s, רספונסיבי ל-cancel
                long total = 1600, slept = 0;
                while (slept < total) {
                    if (isCancelled()) {
                        updateMessage("Canceling…");
                        return null;
                    }
                    Thread.sleep(100);
                    slept += 100;
                }

                // עבודה כבדה – OFF ה-JavaFX Application Thread
                try {
                    LoadResult res = engine.loadProgramDetails(path);
                    if (isCancelled()) return null;
                    return res;
                } catch (Exception ex) {
                    // זה יוביל ל-onFailed
                    throw ex;
                }
            }
        };

        // חלון progress קטן (Stage מודאלי)
        Stage progressStage = createProgressDialog(owner, task, "Loading Program");
        progressStage.show();

        // הצלחה
        task.setOnSucceeded(ev -> {
            try {
                progressStage.close();
            } catch (Exception ignore) {}

            LoadResult res = task.getValue();
            if (res == null) {
                // בוטל סמוך לסיום
                return;
            }
            if (!res.isSuccess()) {
                new Alert(Alert.AlertType.ERROR,
                        "Load failed for:\n" + fileName).showAndWait();
                return;
            }

            ProgramFunctionDto program = engine.displayProgram();
            if (program == null) {
                new Alert(Alert.AlertType.ERROR,
                        "Loaded file is valid but contains no program.").showAndWait();
                return;
            }

            currentProgram = program;
            currentFilePath = fileName;
            applyLoadedProgram(program, fileName);
        });

        // כשל (Exception בתוך call)
        task.setOnFailed(ev -> {
            try {
                progressStage.close();
            } catch (Exception ignore) {}
            Throwable ex = task.getException();
            String msg = (ex != null && ex.getMessage() != null) ? ex.getMessage() : "Unknown load error.";
            new Alert(Alert.AlertType.ERROR, "Error while loading:\n" + msg).showAndWait();
        });

        // בוטל
        task.setOnCancelled(ev -> {
            try {
                progressStage.close();
            } catch (Exception ignore) {}
            Alert a = new Alert(Alert.AlertType.INFORMATION, "Loading canceled.");
            a.showAndWait();
        });

        // הפעלה בשרשור רקע
        Thread t = new Thread(task, "load-xml-task");
        t.setDaemon(true);
        t.start();
    }*/

    // === יוצר חלון Progress מודאלי וקושר ל-Task ===
    private Stage createProgressDialog(Window owner, javafx.concurrent.Task<?> task, String title) {
        ProgressBar bar = new ProgressBar();
        bar.setPrefWidth(260);
        // bind ל-progress של ה-Task
        bar.progressProperty().bind(task.progressProperty());

        Label lbl = new Label();
        lbl.textProperty().bind(task.messageProperty());

        Button btnCancel = new Button("Cancel");
        btnCancel.setOnAction(e -> task.cancel());

        VBox root = new VBox(12, lbl, bar, btnCancel);
        root.setPadding(new javafx.geometry.Insets(16));
        root.setPrefWidth(320);
        root.setFillWidth(true);
        root.setAlignment(javafx.geometry.Pos.CENTER);

        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        if (owner != null) dialog.initOwner(owner);
        dialog.setResizable(false);
        dialog.setScene(new Scene(root));

        // אם סוגרים עם ה-X שווה ל-Cancel
        dialog.setOnCloseRequest(e -> {
            if (!task.isDone()) {
                task.cancel();
                e.consume(); // ניתן גם לא לצרוך ולהיסגר – עניין של טעם
            }
        });

        return dialog;
    }

    public void initialProgramDetails(ProgramFunctionDto programDetails, boolean isProgram) {
        this.programInContext = programDetails.getProgramName();
        String displayName;
        if (isProgram) {
            this.programInContext = programDetails.getProgramName();
            displayName = programDetails.getProgramName();
        }
        else{
            FunctionDto functionDto = (FunctionDto) programDetails;
            displayName = functionDto.getUserString();
        }


        this.isProgram = isProgram;
        instructionsController.displayProgram(programDetails);

        int programDegree = programDetails.getDegree();
        int maxDegree = programDetails.getMaxDegree();
        topBarExecutionController.updateDegreeLabel(programDegree, maxDegree);
        topBarExecutionController.setProgramName(displayName);

        topBarExecutionController.updateHighlightOptions(programDetails);
        debuggerController.setProgram(programDetails);
        // instructionsController.resetBreakPointSelection();

        topBarExecutionController.setProgramFunctionName(displayName);
    }

    public void updateArchitectureColors(String selectedArchitecture){
        this.instructionsController.updateArchitectureColors(selectedArchitecture);
    }

    public boolean areAllRowsWithinSelectedArchitecture(String selectedArchitecture){
        boolean res =  instructionsController.areAllRowsWithinSelectedArchitecture(selectedArchitecture);
        return res;
    }

    public void setIsProgram(boolean isProgram) {
        this.isProgram = isProgram;
    }

    public void setProgramInContext(String programName) {
        this.programInContext = programName;
    }

    public void initialProgramDetailsForReRun(ProgramFunctionDto programDetails,
                                              boolean isProgram,
                                              dto.HistoryRow selectedRun) {
        this.programInContext = programDetails.getProgramName();

        String displayName = isProgram
                ? programDetails.getProgramName()
                : ((FunctionDto) programDetails).getUserString();

        this.isProgram = isProgram;

        // פס עליון – דרגות/שם
        int degreeOfRun = selectedRun.getDegree();
        int maxDegree   = programDetails.getMaxDegree();
        topBarExecutionController.updateDegreeLabel(degreeOfRun, maxDegree);
        topBarExecutionController.setProgramFunctionName(displayName);

        // בינתיים לא נוגעים באינפוטים/ארכיטקטורה כאן.
        // ה-applyInputs וה-architecture ייעשו בתוך initialReRun אחרי שהexpand חזר.
    }

    public void initialReRun(dto.HistoryRow selectedRun) {
        int degreeOfRun = selectedRun.getDegree();

        String finalUrl = okhttp3.HttpUrl
                .parse(client.utils.constantsClient.ConstantsClient.EXPAND_SERVLET)
                .newBuilder()
                .addQueryParameter("program_name", this.programInContext)
                .addQueryParameter("is_program", String.valueOf(isProgram))
                .addQueryParameter("degree_of_expand", String.valueOf(degreeOfRun))
                .build()
                .toString();

        client.utils.http.HttpClientUtil.runAsync(finalUrl, new okhttp3.Callback() {
            @Override
            public void onFailure(@org.jetbrains.annotations.NotNull okhttp3.Call call,
                                  @org.jetbrains.annotations.NotNull java.io.IOException e) {
                // אופציונלי: הודעת שגיאה למשתמש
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

                    ProgramFunctionDto expandedProgramDetails;
                    if (isProgram) {
                        ProgramDescription programDto = gson.fromJson(json, ProgramDescription.class);
                        expandedProgramDetails = programDto;
                    } else {
                        FunctionDto functionDto = gson.fromJson(json, FunctionDto.class);
                        expandedProgramDetails = functionDto;
                    }

                    javafx.application.Platform.runLater(() -> {
                        // מציגים את ההוראות המורחבות
                        instructionsController.highlightLine(-1);
                        instructionsController.displayProgram(expandedProgramDetails);

                        // מעדכנים אופציות highlight + דרגת הרחבה בפס העליון
                        topBarExecutionController.updateHighlightOptions(expandedProgramDetails);
                        topBarExecutionController.setCurrentDegree(degreeOfRun);

                        // בונים מחדש UI של האינפוטים ואז ממלאים — הסדר פה חשוב!
                        debuggerController.setProgram(expandedProgramDetails);

                        // ממפה את המערך מן ההיסטוריה לשמות האינפוטים x1,x2,...
                        long[] runInputs = selectedRun.getInputs();
                        List<String> inputNames = expandedProgramDetails.getInputNames();
                        Map<String, Long> originalInputsInMap = new HashMap<>();
                        if (runInputs != null && inputNames != null) {
                            int n = Math.min(runInputs.length, inputNames.size());
                            for (int i = 0; i < n; i++) {
                                originalInputsInMap.put(inputNames.get(i), runInputs[i]);
                            }
                        }
                        // עכשיו ממלאים, אחרי שהשדות נוצרו:
                        debuggerController.applyInputs(originalInputsInMap);

                        // ארכיטקטורה — אחרי שהמסך מוכן, כדי לאפס צבעים וכו'
                        String arch = selectedRun.getArchitectureType();
                        if (arch != null) {
                            debuggerController.updateArchitecture(arch);
                            updateArchitectureColors(arch);
                        }
                        debuggerController.checkBtnRunOnCreditAndArchitecture();

                        // אין קריאה ל-callExpandOrCollapse(degreeOfRun) כדי שלא ידרוס את הערכים
                    });
                } finally {
                    response.close();
                }
            }
        });
    }

    public void updateUsedCredits(int credits){
        String finalUrl = HttpUrl
                .parse(ConstantsClient.CREDITS_SERVLET)
                .newBuilder()
                .addQueryParameter("operation", "used")
                .addQueryParameter("credits",String.valueOf(credits))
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

    public boolean checkIfRunIsValid(String selectedArchitecture){
        boolean result;
        double currentCredits = this.topBarExecutionController.getCredits();

        result = isEnoughCreditsAccordingToAverage(currentCredits, selectedArchitecture);
        return result;
    }

    private boolean isEnoughCreditsAccordingToAverage(double credits, String selectedArchitecture) {
        ArchitectureType architecture = getArchitecture(selectedArchitecture);
        double predictedCredits = 0;
        predictedCredits = architecture.getRunCost() + averageCredits;
        if (predictedCredits <= credits)
            return true;
        else
            return false;
    }

    public static ArchitectureType getArchitecture(String architecture) {
        return switch (architecture) {
            case "I" -> ArchitectureType.I;
            case "II" -> ArchitectureType.II;
            case "III" -> ArchitectureType.III;
            case "IV" -> ArchitectureType.IV;
            default -> null;
        };
    }

    public void btnNewRun()
    {
        instructionsController.highlightLine(-1);
    }

}
