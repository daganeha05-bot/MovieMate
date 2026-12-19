package com.moviemate.config;

import com.moviemate.entity.*;
import com.moviemate.entity.enums.*;
import com.moviemate.repository.*;
import com.moviemate.service.TheatreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * Idempotent startup seeder so MovieMate launches ready to explore immediately.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final TheatreService theatreService;
    private final PasswordEncoder passwordEncoder;

    private final String adminEmail;
    private final String adminPassword;
    private final String demoUserEmail;
    private final String demoUserPassword;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            MovieRepository movieRepository,
            TheatreRepository theatreRepository,
            ScreenRepository screenRepository,
            SeatRepository seatRepository,
            ShowRepository showRepository,
            BookingRepository bookingRepository,
            TheatreService theatreService,
            PasswordEncoder passwordEncoder,
            @Value("${moviemate.seed.admin-email:admin@moviemate.local}") String adminEmail,
            @Value("${moviemate.seed.admin-password:Admin@123}") String adminPassword,
            @Value("${moviemate.seed.demo-user-email:user@moviemate.local}") String demoUserEmail,
            @Value("${moviemate.seed.demo-user-password:User@123}") String demoUserPassword
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
        this.showRepository = showRepository;
        this.bookingRepository = bookingRepository;
        this.theatreService = theatreService;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.demoUserEmail = demoUserEmail;
        this.demoUserPassword = demoUserPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_USER)));
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN)));

        User adminUser = seedUser("MovieMate Admin", adminEmail, adminPassword, "+91 90000 00001", Set.of(userRole, adminRole));
        User demoUser = seedUser("Aarav Sharma", demoUserEmail, demoUserPassword, "+91 98765 43210", Set.of(userRole));

        if (movieRepository.count() > 0) {
            log.info("MovieMate catalog already seeded. Skipping sample catalog creation.");
            return;
        }

        List<Movie> movies = seedMovies();
        List<Screen> screens = seedTheatresAndScreens();
        List<Show> shows = seedShows(movies, screens);
        seedSampleBooking(demoUser, shows);

        log.info("Seeded {} movies, {} screens, {} shows. Admin: {} | Demo User: {}",
                movies.size(), screens.size(), shows.size(), adminUser.getEmail(), demoUser.getEmail());
    }

    private User seedUser(String name, String email, String rawPass, String phone, Set<Role> roles) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setFullName(name);
            u.setEmail(email.toLowerCase());
            u.setPasswordHash(passwordEncoder.encode(rawPass));
            u.setPhone(phone);
            u.setRoles(new HashSet<>(roles));
            return userRepository.save(u);
        });
    }

    private List<Movie> seedMovies() {
        LocalDate today = LocalDate.now();
        List<Movie> list = List.of(
                buildMovie(
                        "Crimson Horizon", "crimson-horizon",
                        "When a rogue orbital relay threatens Earth's communication grid, a veteran flight commander and a young astrophysicist race across three continents and low orbit to prevent a global blackout.",
                        "Sci-Fi, Thriller", "English", 148, "UA", "8.9",
                        today.minusDays(10), MovieStatus.NOW_SHOWING, true, true,
                        "Vikramaditya Menon", "Kabir Rao, Elena Vance, Arjun Deshmukh, Mira Nair",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/crimson-horizon.svg", "/assets/posters/crimson-horizon-banner.svg"
                ),
                buildMovie(
                        "Midnight in Malabar", "midnight-in-malabar",
                        "A coastal detective returns to her hometown in Kerala to unravel a century-old maritime mystery after an antique compass washes ashore during the monsoon.",
                        "Mystery, Drama", "Malayalam", 134, "UA", "8.6",
                        today.minusDays(7), MovieStatus.NOW_SHOWING, true, true,
                        "Ananya Krishnan", "Rohan Menon, Diya Pillai, Siddharth Varma",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/midnight-malabar.svg", "/assets/posters/midnight-malabar-banner.svg"
                ),
                buildMovie(
                        "Velocity Protocol", "velocity-protocol",
                        "An ex-Formula engineer gets pulled into an underground night-racing circuit across Mumbai and Tokyo to clear his sister's name before sunrise.",
                        "Action, Thriller", "Hindi", 142, "UA", "8.4",
                        today.minusDays(4), MovieStatus.NOW_SHOWING, true, true,
                        "Kabir Malhotra", "Dev Kapoor, Sana Sheikh, Harsh Vardhan, Tara Sen",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/velocity-protocol.svg", "/assets/posters/velocity-protocol-banner.svg"
                ),
                buildMovie(
                        "Paper Lanterns", "paper-lanterns",
                        "Two strangers keep missing each other across a rainy week of indie film screenings in Bengaluru until a misplaced notebook turns chance into destiny.",
                        "Romance, Drama", "English", 118, "U", "8.2",
                        today.minusDays(14), MovieStatus.NOW_SHOWING, true, false,
                        "Meera Joshi", "Aryan Kulkarni, Nisha Rao, Kunal Verma",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/paper-lanterns.svg", "/assets/posters/paper-lanterns-banner.svg"
                ),
                buildMovie(
                        "Iron Dynasty", "iron-dynasty",
                        "An exiled blacksmith rallies a forgotten kingdom's artisans to defend the northern citadel against an empire wielding forbidden sky-forged machines.",
                        "Action, Fantasy", "Telugu", 162, "UA", "8.8",
                        today.minusDays(3), MovieStatus.NOW_SHOWING, true, false,
                        "Prashanth Reddy", "Karthik Varma, Kavya Nair, Prakash Rao",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/iron-dynasty.svg", "/assets/posters/iron-dynasty-banner.svg"
                ),
                buildMovie(
                        "The Last Stand-Up", "the-last-stand-up",
                        "A burnt-out software engineer accidentally goes viral with a brutally honest open-mic set—and has 72 hours to prepare for a sold-out auditorium show while hiding it from his parents.",
                        "Comedy, Drama", "Hindi", 122, "UA", "8.0",
                        today.minusDays(6), MovieStatus.NOW_SHOWING, false, false,
                        "Ritesh Arora", "Varun Iyer, Pooja Hegde, Manish Tiwari",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/last-stand-up.svg", "/assets/posters/last-stand-up-banner.svg"
                ),
                buildMovie(
                        "Solaris Echo", "solaris-echo",
                        "A deep-space cartographer stationed around Europa picks up a musical transmission that mirrors her own childhood memories—and points toward a hidden ocean gate.",
                        "Sci-Fi, Mystery", "English", 154, "UA", "9.1",
                        today.plusDays(14), MovieStatus.COMING_SOON, true, false,
                        "Claire Moreau", "Maya Lin, Daniel Reyes, Noah Sterling",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/solaris-echo.svg", "/assets/posters/solaris-echo-banner.svg"
                ),
                buildMovie(
                        "Monsoon Symphony", "monsoon-symphony",
                        "A classical violinist and a lo-fi beatmaker collide in a crumbling heritage studio in Pune, racing to record an album that could save the neighborhood landmark.",
                        "Music, Romance", "Hindi", 126, "U", "8.5",
                        today.plusDays(25), MovieStatus.COMING_SOON, false, false,
                        "Shreya Deshpande", "Raghav Joshi, Isha Kapoor, Vivek Kulkarni",
                        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                        "/assets/posters/monsoon-symphony.svg", "/assets/posters/monsoon-symphony-banner.svg"
                )
        );
        return movieRepository.saveAll(list);
    }

    private Movie buildMovie(
            String title, String slug, String desc, String genre, String lang,
            int mins, String cert, String rating, LocalDate release, MovieStatus status,
            boolean trending, boolean featured, String director, String cast,
            String trailer, String poster, String banner
    ) {
        Movie m = new Movie();
        m.setTitle(title);
        m.setSlug(slug);
        m.setDescription(desc);
        m.setGenre(genre);
        m.setLanguage(lang);
        m.setDurationMins(mins);
        m.setCertification(cert);
        m.setRating(new BigDecimal(rating));
        m.setReleaseDate(release);
        m.setStatus(status);
        m.setTrending(trending);
        m.setFeatured(featured);
        m.setDirector(director);
        m.setCastMembers(cast);
        m.setTrailerUrl(trailer);
        m.setPosterUrl(poster);
        m.setBannerUrl(banner);
        return m;
    }

    private List<Screen> seedTheatresAndScreens() {
        Theatre t1 = createTheatre("CineLux Grand IMAX", "Bengaluru",
                "MG Road, Ashok Nagar, Bengaluru", "IMAX Laser, Dolby Atmos, Recliners, Gourmet Café");
        Theatre t2 = createTheatre("Orion Velvet Cinemas", "Bengaluru",
                "Brigade Gateway, Rajajinagar, Bengaluru", "4DX, Dolby Atmos, Parking, M-Ticket");
        Theatre t3 = createTheatre("Regal Harbor Multiplex", "Mumbai",
                "Lower Parel, Senapati Bapat Marg, Mumbai", "IMAX, Recliners, Valet Parking, Food Court");
        Theatre t4 = createTheatre("Deccan Crown Screens", "Hyderabad",
                "HITEC City, Madhapur, Hyderabad", "Dolby Atmos, 4K Laser, Luxury Lounge");

        List<Screen> screens = List.of(
                createScreen(t1, "Audi 1 - IMAX", "IMAX", 8, 12),
                createScreen(t1, "Audi 2 - Atmos", "Dolby Atmos", 8, 10),
                createScreen(t2, "Screen 1 - 4DX", "4DX", 7, 10),
                createScreen(t3, "Grand Screen 1", "IMAX", 8, 12),
                createScreen(t3, "Velvet Screen 2", "2D", 7, 10),
                createScreen(t4, "Crown Screen 1", "Dolby Atmos", 8, 12)
        );
        return screens;
    }

    private Theatre createTheatre(String name, String city, String address, String amenities) {
        Theatre t = new Theatre();
        t.setName(name);
        t.setCity(city);
        t.setAddress(address);
        t.setAmenities(amenities);
        return theatreRepository.save(t);
    }

    private Screen createScreen(Theatre t, String name, String format, int rows, int cols) {
        Screen s = new Screen();
        s.setTheatre(t);
        s.setName(name);
        s.setFormat(format);
        s.setTotalRows(rows);
        s.setSeatsPerRow(cols);
        s.setTotalSeats(rows * cols);
        Screen saved = screenRepository.save(s);
        theatreService.generateSeatsForScreen(saved);
        return saved;
    }

    private List<Show> seedShows(List<Movie> movies, List<Screen> screens) {
        List<Movie> nowShowing = movies.stream()
                .filter(m -> m.getStatus() == MovieStatus.NOW_SHOWING)
                .toList();
        LocalDate today = LocalDate.now();
        List<LocalTime> slots = List.of(
                LocalTime.of(10, 30),
                LocalTime.of(13, 45),
                LocalTime.of(17, 15),
                LocalTime.of(20, 45)
        );

        List<Show> created = new ArrayList<>();
        for (int day = 0; day < 5; day++) {
            LocalDate date = today.plusDays(day);
            for (int si = 0; si < screens.size(); si++) {
                Screen screen = screens.get(si);
                boolean isPremiumFormat = screen.getFormat().contains("IMAX") || screen.getFormat().contains("4DX");
                BigDecimal reg = isPremiumFormat ? new BigDecimal("260.00") : new BigDecimal("190.00");
                BigDecimal prem = isPremiumFormat ? new BigDecimal("390.00") : new BigDecimal("290.00");
                BigDecimal rec = isPremiumFormat ? new BigDecimal("580.00") : new BigDecimal("460.00");

                for (int ti = 0; ti < slots.size(); ti++) {
                    Movie movie = nowShowing.get((si + ti + day) % nowShowing.size());
                    LocalTime start = slots.get(ti);
                    Show show = new Show();
                    show.setMovie(movie);
                    show.setScreen(screen);
                    show.setShowDate(date);
                    show.setStartTime(start);
                    show.setEndTime(start.plusMinutes(movie.getDurationMins() + 20L));
                    show.setRegularPrice(reg);
                    show.setPremiumPrice(prem);
                    show.setReclinerPrice(rec);
                    show.setStatus(ShowStatus.ACTIVE);
                    created.add(show);
                }
            }
        }
        return showRepository.saveAll(created);
    }

    private void seedSampleBooking(User demoUser, List<Show> shows) {
        // Pick a show tomorrow evening so it's always "Upcoming" and cancellable
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        Show target = shows.stream()
                .filter(s -> s.getShowDate().equals(tomorrow) && s.getStartTime().equals(LocalTime.of(20, 45)))
                .findFirst()
                .orElse(shows.getFirst());

        List<Seat> seats = seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(target.getScreen().getId());
        List<Seat> chosen = seats.stream()
                .filter(s -> s.getSeatCode().equals("E5") || s.getSeatCode().equals("E6"))
                .toList();
        if (chosen.isEmpty()) return;

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Seat s : chosen) subtotal = subtotal.add(target.getPriceForCategory(s.getCategory()));
        BigDecimal fee = new BigDecimal("30.00").multiply(BigDecimal.valueOf(chosen.size()));
        BigDecimal total = subtotal.add(fee);

        Booking booking = new Booking();
        booking.setBookingReference("MM-DEMO-SEED01");
        booking.setUser(demoUser);
        booking.setShow(target);
        booking.setTicketSubtotal(subtotal);
        booking.setConvenienceFee(fee);
        booking.setTotalAmount(total);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setQrPayload("MOVIEMATE|MM-DEMO-SEED01|SHOW:" + target.getId() + "|SEATS:E5,E6|DATE:" + target.getShowDate() + " " + target.getStartTime());

        List<BookingSeat> bsList = new ArrayList<>();
        for (Seat s : chosen) {
            BookingSeat bs = new BookingSeat();
            bs.setBooking(booking);
            bs.setShow(target);
            bs.setSeat(s);
            bs.setSeatPrice(target.getPriceForCategory(s.getCategory()));
            bs.setActiveLock((byte) 1);
            bsList.add(bs);
        }
        booking.setBookingSeats(bsList);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionRef("DEMO-TXN-SEED-001");
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setMaskedDetails("DEMO aarav@demo");
        payment.setAmount(total);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setDemo(true);
        booking.setPayment(payment);

        bookingRepository.save(booking);
    }
}
