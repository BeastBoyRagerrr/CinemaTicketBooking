# Cinema Ticket Booking System

A multi-language implementation of a cinema ticket booking system with both **Java GUI** and **C console** versions.

## Features

- **Dual Booking Modes**: Online (seat selection) and Offline (auto-assign)
- **Interactive Seat Management**: Visual seat map with booking status
- **Queue Management**: FIFO-based booking and cancellation system
- **Data Persistence**: Binary file storage for bookings and seat data
- **File Handling**: Object serialization (Java) and binary I/O (C)
- **Exception Handling**: Comprehensive error handling throughout

## Project Structure

```
CinemaTicketBooking/
├── CinemaTicketBookingGUI.java      # Java Swing GUI implementation
├── CinemaTicketBookingSystem.c      # C console implementation
├── bookings.dat                     # Persistent bookings data
├── seats.dat                        # Persistent seat status data
└── README.md                        # This file
```

## Requirements

### Java Version
- **Java 25+** (or Eclipse Adoptium JDK)
- Java Swing framework
- File I/O (java.io)

### C Version
- **GCC** or any C compiler
- Standard C libraries (stdio.h, stdlib.h, string.h, time.h)

## Building & Running

### Java GUI Version
```bash
javac CinemaTicketBookingGUI.java
java CinemaTicketBookingGUI
```

### C Console Version
```bash
gcc CinemaTicketBookingSystem.c -o CinemaTicketBooking
./CinemaTicketBooking
```

## System Specifications

- **Total Seats**: 50 (arranged in 5 rows × 10 columns)
- **Booking Types**: 
  - ONLINE: Customer selects specific seats
  - OFFLINE: System auto-assigns available seats
- **Operations**: Book, Cancel, Display Bookings, View Seat Map
- **Data Storage**: Persistent across sessions

## File Format

### bookings.dat
- Remaining tickets count (int)
- Online queue (serialized Customer objects)
- Offline queue (serialized Customer objects)

### seats.dat
- Boolean array of 50 seats (1 = booked, 0 = available)

## Data Structures (Core)

### Customer Record
- Name (String/char[])
- Ticket count (int)
- Booking mode (String/char[])
- Booking timestamp (LocalDateTime/time_t)

### Queue
- FIFO circular queue for managing customers
- Max capacity: 50 customers

### Cinema System
- Remaining tickets counter
- Boolean seat array (50 seats)
- Online and offline queues

## Key Differences Between Implementations

| Feature | Java GUI | C Console |
|---------|----------|-----------|
| UI | Swing GUI | Command line |
| File I/O | Object serialization | Binary file I/O |
| Seat Selection | Interactive buttons | Array input |
| Theme Support | 4 PLAF themes | N/A |
| Resizing | Responsive JSplitPane | N/A |

## Usage Example

### Java GUI
1. Launch application
2. Enter customer name
3. Select booking mode (ONLINE/OFFLINE)
4. For ONLINE: Select exact number of seats from grid
5. For OFFLINE: System auto-assigns seats
6. Confirm booking
7. View queues and seat map

### C Console
1. Run program
2. Load existing data automatically
3. Execute bookings, cancellations, and displays
4. Save data to files before exit

## Error Handling

- **Insufficient Tickets**: User cannot book more than available
- **Invalid Seats**: Online booking validates seat availability
- **Queue Operations**: Proper error messages for empty queues
- **File Operations**: Graceful handling of missing or corrupted files

## Future Enhancements

- Database integration instead of file storage
- Email confirmation for bookings
- Seat category pricing (premium, standard, economy)
- Advanced reporting and statistics
- Multi-cinema support

## Author

Created as a demonstration project for cinema ticket booking system implementation.

## License

Open source - Free to use and modify.
