package com.ecommerce.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.stream.StreamSupport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

/**
 * Full user journey: browse catalog → search → check stock → cart → order → pay → ship → notifications,
 * with inventory verification. Requires all services running (see {@code scripts/run-e2e.sh}).
 */
class FullCheckoutFlowTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final int portAuth = intProp("e2e.port.auth", 8101);
    private final int portUser = intProp("e2e.port.user", 8102);
    private final int portProduct = intProp("e2e.port.product", 8103);
    private final int portCart = intProp("e2e.port.cart", 8104);
    private final int portOrder = intProp("e2e.port.order", 8105);
    private final int portInventory = intProp("e2e.port.inventory", 8106);
    private final int portPayment = intProp("e2e.port.payment", 8107);
    private final int portNotification = intProp("e2e.port.notification", 8108);
    private final int portShipping = intProp("e2e.port.shipping", 8109);
    private final int portSearch = intProp("e2e.port.search", 8110);

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private static int intProp(String key, int def) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) {
            return def;
        }
        return Integer.parseInt(v.trim());
    }

    @Test
    void browseCheckStockCartOrderPayShipAndVerifyInventory() throws Exception {
        String host = System.getProperty("e2e.host", "127.0.0.1");

        // 1) Optional: resolve customer
        JsonNode user = getJson(host, portUser, "/user/api/v1/customers/cust-e2e-1");
        assertThat(user.path("customerId").asText()).isEqualTo("cust-e2e-1");

        // 2) Auth (token not required by other services in this demo)
        JsonNode login = postJson(
            host,
            portAuth,
            "/auth/api/v1/login",
            "{\"username\":\"e2e-user\"}"
        );
        assertThat(login.path("token").asText()).contains("demo-token");

        // 3) Browse catalog
        JsonNode products = getJson(host, portProduct, "/product/api/v1/products");
        assertThat(products.isArray()).isTrue();
        assertThat(products.size()).isGreaterThan(0);
        String sku = products.get(0).path("sku").asText();
        assertThat(sku).isNotBlank();

        // 4) Search (delegates to product-service)
        JsonNode searchHits = getJson(host, portSearch, "/search/api/v1/search?q=" + sku);
        assertThat(searchHits.isArray()).isTrue();
        assertThat(
            StreamSupport.stream(searchHits.spliterator(), false)
                .anyMatch(n -> sku.equals(n.path("sku").asText())))
            .isTrue();

        // 5) Check inventory before purchase
        int stockBefore = getJson(host, portInventory, "/inventory/api/v1/stock/" + sku).path("available").asInt();
        assertThat(stockBefore).isGreaterThan(0);

        // 6) Cart: create + add line
        JsonNode cartCreate = postJson(host, portCart, "/cart/api/v1/carts", "{}");
        String cartId = cartCreate.path("cartId").asText();
        assertThat(cartId).isNotBlank();

        postJson(
            host,
            portCart,
            "/cart/api/v1/carts/" + cartId + "/lines",
            "{\"sku\":\"" + sku + "\",\"quantity\":1}"
        );
        JsonNode cart = getJson(host, portCart, "/cart/api/v1/carts/" + cartId);
        assertThat(cart.path("subtotal").asDouble()).isGreaterThan(0);

        // 7) Place order (reserves inventory)
        JsonNode orderCreated = postJson(
            host,
            portOrder,
            "/order/api/v1/orders",
            "{\"cartId\":\"" + cartId + "\",\"customerId\":\"cust-e2e-1\"}"
        );
        String orderId = orderCreated.path("orderId").asText();
        assertThat(orderId).isNotBlank();
        assertThat(orderCreated.path("status").asText()).isEqualTo("CREATED");

        JsonNode timeline1 = getJson(host, portOrder, "/order/api/v1/orders/" + orderId + "/timeline");
        assertThat(timeline1.isArray()).isTrue();
        assertThat(timeline1.get(0).path("step").asText()).isEqualTo("ORDER_CREATED");

        // 8) Payment
        JsonNode paid = postJson(host, portOrder, "/order/api/v1/orders/" + orderId + "/pay", "{}");
        assertThat(paid.path("status").asText()).isEqualTo("PAID");

        JsonNode charge = getJson(host, portPayment, "/payment/api/v1/charges/by-order/" + orderId);
        assertThat(charge.path("status").asText()).isEqualTo("CAPTURED");

        JsonNode timeline2 = getJson(host, portOrder, "/order/api/v1/orders/" + orderId + "/timeline");
        assertThat(timeline2.toString()).contains("PAYMENT_CAPTURED");

        // 9) Fulfillment: ship + notification
        JsonNode shipped = postJson(host, portOrder, "/order/api/v1/orders/" + orderId + "/ship", "{}");
        assertThat(shipped.path("status").asText()).isEqualTo("SHIPPED");

        JsonNode shipment = getJson(host, portShipping, "/shipping/api/v1/shipments/by-order/" + orderId);
        assertThat(shipment.path("trackingNumber").asText()).startsWith("TRK-");

        JsonNode events = getJson(host, portNotification, "/notification/api/v1/events/recent");
        assertThat(events.isArray()).isTrue();
        assertThat(events.toString()).contains(orderId);

        // 10) Inventory decreased by 1
        int stockAfter = getJson(host, portInventory, "/inventory/api/v1/stock/" + sku).path("available").asInt();
        assertThat(stockAfter).isEqualTo(stockBefore - 1);
    }

    private JsonNode getJson(String host, int port, String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://" + host + ":" + port + path))
            .timeout(Duration.ofSeconds(30))
            .GET()
            .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).as("GET %s", path).isBetween(200, 299);
        return MAPPER.readTree(res.body());
    }

    private JsonNode postJson(String host, int port, String path, String jsonBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://" + host + ":" + port + path))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).as("POST %s body=%s -> %s", path, jsonBody, res.body()).isBetween(200, 299);
        return MAPPER.readTree(res.body());
    }
}
