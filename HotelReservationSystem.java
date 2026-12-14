import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * TASK 4: Hotel Reservation System
 * - Search, book and manage hotel rooms
 * - Room categories: STANDARD, DELUXE, SUITE
 * - Make / cancel reservations (with refund policy)
 * - Payment simulation + booking details view
 * - OOP + File I/O (bookings stored in bookings.csv, availability derived from bookings)
 *
 * Compile: javac HotelReservationSystem.java
 * Run    : java HotelReservationSystem
 */
public class HotelReservationSystem {

    static final Path DB_FILE = Paths.get("bookings.csv");

    // ---------------------------------------------------------------- room category
    enum Category {
        STANDARD(2000.00), DELUXE(3500.00), SUITE(6000.00);
        final double pricePerNight;
        Category(double p) { pricePerNight = p; }
    }

    static class Room {
        final int number;
        final Category category;
        Room(int number, Category category) { this.number = number; this.category = category; }
    }

    // ---------------------------------------------------------------- booking
    static class Booking {
        final int id;
        final String guest;
        final int roomNumber;
        final LocalDate checkIn, checkOut;
        final double total;
        final String paymentRef, cardLast4;
        String status = "CONFIRMED";            // CONFIRMED | CANCELLED
        double refund = 0;

        Booking(int id, String guest, int roomNumber, LocalDate in, LocalDate out,
                double total, String paymentRef, String cardLast4) {
            this.id = id; this.guest = guest; this.roomNumber = roomNumber;
            this.checkIn = in; this.checkOut = out; this.total = total;
            this.paymentRef = paymentRef; this.cardLast4 = cardLast4;
        }

        boolean isActive() { return status.equals("CONFIRMED"); }
        long nights()      { return ChronoUnit.DAYS.between(checkIn, checkOut); }
        boolean overlaps(LocalDate in, LocalDate out) { return checkIn.isBefore(out) && checkOut.isAfter(in); }

        String toCsv() {
            return String.join(",", String.valueOf(id), guest, String.valueOf(roomNumber), checkIn.toString(),
                    checkOut.toString(), String.valueOf(total), paymentRef, cardLast4, status, String.valueOf(refund));
        }
        static Booking fromCsv(String line) {
            String[] f = line.split(",");
            Booking b = new Booking(Integer.parseInt(f[0]), f[1], Integer.parseInt(f[2]), LocalDate.parse(f[3]),
                    LocalDate.parse(f[4]), Double.parseDouble(f[5]), f[6], f[7]);
            b.status = f[8];
            b.refund = Double.parseDouble(f[9]);
            return b;
        }
    }

    // ---------------------------------------------------------------- hotel (business logic + persistence)
    static class Hotel {
        final List<Room> rooms = new ArrayList<>();
        final List<Booking> bookings = new ArrayList<>();
        private final Random rnd = new Random();

        Hotel() {
            for (int i = 101; i <= 104; i++) rooms.add(new Room(i, Category.STANDARD));
            for (int i = 201; i <= 204; i++) rooms.add(new Room(i, Category.DELUXE));
            for (int i = 301; i <= 302; i++) rooms.add(new Room(i, Category.SUITE));
            load();
        }

        Room findRoom(int number) {
            for (Room r : rooms) if (r.number == number) return r;
            return null;
        }
        Booking findBooking(int id) {
            for (Booking b : bookings) if (b.id == id) return b;
            return null;
        }

        boolean isAvailable(Room r, LocalDate in, LocalDate out) {
            for (Booking b : bookings)
                if (b.isActive() && b.roomNumber == r.number && b.overlaps(in, out)) return false;
            return true;
        }

        List<Room> search(Category cat, LocalDate in, LocalDate out) {
            List<Room> res = new ArrayList<>();
            for (Room r : rooms)
                if ((cat == null || r.category == cat) && isAvailable(r, in, out)) res.add(r);
            return res;
        }

        int nextId() {
            int max = 1000;
            for (Booking b : bookings) max = Math.max(max, b.id);
            return max + 1;
        }

        /** Payment simulation: cards ending in 0000 are declined, everything else is approved. */
        String processPayment(String card, double amount) {
            if (card.endsWith("0000")) return null;
            return "PAY-" + (100000 + rnd.nextInt(900000));
        }

