package com.fisiofino.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class Connexio {

    private static HikariDataSource dataSource;

    public static void iniciaConnexio(String connPropertiesPath) throws IOException {
        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(Path.of(connPropertiesPath))) {
            props.load(is);
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("DB_URL"));
        config.setUsername(props.getProperty("DB_USER"));
        config.setPassword(props.getProperty("DB_PASSWORD"));

        int maxPool = Integer.parseInt(props.getProperty("DB_MAX_POOL", "4"));
        config.setMaximumPoolSize(maxPool);

        dataSource = new HikariDataSource(config);
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("El pool de connexions no s'ha inicialitzat.");
        }
        return dataSource.getConnection();
    }

    public static void tancaConnexio() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}