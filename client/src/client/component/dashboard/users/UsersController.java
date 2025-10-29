package client.component.dashboard.users;

import client.component.dashboard.DashboardController;
import client.utils.constantsClient.ConstantsClient;
import client.utils.http.HttpClientUtil;
import dto.HistoryRow;
import dto.UserRow;
import dto.VariableRow;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import okhttp3.*;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;


public class UsersController {
    private DashboardController mainController;
    // --- Users table ---
    @FXML private TableView<UserRow> availableUsersTbl;
    @FXML private TableColumn<UserRow, String> availableUsersColName;
    @FXML private TableColumn<UserRow, Number> availableUsersColProgramsNumber;
    @FXML private TableColumn<UserRow, Number> availableUsersColFunctionsNumber;
    @FXML private TableColumn<UserRow, Number> availableUsersColCredits;
    @FXML private TableColumn<UserRow, Number> availableUsersColUsedCredit;
    @FXML private TableColumn<UserRow, Number> availableUsersColRunsNumber;
    @FXML private Button unselectUserBtn;

    // --- History table ---
    @FXML private TableView<HistoryRow> historyTbl;
    @FXML private TableColumn<HistoryRow, Number> historyRunNumberCol;
    @FXML private TableColumn<HistoryRow, String> historyIsProgramCol;
    @FXML private TableColumn<HistoryRow, String> historyNameCol;
    @FXML private TableColumn<HistoryRow, String> historyArchitectureCol;
    @FXML private TableColumn<HistoryRow, Number> historyDegreeCol;
    @FXML private TableColumn<HistoryRow, Number> historyResultCol;
    @FXML private TableColumn<HistoryRow, Number> historyCyclesCol;

    // --- Status / variables section ---
    @FXML private VBox showStatusVariablesVbox;
    @FXML private Label chosenRunVariablesLbl;
    @FXML private TableView<VariableRow> variablesStatusTable;
    @FXML private TableColumn<VariableRow, String> variableNameCol;
    @FXML private TableColumn<VariableRow, String> variableValueCol;
    @FXML private Button showStatusBtn;
    @FXML private Button reRunBtn;



    // --- Data ---
    private final ObservableList<UserRow> usersItems = FXCollections.observableArrayList();
    private final ObservableList<HistoryRow> historyItems = FXCollections.observableArrayList();
    private final ObservableList<VariableRow> variablesItems = FXCollections.observableArrayList();

    private final java.util.concurrent.atomic.AtomicBoolean usersReqInFlight = new java.util.concurrent.atomic.AtomicBoolean(false);
    private javafx.animation.Timeline usersTimeline;

    private final java.util.concurrent.atomic.AtomicBoolean historyReqInFlight = new java.util.concurrent.atomic.AtomicBoolean(false);
    private final java.util.concurrent.atomic.AtomicBoolean varsReqInFlight    = new java.util.concurrent.atomic.AtomicBoolean(false);

    private javafx.animation.Timeline hvTimeline;
    private boolean hvInFlight = false;

    private String currentHistoryUser = null;
    private Integer selectedRunNumber = null;

    public void setMainController(DashboardController mainController) {
        this.mainController = mainController;
    }

