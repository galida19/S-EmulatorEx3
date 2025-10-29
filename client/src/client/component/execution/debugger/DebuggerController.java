package client.component.execution.debugger;

import client.component.execution.MainExecutionController;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import logic.debug.DebugContextDto;
import logic.execution.ExecutionRunDto;
import logic.function.ProgramFunctionDto;

import java.net.URL;
import java.util.*;
import java.util.function.UnaryOperator;

public class DebuggerController {


    // private MainSystemController mainSystemController;
    // --- FXML fields (ids חייבים להתאים ל-fx:id) ---
    @FXML
    private TableView<VarRow> variablesTable;
    @FXML private TableColumn<VarRow, String> nameCol;
    @FXML private TableColumn<VarRow, String> valueCol;

    @FXML private Label cyclesLabel;
    private IntegerProperty cyclesProperty = new SimpleIntegerProperty(0);
    private final ObservableSet<String> changedVarNames = FXCollections.observableSet();
    private final javafx.beans.property.StringProperty focusedVarName = new javafx.beans.property.SimpleStringProperty(null);

    private static final String SC_CHANGED = "changed-row";
    private static final String SC_FOCUSED = "focused-var-row";
    private static final String SC_COMBO   = "changed-focused-row";

    @FXML private ScrollPane inputsScroll;
    @FXML private VBox inputsContainer;
    @FXML private Button btnNewRun;
    @FXML private Button btnRun;
    @FXML private Button btnStop;
    @FXML private Button btnResume;
    @FXML private Button btnStepOver;
    @FXML private RadioButton rbRegular;
    @FXML private RadioButton rbDebug;
    @FXML private ToggleGroup tgMode;
    @FXML private ComboBox<String> architectureCbox;

    private MainExecutionController mainController;
    private final ObservableList<VarRow> vars = FXCollections.observableArrayList();
    private final IntegerProperty cycles = new SimpleIntegerProperty(0);
    private final Map<String, TextField> inputFields = new LinkedHashMap<>();
    private ObservableList<VarRow> variablesData = FXCollections.observableArrayList();
    private final List<TextField> inputOrder = new ArrayList<>();

    private boolean isDebugMode = false;
    private boolean isStopDebugger = false;
    private boolean isResume = false;

    public void setMainController(MainExecutionController mainSystemController) {
        this.mainController = mainSystemController;
    }

    @FXML
    public void initialize() {

        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        valueCol.setCellValueFactory(new PropertyValueFactory<>("value"));

        cyclesLabel.textProperty().bind(cyclesProperty.asString());
        variablesTable.setItems(variablesData);

        initVariablesHighlighting();

        if (tgMode == null) {
            tgMode = new ToggleGroup();
        }
        rbRegular.setToggleGroup(tgMode);
        rbDebug.setToggleGroup(tgMode);

        rbRegular.setSelected(true);
        //applyModeState(false);

        initArchitectureOptions();
        btnRun.setDisable(true);

    }

    private void initArchitectureOptions() {
        List<String> options = new ArrayList<>();
        options.add("I");
        options.add("II");
        options.add("III");
        options.add("IV");
        options.add("none");

        this.architectureCbox.setItems(FXCollections.observableList(options));
    }

    public String getArchitecture() {
        String architecture;
        architecture = this.architectureCbox.getValue();
        return architecture;
    }

    public static class VarRow {
        private final SimpleStringProperty name  = new SimpleStringProperty();
        private final SimpleLongProperty value = new SimpleLongProperty();

        public VarRow(String name, long value) {
            this.name.set(name);
            this.value.set(value);
        }

        public String getName()  { return name.get();  }
        public long getValue() { return value.get(); }

        public void setName(String n)   { name.set(n); }
        public void setValue(long v)  { value.set(v); }
    }

    private void buildInputsUIDinamic(ProgramFunctionDto dto) {
        inputsContainer.getChildren().clear();
        inputFields.clear();
        inputOrder.clear();
        if (dto == null) return;

        inputsContainer.setFillWidth(true);
        inputsContainer.setNodeOrientation(javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
        if (inputsScroll != null) {
            inputsScroll.setFitToWidth(true);
            inputsContainer.minWidthProperty().bind(inputsScroll.widthProperty().subtract(18));
        }

        List<String> inputs = dto.getInputNames();
        if (inputs == null) inputs = List.of();
        else inputs.sort(Comparator.comparingInt(s -> Integer.parseInt(s.substring(1))));

        for (String name : inputs) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(4, 6, 4, 6));
            row.setMaxWidth(Double.MAX_VALUE);
            //row.getStyleClass().add("input-row");

            Label lbl = new Label(name + ":");
            //lbl.getStyleClass().add("exec-input-label");
            lbl.setMinWidth(Region.USE_PREF_SIZE);

            TextField tf = makeNumericField();
            tf.setPromptText("enter value");
            tf.setId("input_" + name);
            tf.setOnAction(e -> focusNextInOrder(tf));

            HBox.setHgrow(tf, Priority.ALWAYS);
            tf.setMaxWidth(Double.MAX_VALUE);
            tf.setPrefWidth(160);

            row.getChildren().addAll(lbl, tf);
            inputsContainer.getChildren().add(row);

            inputFields.put(name, tf);
            inputOrder.add(tf);
        }

