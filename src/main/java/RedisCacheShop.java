import java.sql.*;
import redis.clients.jedis.Jedis;
import com.fasterxml.jackson.databind.ObjectMapper;

public class RedisCacheShop implements Shop{

    private static final String DB_DRIVER = "org.h2.Driver";
    private static final String DB_CONNECTION = "jdbc:h2:./shopdb";
    private static final String DB_USER = "";
    private static final String DB_PASSWORD = "";

    private final Connection conn;
    private final Jedis jedis;
    private static final ObjectMapper M = new ObjectMapper();

    public RedisCacheShop() {
        this.conn = getDBConnection();
        ensureSchema();
        this.jedis = new Jedis("localhost", 6379);
    }

    public RedisCacheShop(Connection injectedConn, Jedis injectedJedis) {
        this.conn = injectedConn;
        ensureSchema();
        this.jedis = injectedJedis != null ? injectedJedis : new Jedis("localhost", 6379);
    }

    private void ensureSchema() {
        try (var stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS PRODUCTS (" +
                    "id IDENTITY PRIMARY KEY, " +
                    "name VARCHAR(255) NOT NULL UNIQUE)");

            stmt.execute("CREATE TABLE IF NOT EXISTS CUSTOMERS (" +
                    "customer_id IDENTITY PRIMARY KEY, " +
                    "username VARCHAR(255) NOT NULL UNIQUE, " +
                    "address VARCHAR(255) NOT NULL DEFAULT 'N/A')");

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


    private static Connection getDBConnection() {
        try {
            Class.forName(DB_DRIVER);
            return DriverManager.getConnection(DB_CONNECTION, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("DB connection failed", e);
        }
    }

    @Override
    public Product addProductToShop(String productName) {
        return null;
    }

    @Override
    public Customer registerCustomer(String userName) {
        return null;
    }

    @Override
    public void buyProduct(Customer customer, Product product) {

    }

    @Override
    public boolean hasBought(Customer customer, Product product) {
        return false;
    }

    @Override
    public Product getProduct(int productId) {
        return null;
    }
}
