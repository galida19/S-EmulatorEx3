package client.component.execution.instructions;

import client.component.execution.MainExecutionController;
import javafx.application.Platform;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import logic.function.ProgramFunctionDto;
import logic.instruction.InstructionLineDto;
import logic.instruction.ParentInstructionDto;
import logic.program.ProgramDescription;
//import ui_fx.mainSystem.MainSystemController;

import java.util.*;
import javafx.animation.FadeTransition;
import javafx.util.Duration;
import javafx.scene.Node;


import static java.util.Collections.emptySet;

public class InstructionsController {
    private MainExecutionController mainSystemController;
    private ObservableList<InstructionLineDto> instructionData = FXCollections.observableArrayList();
    private ObservableList<ParentInstructionDto> instructionChainData = FXCollections.observableArrayList();
    private static final String HIGHLIGHT_PLACEHOLDER = "none";
    private final javafx.beans.property.LongProperty currentLine = new javafx.beans.property.SimpleLongProperty(-1);
    // ---------- טבלת ההוראות ----------
    @FXML
    private TableView<InstructionLineDto> tblInstructions;
    @FXML
    private TableColumn<InstructionLineDto, String> colNumber;
    @FXML
    private TableColumn<InstructionLineDto, String> colType;
    @FXML
    private TableColumn<InstructionLineDto, String> colLabel;
   @FXML
    private TableColumn<InstructionLineDto, String> colInstructions;
    @FXML
    private TableColumn<InstructionLineDto, Integer> colCycles;
    @FXML
    private TableColumn<InstructionLineDto, String> colArchitecture;

    // ---------- טבלת שרשרת הורים ----------
    @FXML
    private TableView<ParentInstructionDto> tblChainInstructions;
    @FXML
    private TableColumn<ParentInstructionDto, String> chainColNumber;
    @FXML
    private TableColumn<ParentInstructionDto, String> chainColType;
    @FXML
    private TableColumn<ParentInstructionDto, String> chainColLabel;
    @FXML
    private TableColumn<ParentInstructionDto, String> chainColCommand;
    @FXML
    private TableColumn<ParentInstructionDto, Integer> chainColCycles;
    @FXML
    private TableColumn<ParentInstructionDto, String> chainColArchitecture;

    @FXML
    private Label lblBaseTotal;
    @FXML
    private Label lblSynthTotal;
    @FXML
    private Label lblArchitectureICount;
    @FXML
    private Label lblArchitectureIICount;
    @FXML
    private Label lblArchitectureIIICount;
    @FXML
    private Label lblArchitectureIVCount;
    @FXML private Label architectureITitle;
    @FXML private Label architectureIITitle;
    @FXML private Label architectureIIITitle;
    @FXML private Label architectureIVTitle;


    private final IntegerProperty baseCount = new SimpleIntegerProperty(0);
    private final IntegerProperty synthCount = new SimpleIntegerProperty(0);
    private final IntegerProperty archI   = new SimpleIntegerProperty(0);
    private final IntegerProperty archII  = new SimpleIntegerProperty(0);
    private final IntegerProperty archIII = new SimpleIntegerProperty(0);
    private final IntegerProperty archIV  = new SimpleIntegerProperty(0);
    private final Set<Long> changedInstructions = new HashSet<>();

    // דירוג ארכיטקטורות קבוע
    private static final Map<String, Integer> ARCH_RANK = Map.of(
            "I", 1, "II", 2, "III", 3, "IV", 4
    );

    // מצב הצביעה לפי ארכיטקטורה (null = כבוי / "none")
    private Integer selectedArchRank = null;



    public void setMainController(MainExecutionController mainSystemController) {
        this.mainSystemController = mainSystemController;
    }

