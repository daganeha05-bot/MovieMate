-- ============================================================
-- MovieMate Optional Manual SQL Seed Script (MySQL 8.0+)
-- NOTE: Spring Boot's DataInitializer automatically seeds roles,
-- users (with BCrypt hashes), 8 movies, 4 theatres, 6 screens,
-- generated seats, 5 days of showtimes, and 1 sample booking on
-- first startup when the database is empty.
--
-- Use this file ONLY if you want to inspect or manually insert
-- the baseline catalog after running schema.sql.
-- ============================================================

USE moviemate;

INSERT IGNORE INTO roles (name) VALUES ('ROLE_USER'), ('ROLE_ADMIN');

-- Theatres across 3 cities
INSERT INTO theatres (name, city, address, amenities)
SELECT * FROM (
    SELECT 'CineLux Grand IMAX', 'Bengaluru', 'MG Road, Ashok Nagar, Bengaluru', 'IMAX Laser, Dolby Atmos, Recliners, Gourmet Café' UNION ALL
    SELECT 'Orion Velvet Cinemas', 'Bengaluru', 'Brigade Gateway, Rajajinagar, Bengaluru', '4DX, Dolby Atmos, Parking, M-Ticket' UNION ALL
    SELECT 'Regal Harbor Multiplex', 'Mumbai', 'Lower Parel, Senapati Bapat Marg, Mumbai', 'IMAX, Recliners, Valet Parking, Food Court' UNION ALL
    SELECT 'Deccan Crown Screens', 'Hyderabad', 'HITEC City, Madhapur, Hyderabad', 'Dolby Atmos, 4K Laser, Luxury Lounge'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM theatres);

-- Tip: Start the Spring Boot backend once to let DataInitializer
-- automatically create BCrypt-hashed accounts (admin@moviemate.local
-- and user@moviemate.local), all 8 movies, screen seat grids, and
-- dynamic showtimes starting from today's date.
