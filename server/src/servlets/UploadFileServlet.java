package servlets;

import com.google.gson.Gson;
//import constants.Constants;
import dto.UserRow;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import logic.engine.engineV3.EngineV3;
import logic.engine.engineV3.SystemEngineV3;
import logic.instruction.ConstantAssignmentInstruction;
import logic.loading.LoadResult;            // זה האובייקט שלך (success/message)
//import semulator.core.v3.SEmulatorEngineV3;
import utils.ServletUtils;
import utils.SessionUtils;
import utils.constantsServer.ConstantServer;
import utils.users.UserManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

@WebServlet(name = "UploadProgramServlet", urlPatterns = "/load-file")
@MultipartConfig(fileSizeThreshold = 32 * 1024, maxFileSize = 20L * 1024 * 1024)
public class UploadFileServlet extends HttpServlet {

    private static final String CT_JSON_UTF8 = "application/json;charset=UTF-8";
    private static final String FILE_FIELD = "file";
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        ServletContext ctx = getServletContext();
        EngineV3 engine = (EngineV3) ctx.getAttribute(ConstantServer.ENGINE);
        Object uploadLock = ServletUtils.getUploadLock(ctx);

        String username = SessionUtils.getUsername(req);
        if (username == null || username.isBlank()) {
            write(resp, new LoadResult(false, "No active session",0,0));
            return;
        }
        if (engine == null) {
            write(resp, new LoadResult(false, "Engine not initialized",0,0));
            return;
        }

        final Part filePart;
        try {
            filePart = req.getPart("file");
        } catch (ServletException e) {
            write(resp, new LoadResult(false, "Invalid multipart request: " + e.getMessage(),0,0));
            return;
        }
        if (filePart == null || filePart.getSize() == 0) {
            write(resp, new LoadResult(false, "No file uploaded",0,0));
            return;
        }

        String submitted = filePart.getSubmittedFileName();
        if (submitted == null || !submitted.toLowerCase().endsWith(".xml")) {
            write(resp, new LoadResult(false, "Error: File must have .xml extension.",0,0));
            return;
        }

        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("upload-", ".xml");
        try (java.io.InputStream in = filePart.getInputStream()) {
            java.nio.file.Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        LoadResult result;
        synchronized (uploadLock) {
            try {
                result = engine.loadProgramDetails(tmp, username);

                if (result.isSuccess()) {
                    UserManager userManager = ServletUtils.getUserManager(ctx);
                    UserRow userInfo = userManager.getUsers().get(username);
                    if (userInfo != null) {

                        int programs = result.getNumberOfPrograms();
                        int functions = result.getNumberOfFunctions();
                        userInfo.addPrograms(programs);
                        userInfo.addFunctions(functions);
                    }
                }
            } catch (Exception ex) {
                result = new LoadResult(false, ex.getMessage() == null ? "Upload error" : ex.getMessage(),0,0);
            } finally {
                try { Files.deleteIfExists(tmp); } catch (Exception ignore) {}
            }
        }

        write(resp, result);
    }


    private void write(HttpServletResponse resp, LoadResult result) throws IOException {
        resp.getWriter().write(gson.toJson(result));
    }
}
