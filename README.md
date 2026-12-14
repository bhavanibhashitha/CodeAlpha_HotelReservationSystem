# Hotel Reservation System

> Developed as part of the **CodeAlpha Java Programming Internship** (Task 4)

## 📌 Description
A console-based hotel reservation system in Java built with Object-Oriented Programming and File I/O. Users can search for available rooms by category and dates, book rooms with a simulated payment, view booking details and cancel reservations with a refund policy. All bookings are stored in a CSV file, and room availability is calculated from the stored bookings.

## ✨ Features
- Room categories: **Standard** (Rs. 2000/night), **Deluxe** (Rs. 3500/night), **Suite** (Rs. 6000/night) across 10 rooms
- Search available rooms by category and date range
- Book a room with date validation (no past dates, no overlapping bookings)
- Payment simulation: card and CVV validation, random payment reference; cards ending in `0000` are declined
- Booking details view (ID, guest, room, dates, total, payment reference, status)
- Cancel a booking with refund policy:
  - 2 or more days before check-in: 100% refund
  - 1 day before: 50% refund
  - Otherwise: no refund
- List all bookings
- Persistent storage in `bookings.csv`

## 🛠️ Technologies Used
- Java (JDK 8 or above)
- OOP concepts: `Room`, `Booking`, `Hotel` classes and a `Category` enum
- File I/O (`java.nio.file`, `BufferedReader`, `BufferedWriter`)
- `java.time` (`LocalDate`, `ChronoUnit`) for dates and stay length

## ▶️ How to Run
```bash
git clone https://github.com/bhavanibhashitha/CodeAlpha_HotelReservationSystem.git
cd CodeAlpha_HotelReservationSystem
javac HotelReservationSystem.java
java HotelReservationSystem
```

## 📋 Menu Options
```
1. View rooms & rates
2. Search available rooms
3. Book a room
4. Cancel a booking
5. View booking details
6. List all bookings
0. Exit
```

## 💳 Testing the Payment Simulation
- Any 16-digit card number and 3-digit CVV is **approved**
- A card number ending in `0000` is **declined**
- Dates use the format `yyyy-MM-dd` (for example `2026-12-25`)

## 🙏 Acknowledgement
Thanks to **CodeAlpha** for the internship opportunity.
