package com.moviemate.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "booking_seats",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_booking_seats_active_lock",
                columnNames = {"show_id", "seat_id", "active_lock"}
        ),
        indexes = {
                @Index(name = "idx_booking_seats_show", columnList = "show_id"),
                @Index(name = "idx_booking_seats_booking", columnList = "booking_id")
        })
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(name = "seat_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal seatPrice;

    /**
     * 1 when the booking is CONFIRMED (holding an exclusive unique slot in MySQL),
     * NULL when CANCELLED or PAYMENT_FAILED so the seat can be booked again.
     */
    @Column(name = "active_lock")
    private Byte activeLock;

    public BookingSeat() {
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public Show getShow() { return show; }
    public void setShow(Show show) { this.show = show; }
    public Seat getSeat() { return seat; }
    public void setSeat(Seat seat) { this.seat = seat; }
    public BigDecimal getSeatPrice() { return seatPrice; }
    public void setSeatPrice(BigDecimal seatPrice) { this.seatPrice = seatPrice; }
    public Byte getActiveLock() { return activeLock; }
    public void setActiveLock(Byte activeLock) { this.activeLock = activeLock; }
}
