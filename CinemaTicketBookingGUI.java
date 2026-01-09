import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.RenderingHints;
import java.io.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.io.Serializable;

public class CinemaTicketBookingGUI extends JFrame {
    private static final int TOTAL_TICKETS = 50;
    private static final String BOOKING_FILE = "bookings.dat";
    private static final String SEATS_FILE = "seats.dat";

    private int remainingTickets;
    private Queue<Customer> onlineQueue;
    private Queue<Customer> offlineQueue;
    private boolean[] bookedSeats;

    // UI Components
    private JLabel ticketsLabel;
    private JTextArea displayArea;
    private JTextField nameField;
    private JSpinner ticketSpinner;
    private JComboBox<String> modeCombo;
    private JPanel seatSelectionPanel;
    private JButton[] seatButtons;
    private int[] selectedSeats;
    private JLabel seatSelectionLabel;
    private JButton confirmSeatsButton;
    private JScrollPane seatScrollPane;
    private boolean isSelectingSeats = false;

    public CinemaTicketBookingGUI() {
        setTitle("🎟 Cinema Ticket Booking System 🎟");
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);

        // Initialize data structures
        onlineQueue = new LinkedList<>();
        offlineQueue = new LinkedList<>();
        bookedSeats = new boolean[TOTAL_TICKETS];
        remainingTickets = TOTAL_TICKETS;

        // Load existing data
        loadBookingsFromFile();
        loadSeatsFromFile();

