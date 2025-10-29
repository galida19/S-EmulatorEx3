//package ui_fx.component.execution;
//
//import javafx.application.Platform;
//import javafx.beans.binding.Bindings;
//import javafx.beans.property.IntegerProperty;
//import javafx.beans.property.SimpleIntegerProperty;
//import javafx.beans.property.SimpleLongProperty;
//import javafx.collections.ObservableSet;
//import javafx.event.ActionEvent;
//import javafx.fxml.FXML;
//import javafx.fxml.Initializable;
//import javafx.geometry.Insets;
//import javafx.geometry.Pos;
//import javafx.scene.Node;
//import javafx.scene.control.*;
//import javafx.scene.layout.*;
//import javafx.beans.property.SimpleStringProperty;
//import javafx.collections.FXCollections;
//import javafx.collections.ObservableList;
//import javafx.scene.control.cell.PropertyValueFactory;
//import logic.debug.DebugContextDto;
//import logic.execution.ExecutionRunDto;
//import logic.function.ProgramFunctionDto;
//import ui_fx.mainSystem.MainSystemController;
//
//import java.net.URL;
//import java.util.*;
//import java.util.function.UnaryOperator;
//
//public class DebuggerExecutionController implements Initializable {
//
//    private MainSystemController mainSystemController;
//    // --- FXML fields (ids חייבים להתאים ל-fx:id) ---
//    @FXML private TableView<VarRow> variablesTable;
//    @FXML private TableColumn<VarRow, String> nameCol;
//    @FXML private TableColumn<VarRow, String> valueCol;
//
//    @FXML private Label cyclesLabel;
//    private IntegerProperty cyclesProperty = new SimpleIntegerProperty(0);
//    private final ObservableSet<String> changedVarNames = FXCollections.observableSet();
//    private final javafx.beans.property.StringProperty focusedVarName = new javafx.beans.property.SimpleStringProperty(null);
//
//    private static final String SC_CHANGED = "changed-row";
//    private static final String SC_FOCUSED = "focused-var-row";
//    private static final String SC_COMBO   = "changed-focused-row";
//
//    @FXML private ScrollPane inputsScroll;
//    @FXML private VBox inputsContainer;
//    @FXML private Button btnNewRun;
//    @FXML private Button btnRun;
//    @FXML private Button btnStop;
//    @FXML private Button btnResume;
//    @FXML private Button btnStepOver;
//    @FXML private Button btnStepBack;
//    @FXML private RadioButton rbRegular;
//    @FXML private RadioButton rbDebug;
//    @FXML private ToggleGroup tgMode;
//
//
//    private final ObservableList<VarRow> vars = FXCollections.observableArrayList();
//    private final IntegerProperty cycles = new SimpleIntegerProperty(0);
//    private final Map<String, TextField> inputFields = new LinkedHashMap<>();
//    private ObservableList<VarRow> variablesData = FXCollections.observableArrayList();
//    private final List<TextField> inputOrder = new ArrayList<>();
//
//    private boolean isDebugMode = false;
//    private boolean isStopDebugger = false;
//    private boolean isResume = false;
//
//    public void setMainController(MainSystemController mainSystemController) {
//        this.mainSystemController = mainSystemController;
//    }
//
//    @Override
//    public void initialize(URL location, ResourceBundle resources) {
//
//        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
//        valueCol.setCellValueFactory(new PropertyValueFactory<>("value"));
//
//        variablesTable.setItems(vars);
//        cyclesLabel.textProperty().bind(cyclesProperty.asString());
//        variablesTable.setItems(variablesData);
//
//        initVariablesHighlighting();
//
//        if (tgMode == null) {
//            tgMode = new ToggleGroup();
//        }
//        rbRegular.setToggleGroup(tgMode);
//        rbDebug.setToggleGroup(tgMode);
//
//        rbRegular.setSelected(true);
//        //applyModeState(false);
//    }
//
//    public static class VarRow {
//        private final SimpleStringProperty name  = new SimpleStringProperty();
//        private final SimpleLongProperty value = new SimpleLongProperty();
//
//        public VarRow(String name, long value) {
//            this.name.set(name);
//            this.value.set(value);
//        }
//
//        public String getName()  { return name.get();  }
//        public long getValue() { return value.get(); }
//
//        public void setName(String n)   { name.set(n); }
//        public void setValue(long v)  { value.set(v); }
//    }
//
//    private void buildInputsUIDinamic(ProgramFunctionDto dto) {
//        inputsContainer.getChildren().clear();
//        inputFields.clear();
//        inputOrder.clear();
//        if (dto == null) return;
//
//        inputsContainer.setFillWidth(true);
//        inputsContainer.setNodeOrientation(javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
//        if (inputsScroll != null) {
//            inputsScroll.setFitToWidth(true);
//            inputsContainer.minWidthProperty().bind(inputsScroll.widthProperty().subtract(18));
//        }
//
//        List<String> inputs = dto.getInputNames();
//        if (inputs == null) inputs = List.of();
//        else inputs.sort(Comparator.comparingInt(s -> Integer.parseInt(s.substring(1))));
//
//        for (String name : inputs) {
//            HBox row = new HBox(8);
//            row.setAlignment(Pos.CENTER_LEFT);
//            row.setPadding(new Insets(4, 6, 4, 6));
//            row.setMaxWidth(Double.MAX_VALUE);
//            //row.getStyleClass().add("input-row");
//
//            Label lbl = new Label(name + ":");
//            //lbl.getStyleClass().add("exec-input-label");
//            lbl.setMinWidth(Region.USE_PREF_SIZE);
//
//            TextField tf = makeNumericField();
//            tf.setPromptText("enter value");
//            tf.setId("input_" + name);
//            tf.setOnAction(e -> focusNextInOrder(tf));
//
//            HBox.setHgrow(tf, Priority.ALWAYS);
//            tf.setMaxWidth(Double.MAX_VALUE);
//            tf.setPrefWidth(160);
//
//            row.getChildren().addAll(lbl, tf);
//            inputsContainer.getChildren().add(row);
//
//            inputFields.put(name, tf);
//            inputOrder.add(tf);
//        }
//
//        //if (!inputOrder.isEmpty()) inputOrder.get(0).requestFocus();
//    }
//
//    private TextField makeNumericField() {
//        TextField tf = new TextField();
//        tf.setPrefColumnCount(8);
//
//        UnaryOperator<TextFormatter.Change> filter = change -> {
//            String next = change.getControlNewText();
//            if (next.matches("-?\\d{0,12}")) return change;
//            return null;
//        };
//        tf.setTextFormatter(new TextFormatter<>(filter));
//        return tf;
//    }
//
//    private void focusNextInOrder(TextField current) {
//        int i = inputOrder.indexOf(current);
//        if (i >= 0 && i < inputOrder.size() - 1) {
//            inputOrder.get(i + 1).requestFocus();
//        } else {;
//            current.getParent().requestFocus();
//        }
//    }
//
//    public void setProgram(ProgramFunctionDto dto) {
//        buildInputsUIDinamic(dto);
//        clearVariables();
//        cycles.set(0);
//        setControlsIdle();
//    }
//
//    private void clearVariables() {
//        variablesData.clear();
//    }
//
//    private void setControlsIdle() {
//        if (rbRegular != null) rbRegular.setSelected(true);
//        if (rbDebug != null)   rbDebug.setSelected(false);
//
//        btnNewRun.setDisable(false);
//        btnRun.setDisable(false);
//        btnStop.setDisable(true);
//        btnResume.setDisable(true);
//        btnStepOver.setDisable(true);
//        btnStepBack.setDisable(true);
//        if (tgMode != null) tgMode.selectToggle(rbRegular);
//    }
//
//    @FXML private void btnRun()   {
//        isDebugMode = rbDebug.isSelected();
//        //mainSystemController.cleanDebugContext();//
//
//        Map<String, Long> inputsMap =new HashMap<>();
//        if (mainSystemController != null) {
//            if (inputFields.isEmpty()) {
//                long[] inputs = new long[0];
//                mainSystemController.btnRun(isDebugMode, inputsMap, inputs);
//            }
//        }
//
//        inputsMap = collectInputsAsMap();
//        long[] dense = toDenseArrayWithGaps(inputsMap);
//
//        mainSystemController.btnRun(isDebugMode, inputsMap, dense);
//    }
//
//    private Map<String, Long> collectInputsAsMap() {
//        Map<String, Long> result = new LinkedHashMap<>();
//        for (Map.Entry<String, TextField> e : inputFields.entrySet()) {
//            String name = e.getKey(); // "xN"
//            String t = e.getValue().getText();
//            long v = 0L;
//            if (t != null && !t.isBlank()) {
//                try { v = Long.parseLong(t.trim()); } catch (NumberFormatException ignore) { v = 0L; }
//            }
//            result.put(name, v);
//        }
//        return result;
//    }
//
//
//    private long[] toDenseArrayWithGaps(Map<String, Long> inputsByName) {
//        if (inputsByName == null || inputsByName.isEmpty()) return new long[0];
//
//        int maxIndex = inputsByName.keySet().stream()
//                .mapToInt(s -> Integer.parseInt(s.substring(1)))
//                .max().orElse(0);
//
//       // long[] arr = new long[maxIndex];
//
//        long[] arr = new long[inputsByName.size()];
//
//       /* for (Map.Entry<String, Long> e : inputsByName.entrySet()) {
//            int idx = Integer.parseInt(e.getKey().substring(1)); // N
//            if (idx >= 1 && idx <= maxIndex) {
//                arr[idx - 1] = (e.getValue() != null) ? e.getValue() : 0L;
//            }
//        }*/
//
//        int i = 0;
//        for (Map.Entry<String, Long> e : inputsByName.entrySet())
//        {
//            arr[i] = e.getValue();
//            i++;
//        }
//            return arr;
//    }
//
//
//    public void updateRunResultInTable(ExecutionRunDto runResult) {
//        javafx.application.Platform.runLater(() -> {
//
//            variablesData.clear();
//            cyclesProperty.set(0);
//
//            if (runResult == null || runResult.getVariables() == null) {
//                restoreIdleButtons();
//                return;
//            }
//
//            for (Map.Entry<String, Long> e : runResult.getVariables().entrySet()) {
//                Long val = (e.getValue() != null) ? e.getValue() : 0L;
//                variablesData.add(new VarRow(e.getKey(), val));
//            }
//
//            cyclesProperty.set(runResult.getCycles());
//
//            restoreIdleButtons();
//        });
//    }
//
//    public void updateDebugResultInTable(DebugContextDto ctx) {
//        if (!javafx.application.Platform.isFxApplicationThread()) {
//            throw new IllegalStateException("updateDebugResultInTable must be called on FX Application Thread");
//        }
//
//        variablesData.clear();
//        cyclesProperty.set(0);
//
//        if (ctx == null) {
//            setButtonsIdleState();
//            return;
//        }
//
//        final boolean finished = (ctx.getNextInstructionNumber() == 0);
//
//        Map<String, Long> rowsToShow;
//
//        rowsToShow = ctx.getCurrentVariablesValues();
//
//        if (rowsToShow != null) {
//            for (Map.Entry<String, Long> e : rowsToShow.entrySet()) {
//                String name = e.getKey();
//                Long val = (e.getValue() != null) ? e.getValue() : 0L;
//                variablesData.add(new VarRow(name, val));
//            }
//        }
//
//        cyclesProperty.set(ctx.getCycles());
//
//        setButtonsDebugState(finished);
//
//    }
//
//    private void setButtonsIdleState() {
//        btnRun.setDisable(false);
//        btnStop.setDisable(true);
//        btnResume.setDisable(true);
//        btnStepOver.setDisable(true);
//        btnStepBack.setDisable(true);
//        rbRegular.setDisable(false);
//    }
//
//
//    private void setButtonsDebugState(boolean finished) {
//        if (finished) {
//            btnRun.setDisable(false);
//            btnStop.setDisable(true);
//            btnResume.setDisable(true);
//            btnStepOver.setDisable(true);
//            btnStepBack.setDisable(true);
//            rbRegular.setDisable(false);
//            variablesTable.getSelectionModel().clearSelection();
//            variablesTable.getFocusModel().focus(-1);
//        } else {
//            btnRun.setDisable(true);
//            btnStop.setDisable(false);
//            btnResume.setDisable(false);
//            btnStepOver.setDisable(false);
//         //   btnStepBack.setDisable(false);///
//            rbRegular.setDisable(true);
//        }
//    }
//
//
//    private void restoreIdleButtons() {
//        try {
//            btnRun.setDisable(false);
//            btnStop.setDisable(true);
//            btnResume.setDisable(true);
//            btnStepBack.setDisable(true);
//            btnStepOver.setDisable(true);
//            rbRegular.setDisable(false);
//            rbDebug.setDisable(false);
//        } catch (Exception ignore) { }
//    }
//
//    @FXML private void btnNewRun() {
//        clearVariables();
//        cycles.set(0);
//        clearAllInputFields();
//        btnRun.setDisable(false);
//    }
//
//
//    private void clearAllInputFields() {
//        if (!inputFields.isEmpty()) {
//            inputFields.values().forEach(TextField::clear);
//        }
//    }
//
//    public void initialStartOfDebuggingButtons(){
//        btnRun.setDisable(true);
//        btnStop.setDisable(false);
//        btnResume.setDisable(false);
//        btnStepOver.setDisable(false);
//        btnStepBack.setDisable(true);
//        rbRegular.setDisable(true);
//        btnStepBack.setDisable(true);
//    }
//
//    @FXML private void btnStepOverListener() {
//        btnStepBack.setDisable(false);
//        mainSystemController.btnStepOverListener();
//    }
//
//    private void initVariablesHighlighting() {
//        variablesTable.setRowFactory(tv -> {
//            TableRow<VarRow> row = new TableRow<>();
//
//            Runnable apply = () -> {
//                row.getStyleClass().removeAll(SC_CHANGED, SC_FOCUSED, SC_COMBO);
//
//                VarRow item = row.getItem();
//                if (item == null || row.isEmpty()) return;
//
//                boolean changed = changedVarNames.contains(item.getName());
//                boolean focused = item.getName().equals(focusedVarName.get());
//
//                if (changed && focused) {
//                    row.getStyleClass().add(SC_COMBO);
//                } else if (changed) {
//                    row.getStyleClass().add(SC_CHANGED);
//                } else if (focused) {
//                    row.getStyleClass().add(SC_FOCUSED);
//                }
//            };
//
//            row.itemProperty().addListener((o, a, b) -> apply.run());
//            row.indexProperty().addListener((o, a, b) -> apply.run());
//            changedVarNames.addListener((javafx.collections.SetChangeListener<String>) c -> apply.run());
//            focusedVarName.addListener((o, a, b) -> apply.run());
//
//            return row;
//        });
//    }
//
//
//    public void markVariablesChanged(Collection<String> names) {
//        javafx.application.Platform.runLater(() -> {
//            changedVarNames.clear();
//            if (names != null) changedVarNames.addAll(names);
//            variablesTable.refresh();
//        });
//    }
//
//    @FXML private void btnStopListener(){
//        btnRun.setDisable(false);
//        btnStop.setDisable(true);
//        btnResume.setDisable(true);
//        btnStepOver.setDisable(true);
//        btnStepBack.setDisable(true);
//        rbRegular.setDisable(false);
//        mainSystemController.btnStopListener();
//    }
//
//    @FXML private void btnResumeListener() {
//
//        mainSystemController.btnResumeListener();
//    }
//
//    public void applyInputs(Map<String, Long> inputs) {
//        if (inputs == null || inputs.isEmpty()) return;
//
//        List<String> names = new ArrayList<>(inputs.keySet());
//        names.sort(Comparator.comparingInt(n -> Integer.parseInt(n.substring(1))));
//
//        for (String name : names) {
//            if (!inputFields.containsKey(name)) {
//                addInputRow(name);
//            }
//
//            TextField tf = inputFields.get(name);
//            long v = inputs.getOrDefault(name, 0L);
//            if (tf != null) tf.setText(Long.toString(v));
//        }
//    }
//
//
//    private void addInputRow(String name) {
//        HBox row = new HBox(8);
//        row.setAlignment(Pos.CENTER_LEFT);
//        row.setPadding(new Insets(4, 6, 4, 6));
//        row.setMaxWidth(Double.MAX_VALUE);
//
//        // Label "xN:"
//        Label lbl = new Label(name + ":");
//        lbl.setMinWidth(Region.USE_PREF_SIZE);
//
//        TextField tf = makeNumericField();
//        tf.setPromptText("enter value");
//        tf.setId("input_" + name);
//        tf.setOnAction(e -> focusNextInOrder(tf));
//        HBox.setHgrow(tf, Priority.ALWAYS);
//        tf.setMaxWidth(Double.MAX_VALUE);
//        tf.setPrefWidth(160);
//
//        row.getChildren().addAll(lbl, tf);
//        inputsContainer.getChildren().add(row);
//
//        inputFields.put(name, tf);
//        inputOrder.add(tf);
//    }
//
//    @FXML
//    public void btnStepBackListener(ActionEvent event) {
//        if (mainSystemController == null) return;
//
//        mainSystemController.btnStepBackListener();
//    }
//
//    public void setDisableStepBack()
//    {
//        btnStepBack.setDisable(true);
//    }
//
//
//
//
//
//}
