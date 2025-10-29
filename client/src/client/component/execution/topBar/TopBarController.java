package client.component.execution.topBar;

import client.anaklyzer.ProgramAnalyzer;
import client.component.execution.MainExecutionController;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import logic.function.ProgramFunctionDto;


import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static client.anaklyzer.ProgramAnalyzer.makeNewCollapseOptions;
import static client.anaklyzer.ProgramAnalyzer.makeNewExpandOptions;


public class TopBarController {

    private static final String EXPAND_PLACEHOLDER = "Expand";
    private static final String COLLAPSE_PLACEHOLDER = "Collapse";
    private static final String PF_SELECTOR_PLACEHOLDER = "Program / function selector";

    private MainExecutionController mainController;

    private final StringProperty filePath = new SimpleStringProperty("");
    private final IntegerProperty currentDeg = new SimpleIntegerProperty(0);
    private final IntegerProperty fixedMaxDeg = new SimpleIntegerProperty(0);
    private final StringProperty currentFileName = new SimpleStringProperty(this, "currentFileName", "");

    private final ObservableList<Integer> expandOptions = FXCollections.observableArrayList();
    private final ObservableList<Integer> collapseOptions = FXCollections.observableArrayList();
   // private final ObservableList<String> programOrFunctionOptions = FXCollections.observableArrayList();
    private final ObservableList<String> highlightOptions = FXCollections.observableArrayList();

    @FXML
    private ComboBox<Integer> cmbCollapse;
    @FXML
    private ComboBox<Integer> cmbExpand;
    @FXML
    private Label programNameLbl;
    @FXML
    private Label degreeLabel;
    @FXML
    private ComboBox<String> Highlight;
    @FXML
    private Label userNameLbl;
    @FXML
    private Label availableCreditsLbl;

    private boolean refreshingProgramOrFunctions = false;

    public void setMainController(MainExecutionController main) {
        this.mainController = main;
    }

    public void setUserName(String userName) {
        userNameLbl.setText(userName);
    }

    @FXML
    public void initialize() {
       // cmbProgramOrFunction.setItems(programOrFunctionOptions);
        cmbExpand.setItems(expandOptions);
        cmbCollapse.setItems(collapseOptions);
        Highlight.setItems(highlightOptions);



      //  loadFileTextField.textProperty().bind(filePath);
      //  loadFileTextField.setEditable(false);
        //loadFileTextField.setFocusTraversable(false);

        degreeLabel.textProperty().bind(
                Bindings.concat(currentDeg.asString(), " / ", fixedMaxDeg.asString())
        );

        setupComboWithPlaceholder(cmbExpand, EXPAND_PLACEHOLDER);
        setupComboWithPlaceholder(cmbCollapse, COLLAPSE_PLACEHOLDER);
       // setupComboWithPlaceholder(cmbProgramOrFunction, PF_SELECTOR_PLACEHOLDER);
        setupComboWithPlaceholder(Highlight, "Highlight selection");


        resetForNewProgram();
        //cmbSkin.getItems().setAll("Regular","Ocean","Sunset");
        //cmbSkin.getSelectionModel().select("Background");
    }

