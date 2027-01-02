package com.seisa.scc.api;

import com.seisa.scc.config.ConnectionFactory;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts the real API on a free port and sends it HTTP requests.
 *
 * <p>Only the database is replaced, by a temporary Postgres on this machine. That
 * covers the routes, JSON, error handling, and wiring in {@link ApiConfiguration}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiTest {
    private static EmbeddedPostgres postgres;
    /** When true, every connection fails as if the database were down. */
    private static volatile boolean databaseDown;

    private final HttpClient client = HttpClient.newHttpClient();

    /** Replaces the Supabase connection with the factory method of the same name. */
    @TestBean
    private ConnectionFactory connectionFactory;

    @Value("${local.server.port}")
    private int port;

    /** Supplies the replacement used by {@code @TestBean}. */
    static ConnectionFactory connectionFactory() {
        return () -> {
            if (databaseDown) {
                throw new SQLException("secret-url", "08001");
            }
            return postgres.getPostgresDatabase().getConnection();
        };
    }

    @BeforeAll
    static void startDatabase() throws IOException, SQLException {
        postgres = EmbeddedPostgres.start();
        for (String script : new String[] {"/db/schema.sql", "/db/seed.sql"}) {
            try (InputStream in = ApiTest.class.getResourceAsStream(script);
                 Connection connection = postgres.getPostgresDatabase().getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
    }

    @AfterAll
    static void stopDatabase() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    /** Each test starts with every month open. */
    @BeforeEach
    void reopenMonths() throws SQLException {
        execute("delete from commission_statements");
    }

    @AfterEach
    void restoreDatabase() {
        databaseDown = false;
    }

    @Test
    void listsSalespeople() throws Exception {
        assertJson(200, """
                [{"id": "sp-amina", "name": "Amina Dlamini",
                  "planCode": "TIERED", "monthlyQuota": 50000.00}]
                """, get("/api/salespeople"));
    }

    @Test
    void listsPlanAndBonusCodes() throws Exception {
        assertJson(200, "[\"FLAT\", \"TIERED\", \"QUOTA\"]", get("/api/plans"));
        assertJson(200, "[\"NEW_LOGO\", \"TARGET\"]", get("/api/bonuses"));
    }

    /** Checks the whole response, and that exactly one row was saved. */
    @Test
    void calculatesAndSavesTheReadmeStatement() throws Exception {
        int before = savedStatements();

        HttpResponse<String> response = post("""
                {"salespersonId": "sp-amina", "month": "2026-12",
                 "planCode": "TIERED", "bonuses": ["NEW_LOGO", "TARGET"]}
                """);

        assertJson(201, """
                {"salespersonId": "sp-amina", "salespersonName": "Amina Dlamini",
                 "planCode": "TIERED", "month": "2026-12", "dealCount": 4,
                 "revenue": 62000.00, "baseCommission": 4840.00,
                 "bonuses": 1500.00, "totalPayout": 6340.00}
                """, response);
        assertEquals(before + 1, savedStatements());
    }

    /** A preview gives the same numbers as closing, but leaves no trace. */
    @Test
    void previewsWithoutSaving() throws Exception {
        String body = "{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\"}";

        HttpResponse<String> preview = post("/api/statements/preview", body);

        assertEquals(200, preview.statusCode());
        assertEquals(0, savedStatements());
        assertJson(201, preview.body(), post(body));
    }

    @Test
    void refusesToCloseAMonthTwiceOrAddDealsToIt() throws Exception {
        String body = "{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\"}";
        post(body);

        HttpResponse<String> second = post(body);
        HttpResponse<String> deal = post("/api/deals", "{\"salespersonId\": \"sp-amina\","
                + " \"product\": \"CRM\", \"amount\": 1, \"closeDate\": \"2026-12-31\","
                + " \"newLogo\": false}");

        assertEquals(409, second.statusCode());
        assertTrue(second.body().contains("December 2026 is already closed for Amina Dlamini"));
        assertEquals(409, deal.statusCode());
        assertEquals(1, savedStatements());
        assertEquals(200, post("/api/statements/preview", body).statusCode());
    }

    @Test
    void usesTheOwnPlanAndNoBonusesWhenLeftOut() throws Exception {
        HttpResponse<String> response =
                post("{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\"}");

        assertEquals(201, response.statusCode());
        JSONAssert.assertEquals(
                "{\"planCode\": \"TIERED\", \"bonuses\": 0.00, \"totalPayout\": 4840.00}",
                response.body(), false);
    }

    @Test
    void canOverrideThePlan() throws Exception {
        HttpResponse<String> response = post(
                "{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\", \"planCode\": \"FLAT\"}");

        JSONAssert.assertEquals(
                "{\"planCode\": \"FLAT\", \"totalPayout\": 3100.00}", response.body(), false);
    }

    @Test
    void listsSavedStatementsNewestFirst() throws Exception {
        post("{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\", \"planCode\": \"FLAT\"}");
        post("{\"salespersonId\": \"sp-amina\", \"month\": \"2026-11\", \"planCode\": \"QUOTA\"}");

        HttpResponse<String> response = get("/api/statements");

        assertEquals(200, response.statusCode());
        JSONArray history = new JSONArray(response.body());
        JSONObject newest = history.getJSONObject(0);
        assertEquals("QUOTA", newest.getJSONObject("statement").getString("planCode"));
        assertEquals("2026-11", newest.getJSONObject("statement").getString("month"));
        assertEquals("FLAT",
                history.getJSONObject(1).getJSONObject("statement").getString("planCode"));
        // Throws if the time is not in the ISO format the frontend expects.
        Instant.parse(newest.getString("createdAt"));
    }

    /** Adds a person and a deal over HTTP, then calculates with them. */
    @Test
    void addedSalespeopleAndDealsCountTowardAStatement() throws Exception {
        HttpResponse<String> person = post("/api/salespeople",
                "{\"name\": \" Zanele Mokoena \", \"planCode\": \"FLAT\", \"monthlyQuota\": 1000}");
        assertEquals(201, person.statusCode(), person.body());
        String id = new JSONObject(person.body()).getString("id");
        try {
            HttpResponse<String> deal = post("/api/deals", "{\"salespersonId\": \"" + id
                    + "\", \"product\": \"CRM\", \"amount\": 2500.5,"
                    + " \"closeDate\": \"2026-12-31\", \"newLogo\": true}");
            assertEquals(201, deal.statusCode(), deal.body());
            HttpResponse<String> statement = post("{\"salespersonId\": \"" + id
                    + "\", \"month\": \"2026-12\", \"bonuses\": [\"NEW_LOGO\", \"TARGET\"]}");

            JSONAssert.assertEquals("""
                    {"salespersonName": "Zanele Mokoena", "planCode": "FLAT", "dealCount": 1,
                     "revenue": 2500.50, "baseCommission": 125.03, "totalPayout": 1625.03}
                    """, statement.body(), false);
        } finally {
            for (String table : new String[] {"commission_statements", "deals"}) {
                execute("delete from " + table + " where salesperson_id = '" + id + "'");
            }
            execute("delete from salespeople where id = '" + id + "'");
        }
    }

    @Test
    void explainsRejectedEntries() throws Exception {
        HttpResponse<String> person = post("/api/salespeople",
                "{\"name\": \"Ben\", \"planCode\": \"FLAT\", \"monthlyQuota\": 0}");
        HttpResponse<String> deal = post("/api/deals", "{\"salespersonId\": \"nobody\","
                + " \"product\": \"CRM\", \"amount\": 1, \"closeDate\": \"2026-12-31\","
                + " \"newLogo\": false}");

        assertEquals(400, person.statusCode());
        assertTrue(person.body().contains("Monthly quota must be more than zero"));
        assertEquals(400, deal.statusCode());
        assertTrue(deal.body().contains("No salesperson with id nobody"));
    }

    /** Each bad request must explain itself and save nothing. */
    @ParameterizedTest(name = "{1}")
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "{\"month\": \"2026-12\"} | salespersonId is required",
            "{\"salespersonId\": \"sp-amina\"} | month is required, for example 2026-12",
            "{\"salespersonId\": \"nobody\", \"month\": \"2026-12\"} | No salesperson with id nobody",
            "{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\", \"planCode\": \"GOLD\"}"
                    + " | Unknown commission plan code: GOLD",
            "{\"salespersonId\": \"sp-amina\", \"month\": \"2026-12\", \"bonuses\": [\"GOLD\"]}"
                    + " | Unknown bonus code: GOLD",
            "{\"salespersonId\": \"sp-amina\", \"month\": \"December\"} | Failed to read request",
            "not json | Failed to read request"
    })
    void rejectsBadRequests(String body, String detail) throws Exception {
        int before = savedStatements();

        HttpResponse<String> response = post(body);

        assertEquals(400, response.statusCode());
        JSONAssert.assertEquals(
                "{\"status\": 400, \"detail\": \"" + detail + "\"}", response.body(), false);
        assertEquals(before, savedStatements());
    }

    /** The database error can contain the connection URL, so it must stay hidden. */
    @Test
    void reportsADatabaseFailureWithoutDetails() throws Exception {
        databaseDown = true;

        HttpResponse<String> response = get("/api/salespeople");

        assertEquals(503, response.statusCode());
        assertTrue(response.body().contains("Could not load salespeople"));
        assertFalse(response.body().contains("secret-url"));
    }

    /** Sends a GET request. */
    private HttpResponse<String> get(String path) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).build());
    }

    /** Sends a JSON body to the statements endpoint. */
    private HttpResponse<String> post(String json) throws Exception {
        return post("/api/statements", json);
    }

    /** Sends a JSON body to any endpoint. */
    private HttpResponse<String> post(String path, String json) throws Exception {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build());
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    /** Checks the status and that the body matches the JSON with no extra fields. */
    private static void assertJson(int status, String expected, HttpResponse<String> response)
            throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        JSONAssert.assertEquals(expected, response.body(), true);
    }

    /** Runs one SQL statement against the temporary database. */
    private static void execute(String sql) throws SQLException {
        try (Connection connection = postgres.getPostgresDatabase().getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** Counts the rows saved so far. */
    private static int savedStatements() throws SQLException {
        try (Connection connection = postgres.getPostgresDatabase().getConnection();
             Statement query = connection.createStatement();
             ResultSet row = query.executeQuery("select count(*) from commission_statements")) {
            row.next();
            return row.getInt(1);
        }
    }
}
