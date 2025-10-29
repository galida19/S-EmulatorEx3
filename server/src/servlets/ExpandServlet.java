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

@WebServlet(name = "servlets.ExpandServlet", urlPatterns = "/expand")
public class ExpandServlet extends HttpServlet {
    private static final Gson GSON = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        System.out.println("[SERVER] ExpandServlet.doGet() hit");
        // --- 1) פרמטרים ---
        String programName = req.getParameter(ConstantServer.PROGRAM_NAME);   // "program_name"
        String isProgramStr = req.getParameter(ConstantServer.IS_PROGRAM);    // "is_program" => "true"/"false"
        String degreeStr    = req.getParameter(ConstantServer.DEGREE_OF_EXPAND); // "degree_of_expand"

        if (programName == null || isProgramStr == null || degreeStr == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing required parameters.");
            return;
        }

        boolean isProgram = Boolean.parseBoolean(isProgramStr);

        final int degree;
        try {
            degree = Integer.parseInt(degreeStr);
        } catch (NumberFormatException nfe) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "degree_of_expand must be an integer.");
            return;
        }

        // --- 2) מנוע ---
        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        if (engine == null) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Engine not initialized.");
            return;
        }

        // --- 3) הרחבה ---
        ProgramFunctionDto expanded = engine.expand(programName, isProgram, degree);
        System.out.println(expanded.getProgramName());
        for(int i= 0;i<expanded.getAllTypeVariablesInOrder().size();i++)
        {
            System.out.println(expanded.getAllTypeVariablesInOrder().get(i));
        }
        System.out.println("ENDDDD");
        if (expanded == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Program/function not found or cannot expand.");
            return;
        }

        // --- 4) תשובה JSON ---
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(GSON.toJson(expanded));
    }
}
