import org.junit.jupiter.api.*;
import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

public class H2ShopTest {

    private Connection conn;
    private H2Shop shop;

    @BeforeEach
    void setUp() throws Exception {
        Class.forName("org.h2.Driver");
        // In-memory DB, kept alive for the duration of the JVM
        conn = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1", "", "");
        conn.setAutoCommit(true);

        // If you added the injected-connection constructor:
        shop = new H2Shop(conn);

        // If you did NOT add it, you can still force a clean DB by
        // deleting all rows (or use a different mem db name per test).
    }

    @AfterEach
    void tearDown() throws Exception {
        conn.close();
    }

    @Test
    void addAndGetProduct_roundTrip() throws Exception {
        Product p = shop.addProductToShop("Laptop");
        assertNotNull(p);
        assertTrue(p.productId() > 0);
        assertEquals("Laptop", p.name());

        Product loaded = shop.getProduct(p.productId());
        assertNotNull(loaded);
        assertEquals(p.productId(), loaded.productId());
        assertEquals("Laptop", loaded.name());
    }

    @Test
    void registerCustomer_and_hasBought_falseByDefault() {
        Customer c = shop.registerCustomer("alice");
        assertNotNull(c);
        assertTrue(c.customerId() > 0);
        assertEquals("alice", c.userName());

        Product p = shop.addProductToShop("Mouse");
        assertFalse(shop.hasBought(c, p));
    }

    @Test
    void buyProduct_then_hasBought_true() {
        Customer c = shop.registerCustomer("bob");
        Product p1 = shop.addProductToShop("Keyboard");

        shop.buyProduct(c, p1);
        assertTrue(shop.hasBought(c, p1));

        Product p2 = shop.addProductToShop("Monitor");
        assertFalse(shop.hasBought(c, p2));
    }

    @Test
    void buyProduct_rollsBackIfOrderItemFails() throws Exception {
        Customer c = shop.registerCustomer("charlie");
        // Create an invalid product id that does NOT exist to trigger FK failure
        Product fake = new Product(999_999, "DoesNotExist");

        // Expect a RuntimeException from buyProduct (caused by SQLException)
        assertThrows(RuntimeException.class, () -> shop.buyProduct(c, fake));

        // Ensure NO dangling order was committed due to rollback
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM ORDERS WHERE customer_id = ?")) {
            ps.setInt(1, c.customerId());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1), "Order should have been rolled back");
            }
        }
    }

    @Test
    void getProduct_returnsNullWhenNotFound() {
        assertNull(shop.getProduct(42));
    }
}
