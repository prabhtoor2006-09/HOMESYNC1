CREATE DATABASE IF NOT EXISTS homesync;
USE homesync;

-- The Java application creates/updates these tables automatically on startup.
-- Run this file once if you prefer to initialize the schema manually.
CREATE TABLE IF NOT EXISTS devices (
 device_id INT PRIMARY KEY, device_type VARCHAR(40) NOT NULL,
 device_name VARCHAR(120) NOT NULL, is_on BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS sensors (
 sensor_id INT PRIMARY KEY, sensor_type VARCHAR(40) NOT NULL,
 sensor_name VARCHAR(120) NOT NULL, room_name VARCHAR(120) NOT NULL,
 reading DOUBLE NOT NULL DEFAULT 0, active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS energy_records (
 record_id BIGINT AUTO_INCREMENT PRIMARY KEY, device_id INT NOT NULL,
 device_name VARCHAR(120) NOT NULL, power_watts DOUBLE NOT NULL,
 hours_used DOUBLE NOT NULL, energy_kwh DOUBLE NOT NULL, recorded_at DATETIME NOT NULL
);
CREATE TABLE IF NOT EXISTS activity_logs (
 log_id BIGINT AUTO_INCREMENT PRIMARY KEY, event_type VARCHAR(60) NOT NULL,
 details TEXT NOT NULL, created_at DATETIME NOT NULL
);
CREATE TABLE IF NOT EXISTS rooms (room_name VARCHAR(120) PRIMARY KEY);
CREATE TABLE IF NOT EXISTS room_devices (
 room_name VARCHAR(120) NOT NULL, device_id INT NOT NULL,
 PRIMARY KEY(room_name,device_id),
 FOREIGN KEY(room_name) REFERENCES rooms(room_name) ON DELETE CASCADE,
 FOREIGN KEY(device_id) REFERENCES devices(device_id) ON DELETE CASCADE
);
