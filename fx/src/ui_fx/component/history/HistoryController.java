//package ui_fx.component.history;
//
//import javafx.beans.property.ReadOnlyObjectWrapper;
//import javafx.fxml.FXML;
//import javafx.scene.control.Button;
//import javafx.scene.control.Label;
//import javafx.scene.control.TableColumn;
//import javafx.scene.control.TableView;
//import javafx.scene.input.MouseEvent;
//import javafx.scene.layout.VBox;
//import javafx.collections.FXCollections;
//import javafx.collections.ObservableList;
//import logic.execution.ExecutionRunDto;
//import ui_fx.mainSystem.MainSystemController;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Map;
//
//public class HistoryController {
//
//    private MainSystemController mainSystemController;
//
//    // --- טבלת ריצות (שמאל) ---
//    @FXML private TableView<ExecutionRunDto> historyRunsTable;
//    @FXML private TableColumn<ExecutionRunDto, Number> runNumberCol;
//    @FXML private TableColumn<ExecutionRunDto, Number> runDegree;
//    @FXML private TableColumn<ExecutionRunDto, Number> runY;
//    @FXML private TableColumn<ExecutionRunDto, Number> runCycles;
//
//    // --- סטטוס משתנים (ימין) ---
//    @FXML private VBox vboxVariablesStatus;
//    @FXML private TableView<VarRow> variablesStatusTable;
//    @FXML private TableColumn<VarRow, String> variableNameCol;
//    @FXML private TableColumn<VarRow, Number> variableValueCol;
//
//    // --- כפתורים בתוך ה־VBox הימני ---
//    @FXML private Button btnShowStatus;
//    @FXML private Button btnReRun;
//    @FXML private Label chosenRunVariablesLbl;
//
//    private final ObservableList<ExecutionRunDto> historyRunTable = FXCollections.observableArrayList();
//    private final ObservableList<VarRow> varsStatus = FXCollections.observableArrayList();
//
//    public void setMainController(MainSystemController mainSystemController) {
//        this.mainSystemController = mainSystemController;
//    }
//
//    @FXML
//    private void initialize() {
//        // ---- עמודות טבלת ריצות ----
//        runNumberCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getRunNumber()));
//        runDegree.setCellValueFactory  (c -> new ReadOnlyObjectWrapper<>(c.getValue().getExpansionDegree()));
//        runY.setCellValueFactory       (c -> new ReadOnlyObjectWrapper<>(c.getValue().getResult()));
//        runCycles.setCellValueFactory  (c -> new ReadOnlyObjectWrapper<>(c.getValue().getCycles()));
//
//        historyRunsTable.setItems(historyRunTable);
//        historyRunsTable.setPlaceholder(new Label("— no runs yet —"));
//
//        // ---- עמודות טבלת משתנים ----
//        variableNameCol.setCellValueFactory (c -> new ReadOnlyObjectWrapper<>(c.getValue().name()));
//        variableValueCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().value()));
//
//        variablesStatusTable.setItems(varsStatus);
//        variablesStatusTable.setPlaceholder(new Label("— select a run —"));
//
//        // כשמסתירים Node שלא ישאיר רווח בלייאאוט:
//        vboxVariablesStatus.managedProperty().bind(vboxVariablesStatus.visibleProperty());
//        btnShowStatus.managedProperty().bind(btnShowStatus.visibleProperty());
//        btnReRun.managedProperty().bind(btnReRun.visibleProperty());
//        variablesStatusTable.managedProperty().bind(variablesStatusTable.visibleProperty());
//        chosenRunVariablesLbl.managedProperty().bind(chosenRunVariablesLbl.visibleProperty());
//
//        // הצגת ה־VBox הימני והכפתורים תלויה בבחירה בטבלת הריצות:
//        var hasSelection = historyRunsTable.getSelectionModel().selectedItemProperty().isNotNull();
//        vboxVariablesStatus.visibleProperty().bind(hasSelection);
//        btnShowStatus.visibleProperty().bind(hasSelection);
//        btnReRun.visibleProperty().bind(hasSelection);
//
//        // ברירת מחדל: כפתורים בלבד (טבלה+כותרת מוסתרות)
//        variablesStatusTable.setVisible(false);
//        chosenRunVariablesLbl.setVisible(false);
//        btnShowStatus.setText("Show Status");
//
//        // בכל שינוי בחירה: הציגי "כפתורים בלבד" ומלאי את נתוני הטבלה (להצגה לפי צורך)
//        historyRunsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, sel) -> {
//            showButtonsOnly();
//            fillVariablesFromRun(sel);
//            btnShowStatus.setText("Show Status");
//        });
//    }
//
//    /** ממלא את טבלת הסטטוס (ימין) מנתוני ריצה שנבחרה, מבלי לשנות נראות ה־VBox או הכפתורים */
//    private void fillVariablesFromRun(ExecutionRunDto sel) {
//        varsStatus.clear();
//        if (sel == null) return;
//        Map<String, Long> vars = sel.getVariables();
//        if (vars == null) return;
//
//        // סדר עקבי לפי שם משתנה:
//        List<Map.Entry<String, Long>> entries = new ArrayList<>(vars.entrySet());
//        entries.sort(Map.Entry.comparingByKey());
//        for (var e : entries) {
//            varsStatus.add(new VarRow(e.getKey(), e.getValue() == null ? 0L : e.getValue()));
//        }
//    }
//
//    /** עדכון טבלת ההיסטוריה מבחוץ (מהמערכת הראשית) */
//    public void updateHistoryRunTable(List<ExecutionRunDto> runs) {
//        historyRunTable.clear();
//        if (runs != null) historyRunTable.addAll(runs);
//
//        // ה־binding ידאג לסגירת הימין / הכפתורים – פשוט ננקה בחירה:
//        historyRunsTable.getSelectionModel().clearSelection();
//
//        // אפס מצב פנימי של הפאנל הימני:
//        varsStatus.clear();
//        variablesStatusTable.setVisible(false);
//        chosenRunVariablesLbl.setVisible(false);
//        btnShowStatus.setText("Show Status");
//    }
//
//    /** כפתור Show Status – מציג/מסתיר את טבלת המשתנים והכותרת (הכפתורים נשארים) */
//    @FXML
//    private void onShowStatusListener(javafx.event.ActionEvent e) {
//        if (variablesStatusTable.isVisible()) {
//            showButtonsOnly();
//            btnShowStatus.setText("Show Status");
//        } else {
//            showFullStatusPanel();
//            btnShowStatus.setText("Hide Status");
//        }
//    }
//
//    /** בלחיצה על שורה: השאירי רק כפתורים גלויים (הטבלה תוצג רק אם ילחצו Show Status) */
//    @FXML
//    private void onHistoryRunSelected(MouseEvent e) {
//        showButtonsOnly();
//        btnShowStatus.setText("Show Status");
//    }
//
//    /** כפתור Re-run – ריצה חוזרת עם אותם קלטים */
//    @FXML
//    private void onReRunButtonListener(javafx.event.ActionEvent e) {
//        ExecutionRunDto sel = historyRunsTable.getSelectionModel().getSelectedItem();
//        if (sel == null || mainSystemController == null) return;
//        mainSystemController.btnReRunListener(sel);
//    }
//
//    // ---------- עזרי נראות פנימיים (לא נוגעים ב־vbox/buttons כי הם bound ל-selection) ----------
//
//    /** "כפתורים בלבד" – מסתיר את הכותרת והטבלה, הכפתורים נשארים גלויים */
//    private void showButtonsOnly() {
//        chosenRunVariablesLbl.setVisible(false);
//        variablesStatusTable.setVisible(false);
//    }
//
//    /** "פאנל מלא" – מציג גם כותרת וגם טבלת משתנים */
//    private void showFullStatusPanel() {
//        chosenRunVariablesLbl.setVisible(true);
//        variablesStatusTable.setVisible(true);
//    }
//
//    /** מנקה את הנתונים (שורות) של טבלת ההיסטוריה — העמודות נשארות (מומלץ). */
//    public void clearHistoryData() {
//        // מנקה את רשימת המודל/Items
//        historyRunTable.clear();                     // אם את משתמשת ב־ObservableList חיצוני
//        historyRunsTable.getItems().clear();         // ביטחון כפול
//        // מבטל בחירה כדי שגם הפאנל הימני ייסגר אם הוא Bound לבחירה
//        historyRunsTable.getSelectionModel().clearSelection();
//        // טקסט ברירת מחדל לכפתור והסתרת סטטוס (אם את משתמשת בזה אצלך)
//        btnShowStatus.setText("Show Status");
//    }
//
//    /** מנקה את הנתונים (שורות) של טבלת המשתנים בצד ימין — העמודות נשארות (מומלץ). */
//    public void clearVariablesData() {
//        varsStatus.clear();                          // רשימת המודל של טבלת המשתנים
//        variablesStatusTable.getItems().clear();     // ביטחון כפול
//        // אם את מסתירה את הטבלה/כותרת כשאין נתונים:
//        variablesStatusTable.setVisible(false);
//        chosenRunVariablesLbl.setVisible(false);
//    }
//
//
//    /** מודל לשורת משתנה בסטטוס הימני */
//    public record VarRow(String name, long value) {}
//}
