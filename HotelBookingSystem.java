import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

public class HotelBookingSystem {

    private static final String CSV_FILE = "hotel_data.csv";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String MAGENTA = "\u001B[35m";

    public enum RoomType {
        STANDARD, DELUXE, SUITE
    }

    public enum BookingStatus {
        CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED
    }

    private static class Booking {
        String bookingId;
        String guestName;
        String guestPhone;
        String guestEmail;
        LocalDate checkIn;
        LocalDate checkOut;
        double total;
        BookingStatus status;
        LocalDateTime bookingTime;
        String specialRequests;

        Booking(String guestName, String guestPhone, String guestEmail, LocalDate checkIn, LocalDate checkOut,
                double total) {
            this.bookingId = generateBookingId();
            this.guestName = guestName;
            this.guestPhone = guestPhone;
            this.guestEmail = guestEmail;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.total = total;
            this.status = BookingStatus.CONFIRMED;
            this.bookingTime = LocalDateTime.now();
            this.specialRequests = "";
        }

        private static String generateBookingId() {
            return "BK" + System.currentTimeMillis() + (int) (Math.random() * 1000);
        }

        long nights() {
            return Duration.between(checkIn.atStartOfDay(), checkOut.plusDays(1).atStartOfDay()).toDays();
        }

        public String toString() {
            return "[" + bookingId + "] " + guestName +
                    (guestPhone == null || guestPhone.isEmpty() ? "" : " (" + guestPhone + ")")
                    + " | " + checkIn.format(DATE_FMT) + " → " + checkOut.format(DATE_FMT)
                    + " | Nights: " + nights() + " | ₹" + total + " | Status: " + status;
        }
    }

    private static class Room {
        int number;
        RoomType type;
        double pricePerNight;
        List<Booking> bookings = new ArrayList<>();
        String features;
        int capacity;

        Room(int number, RoomType type, double pricePerNight) {
            this.number = number;
            this.type = type;
            this.pricePerNight = pricePerNight;
            this.capacity = type == RoomType.SUITE ? 4 : (type == RoomType.DELUXE ? 3 : 2);
            this.features = getDefaultFeatures(type);
        }

        private String getDefaultFeatures(RoomType type) {
            switch (type) {
                case SUITE:
                    return "King Bed, Balcony, Mini Bar, Jacuzzi";
                case DELUXE:
                    return "Queen Bed, City View, Coffee Maker";
                case STANDARD:
                    return "Double Bed, Basic Amenities";
                default:
                    return "";
            }
        }

        boolean isAvailable(LocalDate s, LocalDate e) {
            for (Booking b : bookings) {
                if (b.status != BookingStatus.CANCELLED &&
                        !(e.isBefore(b.checkIn) || s.isAfter(b.checkOut))) {
                    return false;
                }
            }
            return true;
        }

        public String toString() {
            return "Room " + number + " (" + type + ") - ₹" + pricePerNight + "/night [Cap: " + capacity + "] | "
                    + features;
        }
    }

    private static class Revenue {
        double totalRevenue = 0;
        int totalBookings = 0;
        Map<RoomType, Double> revenueByType = new HashMap<>();
    }

    private static List<Room> rooms = new ArrayList<>();

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        if (!loadFromCSV()) {
            initDefaultRooms();
        }

        println(BLUE, "╔════════════════════════════════════════╗");
        println(BLUE, "║   Welcome to Hotel Booking System     ║");
        println(BLUE, "║        Enhanced Edition v2.0          ║");
        println(BLUE, "╚════════════════════════════════════════╝");

