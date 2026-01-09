#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#define TOTAL_TICKETS 50
#define MAX_QUEUE_SIZE 50
#define BOOKING_FILE "bookings.dat"
#define SEATS_FILE "seats.dat"
#define MAX_NAME_LENGTH 50

// Structure to store customer booking information
typedef struct {
    char name[MAX_NAME_LENGTH];
    int tickets;
    char mode[10];  // "ONLINE" or "OFFLINE"
    char bookingTime[20];
} Customer;

// Queue structure for managing customers
typedef struct {
    Customer data[MAX_QUEUE_SIZE];
    int front;
    int rear;
    int count;
} Queue;

// Cinema System structure
typedef struct {
    int remainingTickets;
    int bookedSeats[TOTAL_TICKETS];  // 1 for booked, 0 for available
    Queue onlineQueue;
    Queue offlineQueue;
} CinemaSystem;

// ============ QUEUE OPERATIONS ============

// Initialize an empty queue
void initializeQueue(Queue *q) {
    q->front = 0;
    q->rear = -1;
    q->count = 0;
}

// Check if queue is empty
int isQueueEmpty(Queue *q) {
    return q->count == 0;
}

// Check if queue is full
int isQueueFull(Queue *q) {
    return q->count == MAX_QUEUE_SIZE;
}

// Enqueue operation - add customer to queue
void enqueue(Queue *q, Customer customer) {
    if (isQueueFull(q)) {
        printf("ERROR: Queue is full!\n");
        return;
    }
    q->rear = (q->rear + 1) % MAX_QUEUE_SIZE;
    q->data[q->rear] = customer;
    q->count++;
}

// Dequeue operation - remove customer from queue (FIFO)
Customer dequeue(Queue *q) {
    Customer empty = {"", 0, "", ""};
    if (isQueueEmpty(q)) {
        printf("ERROR: Queue is empty!\n");
        return empty;
    }
    Customer customer = q->data[q->front];
    q->front = (q->front + 1) % MAX_QUEUE_SIZE;
    q->count--;
    return customer;
}

// Get queue size
int getQueueSize(Queue *q) {
    return q->count;
}

// ============ CINEMA SYSTEM INITIALIZATION ============

// Initialize cinema system
void initializeCinemaSystem(CinemaSystem *cinema) {
    cinema->remainingTickets = TOTAL_TICKETS;
    
    // Initialize all seats as available
    for (int i = 0; i < TOTAL_TICKETS; i++) {
        cinema->bookedSeats[i] = 0;  // 0 = available
    }
    
    // Initialize queues
    initializeQueue(&cinema->onlineQueue);
    initializeQueue(&cinema->offlineQueue);
}

// ============ SEAT OPERATIONS ============

// Check if seat is available
int isSeatAvailable(CinemaSystem *cinema, int seatIndex) {
    if (seatIndex < 0 || seatIndex >= TOTAL_TICKETS) {
        return 0;
    }
    return cinema->bookedSeats[seatIndex] == 0;
}

// Mark seat as booked
void bookSeat(CinemaSystem *cinema, int seatIndex) {
    if (seatIndex >= 0 && seatIndex < TOTAL_TICKETS) {
        cinema->bookedSeats[seatIndex] = 1;
    }
}

// Release seat (unbook)
void releaseSeat(CinemaSystem *cinema, int seatIndex) {
    if (seatIndex >= 0 && seatIndex < TOTAL_TICKETS) {
        cinema->bookedSeats[seatIndex] = 0;
    }
}

// Get available seats count
int getAvailableSeatsCount(CinemaSystem *cinema) {
    int count = 0;
    for (int i = 0; i < TOTAL_TICKETS; i++) {
        if (cinema->bookedSeats[i] == 0) {
            count++;
        }
    }
    return count;
}

// ============ BOOKING OPERATIONS ============

// Get current timestamp as string
void getCurrentTime(char *timeStr) {
    time_t now = time(NULL);
    struct tm *timeinfo = localtime(&now);
    strftime(timeStr, 20, "%Y-%m-%d %H:%M:%S", timeinfo);
}

