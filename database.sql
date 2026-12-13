-- RescueX database (MySQL)
DROP DATABASE IF EXISTS rescuex;
CREATE DATABASE rescuex;
USE rescuex;

CREATE TABLE ambulances (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    vehicle_no  VARCHAR(20) NOT NULL UNIQUE,
    type        VARCHAR(10) NOT NULL,                      -- BASIC or ADVANCED
    status      VARCHAR(10) NOT NULL DEFAULT 'AVAILABLE'   -- AVAILABLE, EN_ROUTE, BUSY
);

CREATE TABLE hospitals (
    id              INT PRIMARY KEY AUTO_INCREMENT,
    name            VARCHAR(50) NOT NULL,
    area            VARCHAR(30) NOT NULL,
    available_beds  INT NOT NULL CHECK (available_beds >= 0)
);

CREATE TABLE emergency_calls (
    id            INT PRIMARY KEY AUTO_INCREMENT,
    patient_name  VARCHAR(50) NOT NULL,
    location      VARCHAR(50) NOT NULL,
    severity      INT NOT NULL CHECK (severity BETWEEN 1 AND 3),  -- 1 = Critical
    status        VARCHAR(12) NOT NULL DEFAULT 'PENDING',         -- PENDING, DISPATCHED, COMPLETED
    ambulance_id  INT,
    hospital_id   INT,
    FOREIGN KEY (ambulance_id) REFERENCES ambulances(id),
    FOREIGN KEY (hospital_id)  REFERENCES hospitals(id)
);

INSERT INTO ambulances (vehicle_no, type) VALUES
    ('PB-65-1001', 'ADVANCED'),
    ('PB-65-1002', 'BASIC'),
    ('PB-65-1003', 'BASIC');

INSERT INTO hospitals (name, area, available_beds) VALUES
    ('City Hospital', 'Sector 17', 5),
    ('Care Hospital', 'Mohali', 4);