        //if (!inputOrder.isEmpty()) inputOrder.get(0).requestFocus();
    }

    private TextField makeNumericField() {
        TextField tf = new TextField();
        tf.setPrefColumnCount(8);

        UnaryOperator<TextFormatter.Change> filter = change -> {
            String next = change.getControlNewText();
            if (next.matches("-?\\d{0,12}")) return change;
            return null;
        };
        tf.setTextFormatter(new TextFormatter<>(filter));
        return tf;
    }

    private void focusNextInOrder(TextField current) {
        int i = inputOrder.indexOf(current);
        if (i >= 0 && i < inputOrder.size() - 1) {
            inputOrder.get(i + 1).requestFocus();
        } else {;
            current.getParent().requestFocus();
        }
    }

    public void setProgram(ProgramFunctionDto dto) {
        buildInputsUIDinamic(dto);
        clearVariables();
        cycles.set(0);
        setControlsIdle();
    }

    private void clearVariables() {
        variablesData.clear();
    }

    private void setControlsIdle() {
        if (rbRegular != null) rbRegular.setSelected(true);
        if (rbDebug != null)   rbDebug.setSelected(false);

        btnNewRun.setDisable(false);
        //btnRun.setDisable(false);
        btnStop.setDisable(true);
        btnResume.setDisable(true);
        btnStepOver.setDisable(true);
        if (tgMode != null) tgMode.selectToggle(rbRegular);
    }

    @FXML private void btnRun()   {
        isDebugMode = rbDebug.isSelected();

        Map<String, Long> inputsMap =new HashMap<>();
        if (mainController != null) {
            if (inputFields.isEmpty()) {
                long[] inputs = new long[0];
                mainController.btnRun(isDebugMode, inputsMap, inputs);
            }
        }

        inputsMap = collectInputsAsMap();
        long[] dense = toDenseArrayWithGaps(inputsMap);

        mainController.btnRun(isDebugMode, inputsMap, dense);
    }

    private Map<String, Long> collectInputsAsMap() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> e : inputFields.entrySet()) {
            String name = e.getKey(); // "xN"
            String t = e.getValue().getText();
            long v = 0L;
            if (t != null && !t.isBlank()) {
                try { v = Long.parseLong(t.trim()); } catch (NumberFormatException ignore) { v = 0L; }
            }
            result.put(name, v);
        }
        return result;
    }


    private long[] toDenseArrayWithGaps(Map<String, Long> inputsByName) {
        if (inputsByName == null || inputsByName.isEmpty()) return new long[0];

        int maxIndex = inputsByName.keySet().stream()
                .mapToInt(s -> Integer.parseInt(s.substring(1)))
                .max().orElse(0);

        // long[] arr = new long[maxIndex];

        long[] arr = new long[inputsByName.size()];

       /* for (Map.Entry<String, Long> e : inputsByName.entrySet()) {
            int idx = Integer.parseInt(e.getKey().substring(1)); // N
            if (idx >= 1 && idx <= maxIndex) {
                arr[idx - 1] = (e.getValue() != null) ? e.getValue() : 0L;
            }
        }*/

        int i = 0;
        for (Map.Entry<String, Long> e : inputsByName.entrySet())
        {
            arr[i] = e.getValue();
            i++;
        }
        return arr;
    }


    public void updateRunResultInTable(ExecutionRunDto runResult) {
        javafx.application.Platform.runLater(() -> {

            variablesData.clear();
            cyclesProperty.set(0);

            if (runResult == null || runResult.getVariables() == null) {
                restoreIdleButtons();
                return;
            }

            for (Map.Entry<String, Long> e : runResult.getVariables().entrySet()) {
                Long val = (e.getValue() != null) ? e.getValue() : 0L;
                variablesData.add(new VarRow(e.getKey(), val));
            }

            cyclesProperty.set(runResult.getCycles());

            restoreIdleButtons();
        });
    }

    public void updateDebugResultInTable(DebugContextDto ctx) {
        if (!javafx.application.Platform.isFxApplicationThread()) {
            throw new IllegalStateException("updateDebugResultInTable must be called on FX Application Thread");
        }

        variablesData.clear();
        cyclesProperty.set(0);

        if (ctx == null) {
            setButtonsIdleState();
            return;
        }

        final boolean finished = (ctx.getNextInstructionNumber() == 0);

        Map<String, Long> rowsToShow = ctx.getCurrentVariablesValues();
        if (rowsToShow != null && !rowsToShow.isEmpty()) {
            // ממיינים: y -> x1..xn -> z1..zn -> אחרים
            List<Map.Entry<String, Long>> entries = new ArrayList<>(rowsToShow.entrySet());
            entries.sort((e1, e2) -> compareVarNames(e1.getKey(), e2.getKey()));

            for (Map.Entry<String, Long> e : entries) {
                String name = e.getKey();
                Long val = (e.getValue() != null) ? e.getValue() : 0L;
                variablesData.add(new VarRow(name, val));
            }
        }

        cyclesProperty.set(ctx.getCycles());
        setButtonsDebugState(finished);
    }

    /* ===== עזר: סיווג + השוואה לשמות משתנים ===== */

    // סדר עדיפות: y(0), xN(1), zN(2), אחרים(3)
    private int varKind(String name) {
        if (name == null) return 3;
        if (name.equals("y")) return 0;
        if (name.matches("x\\d+")) return 1;
        if (name.matches("z\\d+")) return 2;
        return 3;
    }

    // השוואה כוללת לפי הסדר המבוקש, ובתוך X/Z לפי המספר (1,2,3...)
    private int compareVarNames(String a, String b) {
        int ka = varKind(a);
        int kb = varKind(b);
        if (ka != kb) return Integer.compare(ka, kb);

        // אותו סוג
        switch (ka) {
            case 0: // y מול y – אין משמעות, שמרי יציב
                return 0;
            case 1: // xN
            case 2: // zN
                int na = extractNumber(a);
                int nb = extractNumber(b);
                return Integer.compare(na, nb);
            default: // אחרים – אלפביתי
                return String.CASE_INSENSITIVE_ORDER.compare(a, b);
        }
    }

    // מחלץ את הספרות בסוף x/z. אם לא נמצא – 0.
    private int extractNumber(String name) {
        if (name == null) return 0;
        int i = 0, n = name.length();
        // מצא את תחילת הרצף הספרתי
        for (int idx = 0; idx < n; idx++) {
            char c = name.charAt(idx);
            if (Character.isDigit(c)) { i = idx; break; }
        }
        String digits = name.substring(Math.min(i, n)).replaceAll("\\D+", "");
        if (digits.isEmpty()) return 0;
        try { return Integer.parseInt(digits); } catch (NumberFormatException e) { return 0; }
    }

    private void setButtonsIdleState() {
        btnRun.setDisable(false);
        btnStop.setDisable(true);
        btnResume.setDisable(true);
        btnStepOver.setDisable(true);
        rbRegular.setDisable(false);
    }


    private void setButtonsDebugState(boolean finished) {
        if (finished) {
            btnRun.setDisable(false);
            btnStop.setDisable(true);
            btnResume.setDisable(true);
            btnStepOver.setDisable(true);
            rbRegular.setDisable(false);
            variablesTable.getSelectionModel().clearSelection();
            variablesTable.getFocusModel().focus(-1);
        } else {
            btnRun.setDisable(true);
            btnStop.setDisable(false);
            btnResume.setDisable(false);
            btnStepOver.setDisable(false);
            //   btnStepBack.setDisable(false);///
            rbRegular.setDisable(true);
        }
    }


    public void restoreIdleButtons() {
        try {
            //btnRun.setDisable(false);
            btnStop.setDisable(true);
            btnResume.setDisable(true);
            btnStepOver.setDisable(true);
            rbRegular.setDisable(false);
            rbDebug.setDisable(false);
        } catch (Exception ignore) { }
    }

    @FXML private void btnNewRun() {
        clearVariables();
        cycles.set(0);
        clearAllInputFields();
        checkBtnRunOnCreditAndArchitecture();
        mainController.btnNewRun();
    }


    public void clearAllInputFields() {
        if (!inputFields.isEmpty()) {
            inputFields.values().forEach(TextField::clear);
        }
    }

    public void initialStartOfDebuggingButtons(){
        btnRun.setDisable(true);
        btnStop.setDisable(false);
        btnResume.setDisable(false);
        btnStepOver.setDisable(false);
        rbRegular.setDisable(true);
    }

    @FXML private void btnStepOverListener() {
        mainController.btnStepOverListener();
    }

    private void initVariablesHighlighting() {
        variablesTable.setRowFactory(tv -> {
            TableRow<VarRow> row = new TableRow<>();

            Runnable apply = () -> {
                row.getStyleClass().removeAll(SC_CHANGED, SC_FOCUSED, SC_COMBO);

                VarRow item = row.getItem();
                if (item == null || row.isEmpty()) return;

                boolean changed = changedVarNames.contains(item.getName());
                boolean focused = item.getName().equals(focusedVarName.get());

                if (changed && focused) {
                    row.getStyleClass().add(SC_COMBO);
                } else if (changed) {
                    row.getStyleClass().add(SC_CHANGED);
                } else if (focused) {
                    row.getStyleClass().add(SC_FOCUSED);
                }
            };

            row.itemProperty().addListener((o, a, b) -> apply.run());
            row.indexProperty().addListener((o, a, b) -> apply.run());
            changedVarNames.addListener((javafx.collections.SetChangeListener<String>) c -> apply.run());
            focusedVarName.addListener((o, a, b) -> apply.run());

            return row;
        });
    }


    public void markVariablesChanged(Collection<String> names) {
        javafx.application.Platform.runLater(() -> {
            changedVarNames.clear();
            if (names != null) changedVarNames.addAll(names);
            variablesTable.refresh();
        });
    }

    @FXML private void btnStopListener(){
        btnRun.setDisable(false);
        btnStop.setDisable(true);
        btnResume.setDisable(true);
        btnStepOver.setDisable(true);
        rbRegular.setDisable(false);
        mainController.btnStopListener();
    }

    @FXML private void btnResumeListener() {

       mainController.btnResumeListener();
    }



    private void addInputRow(String name) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(4, 6, 4, 6));
        row.setMaxWidth(Double.MAX_VALUE);

        // Label "xN:"
        Label lbl = new Label(name + ":");
        lbl.setMinWidth(Region.USE_PREF_SIZE);

        TextField tf = makeNumericField();
        tf.setPromptText("enter value");
        tf.setId("input_" + name);
        tf.setOnAction(e -> focusNextInOrder(tf));
        HBox.setHgrow(tf, Priority.ALWAYS);
        tf.setMaxWidth(Double.MAX_VALUE);
        tf.setPrefWidth(160);

        row.getChildren().addAll(lbl, tf);
        inputsContainer.getChildren().add(row);

        inputFields.put(name, tf);
        inputOrder.add(tf);
    }

    @FXML
    void onArchitectureSelectedListener(ActionEvent event) {
        String selectedArchitecture = architectureCbox.getSelectionModel().getSelectedItem();
        if(selectedArchitecture==null)
            return;
        this.mainController.updateArchitectureColors(selectedArchitecture);
        checkBtnRunOnCreditAndArchitecture();

    }


    public void checkBtnRunOnCreditAndArchitecture() {
        String selectedArchitecture = architectureCbox.getSelectionModel().getSelectedItem();
        if(selectedArchitecture==null)
            btnRun.setDisable(true);
        boolean enoughCredit = this.mainController.checkIfRunIsValid(selectedArchitecture);
        boolean allGreen = mainController.areAllRowsWithinSelectedArchitecture(selectedArchitecture);
        if(allGreen && enoughCredit){
            btnRun.setDisable(false);
        }else
            btnRun.setDisable(true);
    }

    @FXML
    void onBackToDashboardBtnListener(ActionEvent event) {
        Stage exec = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Window owner = exec.getOwner();
        exec.close();
        if (owner instanceof Stage s) {
            s.show();
            s.toFront();
        }
    }

    public void applyInputs(Map<String, Long> inputs) {
        if (inputs == null || inputs.isEmpty()) return;

        Runnable task = () -> {
            // מיון לפי אינדקס (x1, x2, ...)
            List<String> names = new ArrayList<>(inputs.keySet());
            names.sort(Comparator.comparingInt(n -> Integer.parseInt(n.substring(1))));

            for (String name : names) {
                long v = inputs.getOrDefault(name, 0L);

                // אם אין שדה כזה עדיין – ניצור אותו
                TextField tf = inputFields.get(name);
                if (tf == null) {
                    addInputRow(name);                // יוצר Label+TextField ומוסיף ל־inputsContainer
                    tf = inputFields.get(name);       // נשלוף שוב אחרי יצירה
                }

                if (tf != null) {
                    tf.setText(Long.toString(v));     // מילוי הערך
                }
            }

            // גלילה לראש/שמאל אם צריך
            if (inputsScroll != null) {
                inputsScroll.setVvalue(0.0);
                inputsScroll.setHvalue(0.0);
            }
        };

        // הקפדה על עבודה על FX Thread
        if (javafx.application.Platform.isFxApplicationThread()) {
            task.run();
        } else {
            javafx.application.Platform.runLater(task);
        }
    }


    public void updateArchitecture(String selectedArchitecture) {
        this.architectureCbox.getSelectionModel().select(selectedArchitecture);
        btnRun.setDisable(false);
    }



}
