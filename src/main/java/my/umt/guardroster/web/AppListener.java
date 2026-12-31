package my.umt.guardroster.web;

import my.umt.guardroster.db.Database;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/** Creates the schema, loads the default UMT data on first run and archives ended published weeks. */
@WebListener
public class AppListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            Database.init();
            sce.getServletContext().log("Guard Roster database initialised.");
        } catch (Throwable t) {
            sce.getServletContext().log("Database initialisation failed: " + t.getMessage(), t);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
    }
}
