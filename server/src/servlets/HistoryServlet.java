package servlets;

import com.google.gson.Gson;
import dto.HistoryRequestDto;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.debug.DebugContextDto;
import logic.engine.engineV3.EngineV3;
import utils.constantsServer.ConstantServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;

// התאימי את ה-DTOים לשמות אצלך בפרויקט
import dto.HistoryRow;           // ה-DTO שה-Client מצפה לקבל לטבלת ההיסטוריה
//import dto.HistoryRequestDto;    // גוף POST לבקשה להוספת ריצה להיסטוריה
//import dto.DebugContextDto;      // חלק מ-HistoryRequestDto (אם אצלך זה שם אחר – עדכני)

@WebServlet(name = "HistoryServlet", urlPatterns = "/history")
public class HistoryServlet extends HttpServlet {
    private static final String CT_JSON_UTF8 = "application/json;charset=UTF-8";
    private final Gson gson = new Gson();

    /** GET /history?user=gal  (או ?username=gal)
     *  מחזיר List<HistoryRow> עבור המשתמש המבוקש
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType(CT_JSON_UTF8);

        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        if (engine == null) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Engine not initialized\"}");
            return;
        }

        // תומך גם ב-?user= וגם ב-?username=
        String user = req.getParameter("user");
        if (user == null || user.isBlank()) {
            user = req.getParameter("username");
        }
        if (user == null || user.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Missing 'user' or 'username' query parameter\"}");
            return;
        }

        try {
            List<HistoryRow> runHistory = engine.getUserRunHistory(user);

            // אם ה-Engine מחזיר טיפוס פנימי אחר – כאן עושים map ל-HistoryRow בהתאם לשדות שלך.

            resp.getWriter().write(gson.toJson(runHistory));
        } catch (Exception ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(gson.toJson(
                    java.util.Map.of("error", ex.getMessage() == null ? "Server error" : ex.getMessage())
            ));
        }
    }


    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        if (engine == null) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Engine not initialized\"}");
            return;
        }

        try (BufferedReader reader = req.getReader()) {
            HistoryRequestDto body = new Gson().fromJson(reader, HistoryRequestDto.class);
            if (body == null) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"error\":\"Invalid JSON body\"}");
                return;
            }

            String programName  = body.getProgramInContext();
            boolean isProgram   = body.isProgram();
            int degreeOfRun     = body.getDegreeOfRun();
            String architecture = body.getArchitecture();
            DebugContextDto dbg = body.getDebugContext();

            // קריטי: לקרוא למתודה הנכונה שמוסיפה דיבאג להיסטוריה במנוע שלך
            engine.addProgramRunToHistory(dbg, degreeOfRun, programName, isProgram, architecture);
            // אם השם אצלך הוא addCurrentRunToHistory – החליפי לשורה הבאה במקום הקודמת:
            // engine.addCurrentRunToHistory(dbg, degreeOfRun, programName, isProgram, architecture);

            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (Exception ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(new Gson().toJson(
                    java.util.Map.of("error", ex.getMessage() == null ? "Server error" : ex.getMessage())
            ));
        }
    }

}
