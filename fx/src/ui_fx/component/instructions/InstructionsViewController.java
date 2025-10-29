//package ui_fx.component.instructions;
//
//import javafx.application.Platform;
//import javafx.beans.property.IntegerProperty;
//import javafx.beans.property.SimpleIntegerProperty;
//import javafx.beans.property.SimpleStringProperty;
//import javafx.collections.FXCollections;
//import javafx.collections.ObservableList;
//import javafx.fxml.FXML;
//import javafx.scene.control.*;
//import javafx.scene.input.MouseEvent;
//import logic.function.ProgramFunctionDto;
//import logic.instruction.InstructionLineDto;
//import logic.instruction.ParentInstructionDto;
//import logic.program.ProgramDescription;
//import ui_fx.mainSystem.MainSystemController;
//
//import java.util.*;
//
//import static java.util.Collections.emptySet;
//
//public class InstructionsViewController {
//    private MainSystemController mainSystemController;
//    private ObservableList<InstructionLineDto> instructionData = FXCollections.observableArrayList();
//    private ObservableList<ParentInstructionDto> instructionChainData = FXCollections.observableArrayList();
//    private static final String HIGHLIGHT_PLACEHOLDER = "none";
//    private final javafx.beans.property.LongProperty currentLine = new javafx.beans.property.SimpleLongProperty(-1);
//    // ---------- טבלת ההוראות ----------
//    @FXML
//    private TableView<InstructionLineDto> tblInstructions;
//    @FXML
//    private TableColumn<InstructionLineDto, String> colNumber;
//    @FXML
//    private TableColumn<InstructionLineDto, String> colType;
//    @FXML
//    private TableColumn<InstructionLineDto, String> colLabel;
//    @FXML
//    private TableColumn<InstructionLineDto, String> colInstructions;
//    @FXML
//    private TableColumn<InstructionLineDto, Integer> colCycles;
//
//    // ---------- טבלת שרשרת הורים ----------
//    @FXML
//    private TableView<ParentInstructionDto> tblChainInstructions;
//    @FXML
//    private TableColumn<ParentInstructionDto, String> chainColNumber;
//    @FXML
//    private TableColumn<ParentInstructionDto, String> chainColType;
//    @FXML
//    private TableColumn<ParentInstructionDto, String> chainColLabel;
//    @FXML
//    private TableColumn<ParentInstructionDto, String> chainColCommand;
//    @FXML
//    private TableColumn<ParentInstructionDto, Integer> chainColCycles;
//
//    @FXML
//    private Label lblBaseTotal;
//    @FXML
//    private Label lblSynthTotal;
//
//    private final IntegerProperty baseCount = new SimpleIntegerProperty(0);
//    private final IntegerProperty synthCount = new SimpleIntegerProperty(0);
//    private final Set<Long> changedInstructions = new HashSet<>();
//
//
//    public void setMainController(MainSystemController mainSystemController) {
//        this.mainSystemController = mainSystemController;
//    }
//
//    @FXML
//    private void initialize() {
//        colNumber.setCellValueFactory(cd ->
//                new SimpleStringProperty(String.valueOf(cd.getValue().getLineNumber())));
//
//        colType.setCellValueFactory(cd ->
//                new SimpleStringProperty(String.valueOf(cd.getValue().getType()))); // char -> String
//
//        colLabel.setCellValueFactory(cd ->
//                new SimpleStringProperty(cd.getValue().getLabel()));
//
//        colInstructions.setCellValueFactory(cd ->
//                new SimpleStringProperty(cd.getValue().getInstructionDescription()));
//
//        colCycles.setCellValueFactory(cd ->
//                new SimpleIntegerProperty(cd.getValue().getCycles()).asObject());
//
//        tblInstructions.setItems(instructionData);
//
//
//        chainColNumber.setCellValueFactory(cd ->
//                new SimpleStringProperty(String.valueOf(cd.getValue().getInstructionNumber())));
//
//        chainColType.setCellValueFactory(cd ->
//                new SimpleStringProperty(String.valueOf(cd.getValue().getType())));
//
//        chainColLabel.setCellValueFactory(cd ->
//                new SimpleStringProperty(cd.getValue().getLabel()));
//
//        chainColCommand.setCellValueFactory(cd ->
//                new SimpleStringProperty(cd.getValue().getDescription()));
//
//        chainColCycles.setCellValueFactory(cd ->
//                new SimpleIntegerProperty(cd.getValue().getCycles()).asObject());
//
//        tblChainInstructions.setItems(instructionChainData);
//        tblChainInstructions.setPlaceholder(new Label("— no parent chain —"));
//
//        if (lblBaseTotal != null) lblBaseTotal.textProperty().bind(baseCount.asString());
//        if (lblSynthTotal != null) lblSynthTotal.textProperty().bind(synthCount.asString());
//
//        //initHiglight();
//        //enableToggleRowSelection();
//        initRowFactory();
//    }
//
//    public void  initHiglight()
//    {
//        tblInstructions.setRowFactory(tv -> new TableRow<InstructionLineDto>() {
//            @Override
//            protected void updateItem(InstructionLineDto item, boolean empty) {
//                super.updateItem(item, empty);
//
//                getStyleClass().removeAll("highlight-row", "current-row");
//
//                if (!empty && item != null) {
//                    long ln = item.getLineNumber();
//                    if (changedInstructions.contains(ln)) {
//                        getStyleClass().add("highlight-row");
//                    }
//                    if (currentLine.get() == ln) {
//                        getStyleClass().add("current-row");
//                    }
//                }
//
//                setStyle(""); // לא לשמור inline styles
//            }
//        });
//
//    }
//
//
//    public void displayProgram(ProgramFunctionDto programDescription) {
//
//        if (programDescription == null) {
//            instructionData.clear();
//            instructionChainData.clear();
//            baseCount.set(0);
//            synthCount.set(0);
//            if (tblInstructions != null) tblInstructions.getSelectionModel().clearSelection();
//            if (tblChainInstructions != null) tblChainInstructions.getItems().clear();
//            return;
//        }
//
//        List<InstructionLineDto> instructions = programDescription.getInstructions();
//        if (instructions == null) instructions = List.of();
//
//        instructionData.setAll(instructions);
//
//        int synth = 0;
//        for (InstructionLineDto row : instructions) {
//            if (Character.toUpperCase(row.getType()) == 'S') synth++;
//        }
//        synthCount.set(synth);
//        baseCount.set(instructions.size() - synth);
//
//        if (tblInstructions != null) tblInstructions.getSelectionModel().clearSelection();
//        if (tblChainInstructions != null) tblChainInstructions.getItems().clear();
//
//    }
//
//
//    public void setHighlightInTable(String selected) {
//
//        clearHighlights();
//
//        if (selected == null || selected.isBlank() || HIGHLIGHT_PLACEHOLDER.equals(selected)) {
//            if (tblInstructions != null) tblInstructions.refresh();
//            return;
//        }
//
//        List<InstructionLineDto> rows = tblInstructions.getItems();
//        if (rows == null || rows.isEmpty()) {
//            return;
//        }
//
//        LinkedHashSet<Long> toHighlight = new LinkedHashSet<>();
//        for (InstructionLineDto row : rows) {
//            if (matchesSelection(row, selected)) {
//                toHighlight.add(row.getLineNumber());
//            }
//        }
//
//        changedInstructions.clear();
//
//        // זה גם מעדכן את הסט, גם מרענן וגם גולל לשורה הראשונה
//        markInstructionChanged(toHighlight);
//
//    }
//
//    public void markInstructionChanged(Collection<Long> instructionNumbers) {
//        if (instructionNumbers == null || instructionNumbers.isEmpty()) return;
//
//        changedInstructions.addAll(instructionNumbers);
//        tblInstructions.refresh();
//
//        long first = instructionNumbers.iterator().next();
//        int idx = indexOfInstruction(first);
//        if (idx >= 0) tblInstructions.scrollTo(idx);
//    }
//
//    private int indexOfInstruction(long instructionNumber) {
//        final ObservableList<InstructionLineDto> items = tblInstructions.getItems();
//        for (int i = 0; i < items.size(); i++) {
//            if (items.get(i).getLineNumber() == instructionNumber) {
//                return i;
//            }
//        }
//        return -1;
//    }
//
//    private boolean matchesSelection(InstructionLineDto row, String selected) {
//        if (selected == null || selected.isBlank()) return false;
//
//        // תווית תמיד נחשבת
//        for (String lbl : row.getAllLabels()) {
//            if (selected.equals(lbl)) return true;
//        }
//
//        // משתנה – רק אם הפקודה לא מתחילה ב-GOTO
//        if (!row.getInstructionDescription().startsWith("GOTO")) {
//            for (String var : row.getAllVariables()) {
//                if (selected.equals(var)) return true;
//            }
//        }
//        return false;
//    }
//
//    @FXML void onInstructionSelectedListener(MouseEvent event) {
//        InstructionLineDto sel = tblInstructions.getSelectionModel().getSelectedItem();
//        if (sel == null)
//        {
//            instructionChainData.clear();
//            return;
//        }
//        showParentChain(sel);
//    }
//
//    private void showParentChain(InstructionLineDto selected) {
//        instructionChainData.clear();
//        if (selected == null) {
//            return; // nothing selected
//        }
//        List<ParentInstructionDto> parents = selected.getParentListInstruction();
//        if (parents == null || parents.isEmpty()) {
//            instructionChainData.clear();
//            return;
//        }
//        instructionChainData.addAll(parents);
//    }
//
//    public void clearHighlights() {
//        changedInstructions.clear();
//        if (tblInstructions != null) tblInstructions.refresh();
//    }
//
//    public void clearSelection()
//    {
//        tblInstructions.getSelectionModel().clearSelection();
//    }
//
//    public void highlightLine(int index) {
//        Platform.runLater(() -> {
//            // אין פריטים או אינדקס מחוץ לטווח? ננקה הדגשה ונצא
//            if (tblInstructions.getItems().isEmpty() || index < 0 || index >= tblInstructions.getItems().size()) {
//                currentLine.set(-1); // מסמן "אין שורה נוכחית" עבור ה־rowFactory
//                tblInstructions.getSelectionModel().clearSelection();
//                tblInstructions.refresh();
//                return;
//            }
//
//            // מוצאים את האייטם באינדקס ומעדכנים currentLine למספר ההוראה שלו
//            InstructionLineDto item = tblInstructions.getItems().get(index);
//            currentLine.set(item.getLineNumber());                 // חשוב: זה מספר ההוראה
//
//            // בחירה וגלילה עדינה
//            tblInstructions.getSelectionModel().clearAndSelect(index);
//            tblInstructions.scrollTo(Math.max(0, index - 3));
//
//            // רענון כדי שה־pseudo-class יתעדכן
//            tblInstructions.refresh();
//        });
//    }
//
//    private void enableToggleRowSelection() {
//        tblInstructions.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
//
//        tblInstructions.setRowFactory(tv -> {
//            TableRow<InstructionLineDto> row = new TableRow<>();
//            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
//                if (!row.isEmpty()) {
//                    int index = row.getIndex();
//                    if (tv.getSelectionModel().isSelected(index)) {
//                        tv.getSelectionModel().clearSelection(index);
//                        e.consume(); // מונע בחירה מחדש של אותה שורה
//                    }
//                }
//            });
//            return row;
//        });
//    }
//
//    private void initRowFactory() {
//        // בחירה יחידה
//        tblInstructions.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
//
//        tblInstructions.setRowFactory(tv -> {
//            TableRow<InstructionLineDto> row = new TableRow<>() {
//                @Override
//                protected void updateItem(InstructionLineDto item, boolean empty) {
//                    super.updateItem(item, empty);
//
//                    // נקה מחלקות קודמות
//                    getStyleClass().removeAll("highlight-row", "current-row");
//
//                    if (!empty && item != null) {
//                        long ln = item.getLineNumber();
//                        if (changedInstructions.contains(ln)) {
//                            getStyleClass().add("highlight-row"); // שורות ששונו
//                        }
//                        if (currentLine.get() == ln) {
//                            getStyleClass().add("current-row");   // השורה הנוכחית
//                        }
//                    }
//                }
//            };
//
//            // לחיצה שנייה על אותה שורה = ביטול בחירה
//            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
//                if (!row.isEmpty()) {
//                    int index = row.getIndex();
//                    if (tv.getSelectionModel().isSelected(index)) {
//                        tv.getSelectionModel().clearSelection(index);
//                        e.consume();
//                    }
//                }
//            });
//
//            return row;
//        });
//
//        // כשיורד "הקו הכחול" (currentLine) נעשה refresh כדי לעדכן צבעים
//        currentLine.addListener((o, a, b) -> tblInstructions.refresh());
//    }
//
//
//
//
//
//
//}