    @FXML
    private void initialize() {
        // Users columns
        availableUsersColName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        availableUsersColProgramsNumber.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getProgramsNumber()));
        availableUsersColFunctionsNumber.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getFunctionsNumber()));
        availableUsersColCredits.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getCredits()));
        availableUsersColUsedCredit.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getUsedCredits()));
        availableUsersColRunsNumber.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getRunsNumber()));


        availableUsersTbl.setItems(usersItems);
        availableUsersTbl.setPlaceholder(new Label("No users"));

        // History columns
        historyRunNumberCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getRunNumber()));
        historyIsProgramCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProgramOrFunction()));
        historyNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOriginalName()));
        historyArchitectureCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getArchitectureType()));
        historyDegreeCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getDegree()));
        historyResultCol.setCellValueFactory(c ->
                new javafx.beans.property.SimpleLongProperty(
                        Math.round(c.getValue().getResultY())
                )
        );

        historyCyclesCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCycles()));

        historyTbl.setItems(historyItems);
        historyTbl.setPlaceholder(new Label("No history for selected user"));

        // Variables table
        variableNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        variableValueCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getValue()));
        variablesStatusTable.setItems(variablesItems);
        variablesStatusTable.setPlaceholder(new Label("No variables"));

        showStatusVariablesVbox.managedProperty().bind(showStatusVariablesVbox.visibleProperty());
        showStatusBtn.managedProperty().bind(showStatusBtn.visibleProperty());
        reRunBtn.managedProperty().bind(reRunBtn.visibleProperty());
        variablesStatusTable.managedProperty().bind(variablesStatusTable.visibleProperty());
        chosenRunVariablesLbl.managedProperty().bind(chosenRunVariablesLbl.visibleProperty());

        showStatusBtn.setText("Show status");

        showStatusVariablesVbox.setVisible(false);
        showStatusBtn.setVisible(false);
        reRunBtn.setVisible(false);
        unselectUserBtn.setDisable(true);
        historyTbl.setFixedCellSize(25);



        historyTbl.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
            if (newRow != null) {
                selectedRunNumber = newRow.getRunNumber();

                chosenRunVariablesLbl.setText("Chosen Run Variables status — Run #" + selectedRunNumber);
                showStatusBtn.setVisible(true);
                reRunBtn.setVisible(true);
                showStatusVariablesVbox.setVisible(false);
                variablesItems.clear();
            } else {
                selectedRunNumber = null;
                hideStatusArea();
            }
        });

        initializeUserSelectionListener();

        availableUsersTbl.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            showStatusVariablesVbox.setVisible(false);
            showStatusBtn.setVisible(false);
            reRunBtn.setVisible(false);

            if (newSel != null) {
                currentHistoryUser = newSel.getName();
                unselectUserBtn.setDisable(false);
                variablesItems.clear();

                if (mainController != null) {
                    mainController.onUserSelectedListener(newSel);
                }
            } else {
                currentHistoryUser = null;
                unselectUserBtn.setDisable(true);
                historyItems.clear();
                variablesItems.clear();
                hideStatusArea();
            }

            historyTbl.getSelectionModel().selectedItemProperty().addListener((o, oldV, newV) -> {
                if (newV != null && showStatusVariablesVbox.isVisible()) {
                    scrollSelectedHistoryRowToTop();
                }
            });

        });

        usersTimeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> refreshUsers())
        );
        usersTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        usersTimeline.play();

    }

    public void refreshUsersNowAndHighlight(String username) {

        if (!usersReqInFlight.compareAndSet(false, true)) {

            Platform.runLater(() -> highlightUser(username));
            return;
        }

        var url = okhttp3.HttpUrl.parse(ConstantsClient.USERS_PAGE).newBuilder().build();
        var req = new okhttp3.Request.Builder().url(url).get().build();

        HttpClientUtil.getClient().newCall(req).enqueue(new okhttp3.Callback() {
            @Override public void onFailure(okhttp3.Call call, java.io.IOException e) {
                usersReqInFlight.set(false);
            }

            @Override public void onResponse(okhttp3.Call call, okhttp3.Response resp) throws java.io.IOException {
                try (resp) {
                    if (!resp.isSuccessful() || resp.body() == null) return;

                    String json = resp.body().string();
                    java.util.List<UserRow> users =
                            new com.google.gson.Gson().fromJson(
                                    json, new com.google.gson.reflect.TypeToken<java.util.List<UserRow>>(){}.getType()
                            );

                    Platform.runLater(() -> {
                        usersItems.setAll(users);
                        highlightUser(username);
                    });
                } finally {
                    usersReqInFlight.set(false);
                }
            }
        });
    }

    public void highlightUser(String username) {
        Platform.runLater(() -> {
            for (UserRow user : usersItems) {
                if (user.getName().equals(username)) {
                    availableUsersTbl.getSelectionModel().select(user);
                    availableUsersTbl.scrollTo(user);
                    break;
                }
            }
        });
    }


    private UserRow findCurrentUser(String userName, List<UserRow> usersData) {
        for(UserRow user : usersData) {
            if(user.getName().equals(userName)) {
                return user;
            }
        }
        return null;
    }


   private void refreshUsers() {

        if (!usersReqInFlight.compareAndSet(false, true)) return;

        var url = okhttp3.HttpUrl.parse(ConstantsClient.USERS_PAGE).newBuilder().build();
       System.out.println("[users refresh] URL = " + url);
        var req = new okhttp3.Request.Builder().url(url).get().build();

        HttpClientUtil.getClient().newCall(req).enqueue(new okhttp3.Callback() {
            @Override public void onFailure(okhttp3.Call call, java.io.IOException e) {
                usersReqInFlight.set(false);
                System.out.println("[users refresh] failure: " + e.getMessage());
            }

            @Override public void onResponse(okhttp3.Call call, okhttp3.Response resp) throws java.io.IOException {
                try (resp) {
                    if (!resp.isSuccessful() || resp.body() == null) {
                        System.out.println("[users refresh] http " + resp.code());
                        return;
                    }
                    String json = resp.body().string();
                    java.util.List<UserRow> users =
                            new com.google.gson.Gson().fromJson(
                                    json, new com.google.gson.reflect.TypeToken<java.util.List<UserRow>>(){}.getType()
                            );


                    javafx.application.Platform.runLater(() -> {

                        // usersData.setAll(users);

                        java.util.Set<String> existing = new java.util.HashSet<>();
                        for (UserRow u : usersItems) existing.add(u.getName());

                        for (UserRow u : users) {
                            if (!existing.contains(u.getName())) {
                                usersItems.add(u);
                            } else {
                                UserRow cur = findCurrentUser(u.getName(), usersItems);
                                if (cur != null) {
                                    cur.setFunctionsNumber(u.getFunctionsNumber());
                                    cur.setProgramsNumber(u.getProgramsNumber());
                                    cur.setUsedCredits(u.getUsedCredits());
                                    cur.setCredits(u.getCredits());
                                    cur.setRunsNumber(u.getRunsNumber());
                                }
                            }
                        }
                        availableUsersTbl.refresh();
                    });
                } catch (Exception ex) {
                    System.out.println("[users refresh] parse/update error: " + ex.getMessage());
                    System.out.println("[users ");
                } finally {
                    usersReqInFlight.set(false);
                }
            }
        });
    }

    @FXML
    public void onUserSelectedListener(MouseEvent e) {
        UserRow sel = availableUsersTbl.getSelectionModel().getSelectedItem();
        this.showStatusVariablesVbox.setVisible(false);
        this.showStatusBtn.setVisible(false);
        this.reRunBtn.setVisible(false);
        boolean has = sel != null;
        unselectUserBtn.setDisable(!has);
        if (has) {
            currentHistoryUser = sel.getName();
            showStatusVariablesVbox.setVisible(false);
            variablesItems.clear();
            mainController.onUserSelectedListener(sel);
        }
     else {
        currentHistoryUser = null;
        historyItems.clear();
        variablesItems.clear();
        hideStatusArea();
    }
    }

    @FXML
    public void onUnselectedUserBtnListener() {
        availableUsersTbl.getSelectionModel().clearSelection();
        historyItems.clear();
        variablesItems.clear();
        hideStatusArea();
        unselectUserBtn.setDisable(true);
        currentHistoryUser = null;
        selectedRunNumber = null;

        if (mainController != null) {
            mainController.startHistoryAutoRefreshFor(null);
        }
    }


    @FXML
    public void onSelectedHistoryRunListener(MouseEvent e) {
        HistoryRow sel = historyTbl.getSelectionModel().getSelectedItem();
        boolean has = sel != null;

        showStatusBtn.setVisible(has);
        reRunBtn.setVisible(has);

        if (has) {
            chosenRunVariablesLbl.setText("Chosen Run Variables status — Run #" + sel.getRunNumber());

            showStatusVariablesVbox.setVisible(false);
            showStatusBtn.setText("Show status");
            variablesItems.clear();

        } else {
            hideStatusArea();

        }
    }



    @FXML
    public void onShowStatusBtnListener() {
        HistoryRow sel = historyTbl.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        boolean showing = showStatusVariablesVbox.isVisible();
        if (showing) {
            showStatusVariablesVbox.setVisible(false);
            showStatusBtn.setText("Show status");
        } else {
            populateVariablesFromRun(sel);
            showStatusVariablesVbox.setVisible(true);
            showStatusBtn.setText("Hide status");
            scrollSelectedHistoryRowToTop();
        }
    }


    private void scrollSelectedHistoryRowToTop() {
        HistoryRow row = historyTbl.getSelectionModel().getSelectedItem();
        if (row == null) return;

        int idx = historyTbl.getItems().indexOf(row);
        if (idx < 0) return;

        javafx.animation.PauseTransition pt = new javafx.animation.PauseTransition(javafx.util.Duration.millis(60));
        pt.setOnFinished(ev -> {

            historyTbl.scrollTo(idx);

            javafx.application.Platform.runLater(() -> {
                // מצאי את הסקרולבר האנכי ואת ה־virtual-flow של הטבלה
                javafx.scene.control.ScrollBar vbar = (javafx.scene.control.ScrollBar) historyTbl.lookup(".scroll-bar:vertical");
                javafx.scene.Node vfNode = historyTbl.lookup(".virtual-flow");

                if (vbar == null || !(vfNode instanceof javafx.scene.layout.Region vf)) return;

                double rowH = historyTbl.getFixedCellSize() > 0 ? historyTbl.getFixedCellSize() : 24.0;
                double viewport = Math.max(1, vf.getHeight());
                int visibleRows = Math.max(1, (int) Math.floor(viewport / rowH));

                int total = historyTbl.getItems().size();
                if (total <= visibleRows) return;

                int maxTopIndex = Math.max(0, total - visibleRows);
                double topIndex = Math.min(idx, maxTopIndex);

                double frac = (maxTopIndex == 0) ? 0.0 : (topIndex / maxTopIndex);
                double value = vbar.getMin() + frac * (vbar.getMax() - vbar.getMin());
                vbar.setValue(value);

                historyTbl.getSelectionModel().select(idx);
                historyTbl.getFocusModel().focus(idx);
            });
        });
        pt.play();
    }



    private void focusHistorySelection() {
        HistoryRow sel = historyTbl.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        int idx = historyTbl.getItems().indexOf(sel);
        if (idx < 0) return;

        javafx.application.Platform.runLater(() -> {
            historyTbl.getSelectionModel().select(idx);
            historyTbl.getFocusModel().focus(idx, historyRunNumberCol);
            historyTbl.requestFocus();

            int target = Math.max(0, idx - 2);
            historyTbl.scrollTo(target);
        });
    }


    private void populateVariablesFromRun(HistoryRow row) {
        variablesItems.clear();
        if (row == null) return;

        Map<String, Long> vars = row.getAllVariables();
        if (vars == null || vars.isEmpty()) return;

        List<Map.Entry<String, Long>> entries = new ArrayList<>(vars.entrySet());

        entries.sort((e1, e2) -> {
            String v1 = e1.getKey();
            String v2 = e2.getKey();

            int g1 = groupOf(v1);
            int g2 = groupOf(v2);
            if (g1 != g2) return Integer.compare(g1, g2);

            return Integer.compare(extractIndex(v1), extractIndex(v2));
        });

        for (Map.Entry<String, Long> e : entries) {
            String name = e.getKey();
            String val  = String.valueOf(e.getValue() == null ? 0L : e.getValue());
            variablesItems.add(new VariableRow(name, val));
        }

        variablesStatusTable.scrollTo(0);
    }

    private int groupOf(String v) {
        if (v == null) return 3;
        if (v.equalsIgnoreCase("y")) return 0;
        if (v.startsWith("x")) return 1;
        if (v.startsWith("z")) return 2;
        return 3;
    }

    private int extractIndex(String v) {
        if (v == null || v.length() < 2) return Integer.MAX_VALUE;
        try {
            return Integer.parseInt(v.substring(1));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }


    @FXML
    public void onReRunBtnListener() {
        HistoryRow sel = historyTbl.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        if (mainController != null) {
            try {
                mainController.onReRunButtonListener(sel);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }


    private void hideStatusArea() {
        showStatusVariablesVbox.setVisible(false);
        showStatusBtn.setVisible(false);
        reRunBtn.setVisible(false);
        variablesItems.clear();
        showStatusBtn.setText("Show status");
    }



    public void setUsers(java.util.List<UserRow> rows) { usersItems.setAll(rows); }
    public void setHistory(java.util.List<HistoryRow> rows) { historyItems.setAll(rows); }
    public void setVariables(java.util.List<VariableRow> rows) {
        variablesItems.setAll(rows);
        showStatusVariablesVbox.setVisible(!rows.isEmpty());
    }

    private void initializeUserSelectionListener() {
        availableUsersTbl.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            showStatusVariablesVbox.setVisible(false);
            showStatusBtn.setVisible(false);
            reRunBtn.setVisible(false);

            if (newSel != null) {
                currentHistoryUser = newSel.getName();
                unselectUserBtn.setDisable(false);
                variablesItems.clear();
                historyItems.clear();
                historyTbl.refresh();

                if (mainController != null) {
                    mainController.startHistoryAutoRefreshFor(currentHistoryUser);
                }
            } else {
                currentHistoryUser = null;
                unselectUserBtn.setDisable(true);
                historyItems.clear();
                variablesItems.clear();
                hideStatusArea();

                if (mainController != null) {
                    mainController.startHistoryAutoRefreshFor(null);
                }
            }
        });
    }
    public void updateHistory(List<HistoryRow> rows, boolean isUserChanged) {
        if (isUserChanged) {
            historyItems.setAll(rows);
        } else {
            List<HistoryRow> delta = getHistoryDelta(this.historyItems, rows);
            this.historyItems.addAll(delta);
        }
        this.historyTbl.refresh();
    }

    public List<HistoryRow> getHistoryDelta(List<HistoryRow> original, List<HistoryRow> currentRunHistoryToDisplay){
        List<HistoryRow> historyDelta = new ArrayList<>();
        Set<Integer> alreadyExisted = new HashSet<>();
        for(HistoryRow run : original){
            alreadyExisted.add(run.getRunNumber());
        }
        for(HistoryRow run : currentRunHistoryToDisplay){
            if(!alreadyExisted.contains(run.getRunNumber())){
                historyDelta.add(run);
            }
        }
        return historyDelta;
    }

    public void updateSingleUserCount(String username, int newCount) {
        Platform.runLater(() -> {
            for (UserRow row : availableUsersTbl.getItems()) {
                if (row.getName().equals(username)) {
                    row.setRunsNumber(newCount);
                    availableUsersTbl.refresh(); // לא usersTable
                    System.out.println("[CLIENT] updating " + username + " runs -> " + newCount);
                    return;
                }
            }
        });
    }

    public UserRow getSelectedUser(){
        return this.availableUsersTbl.getSelectionModel().getSelectedItem();
    }

    public void updateCredits(String username, long credits){
        String finalUrl = HttpUrl
                .parse(ConstantsClient.CREDITS_SERVLET)
                .newBuilder()
                .addQueryParameter("operation", "new")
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




}