// Book offline ticket (auto-assign seats)
int bookOfflineTicket(CinemaSystem *cinema, const char *name, int ticketCount) {
    // Validate input
    if (ticketCount <= 0 || ticketCount > cinema->remainingTickets) {
        printf("ERROR: Invalid ticket count or insufficient tickets!\n");
        return 0;
    }
    
    // Check if enough seats available
    if (getAvailableSeatsCount(cinema) < ticketCount) {
        printf("ERROR: Not enough available seats!\n");
        return 0;
    }
    
    // Create customer record
    Customer customer;
    strcpy(customer.name, name);
    customer.tickets = ticketCount;
    strcpy(customer.mode, "OFFLINE");
    getCurrentTime(customer.bookingTime);
    
    // Auto-assign seats
    int booked = 0;
    for (int i = 0; i < TOTAL_TICKETS && booked < ticketCount; i++) {
        if (isSeatAvailable(cinema, i)) {
            bookSeat(cinema, i);
            booked++;
        }
    }
    
    // Add to queue
    enqueue(&cinema->offlineQueue, customer);
    cinema->remainingTickets -= ticketCount;
    
    printf("SUCCESS: Offline booking confirmed for %s (%d tickets)\n", name, ticketCount);
    return 1;
}

// Book online ticket with specific seats
int bookOnlineTicket(CinemaSystem *cinema, const char *name, int ticketCount, int *selectedSeats) {
    // Validate input
    if (ticketCount <= 0 || ticketCount > cinema->remainingTickets) {
        printf("ERROR: Invalid ticket count or insufficient tickets!\n");
        return 0;
    }
    
    // Validate selected seats
    int validSeats = 0;
    for (int i = 0; i < ticketCount; i++) {
        if (selectedSeats[i] < 0 || selectedSeats[i] >= TOTAL_TICKETS) {
            printf("ERROR: Invalid seat number!\n");
            return 0;
        }
        if (!isSeatAvailable(cinema, selectedSeats[i])) {
            printf("ERROR: Seat %d is already booked!\n", selectedSeats[i]);
            return 0;
        }
        validSeats++;
    }
    
    if (validSeats != ticketCount) {
        printf("ERROR: Invalid seats!\n");
        return 0;
    }
    
    // Create customer record
    Customer customer;
    strcpy(customer.name, name);
    customer.tickets = ticketCount;
    strcpy(customer.mode, "ONLINE");
    getCurrentTime(customer.bookingTime);
    
    // Book selected seats
    for (int i = 0; i < ticketCount; i++) {
        bookSeat(cinema, selectedSeats[i]);
    }
    
    // Add to queue
    enqueue(&cinema->onlineQueue, customer);
    cinema->remainingTickets -= ticketCount;
    
    printf("SUCCESS: Online booking confirmed for %s (%d seats booked)\n", name, ticketCount);
    return 1;
}

// ============ CANCELLATION OPERATIONS ============

// Cancel booking (FIFO - cancel first customer in queue)
int cancelBooking(CinemaSystem *cinema, const char *mode) {
    Queue *queue = strcmp(mode, "ONLINE") == 0 ? &cinema->onlineQueue : &cinema->offlineQueue;
    
    if (isQueueEmpty(queue)) {
        printf("ERROR: No bookings to cancel in %s queue!\n", mode);
        return 0;
    }
    
    // Dequeue customer
    Customer customer = dequeue(queue);
    
    // Release seats (from end to beginning)
    int released = 0;
    for (int i = TOTAL_TICKETS - 1; i >= 0 && released < customer.tickets; i--) {
        if (cinema->bookedSeats[i] == 1) {
            releaseSeat(cinema, i);
            released++;
        }
    }
    
    cinema->remainingTickets += customer.tickets;
    
    printf("SUCCESS: Canceled %s booking for %s (%d tickets released)\n", mode, customer.name, customer.tickets);
    return 1;
}

// ============ DISPLAY OPERATIONS ============

