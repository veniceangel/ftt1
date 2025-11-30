/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package fft1; // package name

// SQL imports
import java.sql.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Date handling
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

// Utilities
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Fft1 {

    private static final Scanner scanner = new Scanner(System.in); // input scanner
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd"); // date format

    // Product categories
    private static final List<String> CATEGORIES = Arrays.asList(
            "bottled tea",
            "carbonated drinks",
            "energy drinks",
            "juices",
            "milk and dairy drinks"
    );

    // Maps category name to database table
    private static final Map<String, String> TABLE_MAP = Map.of(
            "bottled tea", "Bottled_Tea",
            "carbonated drinks", "Carbonated_Drinks",
            "energy drinks", "Energy_Drinks",
            "juices", "Juices",
            "milk and dairy drinks", "milk_dairy_drinks"
    );

    private static Connection conn; // database connection

    public static void main(String[] args) {

        // Database connection details
        String url = "jdbc:mysql://127.0.0.1:3306/fresqa";
        String user = "root";
        String password = "";

        try {
            conn = DriverManager.getConnection(url, user, password); // connect to DB
            System.out.println("Connected to the database!");
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
            return; // exit if connection fails
        }

        Inventory inventory = new Inventory(conn); // create Inventory object

        // Remove expired products at startup
        for (String table : TABLE_MAP.values()) {
            inventory.deleteExpired(table);
        }

        boolean running = true; // main loop flag

        // Main program loop
        while (running) {
            printMenu(); // display menu
            String cmd = scanner.nextLine().trim(); // get user input

            switch (cmd) {
                case "1": addProduct(inventory); break; // add product
                case "2": editProduct(inventory); break; // edit product
                case "3": deleteProduct(inventory); break; // delete product
                case "4": searchProducts(inventory); break; // search by product id
                case "5": updateStock(inventory); break; // update stock
                case "6": generateReport(inventory); break; // print inventory
                case "7": running = false; break; // exit
                default: System.out.println("Invalid option."); // invalid input
            }
        }
    }

    private static void printMenu() {
        // display menu options
        System.out.println("\n=== Fresqa FreshTrack ===");
        System.out.println("1. Add product");
        System.out.println("2. Edit product");
        System.out.println("3. Delete product");
        System.out.println("4. Search products");
        System.out.println("5. Update stock");
        System.out.println("6. Generate report");
        System.out.println("7. Exit");
        System.out.print("Choose: ");
    }

    private static void addProduct(Inventory inventory) {
        System.out.println("--- Add Product ---");
        String category = chooseCategory(); // select category
        if (category == null) return;

        String table = TABLE_MAP.get(category); // get table name

        System.out.print("Product name: ");
        String name = scanner.nextLine().trim(); // get product name

        int quantity = readInt("Quantity: "); // get quantity
        double price = readDouble("Price: "); // get price
        LocalDate expiry = readDateOrDefault("Expiry (yyyy-MM-dd): "); // get expiry

        if (inventory.addItem(table, name, quantity, price, expiry)) // add to DB
            System.out.println("Product added.");
        else
            System.out.println("Failed to add product.");
    }

    private static void editProduct(Inventory inventory) {
        System.out.println("--- Edit Product ---");
        String category = chooseCategory();
        if (category == null) return;

        String table = TABLE_MAP.get(category);
        List<Item> items = inventory.getItems(table); // get items from DB
        Item item = selectItemFromList(items, category); // select item
        if (item == null) return;

        // Update fields if input provided
        System.out.print("New name (leave empty to keep): ");
        String newName = scanner.nextLine().trim();
        if (!newName.isEmpty()) item.name = newName;

        System.out.print("New quantity (leave empty to keep): ");
        String q = scanner.nextLine().trim();
        if (!q.isEmpty()) item.quantity = Integer.parseInt(q);

        System.out.print("New price (leave empty to keep): ");
        String p = scanner.nextLine().trim();
        if (!p.isEmpty()) item.price = Double.parseDouble(p);

        System.out.print("New expiry (yyyy-MM-dd, leave empty to keep): ");
        String e = scanner.nextLine().trim();
        if (!e.isEmpty()) item.expiry = LocalDate.parse(e, DATE_FORMAT);

        if (inventory.updateItem(table, item)) // save changes
            System.out.println("Product updated.");
        else
            System.out.println("Update failed.");
    }

    private static void deleteProduct(Inventory inventory) {
        System.out.println("--- Delete Product ---");
        String category = chooseCategory();
        if (category == null) return;

        String table = TABLE_MAP.get(category);
        List<Item> items = inventory.getItems(table);
        Item item = selectItemFromList(items, category);
        if (item == null) return;

        if (inventory.deleteItem(table, item.id)) { // delete from DB
            System.out.println("Product deleted.");
        } else
            System.out.println("Delete failed.");
    }

    private static void searchProducts(Inventory inventory) {
        System.out.println("--- Search by Product ID ---");
        String category = chooseCategory();
        if (category == null) return;

        String table = TABLE_MAP.get(category);

        int id = readInt("Enter Product ID: ");

        List<Item> items = inventory.getItems(table);
        for (Item i : items) {
            if (i.id == id) { // match ID
                System.out.println("Product found:");
                System.out.println(String.format("[ID:%d] %s | Qty: %d | Price: %.2f | Exp: %s",
                        i.id, i.name, i.quantity, i.price, i.expiry));
                return;
            }
        }
        System.out.println("No product found with ID: " + id);
    }

    private static void updateStock(Inventory inventory) {
        System.out.println("--- Update Stock ---");
        String category = chooseCategory();
        if (category == null) return;

        String table = TABLE_MAP.get(category);

        List<Item> items = inventory.getItems(table);
        Item item = selectItemFromList(items, category);
        if (item == null) return;

        System.out.print("Add or subtract? (a/s): ");
        String choice = scanner.nextLine();

        int amount = readInt("Amount: ");

        if (choice.equalsIgnoreCase("a"))
            item.quantity += amount;
        else
            item.quantity -= amount;

        if (item.quantity < 0) item.quantity = 0; // prevent negative stock

        if (inventory.updateItem(table, item))
            System.out.println("Stock updated.");
        else
            System.out.println("Update failed.");
    }

    private static void generateReport(Inventory inventory) {
        System.out.println("--- Fresqa FreshTrack Inventory Report ---");
        for (String cat : CATEGORIES) {
            String table = TABLE_MAP.get(cat);
            System.out.println("\n== " + cat.toUpperCase() + " ==");
            List<Item> items = inventory.getItems(table);
            for (Item i : items)
                System.out.println(String.format("[ID:%d] %s | Qty: %d | Price: %.2f | Exp: %s",
                        i.id, i.name, i.quantity, i.price, i.expiry)); // print items
        }
    }

    private static String chooseCategory() {
        System.out.println("Choose category:");
        for (int i = 0; i < CATEGORIES.size(); i++)
            System.out.printf("%d) %s%n", i + 1, CATEGORIES.get(i));

        int choice = readInt("Choice (0 to cancel): ");
        if (choice == 0) return null;
        if (choice > 0 && choice <= CATEGORIES.size())
            return CATEGORIES.get(choice - 1);
        System.out.println("Invalid selection.");
        return null;
    }

    private static int readInt(String msg) {
        while (true) {
            System.out.print(msg);
            try { return Integer.parseInt(scanner.nextLine()); }
            catch (Exception e) { System.out.println("Invalid number."); }
        }
    }

    private static double readDouble(String msg) {
        while (true) {
            System.out.print(msg);
            try { return Double.parseDouble(scanner.nextLine()); }
            catch (Exception e) { System.out.println("Invalid number."); }
        }
    }

    private static LocalDate readDateOrDefault(String msg) {
        System.out.print(msg);
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) return LocalDate.now().plusDays(30); // default 30 days
        return LocalDate.parse(input, DATE_FORMAT);
    }

    private static Item selectItemFromList(List<Item> items, String category) {
        if (items.isEmpty()) {
            System.out.println("No items available.");
            return null;
        }
        for (int i = 0; i < items.size(); i++)
            System.out.printf("%d) [ID:%d] %s | Qty: %d | Price: %.2f | Exp: %s%n",
                    i + 1, items.get(i).id, items.get(i).name,
                    items.get(i).quantity, items.get(i).price, items.get(i).expiry);
        int index = readInt("Select: ") - 1;
        if (index < 0 || index >= items.size()) return null;
        return items.get(index);
    }

    // Inventory DB operations
    static class Inventory {
        private final Connection conn;
        public Inventory(Connection conn) { this.conn = conn; }

        // Modified method to handle expired items (including today's expiry)
        public void deleteExpired(String table) {
            // Update query to also delete items that have expired today
            String sql = "DELETE FROM " + table + " WHERE Expiration_Date <= CURDATE()";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) { 
                int deleted = stmt.executeUpdate();
                if (deleted > 0) {
                    System.out.println(deleted + " expired product(s) deleted.");
                }
            } catch (SQLException e) { 
                System.out.println("Auto-delete error: " + e.getMessage()); 
            }
        }

        public boolean addItem(String table, String name, int qty, double price, LocalDate exp) { // insert
            String sql = "INSERT INTO " + table + " (Name, Quantity, Price, Expiration_Date) VALUES (?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, name);
                stmt.setInt(2, qty);
                stmt.setDouble(3, price);
                stmt.setDate(4, Date.valueOf(exp));
                return stmt.executeUpdate() > 0;
            } catch (SQLException e) { System.out.println("Add error: " + e.getMessage()); return false; }
        }

        public List<Item> getItems(String table) { // fetch all items
            deleteExpired(table); // remove expired
            List<Item> list = new ArrayList<>();
            String sql = "SELECT Product_ID AS id, Name, Quantity, Price, Expiration_Date FROM " + table;
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next())
                    list.add(new Item(rs.getInt("id"), rs.getString("Name"),
                            rs.getInt("Quantity"), rs.getDouble("Price"),
                            rs.getDate("Expiration_Date").toLocalDate()));
            } catch (SQLException e) { System.out.println("Fetch error: " + e.getMessage()); }
            return list;
        }

        public boolean updateItem(String table, Item item) { // update product
            String sql = "UPDATE " + table + " SET Name=?, Quantity=?, Price=?, Expiration_Date=? WHERE Product_ID=?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, item.name);
                stmt.setInt(2, item.quantity);
                stmt.setDouble(3, item.price);
                stmt.setDate(4, Date.valueOf(item.expiry));
                stmt.setInt(5, item.id);
                return stmt.executeUpdate() > 0;
            } catch (SQLException e) { System.out.println("Update error: " + e.getMessage()); return false; }
        }

        public boolean deleteItem(String table, int id) { // delete product
            String sql = "DELETE FROM " + table + " WHERE Product_ID=?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) { stmt.setInt(1, id); return stmt.executeUpdate() > 0; }
            catch (SQLException e) { System.out.println("Delete error: " + e.getMessage()); return false; }
        }
    }

    static class Item { // represents a product
        int id;
        String name;
        int quantity;
        double price;
        LocalDate expiry;
        Item(int id, String name, int quantity, double price, LocalDate expiry) {
            this.id = id; this.name = name; this.quantity = quantity; this.price = price; this.expiry = expiry;
        }
    }
}