    private static <T> void setupComboWithPlaceholder(ComboBox<T> cb, String placeholder) {
        cb.setEditable(false);

        cb.setButtonCell(new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? placeholder : item.toString());
            }
        });

        cb.setCellFactory(lv -> new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : item.toString());
            }
        });
    }

    public void bindCredits() {
        availableCreditsLbl.textProperty().bind(mainController.creditsProperty().asString());
    }

    public Integer getCurrentDegree() {
        return currentDeg.get();
    }

    public void setCurrentDegree(int current) {
        currentDeg.set(Math.max(0, current));
        Platform.runLater(this::rebuildLists);
    }

    public Integer getFixedMaxDeg() {
        return fixedMaxDeg.get();
    }

    public void setFixedMaxDegree(int max) {
        fixedMaxDeg.set(Math.max(0, max));
        Platform.runLater(this::rebuildLists);
    }

    private void rebuildLists() {
        int c = Math.max(0, currentDeg.get());
        int m = Math.max(0, fixedMaxDeg.get());

        List<Integer> newExpandList = makeNewExpandOptions(c, m);
        List<Integer> newCollapseList = makeNewCollapseOptions(c, m);

        updateExpandAndCollapseOptions(newExpandList, newCollapseList, c, m);
    }


    @FXML
    void btnLoadFileListener(ActionEvent event) {
        //if (mainController == null) return;
        //var scene = loadFileTextField.getScene();
       // var win = (scene != null) ? scene.getWindow() : null;
        //mainController.openFileDialog(win);
    }

    public void setLoadFileText(String newText) {
        currentFileName.set(newText);
    }

    public void updateDegreeLabel(int current, int max) {
        currentDeg.set(Math.max(0, current));
        fixedMaxDeg.set(Math.max(0, max));
        rebuildExpandCollapseLists(current);
    }

    private void rebuildExpandCollapseLists(int current) {
        int c = currentDeg.get();
        int m = fixedMaxDeg.get();


        List<Integer> newExpandList = makeNewExpandOptions(current, m);
        List<Integer> newCollapseList = makeNewCollapseOptions(current, m);

        updateExpandAndCollapseOptions(newExpandList, newCollapseList, current, m);


        cmbCollapse.getSelectionModel().clearSelection();

        var up = (c < m) ? IntStream.rangeClosed(c + 1, m).boxed().toList()
                : List.<Integer>of();
        cmbExpand.getItems().setAll(up);

        cmbExpand.getSelectionModel().clearSelection();
    }


    public void updateExpandAndCollapseOptions(List<Integer> expandOptions, List<Integer> collapseOptions, int c, int m) {
        this.expandOptions.clear();
        this.collapseOptions.clear();

        if (expandOptions.isEmpty()) {
            this.expandOptions.addAll();
        } else
            this.expandOptions.addAll(expandOptions);

        if (collapseOptions.isEmpty()) {
            this.collapseOptions.addAll();
        } else
            this.collapseOptions.addAll(collapseOptions);

        cmbExpand.setDisable(expandOptions.isEmpty());
        cmbCollapse.setDisable(collapseOptions.isEmpty());

        cmbExpand.getSelectionModel().clearSelection();
        cmbCollapse.getSelectionModel().clearSelection();

        cmbExpand.setPromptText("Expand");
        cmbCollapse.setPromptText("Collapse");

        cmbCollapse.setDisable(c == 0);
        cmbExpand.setDisable(c == m);
    }

    @FXML
    void btnExpandListener(ActionEvent e) {
        if (mainController == null) return;
        Integer to = cmbExpand.getSelectionModel().getSelectedItem();
        if (to != null) mainController.btnExpandListener(to);//onExpandRequest
    }

    @FXML
    void btnCollapseListener(ActionEvent e) {
        if (mainController == null) return;
        Integer to = cmbCollapse.getSelectionModel().getSelectedItem();
        if (to != null) mainController.btnCollapseListener(to);//onCollapseRequest
    }


   /* public void updateProgramOrFunctionOptions(List<String> programOrFunction) {
        refreshingProgramOrFunctions = true;
        try {
            programOrFunctionOptions.clear();
            cmbProgramOrFunction.getSelectionModel().clearSelection();
            cmbProgramOrFunction.setValue(null);

            if (programOrFunction == null || programOrFunction.isEmpty()) {
                programOrFunctionOptions.setAll();
                cmbProgramOrFunction.setDisable(true);
                return;
            } else {
                programOrFunctionOptions.setAll(programOrFunction);
            }

            boolean hasItems = !programOrFunctionOptions.isEmpty();
            cmbProgramOrFunction.setDisable(!hasItems);

            if (hasItems) {
                cmbProgramOrFunction.getSelectionModel().select(0);
            } else {
                cmbProgramOrFunction.setValue(null);
            }
        } finally {
            refreshingProgramOrFunctions = false;
        }
    }*/

    public void resetForNewProgram() {
        currentDeg.set(0);
        fixedMaxDeg.set(0);

        cmbExpand.getItems().clear();
        cmbCollapse.getItems().clear();
        cmbExpand.setDisable(true);
        cmbCollapse.setDisable(true);
        cmbExpand.setValue(null);
        cmbCollapse.setValue(null);

        refreshingProgramOrFunctions = true;
        try {
            //cmbProgramOrFunction.getItems().clear();
            //cmbProgramOrFunction.getSelectionModel().clearSelection();
            //cmbProgramOrFunction.setValue(null); // יציג placeholder
        } finally {
            refreshingProgramOrFunctions = false;
        }
    }

    public void setFilePath(String path) {
        this.filePath.set(path != null ? path : "");
    }


    @FXML
    public void onHighlightChangedListener(ActionEvent event) {
        String s = Highlight.getSelectionModel().getSelectedItem();
        if (mainController == null) return;

        if (s == null || s.isBlank() || "none".equals(s)) {
           mainController.onHighlightChangedListener(null); // ינקה
        } else {
            mainController.onHighlightChangedListener(s);
        }
    }

