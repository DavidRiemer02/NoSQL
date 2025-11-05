import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;


public class H2Shop implements Shop{

    private static final String DB_DRIVER = "org.h2.Driver";
    private static final String DB_CONNECTION = "jdbc:h2:./shopdb";
    private static final String DB_USER = "";
    private static final String DB_PASSWORD = "";
    private final Connection conn;

    public H2Shop() {
        this.conn = getDBConnection();
        ensureSchema();
    }
    public H2Shop(Connection connection) {
        this.conn = connection;
        ensureSchema();
    }


    private void ensureSchema() {
        try (var stmt = conn.createStatement()) {
            // Create Products table
            stmt.execute("CREATE TABLE IF NOT EXISTS PRODUCTS (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(255) NOT NULL UNIQUE" +
                    ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS CUSTOMERS (" +
                    "customer_id IDENTITY PRIMARY KEY, " +
                    "username VARCHAR(255) NOT NULL UNIQUE, " +
                    "address VARCHAR(255) NOT NULL DEFAULT 'N/A')" );

            stmt.execute("CREATE TABLE IF NOT EXISTS ORDERS (" +
                    "order_id IDENTITY PRIMARY KEY, " +
                    "customer_id INT NOT NULL, " +
                    "shipping_address VARCHAR(255) NOT NULL DEFAULT 'N/A', " +
                    "FOREIGN KEY(customer_id) REFERENCES CUSTOMERS(customer_id))");

            stmt.execute("CREATE TABLE IF NOT EXISTS ORDER_ITEMS (" +
                    "order_id INT NOT NULL, " +
                    "product_id INT NOT NULL, " +
                    "PRIMARY KEY(order_id, product_id), " +
                    "FOREIGN KEY(order_id) REFERENCES ORDERS(order_id) ON DELETE CASCADE, " +
                    "FOREIGN KEY(product_id) REFERENCES PRODUCTS(id))");
        } catch (Exception e) {
            throw new RuntimeException("Failed to ensure schema", e);
        }
    }


    @Override
    public Product addProductToShop(String productName) {
        final String sql = "INSERT INTO PRODUCTS(name) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, productName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    return new Product(id, productName);
                }
                throw new SQLException("No key generated");
            }
        } catch (SQLException e) {
            throw new RuntimeException("addProductToShop failed", e);
        }
    }

    @Override
    public Customer registerCustomer(String userName) {
        final String sql = "INSERT INTO CUSTOMERS(username, address) VALUES (?, 'N/A')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, userName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    return new Customer(id, userName);
                }
                throw new SQLException("No key generated for Customer");
            }
        } catch (SQLException e) {
            throw new RuntimeException("registerCustomer failed", e);
        }
    }

    @Override
    public Product getProduct(int productId) {
        final String sql = "SELECT id, name FROM PRODUCTS WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Product(rs.getInt("id"), rs.getString("name"));
                }
                return null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("getProduct failed", e);
        }
    }

    @Override
    public boolean hasBought(Customer customer, Product product) {
        final String sql = "SELECT COUNT(*) AS count FROM ORDERS o " +
                "JOIN ORDER_ITEMS oi ON o.order_id = oi.order_id " +
                "WHERE o.customer_id = ? AND oi.product_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customer.customerId());
            ps.setInt(2, product.productId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count") > 0;
                }
                return false;
            }
        } catch (SQLException e) {
            throw new RuntimeException("hasBought failed", e);
        }
    }

    @Override
    public void buyProduct(Customer customer, Product product) {
        final String insertOrderSql = "INSERT INTO ORDERS(customer_id, shipping_address) VALUES (?, ?)";
        final String insertOrderItemSql = "INSERT INTO ORDER_ITEMS(order_id, product_id) VALUES (?, ?)";
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement orderPs = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                orderPs.setInt(1, customer.customerId());
                orderPs.setString(2, customer.address());
                orderPs.executeUpdate();
                try (ResultSet keys = orderPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        int orderId = keys.getInt(1);
                        try (PreparedStatement itemPs = conn.prepareStatement(insertOrderItemSql)) {
                            itemPs.setInt(1, orderId);
                            itemPs.setInt(2, product.productId());
                            itemPs.executeUpdate();
                        }
                    } else {
                        throw new SQLException("No key generated for Order");
                    }
                }
            }
            conn.commit();
        } catch (SQLException e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                throw new RuntimeException("Rollback failed", ex);
            }
            throw new RuntimeException("buyProduct failed", e);
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to reset auto-commit", e);
            }
        }
    }

    private static Connection getDBConnection() {
        Connection dbConnection = null;
        try {
            Class.forName(DB_DRIVER);
            dbConnection = DriverManager.getConnection(DB_CONNECTION, DB_USER, DB_PASSWORD);
            return dbConnection;
        } catch (ClassNotFoundException | SQLException e) {
            System.out.println(e.getMessage());
        }
        return dbConnection;
    }
}
