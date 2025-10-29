package servlets;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dto.DebugProgramRequest;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.debug.DebugContextDto;
import logic.engine.engineV3.EngineV3;
import utils.SessionUtils;
import utils.constantsServer.ConstantServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@WebServlet(name = "DebugRunServlet", urlPatterns = "/debug-run")
public class DebugRunServlet extends HttpServlet {

    private static final Gson GSON = new GsonBuilder().create();

    // מפתחות לסשן – לשמירת צילום מצב אחרון ומטאדאטה בשביל STOP
    private static final String SESSION_LAST_CTX  = "dbg:lastCtx";
    private static final String SESSION_LAST_META = "dbg:lastMeta";

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        if (engine == null) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Engine not initialized");
            return;
        }

        // ====== טיפול ב-STOP (ללא גוף) ======
        String action = req.getParameter("action");
        if ("stop".equalsIgnoreCase(action)) {
            // ננסה לשלוף מהסשן את הצילום האחרון + המטאדאטה של הריצה
            DebugContextDto snap = (DebugContextDto) req.getSession().getAttribute(SESSION_LAST_CTX);
            @SuppressWarnings("unchecked")
            Map<String, Object> meta = (Map<String, Object>) req.getSession().getAttribute(SESSION_LAST_META);

            if (snap != null && meta != null) {
                try {
                    String programName = (String) meta.getOrDefault("programName", "");
                    boolean isProgram  = (boolean) meta.getOrDefault("isProgram", Boolean.TRUE);
                    int degreeOfRun    = (int) meta.getOrDefault("degreeOfRun", 1);
                    String arch        = (String) meta.getOrDefault("architecture", "");

                    engine.addProgramRunToHistory(
                            snap,
                            degreeOfRun,
                            programName,
                            isProgram,
                            arch
                    );
                } catch (Exception e) {
                    System.out.println("[DEBUG][STOP] persist failed: " + e.getMessage());
                }
            }

            // ניקוי ושחרור הסשן ולאחר מכן עצירת הדיבאג
            req.getSession().removeAttribute(SESSION_LAST_CTX);
            req.getSession().removeAttribute(SESSION_LAST_META);
            engine.stopDebug();

            resp.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // ====== שאר המצבים (init / stepOver / resume) – עם גוף JSON ======
        DebugProgramRequest r;
        try (BufferedReader reader = req.getReader()) {
            r = GSON.fromJson(reader, DebugProgramRequest.class);
        }
        if (r == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON body");
            return;
        }

        // שם משתמש
        String username = safeUsername(req);

        // הגנות מפני null
        Map<String, Long> originalInputs =
                (r.getInputsMap() != null) ? r.getInputsMap() : Collections.emptyMap();
        long[] inputs = (r.getInputs() != null) ? r.getInputs() : new long[0];

        // בורר פעולה לפי פרמטר is_initial_debug:
        // "true"  → startDebug
        // "false" → stepOver
        // null    → resumeUntilEndOrBreakpoint
        String isInit = req.getParameter("is_initial_debug");
        DebugContextDto result;
        if (isInit != null) {
            boolean initial = "true".equalsIgnoreCase(isInit);
            if (initial) {
                result = engine.startDebug(
                        username,
                        r.getProgramName(),
                        r.isProgram(),
                        r.getDegreeOfRun(),
                        originalInputs,
                        inputs
                );
            } else {
                // stepOver – אצלך ה־API: stepOver(programName, isProgram, credit)
                result = engine.stepOver(
                        r.getProgramName(),
                        r.isProgram(),
                        r.getCredits()
                );
            }
        } else {
            // resumeUntilEndOrBreakpoint – אצלך ה־API: resumeUntilEndOrBreakpoint(programName, isProgram, credit, inputs)
            result = engine.resumeUntilEndOrBreakpoint(
                    r.getProgramName(),
                    r.isProgram(),
                    r.getCredits(),
                    inputs
            );
        }

        // הזרקת userName לתוצאה (נחוץ להיסטוריה לפי משתמש)
        if (result != null && (result.getUserName() == null || result.getUserName().isBlank())) {
            result.setUserName(username);
        }

        // ====== היסטוריה: גם כשהסתיים (next==0) וגם כשאין מספיק קרדיטים (success=false) ======
        try {
            boolean finished         = (result != null && result.getNextInstructionNumber() == 0);
            boolean notEnoughCredits = (result != null && !result.isSuccess());

            if (finished || notEnoughCredits) {
                String arch = (r.getArchitecture() != null) ? r.getArchitecture() : "";
                engine.addProgramRunToHistory(
                        result,
                        r.getDegreeOfRun(),
                        r.getProgramName(),
                        r.isProgram(),
                        arch
                );

                // אם הסתיים – ננקה מהסשן כדי ש-STOP לא יכפיל היסטוריה
                req.getSession().removeAttribute(SESSION_LAST_CTX);
                req.getSession().removeAttribute(SESSION_LAST_META);
            } else {
                // עדיין לא הסתיים: שומרים צילום ומטאדאטה בסשן כדי שאפשר יהיה לרשום היסטוריה ב-STOP
                if (result != null) {
                    req.getSession().setAttribute(SESSION_LAST_CTX, result);
                    Map<String, Object> meta = new HashMap<>();
                    meta.put("programName", r.getProgramName());
                    meta.put("isProgram", r.isProgram());
                    meta.put("degreeOfRun", r.getDegreeOfRun());
                    meta.put("architecture", (r.getArchitecture() != null) ? r.getArchitecture() : "");
                    req.getSession().setAttribute(SESSION_LAST_META, meta);
                }
            }
        } catch (Exception e) {
            System.out.println("[DEBUG] persist-on-finish/credits failed: " + e.getMessage());
        }

        // תשובה ללקוח
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        System.out.println("[SERVER][DEBUG] next=" + (result != null ? result.getNextInstructionNumber() : -1)
                + ", finished=" + (result != null && result.isFinished()));
        resp.getWriter().write(GSON.toJson(result));
    }

    private String safeUsername(HttpServletRequest req) {
        String userName = SessionUtils.getUsername(req);
        if (userName != null && !userName.isBlank()) return userName;

        Object u = (req.getSession(false) != null)
                ? req.getSession(false).getAttribute(ConstantServer.USERNAME)
                : null;
        return (u instanceof String s && !s.isBlank()) ? s : "anonymous";
    }
}