// Display queue for a specific mode
void displayQueue(CinemaSystem *cinema, const char *mode) {
    Queue *queue = strcmp(mode, "ONLINE") == 0 ? &cinema->onlineQueue : &cinema->offlineQueue;
    
    printf("\n");
    printf("==================================================\n");
    printf("--- %s BOOKINGS LIST ---\n", mode);
    printf("==================================================\n");
    
    if (isQueueEmpty(queue)) {
        printf("\nNo %s bookings.\n", mode);
    } else {
        int index = 1;
        int front = queue->front;
        int count = queue->count;
        
        while (count > 0) {
            Customer customer = queue->data[front];
            printf("%2d. Name: %-20s | Tickets: %d | Time: %s\n", 
                   index++, customer.name, customer.tickets, customer.bookingTime);
            front = (front + 1) % MAX_QUEUE_SIZE;
            count--;
        }
    }
    
    printf("\n");
}

// Display cinema seat map
void displaySeatMap(CinemaSystem *cinema) {
    printf("\n");
    printf("==================================================\n");
    printf("--- CINEMA SEAT MAP ---\n");
    printf("==================================================\n\n");
    
    int totalBooked = TOTAL_TICKETS - cinema->remainingTickets;
    printf("Total Seats: %d\n", TOTAL_TICKETS);
    printf("Booked: %d\n", totalBooked);
    printf("Available: %d\n\n", cinema->remainingTickets);
    
    printf("Seat Layout:\n");
    printf("[X] = Booked  |  [O] = Available\n\n");
    
    for (int i = 0; i < TOTAL_TICKETS; i++) {
        if (i % 10 == 0 && i != 0) {
            printf("\n");
        }
        printf("%s ", cinema->bookedSeats[i] ? "[X]" : "[O]");
    }
    
    printf("\n\n");
    printf("==================================================\n\n");
}

// Display system status
void displaySystemStatus(CinemaSystem *cinema) {
    printf("\n");
    printf("========== BOOKING SYSTEM STATUS ==========\n");
    printf("Total Tickets: %d\n", TOTAL_TICKETS);
    printf("Booked Tickets: %d\n", TOTAL_TICKETS - cinema->remainingTickets);
    printf("Remaining Tickets: %d\n\n", cinema->remainingTickets);
    printf("Online Queue Size: %d\n", getQueueSize(&cinema->onlineQueue));
    printf("Offline Queue Size: %d\n", getQueueSize(&cinema->offlineQueue));
    printf("==========================================\n\n");
}

// ============ FILE HANDLING OPERATIONS ============

// Save bookings to file
int saveBookingsToFile(CinemaSystem *cinema) {
    FILE *file = fopen(BOOKING_FILE, "wb");
    if (file == NULL) {
        printf("ERROR: Cannot open %s for writing!\n", BOOKING_FILE);
        return 0;
    }
    
    // Write remaining tickets
    fwrite(&cinema->remainingTickets, sizeof(int), 1, file);
    
    // Write online queue
    int onlineSize = getQueueSize(&cinema->onlineQueue);
    fwrite(&onlineSize, sizeof(int), 1, file);
    if (onlineSize > 0) {
        int front = cinema->onlineQueue.front;
        for (int i = 0; i < onlineSize; i++) {
            fwrite(&cinema->onlineQueue.data[front], sizeof(Customer), 1, file);
            front = (front + 1) % MAX_QUEUE_SIZE;
        }
    }
    
    // Write offline queue
    int offlineSize = getQueueSize(&cinema->offlineQueue);
    fwrite(&offlineSize, sizeof(int), 1, file);
    if (offlineSize > 0) {
        int front = cinema->offlineQueue.front;
        for (int i = 0; i < offlineSize; i++) {
            fwrite(&cinema->offlineQueue.data[front], sizeof(Customer), 1, file);
            front = (front + 1) % MAX_QUEUE_SIZE;
        }
    }
    
    fclose(file);
    printf("SUCCESS: Bookings saved to %s\n", BOOKING_FILE);
    return 1;
}