        int choice;
        do {
            printMenu();
            choice = getInt(sc, "Enter choice: ");
            switch (choice) {
                case 1:
                    viewAvailableMenu(sc);
                    break;
                case 2:
                    bookRoomMenu(sc);
                    break;
                case 3:
                    cancelBookingMenu(sc);
                    break;
                case 4:
                    searchByGuestMenu(sc);
                    break;
                case 5:
                    viewAllBookings();
                    break;
                case 6:
                    modifyBookingMenu(sc);
                    break;
                case 7:
                    checkInOutMenu(sc);
                    break;
                case 8:
                    generateRevenueReport();
                    break;
                case 9:
                    viewBookingByIdMenu(sc);
                    break;
                case 10:
                    applyDiscountMenu(sc);
                    break;
                case 11:
                    if (saveToCSV())
                        println(GREEN, "✓ Saved to " + CSV_FILE);
                    else
                        println(RED, "✗ Save failed.");
                    break;
                case 12:
                    if (saveToCSV())
                        println(GREEN, "✓ Saved to " + CSV_FILE + ". Exiting.");
                    else
                        println(RED, "✗ Auto-save failed. Exiting without saving.");
                    break;
                default:
                    println(RED, "Invalid option. Try again.");
            }
        } while (choice != 12);

        sc.close();
    }

    private static void initDefaultRooms() {
        rooms.clear();
        rooms.add(new Room(101, RoomType.STANDARD, 1500));
        rooms.add(new Room(102, RoomType.STANDARD, 1500));
        rooms.add(new Room(201, RoomType.DELUXE, 2500));
        rooms.add(new Room(202, RoomType.DELUXE, 2500));
        rooms.add(new Room(301, RoomType.SUITE, 4500));
        rooms.add(new Room(302, RoomType.SUITE, 4500));
        println(YELLOW, "Initialized default room list with 6 rooms.");
    }

    private static void printMenu() {
        println(CYAN, "\n╔════════════════════════════════════════╗");
        println(CYAN, "║      HOTEL BOOKING SYSTEM MENU        ║");
        println(CYAN, "╠════════════════════════════════════════╣");
        System.out.println("║ 1.  View Available Rooms              ║");
        System.out.println("║ 2.  Book a Room                       ║");
        System.out.println("║ 3.  Cancel Booking                    ║");
        System.out.println("║ 4.  Search by Guest Name              ║");
        System.out.println("║ 5.  View All Bookings                 ║");
        System.out.println("║ 6.  Modify Booking                    ║");
        System.out.println("║ 7.  Check-In / Check-Out              ║");
        System.out.println("║ 8.  Revenue Report                    ║");
        System.out.println("║ 9.  View Booking by ID                ║");
        System.out.println("║ 10. Apply Discount                    ║");
        System.out.println("║ 11. Save Data Now                     ║");
        System.out.println("║ 12. Exit (Auto-save)                  ║");
        println(CYAN, "╚════════════════════════════════════════╝");
    }

    private static int getInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException ex) {
                println(RED, "Please enter a valid integer.");
            }
        }
    }

    private static String getNonEmpty(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (!s.isEmpty())
                return s;
            println(RED, "Value cannot be empty.");
        }
    }

    private static LocalDate getDate(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt + " (yyyy-MM-dd): ");
            String s = sc.nextLine().trim();
            try {
                return LocalDate.parse(s, DATE_FMT);
            } catch (DateTimeParseException ex) {
                println(RED, "Invalid date format. Use yyyy-MM-dd.");
            }
        }
    }

    private static Room findRoomByNumber(int num) {
        for (Room r : rooms) {
            if (r.number == num)
                return r;
        }
        return null;
    }

    private static RoomType chooseRoomType(Scanner sc) {
        System.out.println("1. STANDARD (₹1500/night)");
        System.out.println("2. DELUXE (₹2500/night)");
        System.out.println("3. SUITE (₹4500/night)");
        int t = getInt(sc, "Choose type: ");
        switch (t) {
            case 1:
                return RoomType.STANDARD;
            case 2:
                return RoomType.DELUXE;
            case 3:
                return RoomType.SUITE;
            default:
                println(RED, "Invalid choice. Defaulting to STANDARD.");
                return RoomType.STANDARD;
        }
    }

    private static void println(String color, String msg) {
        System.out.println(color + msg + RESET);
    }

    private static void print(String color, String msg) {
        System.out.print(color + msg + RESET);
    }

    private static void viewAvailableMenu(Scanner sc) {
        System.out.println("1. View all available rooms for a date range");
        System.out.println("2. View available rooms by type for a date range");
        System.out.println("3. View next 7 days availability summary");
        System.out.println("4. View occupancy rate");
        int opt = getInt(sc, "Choose option: ");
        if (opt == 1) {
            LocalDate s = getDate(sc, "Enter check-in date");
            LocalDate e = getDate(sc, "Enter check-out date");
            if (!validateDateRange(s, e))
                return;
            listAvailableRooms(s, e, null);
        } else if (opt == 2) {
            RoomType type = chooseRoomType(sc);
            LocalDate s = getDate(sc, "Enter check-in date");
            LocalDate e = getDate(sc, "Enter check-out date");
            if (!validateDateRange(s, e))
                return;
            listAvailableRooms(s, e, type);
        } else if (opt == 3) {
            LocalDate today = LocalDate.now();
            for (int i = 0; i < 7; i++) {
                LocalDate d = today.plusDays(i);
                println(MAGENTA, "\n━━━ Date: " + d.format(DATE_FMT) + " ━━━");
                listAvailableRooms(d, d, null);
            }
        } else if (opt == 4) {
            viewOccupancyRate(sc);
        } else {
            println(RED, "Invalid option.");
        }
    }

    private static boolean validateDateRange(LocalDate s, LocalDate e) {
        if (e.isBefore(s)) {
            println(RED, "Check-out must be same day or after check-in.");
            return false;
        }
        if (s.isBefore(LocalDate.now())) {
            println(RED, "Check-in cannot be in the past.");
            return false;
        }
        return true;
    }

    private static void listAvailableRooms(LocalDate s, LocalDate e, RoomType typeFilter) {
        boolean any = false;
        for (Room r : rooms) {
            if (typeFilter != null && r.type != typeFilter)
                continue;
            if (r.isAvailable(s, e)) {
                println(GREEN, "✓ " + r.toString());
                any = true;
            }
        }
        if (!any)
            println(YELLOW, "⚠ No available rooms found for the chosen criteria.");
    }

    private static void bookRoomMenu(Scanner sc) {
        System.out.println("1. Book specific room number");
        System.out.println("2. Auto-select by room type (first available)");
        int opt = getInt(sc, "Choose option: ");
        if (opt == 1) {
            int rn = getInt(sc, "Enter room number: ");
            Room r = findRoomByNumber(rn);
            if (r == null) {
                println(RED, "Room not found.");
                return;
            }
            performBooking(sc, r);
        } else if (opt == 2) {
            RoomType type = chooseRoomType(sc);
            LocalDate s = getDate(sc, "Enter check-in date");
            LocalDate e = getDate(sc, "Enter check-out date");
            if (!validateDateRange(s, e))
                return;
            Room chosen = null;
            for (Room r : rooms) {
                if (r.type == type && r.isAvailable(s, e)) {
                    chosen = r;
                    break;
                }
            }
            if (chosen == null) {
                println(RED, "No available rooms of that type for the chosen dates.");
                return;
            }
            performBookingWithDates(sc, chosen, s, e);
        } else {
            println(RED, "Invalid option.");
        }
    }

    private static void performBooking(Scanner sc, Room r) {
        LocalDate s = getDate(sc, "Enter check-in date");
        LocalDate e = getDate(sc, "Enter check-out date");
        if (!validateDateRange(s, e))
            return;
        if (!r.isAvailable(s, e)) {
            println(RED, "Room is NOT available for those dates.");
            return;
        }
        performBookingWithDates(sc, r, s, e);
    }

    private static void performBookingWithDates(Scanner sc, Room r, LocalDate s, LocalDate e) {
        String name = getNonEmpty(sc, "Enter guest name: ");
        System.out.print("Enter guest phone (optional): ");
        String phone = sc.nextLine().trim();
        System.out.print("Enter guest email (optional): ");
        String email = sc.nextLine().trim();
        System.out.print("Special requests (optional): ");
        String requests = sc.nextLine().trim();

        long nights = Duration.between(s.atStartOfDay(), e.plusDays(1).atStartOfDay()).toDays();
        double total = nights * r.pricePerNight;
        Booking b = new Booking(name, phone, email, s, e, total);
        b.specialRequests = requests;
        r.bookings.add(b);
        println(GREEN, "✓ Booking successful! Booking ID: " + b.bookingId);
        printInvoice(r, b);
    }

    private static void printInvoice(Room r, Booking b) {
        println(BLUE, "╔════════════════ INVOICE ════════════════╗");
        System.out.println("║ Booking ID: " + b.bookingId);
        System.out.println("║ Guest     : " + b.guestName
                + (b.guestPhone == null || b.guestPhone.isEmpty() ? "" : " (" + b.guestPhone + ")"));
        if (b.guestEmail != null && !b.guestEmail.isEmpty())
            System.out.println("║ Email     : " + b.guestEmail);
        System.out.println("║ Room      : " + r.number + " (" + r.type + ")");
        System.out.println("║ Rate      : ₹" + r.pricePerNight + " per night");
        System.out.println("║ Check-In  : " + b.checkIn.format(DATE_FMT));
        System.out.println("║ Check-Out : " + b.checkOut.format(DATE_FMT));
        System.out.println("║ Nights    : " + b.nights());
        if (b.specialRequests != null && !b.specialRequests.isEmpty())
            System.out.println("║ Requests  : " + b.specialRequests);
        println(YELLOW, "║ TOTAL     : ₹" + b.total + " (" + b.status + ")");
        println(BLUE, "╚════════════════════════════════════════════╝");
    }

    private static void cancelBookingMenu(Scanner sc) {
        String name = getNonEmpty(sc, "Enter guest name to cancel: ");
        List<Pair> matches = new ArrayList<>();
        for (Room r : rooms) {
            for (Booking b : r.bookings) {
                if (b.guestName.equalsIgnoreCase(name) && b.status != BookingStatus.CANCELLED) {
                    matches.add(new Pair(r, b));
                }
            }
        }
        if (matches.isEmpty()) {
            println(RED, "No active bookings found for: " + name);
            return;
        }
        System.out.println("Found bookings:");
        for (int i = 0; i < matches.size(); i++) {
            Pair p = matches.get(i);
            System.out.println((i + 1) + ". Room " + p.room.number + " | " + p.booking.toString());
        }
        int sel = getInt(sc, "Enter number to cancel (0 to abort): ");
        if (sel <= 0 || sel > matches.size()) {
            println(YELLOW, "Operation cancelled.");
            return;
        }
        Pair chosen = matches.get(sel - 1);
        chosen.booking.status = BookingStatus.CANCELLED;
        println(GREEN, "✓ Booking " + chosen.booking.bookingId + " cancelled for " + chosen.booking.guestName);
    }

    private static class Pair {
        Room room;
        Booking booking;

        Pair(Room r, Booking b) {
            room = r;
            booking = b;
        }
    }

    private static void searchByGuestMenu(Scanner sc) {
        String query = getNonEmpty(sc, "Enter guest name to search: ");
        boolean found = false;
        for (Room r : rooms) {
            for (Booking b : r.bookings) {
                if (b.guestName.toLowerCase().contains(query.toLowerCase())) {
                    found = true;
                    println(CYAN, "Room " + r.number + " | " + r.type + " | " + b.toString());
                }
            }
        }
        if (!found)
            println(YELLOW, "No bookings found for: " + query);
    }

    private static void viewAllBookings() {
        boolean any = false;
        for (Room r : rooms) {
            List<Booking> activeBookings = r.bookings.stream()
                    .filter(b -> b.status != BookingStatus.CANCELLED)
                    .collect(Collectors.toList());
            if (!activeBookings.isEmpty()) {
                any = true;
                println(BLUE, "\n" + r.toString());
                for (Booking b : activeBookings) {
                    System.out.println("  → " + b.toString());
                }
            }
        }
        if (!any)
            println(YELLOW, "No active bookings present.");
    }

    private static void modifyBookingMenu(Scanner sc) {
        String bookingId = getNonEmpty(sc, "Enter Booking ID to modify: ");
        Pair found = findBookingById(bookingId);
        if (found == null) {
            println(RED, "Booking not found.");
            return;
        }
        println(CYAN, "Current booking: " + found.booking.toString());
        System.out.println("What would you like to modify?");
        System.out.println("1. Check-in date");
        System.out.println("2. Check-out date");
        System.out.println("3. Special requests");
        int opt = getInt(sc, "Choose option: ");

        if (opt == 1) {
            LocalDate newCheckIn = getDate(sc, "Enter new check-in date");
            if (newCheckIn.isBefore(LocalDate.now())) {
                println(RED, "Check-in cannot be in the past.");
                return;
            }
            if (!found.room.isAvailable(newCheckIn, found.booking.checkOut)) {
                println(RED, "Room not available for these dates.");
                return;
            }
            found.booking.checkIn = newCheckIn;
            recalculateTotal(found);
            println(GREEN, "✓ Check-in date updated.");
        } else if (opt == 2) {
            LocalDate newCheckOut = getDate(sc, "Enter new check-out date");
            if (newCheckOut.isBefore(found.booking.checkIn)) {
                println(RED, "Check-out must be after check-in.");
                return;
            }
            if (!found.room.isAvailable(found.booking.checkIn, newCheckOut)) {
                println(RED, "Room not available for these dates.");
                return;
            }
            found.booking.checkOut = newCheckOut;
            recalculateTotal(found);
            println(GREEN, "✓ Check-out date updated.");
        } else if (opt == 3) {
            System.out.print("Enter new special requests: ");
            found.booking.specialRequests = sc.nextLine().trim();
            println(GREEN, "✓ Special requests updated.");
        }
    }

    private static void recalculateTotal(Pair p) {
        long nights = p.booking.nights();
        p.booking.total = nights * p.room.pricePerNight;
    }

    private static Pair findBookingById(String bookingId) {
        for (Room r : rooms) {
            for (Booking b : r.bookings) {
                if (b.bookingId.equals(bookingId)) {
                    return new Pair(r, b);
                }
            }
        }
        return null;
    }

    private static void checkInOutMenu(Scanner sc) {
        String bookingId = getNonEmpty(sc, "Enter Booking ID: ");
        Pair found = findBookingById(bookingId);
        if (found == null) {
            println(RED, "Booking not found.");
            return;
        }
        println(CYAN, "Current booking: " + found.booking.toString());
        System.out.println("1. Check-In");
        System.out.println("2. Check-Out");
        int opt = getInt(sc, "Choose option: ");

        if (opt == 1) {
            if (found.booking.status == BookingStatus.CHECKED_IN) {
                println(YELLOW, "Already checked in.");
            } else {
                found.booking.status = BookingStatus.CHECKED_IN;
                println(GREEN, "✓ Guest checked in successfully.");
            }
        } else if (opt == 2) {
            if (found.booking.status == BookingStatus.CHECKED_OUT) {
                println(YELLOW, "Already checked out.");
            } else {
                found.booking.status = BookingStatus.CHECKED_OUT;
                println(GREEN, "✓ Guest checked out successfully.");
            }
        }
    }

    private static void generateRevenueReport() {
        Revenue rev = new Revenue();
        for (RoomType type : RoomType.values()) {
            rev.revenueByType.put(type, 0.0);
        }

        for (Room r : rooms) {
            for (Booking b : r.bookings) {
                if (b.status != BookingStatus.CANCELLED) {
                    rev.totalRevenue += b.total;
                    rev.totalBookings++;
                    rev.revenueByType.put(r.type, rev.revenueByType.get(r.type) + b.total);
                }
            }
        }

        println(MAGENTA, "\n╔═══════════ REVENUE REPORT ═══════════╗");
        println(YELLOW, "║ Total Bookings: " + rev.totalBookings);
        println(YELLOW, "║ Total Revenue : ₹" + String.format("%.2f", rev.totalRevenue));
        println(BLUE, "║ Revenue by Room Type:");
        for (Map.Entry<RoomType, Double> entry : rev.revenueByType.entrySet()) {
            System.out.println("║   " + entry.getKey() + ": ₹" + String.format("%.2f", entry.getValue()));
        }
        double avgRevenue = rev.totalBookings > 0 ? rev.totalRevenue / rev.totalBookings : 0;
        println(CYAN, "║ Avg Revenue per Booking: ₹" + String.format("%.2f", avgRevenue));
        println(MAGENTA, "╚══════════════════════════════════════╝");
    }

    private static void viewBookingByIdMenu(Scanner sc) {
        String bookingId = getNonEmpty(sc, "Enter Booking ID: ");
        Pair found = findBookingById(bookingId);
        if (found == null) {
            println(RED, "Booking not found.");
        } else {
            printInvoice(found.room, found.booking);
        }
    }

    private static void applyDiscountMenu(Scanner sc) {
        String bookingId = getNonEmpty(sc, "Enter Booking ID: ");
        Pair found = findBookingById(bookingId);
        if (found == null) {
            println(RED, "Booking not found.");
            return;
        }
        println(CYAN, "Current total: ₹" + found.booking.total);
        System.out.print("Enter discount percentage (0-100): ");
        String input = sc.nextLine().trim();
        try {
            double discount = Double.parseDouble(input);
            if (discount < 0 || discount > 100) {
                println(RED, "Invalid discount percentage.");
                return;
            }
            double discountAmount = found.booking.total * (discount / 100);
            found.booking.total -= discountAmount;
            println(GREEN, "✓ Discount of " + discount + "% applied. New total: ₹" + found.booking.total);
        } catch (NumberFormatException e) {
            println(RED, "Invalid input.");
        }
    }

    private static void viewOccupancyRate(Scanner sc) {
        LocalDate date = getDate(sc, "Enter date to check occupancy");
        int occupied = 0;
        int total = rooms.size();

        for (Room r : rooms) {
            if (!r.isAvailable(date, date)) {
                occupied++;
            }
        }

        double rate = total > 0 ? (occupied * 100.0 / total) : 0;
        println(CYAN, "\n━━━ Occupancy Report for " + date.format(DATE_FMT) + " ━━━");
        println(YELLOW, "Occupied Rooms: " + occupied + " / " + total);
        println(MAGENTA, "Occupancy Rate: " + String.format("%.1f", rate) + "%");
    }

    private static boolean saveToCSV() {
        File f = new File(CSV_FILE);
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), "UTF-8"))) {
            pw.println(
                    "roomNumber,roomType,price,capacity,features,bookingId,isBooked,guestName,guestPhone,guestEmail,days,checkInDate,checkOutDate,totalBill,status,specialRequests");
            for (Room r : rooms) {
                if (r.bookings.isEmpty()) {
                    String[] fields = new String[] {
                            String.valueOf(r.number), r.type.name(), String.valueOf(r.pricePerNight),
                            String.valueOf(r.capacity), r.features, "", "false", "", "", "", "0", "", "", "0.0", "", ""
                    };
                    pw.println(joinCSV(fields));
                } else {
                    for (Booking b : r.bookings) {
                        String[] fields = new String[] {
                                String.valueOf(r.number), r.type.name(), String.valueOf(r.pricePerNight),
                                String.valueOf(r.capacity), r.features, b.bookingId, "true", b.guestName,
                                b.guestPhone == null ? "" : b.guestPhone,
                                b.guestEmail == null ? "" : b.guestEmail,
                                String.valueOf(b.nights()), b.checkIn.format(DATE_FMT),
                                b.checkOut.format(DATE_FMT), String.valueOf(b.total),
                                b.status.name(), b.specialRequests == null ? "" : b.specialRequests
                        };
                        pw.println(joinCSV(fields));
                    }
                }
            }
            return true;
        } catch (IOException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private static boolean loadFromCSV() {
        File f = new File(CSV_FILE);
        if (!f.exists())
            return false;
        Map<Integer, Room> map = new LinkedHashMap<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String header = br.readLine();
            if (header == null)
                return false;
            String line;
            int lineNo = 1;
            while ((line = br.readLine()) != null) {
                lineNo++;
                List<String> cols = parseCSVLine(line);
                if (cols.size() < 16) {
                    System.err.println("Skipping malformed CSV line " + lineNo + ": " + line);
                    continue;
                }
                try {
                    int roomNumber = Integer.parseInt(cols.get(0).trim());
                    String typeStr = cols.get(1).trim();
                    double price = Double.parseDouble(cols.get(2).trim());
                    int capacity = cols.size() > 3 && !cols.get(3).trim().isEmpty()
                            ? Integer.parseInt(cols.get(3).trim())
                            : 2;
                    String features = cols.size() > 4 ? cols.get(4).trim() : "";
                    String bookingId = cols.size() > 5 ? cols.get(5).trim() : "";
                    String isBooked = cols.size() > 6 ? cols.get(6).trim() : "false";
                    String guestName = cols.size() > 7 ? cols.get(7).trim() : "";
                    String guestPhone = cols.size() > 8 ? cols.get(8).trim() : "";
                    String guestEmail = cols.size() > 9 ? cols.get(9).trim() : "";
                    String daysStr = cols.size() > 10 ? cols.get(10).trim() : "0";
                    String checkInStr = cols.size() > 11 ? cols.get(11).trim() : "";
                    String checkOutStr = cols.size() > 12 ? cols.get(12).trim() : "";
                    String totalStr = cols.size() > 13 ? cols.get(13).trim() : "0.0";
                    String statusStr = cols.size() > 14 ? cols.get(14).trim() : "CONFIRMED";
                    String specialRequests = cols.size() > 15 ? cols.get(15).trim() : "";

                    RoomType type;
                    try {
                        type = RoomType.valueOf(typeStr);
                    } catch (IllegalArgumentException iae) {
                        type = RoomType.STANDARD;
                    }

                    Room room = map.get(roomNumber);
                    if (room == null) {
                        room = new Room(roomNumber, type, price);
                        room.capacity = capacity;
                        room.features = features.isEmpty() ? room.features : features;
                        map.put(roomNumber, room);
                    } else {
                        room.type = type;
                        room.pricePerNight = price;
                        room.capacity = capacity;
                        room.features = features.isEmpty() ? room.features : features;
                    }

                    if (isBooked.equalsIgnoreCase("true") && !guestName.isEmpty()
                            && !checkInStr.isEmpty() && !checkOutStr.isEmpty()) {
                        LocalDate checkIn = LocalDate.parse(checkInStr, DATE_FMT);
                        LocalDate checkOut = LocalDate.parse(checkOutStr, DATE_FMT);
                        double total = 0.0;
                        try {
                            total = Double.parseDouble(totalStr.isEmpty() ? "0.0" : totalStr);
                        } catch (NumberFormatException nfe) {
                            total = room.pricePerNight * Long.parseLong(daysStr.isEmpty() ? "0" : daysStr);
                        }
                        Booking b = new Booking(guestName, guestPhone, guestEmail, checkIn, checkOut, total);
                        if (!bookingId.isEmpty()) {
                            b.bookingId = bookingId;
                        }
                        try {
                            b.status = BookingStatus.valueOf(statusStr);
                        } catch (IllegalArgumentException iae) {
                            b.status = BookingStatus.CONFIRMED;
                        }
                        b.specialRequests = specialRequests;
                        room.bookings.add(b);
                    }
                } catch (Exception ex) {
                    System.err.println("Error parsing CSV line " + lineNo + ": " + ex.getMessage());
                }
            }
            rooms = new ArrayList<>(map.values());
            println(GREEN, "✓ Loaded data from " + CSV_FILE + " (" + rooms.size() + " rooms).");
            return true;
        } catch (IOException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private static String joinCSV(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            String f = fields[i] == null ? "" : fields[i];
            sb.append(escapeCSV(f));
            if (i < fields.length - 1)
                sb.append(',');
        }
        return sb.toString();
    }

    private static String escapeCSV(String field) {
        boolean needQuotes = field.contains(",") || field.contains("\"") || field.contains("\n")
                || field.contains("\r");
        String f = field.replace("\"", "\"\"");
        if (needQuotes) {
            return "\"" + f + "\"";
        } else {
            return f;
        }
    }

    private static List<String> parseCSVLine(String line) {
        List<String> fields = new ArrayList<>();
        if (line == null || line.isEmpty())
            return fields;
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(cur.toString());
                    cur.setLength(0);
                } else {
                    cur.append(c);
                }
            }
        }
        fields.add(cur.toString());
        return fields;
    }
}