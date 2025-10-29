package servlets;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.ConcurrentMap;

@WebServlet(name = "UserRunsServlet", urlPatterns = "/user-runs")
public class UserRunsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServletContext ctx = getServletContext();
        @SuppressWarnings("unchecked")
        ConcurrentMap<String, Integer> runs = (ConcurrentMap<String, Integer>) ctx.getAttribute("userRunCount");

        String username = (String) req.getSession().getAttribute("username");
        if (username == null) username = "anonymous";

        int count = (runs != null && runs.containsKey(username)) ? runs.get(username) : 0;

        JsonObject json = new JsonObject();
        json.addProperty("username", username);
        json.addProperty("count", count);

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(json.toString());
    }
}