    @FXML
    private void initialize() {
        colNumber.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getLineNumber())));

        colType.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getType()))); // char -> String

        colLabel.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getLabel()));

       colInstructions.setCellValueFactory(cd ->
               new SimpleStringProperty(cd.getValue().getInstructionDescription()));


        colArchitecture.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getArchitecture()));

        colCycles.setCellValueFactory(cd ->
                new SimpleIntegerProperty(cd.getValue().getCycles()).asObject());

        tblInstructions.setItems(instructionData);


        chainColNumber.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getInstructionNumber())));

        chainColType.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getType())));

        chainColLabel.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getLabel()));

        chainColCommand.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getDescription()));

        chainColCycles.setCellValueFactory(cd ->
                new SimpleIntegerProperty(cd.getValue().getCycles()).asObject());

        chainColArchitecture.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getArchitecture()));

        tblChainInstructions.setItems(instructionChainData);
        tblChainInstructions.setPlaceholder(new Label("— no parent chain —"));

        if (lblBaseTotal != null) lblBaseTotal.textProperty().bind(baseCount.asString());
        if (lblSynthTotal != null) lblSynthTotal.textProperty().bind(synthCount.asString());

        if (lblArchitectureICount   != null) lblArchitectureICount.textProperty().bind(archI.asString());
        if (lblArchitectureIICount  != null) lblArchitectureIICount.textProperty().bind(archII.asString());
        if (lblArchitectureIIICount != null) lblArchitectureIIICount.textProperty().bind(archIII.asString());
        if (lblArchitectureIVCount  != null) lblArchitectureIVCount.textProperty().bind(archIV.asString());


        //initHiglight();
        //enableToggleRowSelection();
        initRowFactory();
        repaintSummaryBadgesByUsage();


    }

    public void  initHiglight()
    {
        tblInstructions.setRowFactory(tv -> new TableRow<InstructionLineDto>() {
            @Override
            protected void updateItem(InstructionLineDto item, boolean empty) {
                super.updateItem(item, empty);

                getStyleClass().removeAll("highlight-row", "current-row");

                if (!empty && item != null) {
                    long ln = item.getLineNumber();
                    if (changedInstructions.contains(ln)) {
                        getStyleClass().add("highlight-row");
                    }
                    if (currentLine.get() == ln) {
                        getStyleClass().add("current-row");
                    }
                }

                setStyle(""); // לא לשמור inline styles
            }
        });

    }




    public void displayProgram(ProgramFunctionDto programDescription) {

        if (programDescription == null) {
            instructionData.clear();
            instructionChainData.clear();
            baseCount.set(0);
            synthCount.set(0);
            archI.set(0);
            archII.set(0);
            archIII.set(0);
            archIV.set(0);
            if (tblInstructions != null) tblInstructions.getSelectionModel().clearSelection();
            if (tblChainInstructions != null) tblChainInstructions.getItems().clear();
            return;
        }

        List<InstructionLineDto> instructions = programDescription.getInstructions();
        if (instructions == null) instructions = List.of();

        instructionData.setAll(instructions);

        int synth = 0;
        int iCnt = 0, iiCnt = 0, iiiCnt = 0, ivCnt = 0;
        for (InstructionLineDto row : instructions) {
            if (Character.toUpperCase(row.getType()) == 'S') synth++;
            String arch = row.getArchitecture();
            if (arch == null) arch = "";
            switch (arch) {
                case "I"   -> iCnt++;
                case "II"  -> iiCnt++;
                case "III" -> iiiCnt++;
                case "IV"  -> ivCnt++;
                default    -> { }
            }
        }
        synthCount.set(synth);
        baseCount.set(instructions.size() - synth);

        archI.set(iCnt);
        archII.set(iiCnt);
        archIII.set(iiiCnt);
        archIV.set(ivCnt);

        repaintSummaryBadgesByUsage();



        tblInstructions.getSelectionModel().clearSelection();
        tblInstructions.scrollTo(0);
        currentLine.set(-1);
        tblInstructions.refresh();


        if (tblInstructions != null) tblInstructions.getSelectionModel().clearSelection();
        if (tblChainInstructions != null) tblChainInstructions.getItems().clear();

    }


    public void setHighlightInTable(String selected) {

        clearHighlights();

        if (selected == null || selected.isBlank() || HIGHLIGHT_PLACEHOLDER.equals(selected)) {
            if (tblInstructions != null) tblInstructions.refresh();
            return;
        }

        List<InstructionLineDto> rows = tblInstructions.getItems();
        if (rows == null || rows.isEmpty()) {
            return;
        }

        LinkedHashSet<Long> toHighlight = new LinkedHashSet<>();
        for (InstructionLineDto row : rows) {
            if (matchesSelection(row, selected)) {
                toHighlight.add(row.getLineNumber());
            }
        }

        changedInstructions.clear();

        // זה גם מעדכן את הסט, גם מרענן וגם גולל לשורה הראשונה
        markInstructionChanged(toHighlight);

    }

    public void markInstructionChanged(Collection<Long> instructionNumbers) {
        if (instructionNumbers == null || instructionNumbers.isEmpty()) return;

        changedInstructions.addAll(instructionNumbers);
        tblInstructions.refresh();

        long first = instructionNumbers.iterator().next();
        int idx = indexOfInstruction(first);
        if (idx >= 0) tblInstructions.scrollTo(idx);
    }

    private int indexOfInstruction(long instructionNumber) {
        final ObservableList<InstructionLineDto> items = tblInstructions.getItems();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getLineNumber() == instructionNumber) {
                return i;
            }
        }
        return -1;
    }

    private boolean matchesSelection(InstructionLineDto row, String selected) {
        if (selected == null || selected.isBlank()) return false;

        // תווית תמיד נחשבת
        for (String lbl : row.getAllLabels()) {
            if (selected.equals(lbl)) return true;
        }

        // משתנה – רק אם הפקודה לא מתחילה ב-GOTO
        if (!row.getInstructionDescription().startsWith("GOTO")) {
            for (String var : row.getAllVariables()) {
                if (selected.equals(var)) return true;
            }
        }
        return false;
    }

    @FXML void onInstructionSelectedListener(MouseEvent event) {
        InstructionLineDto sel = tblInstructions.getSelectionModel().getSelectedItem();
        if (sel == null)
        {
            instructionChainData.clear();
            return;
        }
        showParentChain(sel);
    }

    private void showParentChain(InstructionLineDto selected) {
        instructionChainData.clear();
        if (selected == null) {
            return; // nothing selected
        }
        List<ParentInstructionDto> parents = selected.getParentListInstruction();
        for (ParentInstructionDto parent : parents) {
            System.out.println(parent.getArchitecture());
        }
        if (parents == null || parents.isEmpty()) {
            instructionChainData.clear();
            return;
        }
        instructionChainData.addAll(parents);
    }

    public void clearHighlights() {
        changedInstructions.clear();
        if (tblInstructions != null) tblInstructions.refresh();
    }

    public void clearSelection()
    {
        tblInstructions.getSelectionModel().clearSelection();
    }

    public void highlightLine(int index) {
        Platform.runLater(() -> {
            // אין פריטים או אינדקס מחוץ לטווח? ננקה הדגשה ונצא
            if (tblInstructions.getItems().isEmpty() || index < 0 || index >= tblInstructions.getItems().size()) {
                currentLine.set(-1);
                tblInstructions.getSelectionModel().clearSelection();
                tblInstructions.refresh();
                return;
            }

            InstructionLineDto item = tblInstructions.getItems().get(index);
            currentLine.set(item.getLineNumber());

            // בחירה וגלילה
            tblInstructions.getSelectionModel().clearAndSelect(index);
            tblInstructions.scrollTo(Math.max(0, index - 3));

            tblInstructions.refresh();

            // === ✨ אפקט הבהוב על השורה הנוכחית ===
            Node rowNode = getRowNode(index);
            if (rowNode != null) {
                FadeTransition flash = new FadeTransition(Duration.millis(600), rowNode);
                flash.setFromValue(1.0);
                flash.setToValue(0.3);
                flash.setCycleCount(2);
                flash.setAutoReverse(true);
                flash.play();
            }
        });
    }

    private Node getRowNode(int index) {
        // עוזר להביא את Node (השורה עצמה) מתוך TableView
        for (Node n : tblInstructions.lookupAll(".table-row-cell")) {
            if (n instanceof TableRow<?> row && row.getIndex() == index) {
                return row;
            }
        }
        return null;
    }



    private void enableToggleRowSelection() {
        tblInstructions.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        tblInstructions.setRowFactory(tv -> {
            TableRow<InstructionLineDto> row = new TableRow<>();
            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                if (!row.isEmpty()) {
                    int index = row.getIndex();
                    if (tv.getSelectionModel().isSelected(index)) {
                        tv.getSelectionModel().clearSelection(index);
                        e.consume(); // מונע בחירה מחדש של אותה שורה
                    }
                }
            });
            return row;
        });
    }

    private void initRowFactory() {
        // בחירה יחידה
        tblInstructions.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        tblInstructions.setRowFactory(tv -> new TableRow<InstructionLineDto>() {
            @Override
            protected void updateItem(InstructionLineDto item, boolean empty) {
                super.updateItem(item, empty);

                // איפוס
                getStyleClass().removeAll("highlight-row", "current-row");
                setStyle("");

                if (empty || item == null) return;

                long ln = item.getLineNumber();

                // --- 1) צבע ארכיטקטורה (שכבה תחתונה) ---
                String archColor = "";
                if (selectedArchRank != null) {
                    String rowArch = item.getArchitecture();
                    int rowRank = ARCH_RANK.getOrDefault(rowArch, -1);
                    if (rowRank != -1) {
                        // ירוק/אדום שקופים חלשים - שכבה תחתונה
                        archColor = (rowRank <= selectedArchRank)
                                ? "rgba(126,207,157,0.35)"  // ירוק בהיר
                                : "rgba(202,69,84,0.25)";  // אדום בהיר
                    }
                }

                // --- 2) היילייט של "שורות ששונו" (שכבה אמצעית) ---
                String highlightColor = "";
                if (changedInstructions.contains(ln)) {
                    getStyleClass().add("highlight-row"); // לשמירת תאימות ל-CSS שלך
                    highlightColor = "rgba(255,243,205,0.90)"; // צהוב עדין (מעל הארכיטקטורה)
                }

                // --- 3) שורה נוכחית בדיבאג (שכבה עליונה וגוברת) ---
                if (currentLine.get() == ln) {
                    // גובר על הכול – צהוב מודגש
                    setStyle("-fx-background-color: rgba(255,243,150,0.95);");
                    getStyleClass().add("current-row");
                    return;
                }

                if (!highlightColor.isEmpty() || !archColor.isEmpty()) {

                    String layers = (highlightColor.isEmpty())
                            ? archColor
                            : (highlightColor + (archColor.isEmpty() ? "" : ", " + archColor));
                    setStyle("-fx-background-color: " + layers + "; -fx-background-insets: 0, 0;");
                }
            }
        });

        // לחיצה שנייה על אותה שורה = ביטול בחירה
        tblInstructions.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            TableRow<InstructionLineDto> row = (TableRow<InstructionLineDto>) e.getSource();
            if (!row.isEmpty()) {
                int index = row.getIndex();
                if (tblInstructions.getSelectionModel().isSelected(index)) {
                    tblInstructions.getSelectionModel().clearSelection(index);
                    e.consume();
                }
            }
        });

        // כשהשורה הנוכחית משתנה (בדיבאג) – רענון הצבעים
        currentLine.addListener((o, a, b) -> tblInstructions.refresh());
    }


    public void updateArchitectureColors(String selectedArchitecture) {
        if (tblInstructions == null)
            return;

        // אם בחרו "none" או שלא בחרו כלום → מבטלים את הצביעה לפי ארכיטקטורה
        if (selectedArchitecture == null ||
                selectedArchitecture.isBlank() ||
                selectedArchitecture.equalsIgnoreCase("none")) {
            selectedArchRank = null; // אין ארכיטקטורה נבחרת
            tblInstructions.refresh();
            repaintSummaryBadgesByUsage();

            return;
        }

        // מוצאים את הדרגה (rank) של הארכיטקטורה הנבחרת
        selectedArchRank = ARCH_RANK.getOrDefault(selectedArchitecture, null);

        // אם לא מצאנו — גם מבטלים
        if (selectedArchRank == null) {
            tblInstructions.refresh();
            return;
        }

        // מרעננים את הטבלה כדי שה־RowFactory הקבוע ידע לצבוע לפי הדרגה החדשה
        repaintSummaryBadgesByUsage();

        tblInstructions.refresh();
    }



    public boolean areAllRowsWithinSelectedArchitecture(String selectedArchitecture) {
        if (selectedArchitecture == null || selectedArchitecture.isBlank()) {
            return false;
        }

        Map<String, Integer> rankMap = Map.of(
                "I", 1,
                "II", 2,
                "III", 3,
                "IV", 4
        );

        int selectedRank = rankMap.getOrDefault(selectedArchitecture, -1);
        if (selectedRank == -1)
            return false;

        for (InstructionLineDto row : tblInstructions.getItems()) {
            String rowArch = row.getArchitecture();
            int rowRank = rankMap.getOrDefault(rowArch, -1);

            // אם יש שורה בדרגה גבוהה מהנבחרת — לא "הכול ירוק"
            if (rowRank > selectedRank) {
                return false;
            }
        }
        return true;
    }

    /** מחשבת צביעת תגי הסיכום לפי השורות בפועל:
     *  ירוק: יש לפחות שורה בדרגה הזו וגם rank<=selected
     *  אדום: יש לפחות שורה בדרגה הזו וגם rank>selected
     *  אפור/ללא: אין בכלל שורות בדרגה הזו או מצב "none"
     */
    private void repaintSummaryBadgesByUsage() {
        // נקה הכל קודם
        clearBadgeClasses(architectureITitle,   lblArchitectureICount);
        clearBadgeClasses(architectureIITitle,  lblArchitectureIICount);
        clearBadgeClasses(architectureIIITitle, lblArchitectureIIICount);
        clearBadgeClasses(architectureIVTitle,  lblArchitectureIVCount);

        if (selectedArchRank == null) return; // מצב "none"

        // ספירת שורות לפי ארכיטקטורה
        int cI = 0, cII = 0, cIII = 0, cIV = 0;
        for (InstructionLineDto row : tblInstructions.getItems()) {
            String a = row.getArchitecture();
            if ("I".equals(a)) cI++;
            else if ("II".equals(a)) cII++;
            else if ("III".equals(a)) cIII++;
            else if ("IV".equals(a)) cIV++;
        }

        // דרגה I
        paintBadgeByCount(1, cI, architectureITitle);
        // דרגה II
        paintBadgeByCount(2, cII, architectureIITitle);
        // דרגה III
        paintBadgeByCount(3, cIII, architectureIIITitle);
        // דרגה IV
        paintBadgeByCount(4, cIV, architectureIVTitle);
    }

    private void paintBadgeByCount(int rank, int count, Label title) {
        if (count <= 0) return; // אין שורות בדרגה הזו -> לא צובעים בכלל

        String css = (rank <= selectedArchRank) ? "arch-ok" : "arch-bad";
        if (title != null)    title.getStyleClass().add(css);

        // אם תרצי להדגיש את הדרגה הנבחרת עצמה (צהוב), השאירי את 3 השורות הבאות; אחרת אפשר למחוק
        if (rank == selectedArchRank) {
            if (title != null)    title.getStyleClass().add("arch-current");
        }
    }

    private void clearBadgeClasses(Label title, Label countLbl) {
        if (title != null)    title.getStyleClass().removeAll("arch-ok","arch-bad","arch-current");
        if (countLbl != null) countLbl.getStyleClass().removeAll("arch-ok","arch-bad","arch-current");
    }




}
