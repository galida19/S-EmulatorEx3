package client.component.dashboard.programFunctions;

import client.component.dashboard.DashboardController;
import client.component.execution.MainExecutionController;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dto.FunctionRow;
import dto.ProgramRow;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import okhttp3.*;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;


public class ProgramFunctionsController {

    DashboardController mainController;
    // === Programs table ===
    @FXML
    private TableView<ProgramRow> programsTbl;
    @FXML
    private TableColumn<ProgramRow, String> programsTblNameCol;
    @FXML
    private TableColumn<ProgramRow, String> programsTblUserNameCol;
    @FXML
    private TableColumn<ProgramRow, Number> programsTblInstructionsCol;
    @FXML
    private TableColumn<ProgramRow, Number> programsTblMaxDegreeCol;
    @FXML
    private TableColumn<ProgramRow, Number> programsTblRunsCol;
    @FXML
    private TableColumn<ProgramRow, Number> programsTblAverageCol;
    @FXML
    private Button executeProgramBtn;

    // === Functions table ===
    @FXML
    private TableView<FunctionRow> functionsTbl;
    @FXML
    private TableColumn<FunctionRow, String> functionsTblNameCol;
    @FXML
    private TableColumn<FunctionRow, String> functionsTblProgramNameCol;
    @FXML
    private TableColumn<FunctionRow, String> functionsTblUserNameCol;
    @FXML
    private TableColumn<FunctionRow, Number> functionsTblInstructionsCol;
    @FXML
    private TableColumn<FunctionRow, Number> functionsTblMaxDegreeCol;
    @FXML
    private Button executeFunctionBtn;

    // Data
    private final ObservableList<ProgramRow> programItems = FXCollections.observableArrayList();
    private final ObservableList<FunctionRow> functionItems = FXCollections.observableArrayList();

    private final AtomicBoolean progsInFlight = new AtomicBoolean(false);
    private final AtomicBoolean funsInFlight  = new AtomicBoolean(false);
    private Timeline poller;

    private static final Gson GSON = new Gson();
    private static final Type PROGRAMS_LIST_TYPE  = new TypeToken<List<ProgramRow>>(){}.getType();
    private static final Type FUNCTIONS_LIST_TYPE = new TypeToken<List<FunctionRow>>(){}.getType();

    @FXML
    private void initialize() {
        // Columns mapping (PropertyValueFactory לפי שמות ה-getters במחלקות)
        programsTblNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
        programsTblUserNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getUserName()));
        programsTblInstructionsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getInstructionsNumber()));
        programsTblMaxDegreeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getMaxDegree()));
        programsTblRunsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getRunsNumber()));
        programsTblAverageCol.setCellValueFactory(c ->
                new javafx.beans.property.SimpleDoubleProperty(
                        Math.round(c.getValue().getAverageCredits() * 100.0) / 100.0
                )
        );



        functionsTblNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
        functionsTblProgramNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getProgramName()));
        functionsTblUserNameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getUserName()));
        functionsTblInstructionsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getInstructionsNumber()));
        functionsTblMaxDegreeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getMaxDegree()));

        // Placeholders כשאין נתונים
        programsTbl.setPlaceholder(new Label("No programs available"));
        functionsTbl.setPlaceholder(new Label("No functions available"));

        // חיבור ה־lists לטבלאות
        programsTbl.setItems(programItems);
        functionsTbl.setItems(functionItems);

        // נטרול/הפעלת כפתורים ע"פ בחירה
        executeProgramBtn.disableProperty().bind(programsTbl.getSelectionModel().selectedItemProperty().isNull());
        executeFunctionBtn.disableProperty().bind(functionsTbl.getSelectionModel().selectedItemProperty().isNull());

        programsTbl.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        functionsTbl.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        programsTbl.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {

            boolean hasSelection = (newSel != null);

            if (hasSelection) {
                functionsTbl.getSelectionModel().clearSelection();
            }
        });

        functionsTbl.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean hasSelection = (newSel != null);

            if (hasSelection) {
                programsTbl.getSelectionModel().clearSelection();
            }
        });

        // === Toggle selection ON/OFF לתוכנית ===
        programsTbl.setRowFactory(tv -> {
            TableRow<ProgramRow> row = new TableRow<>();
            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                int idx = row.getIndex();
                if (idx >= 0 && idx < tv.getItems().size()
                        && tv.getSelectionModel().isSelected(idx)) {
                    // אם לוחצים על שורה שכבר מסומנת – נבטל את הסימון ונצרוך את האירוע
                    tv.getSelectionModel().clearSelection(idx);
                    e.consume();
                }
                // אחרת – ניתן לברירת המחדל לבחור את השורה
            });
            return row;
        });

