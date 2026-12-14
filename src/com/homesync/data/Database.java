package com.homesync.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Central JDBC connection and schema setup for HomeSync. */
public final class Database {
    private static final String URL = env("HOMESYNC_DB_URL", "jdbc:mysql://localhost:3306/homesync?useSSL=false&serverTimezone=Asia/Kolkata");
    private static final String USER = env("HOMESYNC_DB_USER", "root");
    private static final String PASSWORD = env("HOMESYNC_DB_PASSWORD", "");

    private Database() {}

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void initialize() {
        String[] sql = {
            "CREATE TABLE IF NOT EXISTS devices (device_id INT PRIMARY KEY, device_type VARCHAR(40) NOT NULL, device_name VARCHAR(120) NOT NULL, is_on BOOLEAN NOT NULL DEFAULT FALSE)",
            "CREATE TABLE IF NOT EXISTS sensors (sensor_id INT PRIMARY KEY, sensor_type VARCHAR(40) NOT NULL, sensor_name VARCHAR(120) NOT NULL, room_name VARCHAR(120) NOT NULL, reading DOUBLE NOT NULL DEFAULT 0, active BOOLEAN NOT NULL DEFAULT TRUE)",
            "CREATE TABLE IF NOT EXISTS energy_records (record_id BIGINT AUTO_INCREMENT PRIMARY KEY, device_id INT NOT NULL, device_name VARCHAR(120) NOT NULL, power_watts DOUBLE NOT NULL, hours_used DOUBLE NOT NULL, energy_kwh DOUBLE NOT NULL, recorded_at DATETIME NOT NULL)",
            "CREATE TABLE IF NOT EXISTS activity_logs (log_id BIGINT AUTO_INCREMENT PRIMARY KEY, event_type VARCHAR(60) NOT NULL, details TEXT NOT NULL, created_at DATETIME NOT NULL)",
            "CREATE TABLE IF NOT EXISTS rooms (room_name VARCHAR(120) PRIMARY KEY)",
            "CREATE TABLE IF NOT EXISTS room_devices (room_name VARCHAR(120) NOT NULL, device_id INT NOT NULL, PRIMARY KEY(room_name, device_id), FOREIGN KEY(room_name) REFERENCES rooms(room_name) ON DELETE CASCADE, FOREIGN KEY(device_id) REFERENCES devices(device_id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS backup_snapshots (backup_id BIGINT AUTO_INCREMENT PRIMARY KEY, backup_name VARCHAR(100) NOT NULL UNIQUE, created_at DATETIME NOT NULL)",
            "CREATE TABLE IF NOT EXISTS backup_devices (backup_id BIGINT NOT NULL, device_id INT, device_type VARCHAR(40), device_name VARCHAR(120), is_on BOOLEAN)",
            "CREATE TABLE IF NOT EXISTS backup_sensors (backup_id BIGINT NOT NULL, sensor_id INT, sensor_type VARCHAR(40), sensor_name VARCHAR(120), room_name VARCHAR(120), reading DOUBLE, active BOOLEAN)",
            "CREATE TABLE IF NOT EXISTS backup_energy (backup_id BIGINT NOT NULL, device_id INT, device_name VARCHAR(120), power_watts DOUBLE, hours_used DOUBLE, energy_kwh DOUBLE, recorded_at DATETIME)",
            "CREATE TABLE IF NOT EXISTS backup_rooms (backup_id BIGINT NOT NULL, room_name VARCHAR(120))",
            "CREATE TABLE IF NOT EXISTS backup_room_devices (backup_id BIGINT NOT NULL, room_name VARCHAR(120), device_id INT)",
            "CREATE TABLE IF NOT EXISTS backup_logs (backup_id BIGINT NOT NULL, event_type VARCHAR(60), details TEXT, created_at DATETIME)"
        };
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            for (String statement : sql) st.executeUpdate(statement);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialize HomeSync database: " + e.getMessage(), e);
        }
    }
}
