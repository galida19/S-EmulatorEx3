package client.utils.constantsClient;

import com.google.gson.Gson;

public class ConstantsClient {

    // fxml locations
    public final static String DASHBOARD_FXML_RESOURCE_LOCATION = "/client/component/dashboard/dashboard.fxml";
    public final static String LOGIN_PAGE_FXML_RESOURCE_LOCATION = "/client/component/login/login.fxml";
    public final static String EXECUTION_FXML_RESOURCE_LOCATION = "/client/component/execution/mainExecution.fxml";
    // Server resources locations
    public final static String BASE_DOMAIN = "localhost";
    private final static String BASE_URL = "http://" + BASE_DOMAIN + ":8080";
    private final static String CONTEXT_PATH = "/se";
    private final static String FULL_SERVER_PATH = BASE_URL + CONTEXT_PATH;

    public final static String LOGIN_PAGE = FULL_SERVER_PATH + "/login";
    public final static String USERS_PAGE = FULL_SERVER_PATH + "/users";
    public final static String PROGRAMS_PAGE = FULL_SERVER_PATH + "/programs";
    public final static String FUNCTIONS_PAGE = FULL_SERVER_PATH + "/functions";
    public final static String DISPLAY_SERVLET = FULL_SERVER_PATH + "/display";
    public final static String EXPAND_SERVLET = FULL_SERVER_PATH + "/expand";
    public final static String REGULAR_RUN_SERVLET = FULL_SERVER_PATH + "/regular-run";
    public final static String DEBUG_RUN_SERVLET = FULL_SERVER_PATH + "/debug-run";
    public final static String HISTORY_RUN_SERVLET = FULL_SERVER_PATH + "/history";
    public final static String CREDITS_SERVLET = FULL_SERVER_PATH + "/credits";
    public final static String LOAD_FILE_PAGE = FULL_SERVER_PATH + "/load-file";
    public static final String USER_RUNS_SERVLET = FULL_SERVER_PATH + "/user-runs";


    // GSON instance
    public final static Gson GSON_INSTANCE = new Gson();

    public static final String PROGRAM_NAME = "program_name";
    public static final String IS_PROGRAM = "is_program";
    public static final String DEGREE_OF_EXPAND = "degree_of_expand";

}
