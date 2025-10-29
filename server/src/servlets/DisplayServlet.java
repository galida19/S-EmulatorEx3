package servlets;

import com.google.gson.Gson;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.engine.engineV3.EngineV3;
import logic.function.ProgramFunctionDto;
import utils.constantsServer.ConstantServer;

import java.io.IOException;

/**
 * GET /display?program_name=<name>&is_program=true|false
 * מחזיר JSON עם פרטי תוכנית/פונקציה להצגה במסך ההרצות.
 */
@WebServlet(name = "servlets.DisplayServlet", urlPatterns = "/display")
public class DisplayServlet extends HttpServlet {
    private static final Gson GSON = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        // הפרמטרים שה־Client שולח בדשבורד:
        final String programName = req.getParameter("program_name");
        final String isProgramStr = req.getParameter("is_program");

        if (programName == null || programName.isBlank() || isProgramStr == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Missing required params: program_name, is_program\"}");
            return;
        }

        final boolean isProgram = Boolean.parseBoolean(isProgramStr);

        // שליפת המנוע מה־ServletContext (כמו אצלך)
        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        if (engine == null) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Engine not initialized\"}");
            return;
        }

        try {
            ProgramFunctionDto details = engine.displayProgram(programName, isProgram);
            if (details == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write("{\"error\":\"Program/Function not found\"}");
                return;
            }

            resp.getWriter().write(GSON.toJson(details));
        } catch (Exception ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            String msg = ex.getMessage() != null ? ex.getMessage() : "Server error";
            resp.getWriter().write("{\"error\":\"" + escapeJson(msg) + "\"}");
        }
    }

    // עזר קטן כדי לא לשבור JSON בשגיאות
    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