        // Set PLAF to Nimbus
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            System.err.println("Could not set Nimbus L&F: " + e.getMessage());
        }

        // Create UI
        initializeUI();

        // Handle window close
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        setVisible(true);
    }

    private void initializeUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(240, 248, 255));

        // Top Panel - Title and Ticket Info
        JPanel topPanel = new JPanel();
        topPanel.setBackground(new Color(25, 25, 112));
        JLabel titleLabel = new JLabel("🎟 Cinema Ticket Booking System 🎟");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        topPanel.add(titleLabel);

        ticketsLabel = new JLabel("Remaining Tickets: " + remainingTickets);
        ticketsLabel.setFont(new Font("Arial", Font.BOLD, 14));
        ticketsLabel.setForeground(new Color(0, 200, 0));
        topPanel.add(ticketsLabel);

        // Add Menu Bar for PLAF
        createMenuBar();

        // Left - Display Area
        JPanel displayPanel = new JPanel(new BorderLayout());
        displayPanel.setBorder(new TitledBorder("Booking Information"));
        displayArea = new JTextArea(25, 35);
        displayArea.setEditable(false);
        displayArea.setFont(new Font("Courier New", Font.PLAIN, 11));
        displayArea.setBackground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(displayArea);
        displayPanel.add(scrollPane, BorderLayout.CENTER);

        // Right - Input Form
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBorder(new TitledBorder("Book Ticket"));
        formPanel.setBackground(new Color(240, 248, 255));

        // Customer Name
        formPanel.add(new JLabel("Customer Name:"));
        nameField = new JTextField();
        nameField.setFont(new Font("Arial", Font.PLAIN, 12));
        formPanel.add(nameField);
        formPanel.add(Box.createVerticalStrut(10));

        // Number of Tickets
        formPanel.add(new JLabel("Number of Tickets:"));
        SpinnerModel spinnerModel = new SpinnerNumberModel(1, 1, TOTAL_TICKETS, 1);
        ticketSpinner = new JSpinner(spinnerModel);
        formPanel.add(ticketSpinner);
        formPanel.add(Box.createVerticalStrut(10));

        // Booking Mode
        formPanel.add(new JLabel("Booking Mode:"));
        modeCombo = new JComboBox<>(new String[]{"ONLINE", "OFFLINE"});
        modeCombo.setFont(new Font("Arial", Font.PLAIN, 12));
        formPanel.add(modeCombo);
        formPanel.add(Box.createVerticalStrut(10));

        // Seat Selection Label
        seatSelectionLabel = new JLabel("Select Seats for Online Booking");
        seatSelectionLabel.setFont(new Font("Arial", Font.BOLD, 11));
        seatSelectionLabel.setVisible(false);
        formPanel.add(seatSelectionLabel);
        formPanel.add(Box.createVerticalStrut(5));

        // Seat Selection Panel
        seatSelectionPanel = new JPanel(new GridLayout(5, 10, 2, 2));
        seatSelectionPanel.setBackground(new Color(240, 248, 255));
        seatSelectionPanel.setVisible(false);
        seatSelectionPanel.setBorder(new LineBorder(Color.GRAY, 1));
        seatButtons = new JButton[TOTAL_TICKETS];
        selectedSeats = new int[TOTAL_TICKETS];

        for (int i = 0; i < TOTAL_TICKETS; i++) {
            final int seatIndex = i;
            seatButtons[i] = new JButton(String.valueOf(i + 1));
            seatButtons[i].setFont(new Font("Arial", Font.PLAIN, 9));
            seatButtons[i].setFocusPainted(false);
            updateSeatButtonStyle(i);

            seatButtons[i].addActionListener(e -> toggleSeatSelection(seatIndex));
            seatSelectionPanel.add(seatButtons[i]);
        }

        JScrollPane seatScrollPane = new JScrollPane(seatSelectionPanel);
        seatScrollPane.setVisible(false);
        seatScrollPane.setPreferredSize(new Dimension(200, 120));
        formPanel.add(seatScrollPane);
        formPanel.add(Box.createVerticalStrut(5));

        // Confirm Seats Button
        confirmSeatsButton = createButton("✓ Confirm Seats", new Color(0, 150, 0));
        confirmSeatsButton.setVisible(false);
        confirmSeatsButton.addActionListener(e -> handleConfirmSeats());
        formPanel.add(confirmSeatsButton);
        formPanel.add(Box.createVerticalStrut(15));

        // Store reference to scroll pane for later use
        this.seatScrollPane = seatScrollPane;

        // Buttons
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        buttonPanel.setBackground(new Color(240, 248, 255));

        JButton bookButton = createButton("📅 Book Ticket", new Color(34, 139, 34));
        bookButton.addActionListener(e -> {
            String mode = (String) modeCombo.getSelectedItem();
            if (mode.equals("ONLINE")) {
                initiateSeatSelection();
            } else {
                handleBookTicket();
            }
        });
        buttonPanel.add(bookButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton cancelOnlineButton = createButton("❌ Cancel Online", new Color(220, 20, 60));
        cancelOnlineButton.addActionListener(e -> handleCancelTicket("ONLINE"));
        buttonPanel.add(cancelOnlineButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton cancelOfflineButton = createButton("❌ Cancel Offline", new Color(220, 20, 60));
        cancelOfflineButton.addActionListener(e -> handleCancelTicket("OFFLINE"));
        buttonPanel.add(cancelOfflineButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton displayOnlineButton = createButton("👥 Display Online Queue", new Color(0, 100, 200));
        displayOnlineButton.addActionListener(e -> displayQueue("ONLINE"));
        buttonPanel.add(displayOnlineButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton displayOfflineButton = createButton("👥 Display Offline Queue", new Color(0, 100, 200));
        displayOfflineButton.addActionListener(e -> displayQueue("OFFLINE"));
        buttonPanel.add(displayOfflineButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton seatsButton = createButton("🎬 Show Seat Map", new Color(184, 134, 11));
        seatsButton.addActionListener(e -> displaySeatMap());
        buttonPanel.add(seatsButton);
        buttonPanel.add(Box.createVerticalStrut(8));

        JButton exitButton = createButton("🚪 Exit", new Color(128, 128, 128));
        exitButton.addActionListener(e -> exitApplication());
        buttonPanel.add(exitButton);

        formPanel.add(buttonPanel);
        formPanel.add(Box.createVerticalGlue());

        JPanel formContainer = new JPanel(new BorderLayout());
        formContainer.add(formPanel, BorderLayout.NORTH);
        formContainer.setBackground(new Color(240, 248, 255));

        // Create JSplitPane for resizable columns
        JSplitPane centerPanel = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, displayPanel, formContainer);
        centerPanel.setDividerLocation(500);
        centerPanel.setResizeWeight(0.5);
        centerPanel.setContinuousLayout(true);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        add(mainPanel);
        refreshDisplay();
    }

    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu lafMenu = new JMenu("Theme");

        String[] themes = {
            "Nimbus",
            "Metal",
            "Windows",
            "Motif"
        };

        String[] lafClasses = {
            "javax.swing.plaf.nimbus.NimbusLookAndFeel",
            "javax.swing.plaf.metal.MetalLookAndFeel",
            "com.sun.java.swing.plaf.windows.WindowsLookAndFeel",
            "com.sun.java.swing.plaf.motif.MotifLookAndFeel"
        };

        for (int i = 0; i < themes.length; i++) {
            final int index = i;
            JMenuItem item = new JMenuItem(themes[i]);
            item.addActionListener(e -> changeLookAndFeel(lafClasses[index]));
            lafMenu.add(item);
        }

        menuBar.add(lafMenu);
        setJMenuBar(menuBar);
    }

    private void changeLookAndFeel(String lafClassName) {
        try {
            UIManager.setLookAndFeel(lafClassName);
            SwingUtilities.updateComponentTreeUI(this);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Could not set theme: " + e.getMessage(), "Theme Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton createButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 11));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new RoundedBorder(5));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void handleBookTicket() {
        try {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠ Please enter customer name!", "Input Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int tickets = (Integer) ticketSpinner.getValue();
            String mode = (String) modeCombo.getSelectedItem();

            if (remainingTickets <= 0) {
                JOptionPane.showMessageDialog(this, "❌ All tickets are sold out!", "Booking Closed", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (tickets > remainingTickets) {
                JOptionPane.showMessageDialog(this, "⚠ Only " + remainingTickets + " tickets remaining!", "Insufficient Tickets", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // For online bookings with seat selection, selectedSeats array should be populated
            // For offline bookings, book any available seats
            if (mode.equals("OFFLINE")) {
                bookTicketsForMode(name, tickets, mode);
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "❌ Invalid input! Please enter valid data.", "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error saving booking: " + ex.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void initiateSeatSelection() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "⚠ Please enter customer name!", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int tickets = (Integer) ticketSpinner.getValue();

        if (remainingTickets <= 0) {
            JOptionPane.showMessageDialog(this, "❌ All tickets are sold out!", "Booking Closed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (tickets > remainingTickets) {
            JOptionPane.showMessageDialog(this, "⚠ Only " + remainingTickets + " tickets remaining!", "Insufficient Tickets", JOptionPane.WARNING_MESSAGE);
            return;
        }

        isSelectingSeats = true;
        selectedSeats = new int[TOTAL_TICKETS];
        seatSelectionLabel.setText("Select " + tickets + " Seats (Selected: 0)");
        seatSelectionLabel.setVisible(true);
        seatSelectionPanel.setVisible(true);
        seatScrollPane.setVisible(true);
        confirmSeatsButton.setVisible(true);

        // Reset all seat buttons
        for (int i = 0; i < TOTAL_TICKETS; i++) {
            selectedSeats[i] = 0;
            updateSeatButtonStyle(i);
        }
    }

    private void toggleSeatSelection(int seatIndex) {
        if (!isSelectingSeats) return;

        int requiredTickets = (Integer) ticketSpinner.getValue();
        int currentSelected = 0;

        for (int i = 0; i < TOTAL_TICKETS; i++) {
            if (selectedSeats[i] == 1) currentSelected++;
        }

        if (selectedSeats[seatIndex] == 1) {
            // Deselect
            selectedSeats[seatIndex] = 0;
            currentSelected--;
        } else if (selectedSeats[seatIndex] == 0 && !bookedSeats[seatIndex]) {
            // Select only if not already booked and not exceeding limit
            if (currentSelected < requiredTickets) {
                selectedSeats[seatIndex] = 1;
                currentSelected++;
            } else {
                JOptionPane.showMessageDialog(this, 
                    "⚠ You can only select " + requiredTickets + " seats!", 
                    "Seat Selection Limit", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else if (bookedSeats[seatIndex]) {
            JOptionPane.showMessageDialog(this, "⚠ This seat is already booked!", "Booked Seat", JOptionPane.WARNING_MESSAGE);
            return;
        }

        updateSeatButtonStyle(seatIndex);
        seatSelectionLabel.setText("Select " + requiredTickets + " Seats (Selected: " + currentSelected + ")");
    }

    private void updateSeatButtonStyle(int seatIndex) {
        if (bookedSeats[seatIndex]) {
            seatButtons[seatIndex].setBackground(new Color(200, 50, 50));
            seatButtons[seatIndex].setForeground(Color.WHITE);
            seatButtons[seatIndex].setEnabled(false);
        } else if (selectedSeats[seatIndex] == 1) {
            seatButtons[seatIndex].setBackground(new Color(34, 180, 34));
            seatButtons[seatIndex].setForeground(Color.WHITE);
            seatButtons[seatIndex].setEnabled(true);
        } else {
            seatButtons[seatIndex].setBackground(new Color(200, 200, 200));
            seatButtons[seatIndex].setForeground(Color.BLACK);
            seatButtons[seatIndex].setEnabled(true);
        }
        seatButtons[seatIndex].setOpaque(true);
        seatButtons[seatIndex].setBorderPainted(true);
    }

    private void handleConfirmSeats() {
        int requiredTickets = (Integer) ticketSpinner.getValue();
        int selectedCount = 0;

        for (int i = 0; i < TOTAL_TICKETS; i++) {
            if (selectedSeats[i] == 1) selectedCount++;
        }

        if (selectedCount < requiredTickets) {
            JOptionPane.showMessageDialog(this, 
                "⚠ Please select all " + requiredTickets + " seats!\nCurrently selected: " + selectedCount, 
                "Incomplete Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (selectedCount > requiredTickets) {
            JOptionPane.showMessageDialog(this, 
                "⚠ You selected too many seats!\nSelect only " + requiredTickets + ", but selected: " + selectedCount, 
                "Too Many Seats", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // All validations passed, proceed with booking
        try {
            String name = nameField.getText().trim();
            Customer customer = new Customer(name, requiredTickets, "ONLINE");
            onlineQueue.add(customer);

            // Mark selected seats as booked
            for (int i = 0; i < TOTAL_TICKETS; i++) {
                if (selectedSeats[i] == 1) {
                    bookedSeats[i] = true;
                }
            }

            remainingTickets -= requiredTickets;
            saveBookingsToFile();
            saveSeatsToFile();

            JOptionPane.showMessageDialog(this, 
                "✓ Online booking successful for " + name + "\n" + requiredTickets + " seats booked!", 
                "Booking Confirmed", JOptionPane.INFORMATION_MESSAGE);

            // Reset UI
            nameField.setText("");
            ticketSpinner.setValue(1);
            isSelectingSeats = false;
            seatSelectionLabel.setVisible(false);
            seatSelectionPanel.setVisible(false);
            seatScrollPane.setVisible(false);
            confirmSeatsButton.setVisible(false);
            refreshDisplay();

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error saving booking: " + ex.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void bookTicketsForMode(String name, int tickets, String mode) throws IOException {
        Customer customer = new Customer(name, tickets, mode);
        if (mode.equals("ONLINE")) {
            onlineQueue.add(customer);
        } else {
            offlineQueue.add(customer);
        }

        // Mark seats as booked
        int booked = 0;
        for (int i = 0; i < bookedSeats.length && booked < tickets; i++) {
            if (!bookedSeats[i]) {
                bookedSeats[i] = true;
                booked++;
            }
        }

        remainingTickets -= tickets;
        saveBookingsToFile();
        saveSeatsToFile();

        JOptionPane.showMessageDialog(this, "✓ " + mode + " booking successful for " + name + "\n(" + tickets + " tickets)", 
                "Booking Confirmed", JOptionPane.INFORMATION_MESSAGE);

        nameField.setText("");
        ticketSpinner.setValue(1);
        refreshDisplay();
    }

    private void handleCancelTicket(String mode) {
        try {
            Queue<Customer> queue = mode.equals("ONLINE") ? onlineQueue : offlineQueue;

            if (queue.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠ No " + mode + " customers to cancel.", "Queue Empty", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Customer customer = queue.poll();
            remainingTickets += customer.tickets;

            // Release seats
            int released = 0;
            for (int i = bookedSeats.length - 1; i >= 0 && released < customer.tickets; i--) {
                if (bookedSeats[i]) {
                    bookedSeats[i] = false;
                    released++;
                }
            }

            saveBookingsToFile();
            saveSeatsToFile();

            JOptionPane.showMessageDialog(this, "✓ Canceled " + mode + " booking for " + customer.name, 
                    "Cancellation Confirmed", JOptionPane.INFORMATION_MESSAGE);
            refreshDisplay();

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error saving changes: " + ex.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void displayQueue(String mode) {
        StringBuilder sb = new StringBuilder();
        Queue<Customer> queue = mode.equals("ONLINE") ? onlineQueue : offlineQueue;

        sb.append("\n").append("=".repeat(50)).append("\n");
        sb.append(String.format("%-50s", "--- " + mode + " BOOKINGS LIST ---")).append("\n");
        sb.append("=".repeat(50)).append("\n");

        if (queue.isEmpty()) {
            sb.append("\nNo ").append(mode).append(" bookings.\n");
        } else {
            int index = 1;
            for (Customer customer : queue) {
                sb.append(String.format("%2d. Name: %-20s | Tickets: %d\n", index++, customer.name, customer.tickets));
            }
        }

        displayArea.setText(sb.toString());
    }

    private void displaySeatMap() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n").append("=".repeat(50)).append("\n");
        sb.append(String.format("%50s", "--- CINEMA SEAT MAP ---")).append("\n");
        sb.append("=".repeat(50)).append("\n\n");

        sb.append("Total Seats: ").append(TOTAL_TICKETS).append("\n");
        sb.append("Booked: ").append(TOTAL_TICKETS - remainingTickets).append("\n");
        sb.append("Available: ").append(remainingTickets).append("\n\n");

        sb.append("Seat Layout:\n");
        sb.append("[X] = Booked  |  [O] = Available\n\n");

        for (int i = 0; i < TOTAL_TICKETS; i++) {
            if (i % 10 == 0 && i != 0) {
                sb.append("\n");
            }
            sb.append(bookedSeats[i] ? "[X]" : "[O]");
            sb.append(" ");
        }

        sb.append("\n\n").append("=".repeat(50)).append("\n");
        displayArea.setText(sb.toString());
    }

    private void refreshDisplay() {
        ticketsLabel.setText("Remaining Tickets: " + remainingTickets);
        StringBuilder sb = new StringBuilder();
        sb.append("\n📊 BOOKING SYSTEM STATUS\n");
        sb.append("=".repeat(40)).append("\n\n");
        sb.append("Total Tickets: ").append(TOTAL_TICKETS).append("\n");
        sb.append("Booked Tickets: ").append(TOTAL_TICKETS - remainingTickets).append("\n");
        sb.append("Remaining Tickets: ").append(remainingTickets).append("\n\n");
        sb.append("Online Queue Size: ").append(onlineQueue.size()).append("\n");
        sb.append("Offline Queue Size: ").append(offlineQueue.size()).append("\n\n");
        sb.append("Last Updated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("=".repeat(40)).append("\n");
        displayArea.setText(sb.toString());
    }

    private void saveBookingsToFile() throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(BOOKING_FILE))) {
            oos.writeInt(remainingTickets);
            oos.writeObject(new LinkedList<>(onlineQueue));
            oos.writeObject(new LinkedList<>(offlineQueue));
        }
    }

    @SuppressWarnings("unchecked")
    private void loadBookingsFromFile() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(BOOKING_FILE))) {
            remainingTickets = ois.readInt();
            onlineQueue = (Queue<Customer>) ois.readObject();
            offlineQueue = (Queue<Customer>) ois.readObject();
        } catch (FileNotFoundException e) {
            // First time run - no file exists
            remainingTickets = TOTAL_TICKETS;
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading bookings: " + e.getMessage());
            remainingTickets = TOTAL_TICKETS;
        }
    }

    private void saveSeatsToFile() throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SEATS_FILE))) {
            oos.writeObject(bookedSeats);
        }
    }

    private void loadSeatsFromFile() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(SEATS_FILE))) {
            bookedSeats = (boolean[]) ois.readObject();
        } catch (FileNotFoundException e) {
            // First time run
            bookedSeats = new boolean[TOTAL_TICKETS];
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading seats: " + e.getMessage());
            bookedSeats = new boolean[TOTAL_TICKETS];
        }
    }

    private void exitApplication() {
        try {
            int response = JOptionPane.showConfirmDialog(this, "Save data before exiting?", "Confirm Exit", JOptionPane.YES_NO_CANCEL_OPTION);
            if (response == JOptionPane.YES_OPTION) {
                saveBookingsToFile();
                saveSeatsToFile();
                JOptionPane.showMessageDialog(this, "✓ Data saved successfully!", "Exit", JOptionPane.INFORMATION_MESSAGE);
                System.exit(0);
            } else if (response == JOptionPane.NO_OPTION) {
                System.exit(0);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error saving data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CinemaTicketBookingGUI());
    }
}

// Customer class for storing booking information
class Customer implements Serializable {
    String name;
    int tickets;
    String mode;
    LocalDateTime bookingTime;

    public Customer(String name, int tickets, String mode) {
        this.name = name;
        this.tickets = tickets;
        this.mode = mode;
        this.bookingTime = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return String.format("%s (%d tickets) - %s", name, tickets, mode);
    }
}

// Rounded border for buttons
class RoundedBorder extends AbstractBorder {
    private int radius;

    public RoundedBorder(int radius) {
        this.radius = radius;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(5, 10, 5, 10);
    }
}