// === Toggle selection ON/OFF לפונקציה ===
        functionsTbl.setRowFactory(tv -> {
            TableRow<FunctionRow> row = new TableRow<>();
            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                int idx = row.getIndex();
                if (idx >= 0 && idx < tv.getItems().size()
                        && tv.getSelectionModel().isSelected(idx)) {
                    tv.getSelectionModel().clearSelection(idx);
                    e.consume();
                }
            });
            return row;
        });


        poller = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            refreshAllPrograms();
            refreshAllFunctions();
        }));
        poller.setCycleCount(Animation.INDEFINITE);
        poller.play();



    }

    public void setMainController(DashboardController mainController) {
        this.mainController = mainController;
    }

    public void startPolling() { if (poller != null) poller.play(); }
    public void stopPolling()  { if (poller != null) poller.stop(); }
    public void clear() {
        programItems.clear();
        functionItems .clear();
    }

    private void refreshAllPrograms() {
        if (!progsInFlight.compareAndSet(false, true)) return;

        HttpUrl url = HttpUrl.parse(ConstantsClient.PROGRAMS_PAGE).newBuilder().build();
        Request req = new Request.Builder().url(url).get().build();

        HttpClientUtil.getClient().newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { progsInFlight.set(false); }
            @Override public void onResponse(Call call, Response resp) throws IOException {
                try (resp) {
                    if (!resp.isSuccessful() || resp.body()==null) return;
                    List<ProgramRow> rows = GSON.fromJson(resp.body().string(), PROGRAMS_LIST_TYPE);
                    Platform.runLater(() -> {
                        mergeProgramsInPlace(rows);
                        programsTbl.refresh();
                    });
                } finally { progsInFlight.set(false); }
            }
        });
    }

    private void refreshAllFunctions() {
        if (!funsInFlight.compareAndSet(false, true)) return;

        HttpUrl url = HttpUrl.parse(ConstantsClient.FUNCTIONS_PAGE).newBuilder().build();
        Request req = new Request.Builder().url(url).get().build();

        HttpClientUtil.getClient().newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { funsInFlight.set(false); }
            @Override public void onResponse(Call call, Response resp) throws IOException {
                try (resp) {
                    if (!resp.isSuccessful() || resp.body()==null) return;
                    List<FunctionRow> rows = GSON.fromJson(resp.body().string(), FUNCTIONS_LIST_TYPE);
                    Platform.runLater(() -> {
                        mergeFunctionsInPlace(rows);
                        functionsTbl.refresh();
                    });
                } finally { funsInFlight.set(false); }
            }
        });
    }

    // ריענון "עדין" לתוכניות — בלי setAll/scrollTo
    public void mergeProgramsInPlace(java.util.List<ProgramRow> fresh) {
        var table = programsTbl;

        // נשמור בחירה לפי name, למקרה ש-JavaFX יאבד רפרנס באותה אינדקס
        ProgramRow selected = table.getSelectionModel().getSelectedItem();
        String keepSelectedName = (selected != null ? selected.getName() : null);

        // מיפוי fresh לפי key (name)
        java.util.Map<String, ProgramRow> freshByKey = new java.util.HashMap<>();
        for (ProgramRow p : fresh) {
            freshByKey.put(p.identityKey(), p);
        }

        // 1) עדכון/החלפה פר-אינדקס על פריטים קיימים
        var items = table.getItems();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            ProgramRow cur = items.get(i);
            ProgramRow nw = freshByKey.get(cur.identityKey());
            if (nw != null) {
                seen.add(nw.identityKey());
                if (!cur.equalsContent(nw)) {
                    // החלפה נקודתית — שומרת על האינדקס וה-viewport יציב
                    items.set(i, nw);
                }
            } else {
                // לא קיים יותר בשרת — נסמן להסרה (נוריד בשלב 3)
            }
        }

        // 2) הוספת חדשים
        for (ProgramRow nw : fresh) {
            if (!containsByKey(items, nw.identityKey())) {
                items.add(nw);
            }
        }

        // 3) הסרת שנמחקו
        items.removeIf(old -> !freshByKey.containsKey(old.identityKey()));

        // 4) השבתת בחירה אם צריך (אם הייתה ונעלמה/הוחלפה)
        if (keepSelectedName != null) {
            ProgramRow nowSel = table.getSelectionModel().getSelectedItem();
            if (nowSel == null || !keepSelectedName.equals(nowSel.getName())) {
                // אם אין בחירה – ננסה לבחור שוב לפי name
                for (ProgramRow p : items) {
                    if (keepSelectedName.equals(p.getName())) {
                        table.getSelectionModel().select(p);
                        break;
                    }
                }
            }
        }
    }

    // ריענון "עדין" לפונקציות — בלי setAll/scrollTo
    public void mergeFunctionsInPlace(java.util.List<FunctionRow> fresh) {
        var table = functionsTbl;

        FunctionRow selected = table.getSelectionModel().getSelectedItem();
        String keepSelectedName = (selected != null ? selected.getName() : null);

        java.util.Map<String, FunctionRow> freshByKey = new java.util.HashMap<>();
        for (FunctionRow f : fresh) {
            freshByKey.put(f.identityKey(), f);
        }

        var items = table.getItems();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            FunctionRow cur = items.get(i);
            FunctionRow nw = freshByKey.get(cur.identityKey());
            if (nw != null) {
                seen.add(nw.identityKey());
                if (!cur.equalsContent(nw)) {
                    items.set(i, nw);
                }
            } else {
                // יוסר בשלב 3
            }
        }

        for (FunctionRow nw : fresh) {
            if (!containsByKey(items, nw.identityKey())) {
                items.add(nw);
            }
        }

        items.removeIf(old -> !freshByKey.containsKey(old.identityKey()));

        if (keepSelectedName != null) {
            FunctionRow nowSel = table.getSelectionModel().getSelectedItem();
            if (nowSel == null || !keepSelectedName.equals(nowSel.getName())) {
                for (FunctionRow f : items) {
                    if (keepSelectedName.equals(f.getName())) {
                        table.getSelectionModel().select(f);
                        break;
                    }
                }
            }
        }
    }

    // עזר כללי: האם הרשימה מכילה פריט עם key מסוים
    private static <T> boolean containsByKey(java.util.List<T> items, String key) {
        if (key == null) return false;
        for (T t : items) {
            if (t instanceof ProgramRow pr) {
                if (key.equals(pr.identityKey())) return true;
            } else if (t instanceof FunctionRow fr) {
                if (key.equals(fr.identityKey())) return true;
            }
        }
        return false;
    }


    @FXML
    void onBtnExecuteProgramListener(ActionEvent event) throws IOException {
        final String FXML_PATH = ConstantsClient.EXECUTION_FXML_RESOURCE_LOCATION;

        // מציאת ה-FXML בצורה בטוחה
        java.net.URL fxml = ProgramFunctionsController.class.getResource(FXML_PATH);
        if (fxml == null) {
            // לא מצאנו את הקובץ – אל תקרסי, רק הודעה ונחזור
            new Alert(Alert.AlertType.ERROR, "Execution FXML not found at: " + FXML_PATH).showAndWait();
            return;
        }

        FXMLLoader loader = new FXMLLoader(fxml);
        javafx.scene.Parent root = loader.load();

        MainExecutionController controller = loader.getController();
        controller.setMainController(this.mainController);

        Stage dialog = new Stage();
        dialog.setTitle("Execution");
        Stage owner = (Stage) programsTbl.getScene().getWindow();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(root));


        dialog.setWidth(owner.getWidth());
        dialog.setHeight(owner.getHeight());
        dialog.centerOnScreen();

        owner.hide();
        dialog.setOnHidden(ev -> owner.show());

        String userName = this.mainController.getUserName();
        controller.setUserName(userName);

        ProgramRow selectedProgram = programsTbl.getSelectionModel().getSelectedItem();
        if (selectedProgram == null) return;

        this.mainController.setExecutionController(controller);
        this.mainController.initialExecutionScreen(selectedProgram.getName(), true);
        dialog.show();
    }




    @FXML
    void onBtnExecuteFunctionListener(ActionEvent event) throws IOException {
        final String FXML_PATH = ConstantsClient.EXECUTION_FXML_RESOURCE_LOCATION;
        java.net.URL fxml = ProgramFunctionsController.class.getResource(FXML_PATH);
        if (fxml == null) {
            new Alert(Alert.AlertType.ERROR, "Execution FXML not found at: " + FXML_PATH).showAndWait();
            return;
        }
        FXMLLoader loader = new FXMLLoader(fxml);
        javafx.scene.Parent root = loader.load();


        MainExecutionController controller = loader.getController();
        controller.setMainController(this.mainController);

        Stage dialog = new Stage();
        dialog.setTitle("Execution");
        dialog.setMinWidth(900);
        dialog.setMinHeight(600);


        Stage owner = (Stage) functionsTbl.getScene().getWindow();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);

        Scene scene = new Scene(root);
        dialog.setScene(scene);

        dialog.setWidth(owner.getWidth());
        dialog.setHeight(owner.getHeight());
        dialog.centerOnScreen();

        owner.hide();
        dialog.setOnHidden(ev -> owner.show());

        String userName = this.mainController.getUserName();
        controller.setUserName(userName);

        FunctionRow selectedFunction = functionsTbl.getSelectionModel().getSelectedItem();
        if (selectedFunction == null)
            return;

        this.mainController.setExecutionController(controller);
        this.mainController.initialExecutionScreen(selectedFunction.getName(), false);

       // controller.setAverageCredits(0); // אין ממוצע לפונקציה
        dialog.show();
    }



}