// Load bookings from file
int loadBookingsFromFile(CinemaSystem *cinema) {
    FILE *file = fopen(BOOKING_FILE, "rb");
    if (file == NULL) {
        printf("INFO: No previous bookings found. Starting fresh.\n");
        return 1;  // First run
    }
    
    // Read remaining tickets
    fread(&cinema->remainingTickets, sizeof(int), 1, file);
    
    // Read online queue
    int onlineSize = 0;
    fread(&onlineSize, sizeof(int), 1, file);
    initializeQueue(&cinema->onlineQueue);
    for (int i = 0; i < onlineSize; i++) {
        Customer customer;
        fread(&customer, sizeof(Customer), 1, file);
        enqueue(&cinema->onlineQueue, customer);
    }
    
    // Read offline queue
    int offlineSize = 0;
    fread(&offlineSize, sizeof(int), 1, file);
    initializeQueue(&cinema->offlineQueue);
    for (int i = 0; i < offlineSize; i++) {
        Customer customer;
        fread(&customer, sizeof(Customer), 1, file);
        enqueue(&cinema->offlineQueue, customer);
    }
    
    fclose(file);
    printf("SUCCESS: Bookings loaded from %s\n", BOOKING_FILE);
    return 1;
}

// Save seats to file
int saveSeatsToFile(CinemaSystem *cinema) {
    FILE *file = fopen(SEATS_FILE, "wb");
    if (file == NULL) {
        printf("ERROR: Cannot open %s for writing!\n", SEATS_FILE);
        return 0;
    }
    
    // Write seat array
    fwrite(cinema->bookedSeats, sizeof(int), TOTAL_TICKETS, file);
    
    fclose(file);
    printf("SUCCESS: Seats data saved to %s\n", SEATS_FILE);
    return 1;
}

// Load seats from file
int loadSeatsFromFile(CinemaSystem *cinema) {
    FILE *file = fopen(SEATS_FILE, "rb");
    if (file == NULL) {
        printf("INFO: No previous seat data found. Starting with all seats available.\n");
        return 1;  // First run
    }
    
    // Read seat array
    fread(cinema->bookedSeats, sizeof(int), TOTAL_TICKETS, file);
    
    fclose(file);
    printf("SUCCESS: Seats data loaded from %s\n", SEATS_FILE);
    return 1;
}

// ============ MAIN DEMONSTRATION ============

int main() {
    CinemaSystem cinema;
    
    printf("\n========== CINEMA TICKET BOOKING SYSTEM ==========\n");
    printf("(C Blueprint Version - No UI)\n\n");
    
    // Initialize system
    initializeCinemaSystem(&cinema);
    
    // Load previous data
    loadBookingsFromFile(&cinema);
    loadSeatsFromFile(&cinema);
    
    // Display initial status
    displaySystemStatus(&cinema);
    
    // ===== DEMONSTRATION: Offline Booking =====
    printf("\n--- OFFLINE BOOKING DEMO ---\n");
    bookOfflineTicket(&cinema, "Alice", 2);
    bookOfflineTicket(&cinema, "Bob", 3);
    
    // ===== DEMONSTRATION: Online Booking =====
    printf("\n--- ONLINE BOOKING DEMO ---\n");
    int selectedSeats1[] = {5, 6};
    bookOnlineTicket(&cinema, "Charlie", 2, selectedSeats1);
    
    int selectedSeats2[] = {10, 11, 12};
    bookOnlineTicket(&cinema, "Diana", 3, selectedSeats2);
    
    // Display system status after bookings
    displaySystemStatus(&cinema);
    
    // Display queues
    printf("\n--- DISPLAYING QUEUES ---\n");
    displayQueue(&cinema, "ONLINE");
    displayQueue(&cinema, "OFFLINE");
    
    // Display seat map
    printf("\n--- DISPLAYING SEAT MAP ---\n");
    displaySeatMap(&cinema);
    
    // ===== DEMONSTRATION: Cancellation =====
    printf("\n--- CANCELLATION DEMO ---\n");
    cancelBooking(&cinema, "ONLINE");
    cancelBooking(&cinema, "OFFLINE");
    
    // Display updated status
    displaySystemStatus(&cinema);
    
    // Display updated queues
    printf("\n--- UPDATED QUEUES AFTER CANCELLATION ---\n");
    displayQueue(&cinema, "ONLINE");
    displayQueue(&cinema, "OFFLINE");
    
    // Display updated seat map
    printf("\n--- UPDATED SEAT MAP ---\n");
    displaySeatMap(&cinema);
    
    // Save data to files
    printf("\n--- SAVING DATA TO FILES ---\n");
    saveBookingsToFile(&cinema);
    saveSeatsToFile(&cinema);
    
    printf("\n========== PROGRAM ENDED ==========\n\n");
    
    return 0;
}