//    public void updateHighlightOptions(ProgramFunctionDto programDetails) {
//        // הגנה בסיסית
//        if (programDetails == null) {
//           Highlight.getItems().clear();
//           Highlight.setDisable(true);
//            return;
//        }
//
//        // עוזר קטן כדי לא לקבל NPE
//        java.util.function.Function<List<?>, List<?>> nz = l -> (l == null ? java.util.Collections.emptyList() : l);
//
//        // משיכת נתונים מה-DTO – כל דבר שעלול להיות null עובר דרך nz
//        // שים/י לב: החלף/י את הקריאות לשמות המתאימים אצלך (אם יש getAllVariables/getAllLabels/getInstructions וכו')
//        List<?> variables;
//        List<?> labels;
//        List<?> instructions;
//
//        try {
//            // נסה מתודות נפוצות; אם אחת לא קיימת אצלך, מחק/י את השורה המתאימה
//            variables   = (List<?>) nz.apply((List<?>) programDetails.getClass().getMethod("getAllVariables").invoke(programDetails));
//        } catch (Exception ignore) {
//            try {
//                variables = (List<?>) nz.apply((List<?>) programDetails.getClass().getMethod("getVariables").invoke(programDetails));
//            } catch (Exception e2) {
//                variables = java.util.Collections.emptyList();
//            }
//        }
//
//        try {
//            labels      = (List<?>) nz.apply((List<?>) programDetails.getClass().getMethod("getAllLabels").invoke(programDetails));
//        } catch (Exception ignore) {
//            labels = java.util.Collections.emptyList();
//        }
//
//        try {
//            instructions = (List<?>) nz.apply((List<?>) programDetails.getClass().getMethod("getInstructions").invoke(programDetails));
//        } catch (Exception ignore) {
//            instructions = java.util.Collections.emptyList();
//        }
//
//        // בניית אפשרויות ההיילייט (דוגמה — התאם/י לצורך שלך)
//        Highlight.getItems().clear();
//        Highlight.getItems().add("— none —");
//
//        if (!variables.isEmpty())     Highlight.getItems().add("Variables");
//        if (!labels.isEmpty())        Highlight.getItems().add("Labels");
//        if (!instructions.isEmpty())  Highlight.getItems().add("Instructions");
//
//        // אם אין כלום — ננטרל את הקומבו
//        boolean hasAny = !variables.isEmpty() || !labels.isEmpty() || !instructions.isEmpty();
//        Highlight.setDisable(!hasAny);
//
//        // בחירת ברירת מחדל
//        if (hasAny) {
//            Highlight.getSelectionModel().selectFirst();
//        }
//    }

//
    public void updateHighlightOptions(ProgramFunctionDto programInContextDetails) {
        int i;
        highlightOptions.clear();
        highlightOptions.add("none");


        List<String> variables = ProgramAnalyzer.getProgramVariables(programInContextDetails);
        //System.out.println(variables);

        for (i = 0; i < variables.size(); i++) {
            highlightOptions.add(variables.get(i));
        }

        List<String> labels = ProgramAnalyzer.getProgramLabels(programInContextDetails);


        for (i = 0; i < labels.size(); i++) {
            highlightOptions.add(labels.get(i));
        }

        Highlight.getSelectionModel().clearSelection();
    }

    public void setProgramFunctionName(String programFunctionName) {
        this.programNameLbl.setText(programFunctionName);
    }

    public void setProgramName(String name) {
        if (programNameLbl != null)
            programNameLbl.setText(name == null || name.isBlank() ? "-" : name);
    }

    public String getProgramName() {
        return programNameLbl.getText();
    }

    public long getCredits(){
        return Long.parseLong(this.availableCreditsLbl.getText());
    }


}
