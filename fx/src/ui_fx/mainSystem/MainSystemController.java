//package ui_fx.mainSystem;
//
//import javafx.fxml.FXML;
//import javafx.scene.Scene;
//import javafx.scene.control.Alert;
//import javafx.scene.control.Button;
//import javafx.scene.control.Label;
//import javafx.scene.control.ProgressBar;
//import javafx.scene.layout.VBox;
//import javafx.stage.FileChooser;
//import javafx.stage.Stage;
//import javafx.stage.Window;
//import logic.debug.DebugContextDto;
//import logic.engine.Engine;
//import logic.engine.SystemEngine;
//import logic.execution.ExecutionRunDto;
//import logic.function.ProgramFunctionDto;
//import logic.loading.LoadResult;
//import ui_fx.component.execution.DebuggerExecutionController;
//import ui_fx.component.history.HistoryController;
//import ui_fx.component.instructions.InstructionsViewController;
//import ui_fx.component.topbar.TopBarController;
//
//import java.io.File;
//import java.lang.reflect.Method;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.util.ArrayList;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//
//public class MainSystemController {
//
//    private final Engine engine = new SystemEngine();
//    private DebugContextDto debugContext = new DebugContextDto();
//    private long[] originalVars = new long[0];
//
//    private String currentFilePath;
//    private ProgramFunctionDto currentProgram;
//
//    @FXML
//    private TopBarController topBarController;
//    @FXML
//    private InstructionsViewController instructionsController;
//    @FXML
//    private DebuggerExecutionController debuggerController;
//    @FXML
//    private HistoryController historyController;
//
//    @FXML
//    public void initialize() {
//        if (topBarController != null) {
//            topBarController.setMainController(this);
//            topBarController.setFilePath("");
//            topBarController.resetForNewProgram();
//        }
//        if (instructionsController != null) instructionsController.setMainController(this);
//        if (debuggerController != null) debuggerController.setMainController(this);
//        if (historyController != null) historyController.setMainController(this);
//    }
//
//   /* public void openFileDialog(Window owner) {
//        FileChooser fc = new FileChooser();
//        fc.setTitle("Select program file");
//        fc.getExtensionFilters().addAll(
//                new FileChooser.ExtensionFilter("XML files", "*.xml"),
//                new FileChooser.ExtensionFilter("All files", "*.*")
//        );
//        File chosen = fc.showOpenDialog(owner);
//        if (chosen != null) {
//            // היה: loadProgramFromPath(chosen.getAbsolutePath());
//            loadProgramFromPathAsync(chosen.getAbsolutePath(), owner);
//        }
//    }*/
//
//
//    /*public void loadProgramFromPath(String fileName) {
//        if (fileName == null || fileName.isBlank()) return;
//
//        Path path = Paths.get(fileName);
//        LoadResult res = engine.loadProgramDetails(path);
//        if (res == null || !res.isSuccess()) {
//            new Alert(Alert.AlertType.ERROR,
//                    "Load failed for:\n" + fileName
//            ).showAndWait();
//            return;
//        }
//
//        currentProgram = engine.displayProgram();
//        currentFilePath = fileName;
//
//        applyLoadedProgram(currentProgram, currentFilePath);
//
//    }*/
//
//    // === עזר: עדכון ה-UI אחרי טעינה מוצלחת ===
//    private void applyLoadedProgram(ProgramFunctionDto program, String filePath) {
//
//        if (instructionsController != null) {
//            instructionsController.displayProgram(currentProgram);
//            instructionsController.clearHighlights();
//        }
//
//        if (topBarController != null) {
//            topBarController.setFilePath(filePath);
//            topBarController.resetForNewProgram();
//            topBarController.setFixedMaxDegree(safeGetInt(currentProgram, "getMaxDegree"));
//            topBarController.setCurrentDegree(safeGetInt(currentProgram, "getDegree"));
//            List<String> names = engine.getProgramOrFunctionNames();
//            topBarController.updateProgramOrFunctionOptions(names);
//            topBarController.updateHighlightOptions(currentProgram);
//        }
//
//        if (debuggerController != null) {
//            debuggerController.setProgram(currentProgram);
//        }
//
//        if (historyController != null) {
//            historyController.clearVariablesData();
//            historyController.clearHistoryData();
//        }
//    }
//
//
//    public void applyDegree(int targetDegree) {
//        ProgramFunctionDto updated = engine.expand(targetDegree);
//
//        if (updated == null) return;
//
//        if (instructionsController != null) {
//            instructionsController.displayProgram(updated);
//
//        }
//        if (topBarController != null) {
//            topBarController.updateHighlightOptions(updated);
//            //debuggerController.setProgram(updated);
//            topBarController.setCurrentDegree(safeGetInt(updated, "getDegree"));
//        }
//    }
//
//    public void btnExpandListener(int degreeToExpand) {
//        applyDegree(degreeToExpand);
//    }
//
//    public void btnCollapseListener(int degreeToCollapseTo) {
//        applyDegree(degreeToCollapseTo);
//    }
//
//    public void btnProgramFunctionListener(String programFunctionSelected) {
//        if (programFunctionSelected == null || programFunctionSelected.isBlank())
//            return;
//
//        engine.setProgramInContext(programFunctionSelected);
//
//        ProgramFunctionDto programDto = engine.displayProgram();
//        //currentProgram = programDto;
//
//        if (instructionsController != null) {
//            instructionsController.displayProgram(programDto);
//            instructionsController.clearSelection();
//            instructionsController.clearHighlights();
//        }
//        if (topBarController != null) {
//            int programDegree = safeGetInt(programDto, "getDegree");
//            int maxDegree = safeGetInt(programDto, "getMaxDegree");
//            topBarController.setFixedMaxDegree(maxDegree);
//            topBarController.setCurrentDegree(programDegree);
//            topBarController.updateHighlightOptions(programDto);
//        }
//
//        if(debuggerController != null) {
//            debuggerController.setProgram(programDto);
//        }
//
//        if (historyController != null) {
//            List<ExecutionRunDto> programRunHistory = engine.getProgramFunctionRunHistory();
//            historyController.clearHistoryData();
//            historyController.clearVariablesData();
//            historyController.updateHistoryRunTable(programRunHistory);
//        }
//
//    }
//
//    public ProgramFunctionDto getCurrentProgram() {
//        return currentProgram;
//    }
//
//    public String getCurrentFilePath() {
//        return currentFilePath;
//    }
//
//    private int safeGetInt(Object dto, String getterName) {
//        try {
//            Method m = dto.getClass().getMethod(getterName);
//            Object v = m.invoke(dto);
//            return (v instanceof Number) ? ((Number) v).intValue() : 0;
//        } catch (Exception e) {
//            return 0;
//        }
//    }
//
//    private String safeGetString(Object dto, String getterName) {
//        try {
//            Method m = dto.getClass().getMethod(getterName);
//            Object v = m.invoke(dto);
//            return (v != null) ? v.toString() : null;
//        } catch (Exception e) {
//            return null;
//        }
//    }
//
//    public void onHighlightChangedListener(String selected) {
//        if (instructionsController == null) return;
//        if (selected == null || selected.isBlank()) {
//            instructionsController.clearHighlights();
//        } else {
//            instructionsController.clearSelection();
//            instructionsController.setHighlightInTable(selected);
//        }
//    }
//
//    public void btnRun(boolean isDebugg, Map<String, Long> inputsMap,long... inputs)
//    {
//        instructionsController.clearSelection();
//        originalVars = inputs;
//
//        int degreeOfRun = topBarController.getCurrentDegree();
//        if(!isDebugg) {
//            ExecutionRunDto result= engine.runProgram(degreeOfRun, inputsMap, inputs);
//            if(result!=null){
//                debuggerController.updateRunResultInTable(result);
//                List<ExecutionRunDto> programFunctionRunHistory = engine.getProgramFunctionRunHistory();
//                historyController.updateHistoryRunTable(programFunctionRunHistory);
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
//                historyController.updateHistoryRunTable(programRunHistory);
//            }
//        }
//    }
//
//    public void btnStepOverListener(){
//      instructionsController.clearSelection();
//      int currDegree =  topBarController.getCurrentDegree();
//      DebugContextDto ctx = engine.stepOver();
//      debugContext = ctx;
//      long nextInsNum = ctx.getNextInstructionNumber();
//      debuggerController.updateDebugResultInTable(ctx);
//      long prevLine = ctx.getPreviousInstructionNumber();
//
//      if(prevLine>0)
//      {
//          instructionsController.highlightLine((int) nextInsNum-1);
//      }
//      else instructionsController.clearHighlights();
//
//      if(nextInsNum == 0)
//      {
//          instructionsController.highlightLine(-1);
//          engine.addProgramRunToHistory(debugContext,currDegree);
//          List<ExecutionRunDto> programRunHistory = engine.getProgramFunctionRunHistory();
//          historyController.updateHistoryRunTable(programRunHistory);
//      }
//      else{
//          List<String> changedVariable = ctx.getChangedVariableNames();
//          debuggerController.markVariablesChanged(changedVariable);
//      }
//    }
//
//    public void btnStepBackListener()
//    {
//        DebugContextDto ctx = engine.stepBack();
//        instructionsController.clearSelection();
//        debugContext = ctx;
//        debuggerController.updateDebugResultInTable(ctx);
//        long prevLine = ctx.getPreviousInstructionNumber();
//        long nextInsNum = ctx.getNextInstructionNumber();
//            instructionsController.highlightLine((int) nextInsNum-1);
//
//        List<String> changedVariable = ctx.getChangedVariableNames();
//        debuggerController.markVariablesChanged(changedVariable);
//        if (prevLine==1)
//        {
//            debuggerController.setDisableStepBack();
//        }
//    }
//
//    public void btnStopListener(){
//        engine.stopDebug();
//        instructionsController.highlightLine(-1);
//        debuggerController.markVariablesChanged(null);
//        int degreeOfRun = topBarController.getCurrentDegree();
//        engine.addProgramRunToHistory(debugContext,degreeOfRun);
//        List<ExecutionRunDto> programRunHistory = engine.getProgramFunctionRunHistory();
//        historyController.updateHistoryRunTable(programRunHistory);
//    }
//
//    public void btnResumeListener(){
//        int degreeOfRun = topBarController.getCurrentDegree();
//        DebugContextDto ctx;
//        ctx = engine.resumeUntilEndOrBreakpoint(originalVars);
//        debugContext = ctx;
//        debuggerController.updateDebugResultInTable(debugContext);
//        debuggerController.markVariablesChanged(null);
//        instructionsController.highlightLine(-1);
//        engine.addProgramRunToHistory(debugContext,degreeOfRun);
//        List<ExecutionRunDto> programRunHistory = engine.getProgramFunctionRunHistory();
//        historyController.updateHistoryRunTable(programRunHistory);
//    }
//
//    public void btnReRunListener(ExecutionRunDto run){
//        int selectdDegree = run.getExpansionDegree();
//        debuggerController.setProgram(null);
//        instructionsController.highlightLine(-1);
//        long[] inputs = run.getInputs();
//        topBarController.setCurrentDegree(selectdDegree);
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
//
//    // === טעינה אסינכרונית עם ProgressBar ו-Cancel ===
//  /*  public void loadProgramFromPathAsync(String fileName, Window owner) {
//        if (fileName == null || fileName.isBlank()) return;
//        final Path path = Paths.get(fileName);
//
//        // ה-Task שרץ ברקע
//        javafx.concurrent.Task<LoadResult> task = new javafx.concurrent.Task<>() {
//            @Override
//            protected LoadResult call() throws Exception {
//                updateMessage("Loading…");
//                // מצב indeterminate
//                updateProgress(-1, 1);
//
//                // עיכוב קטן “מזויף” ~1.6s, רספונסיבי ל-cancel
//                long total = 1600, slept = 0;
//                while (slept < total) {
//                    if (isCancelled()) {
//                        updateMessage("Canceling…");
//                        return null;
//                    }
//                    Thread.sleep(100);
//                    slept += 100;
//                }
//
//                // עבודה כבדה – OFF ה-JavaFX Application Thread
//                try {
//                    LoadResult res = engine.loadProgramDetails(path);
//                    if (isCancelled()) return null;
//                    return res;
//                } catch (Exception ex) {
//                    // זה יוביל ל-onFailed
//                    throw ex;
//                }
//            }
//        };
//
//        // חלון progress קטן (Stage מודאלי)
//        Stage progressStage = createProgressDialog(owner, task, "Loading Program");
//        progressStage.show();
//
//        // הצלחה
//        task.setOnSucceeded(ev -> {
//            try {
//                progressStage.close();
//            } catch (Exception ignore) {}
//
//            LoadResult res = task.getValue();
//            if (res == null) {
//                // בוטל סמוך לסיום
//                return;
//            }
//            if (!res.isSuccess()) {
//                new Alert(Alert.AlertType.ERROR,
//                        "Load failed for:\n" + fileName).showAndWait();
//                return;
//            }
//
//            ProgramFunctionDto program = engine.displayProgram();
//            if (program == null) {
//                new Alert(Alert.AlertType.ERROR,
//                        "Loaded file is valid but contains no program.").showAndWait();
//                return;
//            }
//
//            currentProgram = program;
//            currentFilePath = fileName;
//            applyLoadedProgram(program, fileName);
//        });
//
//        // כשל (Exception בתוך call)
//        task.setOnFailed(ev -> {
//            try {
//                progressStage.close();
//            } catch (Exception ignore) {}
//            Throwable ex = task.getException();
//            String msg = (ex != null && ex.getMessage() != null) ? ex.getMessage() : "Unknown load error.";
//            new Alert(Alert.AlertType.ERROR, "Error while loading:\n" + msg).showAndWait();
//        });
//
//        // בוטל
//        task.setOnCancelled(ev -> {
//            try {
//                progressStage.close();
//            } catch (Exception ignore) {}
//            Alert a = new Alert(Alert.AlertType.INFORMATION, "Loading canceled.");
//            a.showAndWait();
//        });
//
//        // הפעלה בשרשור רקע
//        Thread t = new Thread(task, "load-xml-task");
//        t.setDaemon(true);
//        t.start();
//    }*/
//
//    // === יוצר חלון Progress מודאלי וקושר ל-Task ===
//    private Stage createProgressDialog(Window owner, javafx.concurrent.Task<?> task, String title) {
//        ProgressBar bar = new ProgressBar();
//        bar.setPrefWidth(260);
//        // bind ל-progress של ה-Task
//        bar.progressProperty().bind(task.progressProperty());
//
//        Label lbl = new Label();
//        lbl.textProperty().bind(task.messageProperty());
//
//        Button btnCancel = new Button("Cancel");
//        btnCancel.setOnAction(e -> task.cancel());
//
//        VBox root = new VBox(12, lbl, bar, btnCancel);
//        root.setPadding(new javafx.geometry.Insets(16));
//        root.setPrefWidth(320);
//        root.setFillWidth(true);
//        root.setAlignment(javafx.geometry.Pos.CENTER);
//
//        Stage dialog = new Stage();
//        dialog.setTitle(title);
//        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
//        if (owner != null) dialog.initOwner(owner);
//        dialog.setResizable(false);
//        dialog.setScene(new Scene(root));
//
//        // אם סוגרים עם ה-X שווה ל-Cancel
//        dialog.setOnCloseRequest(e -> {
//            if (!task.isDone()) {
//                task.cancel();
//                e.consume(); // ניתן גם לא לצרוך ולהיסגר – עניין של טעם
//            }
//        });
//
//        return dialog;
//    }
//
//
//
//}
