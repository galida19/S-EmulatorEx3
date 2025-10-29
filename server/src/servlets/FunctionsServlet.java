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

import dto.FunctionRow;

@WebServlet(name = "FunctionsServlet", urlPatterns = "/functions")
public class FunctionsServlet extends HttpServlet {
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
            List<FunctionRow> rows = engine.getAllFunctions().stream()
                    .map(f -> new FunctionRow(
                            f.getName(),
                            f.getProgramName(),
                            f.getOwnerUserName(),
                            f.getInstructionsNumber(),
                            f.getMaxDegree()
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
