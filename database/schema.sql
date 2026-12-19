-- ============================================================
-- MovieMate Relational Database Schema (MySQL 8.0+)
-- Charset: utf8mb4 for full Unicode support
-- ============================================================

CREATE DATABASE IF NOT EXISTS moviemate
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE moviemate;

-- 1. Roles
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB;

-- 2. Users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- User-Roles Join Table (RBAC)
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. Movies
CREATE TABLE IF NOT EXISTS movies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    slug VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    genre VARCHAR(80) NOT NULL,
    language VARCHAR(50) NOT NULL,
    duration_mins INT NOT NULL,
    certification VARCHAR(12) NOT NULL DEFAULT 'UA',
    rating DECIMAL(3,1) NOT NULL DEFAULT 0.0,
    release_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NOW_SHOWING',
    is_trending TINYINT(1) NOT NULL DEFAULT 0,
    is_featured TINYINT(1) NOT NULL DEFAULT 0,
    director VARCHAR(120) NULL,
    cast_members VARCHAR(500) NULL,
    trailer_url VARCHAR(500) NULL,
    poster_url VARCHAR(500) NULL,
    banner_url VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_movies_slug UNIQUE (slug),
    CONSTRAINT chk_movies_duration CHECK (duration_mins > 0),
    CONSTRAINT chk_movies_rating CHECK (rating >= 0 AND rating <= 10),
    INDEX idx_movies_status (status),
    INDEX idx_movies_genre (genre),
    INDEX idx_movies_release_date (release_date)
) ENGINE=InnoDB;

-- 4. Theatres
CREATE TABLE IF NOT EXISTS theatres (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    city VARCHAR(80) NOT NULL,
    address VARCHAR(300) NOT NULL,
    amenities VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_theatres_city (city)
) ENGINE=InnoDB;

-- 5. Screens
CREATE TABLE IF NOT EXISTS screens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    theatre_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    format VARCHAR(40) NOT NULL DEFAULT '2D',
    total_rows INT NOT NULL,
    seats_per_row INT NOT NULL,
    total_seats INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_screen_theatre_name UNIQUE (theatre_id, name),
    CONSTRAINT fk_screens_theatre FOREIGN KEY (theatre_id) REFERENCES theatres (id) ON DELETE CASCADE,
    INDEX idx_screens_theatre (theatre_id)
) ENGINE=InnoDB;

-- 6. Seats
CREATE TABLE IF NOT EXISTS seats (
    id BIGINT NOT NULL AUTO_INCREMENT,
    screen_id BIGINT NOT NULL,
    row_label VARCHAR(5) NOT NULL,
    seat_number INT NOT NULL,
    seat_code VARCHAR(10) NOT NULL,
    category VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seats_screen_code UNIQUE (screen_id, seat_code),
    CONSTRAINT fk_seats_screen FOREIGN KEY (screen_id) REFERENCES screens (id) ON DELETE CASCADE,
    INDEX idx_seats_screen (screen_id)
) ENGINE=InnoDB;

-- 7. Shows
CREATE TABLE IF NOT EXISTS shows (
    id BIGINT NOT NULL AUTO_INCREMENT,
    movie_id BIGINT NOT NULL,
    screen_id BIGINT NOT NULL,
    show_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    regular_price DECIMAL(8,2) NOT NULL,
    premium_price DECIMAL(8,2) NOT NULL,
    recliner_price DECIMAL(8,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_shows_screen_slot UNIQUE (screen_id, show_date, start_time),
    CONSTRAINT fk_shows_movie FOREIGN KEY (movie_id) REFERENCES movies (id) ON DELETE CASCADE,
    CONSTRAINT fk_shows_screen FOREIGN KEY (screen_id) REFERENCES screens (id) ON DELETE CASCADE,
    CONSTRAINT chk_shows_prices CHECK (regular_price > 0 AND premium_price > 0 AND recliner_price > 0),
    INDEX idx_shows_movie_date (movie_id, show_date),
    INDEX idx_shows_date (show_date),
    INDEX idx_shows_status (status)
) ENGINE=InnoDB;

-- 8. Bookings
CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_reference VARCHAR(40) NOT NULL,
    user_id BIGINT NOT NULL,
    show_id BIGINT NOT NULL,
    ticket_subtotal DECIMAL(10,2) NOT NULL,
    convenience_fee DECIMAL(10,2) NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(25) NOT NULL,
    qr_payload VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_bookings_reference UNIQUE (booking_reference),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_show FOREIGN KEY (show_id) REFERENCES shows (id) ON DELETE RESTRICT,
    INDEX idx_bookings_user (user_id),
    INDEX idx_bookings_show (show_id),
    INDEX idx_bookings_status (status),
    INDEX idx_bookings_created (created_at)
) ENGINE=InnoDB;

-- 9. BookingSeats
-- active_lock is 1 when CONFIRMED, NULL when CANCELLED or PAYMENT_FAILED.
-- MySQL allows multiple NULLs in UNIQUE indexes but blocks duplicate (show_id, seat_id, 1),
-- guaranteeing zero double-bookings even under concurrent transactions.
CREATE TABLE IF NOT EXISTS booking_seats (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    show_id BIGINT NOT NULL,
    seat_id BIGINT NOT NULL,
    seat_price DECIMAL(8,2) NOT NULL,
    active_lock TINYINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_booking_seats_active_lock UNIQUE (show_id, seat_id, active_lock),
    CONSTRAINT fk_booking_seats_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_seats_show FOREIGN KEY (show_id) REFERENCES shows (id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_seats_seat FOREIGN KEY (seat_id) REFERENCES seats (id) ON DELETE RESTRICT,
    INDEX idx_booking_seats_show (show_id),
    INDEX idx_booking_seats_booking (booking_id)
) ENGINE=InnoDB;

-- 10. Payments (DEMO simulated payments only — never store real card numbers or CVV)
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    transaction_ref VARCHAR(60) NOT NULL,
    payment_method VARCHAR(25) NOT NULL,
    masked_details VARCHAR(120) NULL,
    amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(25) NOT NULL,
    failure_reason VARCHAR(255) NULL,
    is_demo TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_payments_tx_ref UNIQUE (transaction_ref),
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    INDEX idx_payments_booking (booking_id),
    INDEX idx_payments_status (status)
) ENGINE=InnoDB;
