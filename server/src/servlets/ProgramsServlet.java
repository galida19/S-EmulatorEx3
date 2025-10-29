package servlets;

import com.google.gson.Gson;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import logic.engine.engineV3.EngineV3;
import utils.constantsServer.ConstantServer;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import dto.ProgramRow;

@WebServlet(name = "ProgramsServlet", urlPatterns = "/programs")
public class ProgramsServlet extends HttpServlet {
    private static final String CT_JSON_UTF8 = "application/json;charset=UTF-8";
    private final Gson gson = new Gson();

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

        try {
            // === OPTION A: מחזירים ProgramRow כפי שה-Client מצפה ===
            // שימי לב לשמות השדות שתואמים לטבלת ה-JavaFX בצד לקוח
            List<ProgramRow> rows = engine.getAllPrograms().stream() // או getPrograms() אם זו החתימה אצלך
                    .map(p -> new ProgramRow(
                            p.getName(),
                            p.getOwnerUserName(),
                            p.getInstructionsNumber(),
                            p.getMaxDegree(),
                            p.getRunsNumber(),
                            p.getAverageCredits()
                    ))
                    .collect(Collectors.toList());

            resp.getWriter().write(gson.toJson(rows));


        } catch (Exception ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(gson.toJson(
                    java.util.Map.of("error", ex.getMessage() == null ? "Server error" : ex.getMessage())
            ));
        }
    }
}
