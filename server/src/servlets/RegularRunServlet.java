package servlets;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dto.RunProgramRequest;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.engine.engineV3.EngineV3;
import logic.execution.ExecutionRunDto;
import utils.SessionUtils;
import utils.constantsServer.ConstantServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * התאמה ללקוח שלך:
 * - EngineV3 מהחבילה logic.engine.engineV3
 * - ExecutionRunDto מהחבילה logic.execution
 * - גוף הבקשה (JSON) תואם למה שאת שולחת מה-Client ב-btnRun (credits, programName, isProgram, degreeOfExpand, architecture, originalInputs, inputs).
 *
 * וודאי שה-urlPatterns תואם ל-ConstantsClient.REGULAR_RUN_SERVLET בצד הלקוח.
 */
@WebServlet(name = "RegularRunServlet", urlPatterns = "/regular-run")
public class RegularRunServlet extends HttpServlet {

    private static final Gson GSON = new GsonBuilder().create();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        System.out.println("[SERVER] RegularRunServlet.doPost() hit");

        try {
            BufferedReader reader = req.getReader();
            RunProgramRequest r = GSON.fromJson(reader, RunProgramRequest.class);
            System.out.println("[CHK A] parsed RunProgramRequest = " + (r != null));

            if (r == null) {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON body");
                System.out.println("[CHK B] sending 400 and RETURN");
                return;
            }

            Map<String, Long> original = (r.getOriginalInputs() != null) ? r.getOriginalInputs() : java.util.Map.of();
            long[] inputs         = (r.getInputs() != null) ? r.getInputs() : new long[0];
            System.out.println("[CHK C] originalInputs=" + original + ", inputs=" + java.util.Arrays.toString(inputs));

            String username = SessionUtils.getUsername(req);
            if (username == null || username.isBlank()) {
                Object u = req.getSession(false) != null ? req.getSession(false).getAttribute(ConstantServer.USERNAME) : null;
                username = (u instanceof String s && !s.isBlank()) ? s : "anonymous";
            }
            System.out.println("[CHK D] username=" + username);

            ServletContext ctx = getServletContext();
            EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
            System.out.println("[CHK E] engine is null? " + (engine == null));
            if (engine == null) {
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Engine not initialized");
                System.out.println("[CHK F] sending 500 and RETURN");
                return;
            }

            System.out.println("[CHK G] calling engine.runProgram(...)");
            ExecutionRunDto result = engine.runProgram(
                    r.getCredits(),
                    r.getDegreeOfRun(),
                    original,
                    username,
                    r.getArchitecture(),
                    r.getProgramName(),
                    r.isProgram(),
                    inputs
            );
            System.out.println("[CHK H] result is null? " + (result == null));

            // ריצה תקינה – מונים
            java.util.concurrent.ConcurrentMap<String, Integer> runs =
                    (java.util.concurrent.ConcurrentMap<String, Integer>) ctx.getAttribute("userRunCount");
            if (runs == null) {
                runs = new java.util.concurrent.ConcurrentHashMap<>();
                ctx.setAttribute("userRunCount", runs);
            }
            runs.merge(username, 1, Integer::sum);
            System.out.println("[RUN-COUNT][REGULAR] user=" + username + " -> " + runs.get(username));

            // תשובה ללקוח
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            String jsonOut = GSON.toJson(result);   // גם אם result==null זה "null"
            System.out.println("[SERVER JSON OUT] " + jsonOut);
            resp.getWriter().write(jsonOut);
            System.out.println("[CHK I] response written");

        } catch (Exception ex) {
            System.out.println("[ERROR] doPost threw exception:");
            ex.printStackTrace(System.out);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error: " + ex.getMessage());
        }
    }

}
