package servlets;

import com.google.gson.Gson;
import dto.UserRow;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import utils.SessionUtils;
import utils.users.UserManager;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@WebServlet(name = "UsersServlet", urlPatterns = "/users")
public class UsersServlet extends HttpServlet {

    private static final String APPLICATION_JSON = "application/json;charset=UTF-8";
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType(APPLICATION_JSON);

        try (PrintWriter out = resp.getWriter()) {
            ServletContext context = getServletContext();
            UserManager userManager = Optional.ofNullable((UserManager) context.getAttribute("userManager"))
                    .orElseThrow(() -> new IllegalStateException("UserManager not found in context"));

            Collection<UserRow> users = userManager.getUsers().values();
            out.print(gson.toJson(users));
            out.flush();

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Failed to retrieve users: " + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType(APPLICATION_JSON);

        try {
            ServletContext context = getServletContext();
            UserManager userManager = Optional.ofNullable((UserManager) context.getAttribute("userManager"))
                    .orElseThrow(() -> new IllegalStateException("UserManager not found in context"));

            String username = SessionUtils.getUsername(req);
            if (username == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.getWriter().write("{\"error\":\"User not logged in\"}");
                return;
            }

            Map<String, UserRow> users = userManager.getUsers();
            UserRow user = users.get(username);

            if (user == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write("{\"error\":\"User not found: " + username + "\"}");
                return;
            }

            user.updateRunsNumber();
            resp.getWriter().write("{\"message\":\"Run count updated for " + username + "\"}");

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Failed to update user: " + e.getMessage() + "\"}");
        }
    }
}