        /** Refund policy: >=2 days before check-in -> 100%, 1 day -> 50%, otherwise 0%. */
        double refundFor(Booking b) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), b.checkIn);
            if (days >= 2) return b.total;
            if (days == 1) return b.total / 2;
            return 0;
        }

        // ---- file I/O
        void save() {
            try (BufferedWriter w = Files.newBufferedWriter(DB_FILE)) {
                for (Booking b : bookings) { w.write(b.toCsv()); w.newLine(); }
            } catch (IOException e) {
                System.out.println("Warning: could not save bookings: " + e.getMessage());
            }
        }
        private void load() {
            if (!Files.exists(DB_FILE)) return;
            try (BufferedReader r = Files.newBufferedReader(DB_FILE)) {
                String line;
                while ((line = r.readLine()) != null)
                    if (!line.isBlank()) bookings.add(Booking.fromCsv(line));
            } catch (IOException | RuntimeException e) {
                System.out.println("Warning: could not read bookings file: " + e.getMessage());
                bookings.clear();
            }
        }
    }

    // ---------------------------------------------------------------- UI helpers
    static final Scanner in = new Scanner(System.in);

    static String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) { System.out.println("\nGoodbye!"); System.exit(0); }
        return in.nextLine().trim();
    }

    static LocalDate askDate(String prompt) {
        try { return LocalDate.parse(ask(prompt)); }
        catch (DateTimeParseException e) { System.out.println("Invalid date. Use format yyyy-MM-dd."); return null; }
    }

    static Category askCategory(boolean optional) {
        String s = ask("Category (STANDARD / DELUXE / SUITE" + (optional ? ", Enter = all" : "") + "): ").toUpperCase();
        if (s.isEmpty() && optional) return null;
        try { return Category.valueOf(s); }
        catch (IllegalArgumentException e) { System.out.println("Unknown category."); throw e; }
    }

    static void printBooking(Booking b, Hotel h) {
        Room r = h.findRoom(b.roomNumber);
        System.out.println("------------- BOOKING DETAILS -------------");
        System.out.println("Booking ID : " + b.id);
        System.out.println("Guest      : " + b.guest);
        System.out.println("Room       : " + b.roomNumber + " (" + (r == null ? "?" : r.category) + ")");
        System.out.println("Check-in   : " + b.checkIn);
        System.out.println("Check-out  : " + b.checkOut + "  (" + b.nights() + " night(s))");
        System.out.printf("Total paid : Rs. %.2f%n", b.total);
        System.out.println("Payment ref: " + b.paymentRef + "  (card ****" + b.cardLast4 + ")");
        System.out.println("Status     : " + b.status + (b.isActive() ? "" : String.format("  (refund Rs. %.2f)", b.refund)));
        System.out.println("-------------------------------------------");
    }

    // ---------------------------------------------------------------- menu actions
    static void viewRooms(Hotel h) {
        System.out.println("\nROOM  CATEGORY   PRICE/NIGHT");
        for (Room r : h.rooms)
            System.out.printf("%-5d %-10s Rs. %.2f%n", r.number, r.category, r.category.pricePerNight);
    }

    static void searchRooms(Hotel h) {
        Category cat;
        try { cat = askCategory(true); } catch (IllegalArgumentException e) { return; }
        LocalDate ci = askDate("Check-in  (yyyy-MM-dd): "); if (ci == null) return;
        LocalDate co = askDate("Check-out (yyyy-MM-dd): "); if (co == null) return;
        if (!co.isAfter(ci)) { System.out.println("Check-out must be after check-in."); return; }
        List<Room> list = h.search(cat, ci, co);
        if (list.isEmpty()) { System.out.println("No rooms available for those dates."); return; }
        System.out.println("\nAvailable rooms:");
        for (Room r : list)
            System.out.printf("Room %d  %-9s Rs. %.2f/night  (total Rs. %.2f)%n", r.number, r.category,
                    r.category.pricePerNight, r.category.pricePerNight * ChronoUnit.DAYS.between(ci, co));
    }

    static void bookRoom(Hotel h) {
        String guest = ask("Guest name: ").replace(",", " ");
        if (guest.isEmpty()) { System.out.println("Name required."); return; }
        Category cat;
        try { cat = askCategory(false); } catch (IllegalArgumentException e) { return; }
        LocalDate ci = askDate("Check-in  (yyyy-MM-dd): "); if (ci == null) return;
        LocalDate co = askDate("Check-out (yyyy-MM-dd): "); if (co == null) return;
        if (ci.isBefore(LocalDate.now())) { System.out.println("Check-in cannot be in the past."); return; }
        if (!co.isAfter(ci)) { System.out.println("Check-out must be after check-in."); return; }

        List<Room> avail = h.search(cat, ci, co);
        if (avail.isEmpty()) { System.out.println("Sorry, no " + cat + " rooms are free on those dates."); return; }
        StringBuilder sb = new StringBuilder("Available rooms: ");
        for (Room r : avail) sb.append(r.number).append(' ');
        System.out.println(sb);

        int roomNo;
        try { roomNo = Integer.parseInt(ask("Choose room number: ")); }
        catch (NumberFormatException e) { System.out.println("Invalid room number."); return; }
        Room room = h.findRoom(roomNo);
        if (room == null || !avail.contains(room)) { System.out.println("That room is not available."); return; }

        long nights = ChronoUnit.DAYS.between(ci, co);
        double total = nights * room.category.pricePerNight;
        System.out.printf("Total for %d night(s): Rs. %.2f%n", nights, total);

        // payment simulation
        String card = ask("Card number (16 digits; test: any number, ending 0000 is declined): ").replaceAll("[\\s-]", "");
        String cvv  = ask("CVV (3 digits): ");
        if (!card.matches("\\d{16}") || !cvv.matches("\\d{3}")) { System.out.println("Invalid card details. Booking aborted."); return; }
        System.out.println("Processing payment...");
        String ref = h.processPayment(card, total);
        if (ref == null) { System.out.println("Payment DECLINED. Booking not created."); return; }
        System.out.println("Payment APPROVED. Reference: " + ref);

        Booking b = new Booking(h.nextId(), guest, roomNo, ci, co, total, ref, card.substring(12));
        h.bookings.add(b);
        h.save();
        System.out.println("Booking confirmed!");
        printBooking(b, h);
    }

    static void cancelBooking(Hotel h) {
        int id;
        try { id = Integer.parseInt(ask("Booking ID to cancel: ")); }
        catch (NumberFormatException e) { System.out.println("Invalid ID."); return; }
        Booking b = h.findBooking(id);
        if (b == null) { System.out.println("Booking not found."); return; }
        if (!b.isActive()) { System.out.println("Booking is already cancelled."); return; }
        b.refund = h.refundFor(b);
        b.status = "CANCELLED";
        h.save();
        System.out.printf("Booking %d cancelled. Refund: Rs. %.2f of Rs. %.2f%n", b.id, b.refund, b.total);
    }

    static void viewBooking(Hotel h) {
        try {
            Booking b = h.findBooking(Integer.parseInt(ask("Booking ID: ")));
            if (b == null) System.out.println("Booking not found."); else printBooking(b, h);
        } catch (NumberFormatException e) { System.out.println("Invalid ID."); }
    }

    static void listBookings(Hotel h) {
        if (h.bookings.isEmpty()) { System.out.println("No bookings yet."); return; }
        System.out.printf("%n%-6s %-15s %-5s %-11s %-11s %10s  %s%n", "ID", "Guest", "Room", "Check-in", "Check-out", "Total", "Status");
        for (Booking b : h.bookings)
            System.out.printf("%-6d %-15s %-5d %-11s %-11s %10.2f  %s%n",
                    b.id, b.guest, b.roomNumber, b.checkIn, b.checkOut, b.total, b.status);
    }

    // ---------------------------------------------------------------- main
    public static void main(String[] args) {
        Hotel hotel = new Hotel();
        System.out.println("=== HOTEL RESERVATION SYSTEM ===");
        while (true) {
            System.out.println("\n1. View rooms & rates");
            System.out.println("2. Search available rooms");
            System.out.println("3. Book a room");
            System.out.println("4. Cancel a booking");
            System.out.println("5. View booking details");
            System.out.println("6. List all bookings");
            System.out.println("0. Exit");
            switch (ask("Choose an option: ")) {
                case "1": viewRooms(hotel);     break;
                case "2": searchRooms(hotel);   break;
                case "3": bookRoom(hotel);      break;
                case "4": cancelBooking(hotel); break;
                case "5": viewBooking(hotel);   break;
                case "6": listBookings(hotel);  break;
                case "0": System.out.println("Goodbye!"); return;
                default:  System.out.println("Invalid option.");
            }
        }
    }
}
