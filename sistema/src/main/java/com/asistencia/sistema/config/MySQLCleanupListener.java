package com.asistencia.sistema.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.lang.reflect.Method;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

@WebListener
public class MySQLCleanupListener implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("Iniciando limpieza de recursos de MySQL...");

        // 1. Apagar el hilo de conexiones abandonadas (usando reflexión para evitar errores de compilación)
        try {
            Class<?> cleanupClass = Class.forName("com.mysql.cj.jdbc.AbandonedConnectionCleanupThread");
            Method shutdownMethod = cleanupClass.getMethod("checkedShutdown");
            shutdownMethod.invoke(null);
            System.out.println("Hilo de limpieza de MySQL detenido (checkedShutdown).");
        } catch (ClassNotFoundException e) {
            System.out.println("Clase AbandonedConnectionCleanupThread no encontrada (versión antigua de MySQL). Ignorando...");
        } catch (NoSuchMethodException e) {
            // Si no tiene checkedShutdown, intentamos con shutdown()
            try {
                Class<?> cleanupClass = Class.forName("com.mysql.cj.jdbc.AbandonedConnectionCleanupThread");
                Method shutdownMethod = cleanupClass.getMethod("shutdown");
                shutdownMethod.invoke(null);
                System.out.println("Hilo de limpieza de MySQL detenido (shutdown).");
            } catch (Exception ex) {
                System.err.println("No se pudo detener el hilo de MySQL: " + ex.getMessage());
            }
        } catch (Exception e) {
            System.err.println("Error al detener hilo de MySQL: " + e.getMessage());
        }

        // 2. Des-registrar todos los drivers JDBC para evitar memory leaks
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            try {
                DriverManager.deregisterDriver(driver);
                System.out.println("Driver JDBC des-registrado: " + driver);
            } catch (SQLException e) {
                System.err.println("Error al des-registrar driver: " + e.getMessage());
            }
        }
    }
}