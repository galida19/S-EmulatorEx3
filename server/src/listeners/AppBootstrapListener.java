package listeners;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import logic.engine.engineV3.EngineV3;
import logic.engine.engineV3.SystemEngineV3;
import utils.constantsServer.ConstantServer;

@WebListener
public class AppBootstrapListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        EngineV3 engine = new SystemEngineV3();     // ← המנוע שלך
        sce.getServletContext().setAttribute(ConstantServer.ENGINE, engine);
        sce.getServletContext().setAttribute(ConstantServer.UPLOAD_LOCK, new Object());
        //System.out.println("[BOOT] EngineV3 initialized and stored in context");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
    }
}
