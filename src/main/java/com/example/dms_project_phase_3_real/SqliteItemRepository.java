package com.example.dms_project_phase_3_real;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for Runescape items using SQLite.
 *
 * Responsibilities:
 *  - Manage the JDBC URL from a user-supplied database file path.
 *  - Create the items table if it does not already exist.
 *  - Provide CRUD methods used by the GUI controller.
 *
 * NOTE: We open and close a new Connection per operation.
 *
 */
public class SqliteItemRepository {

    private final String jdbcUrl;

    /**
     * @param databaseFilePath path to an existing or new SQLite file
     *                         (e.g. C:\temp\runescape_items.db)
     */
    public SqliteItemRepository(String databaseFilePath) throws SQLException {
        if (databaseFilePath == null || databaseFilePath.isBlank()) {
            throw new SQLException("Database file path cannot be blank.");
        }
        this.jdbcUrl = "jdbc:sqlite:" + databaseFilePath.trim();

        // Make sure table exists
        ensureTable();
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    /**
     * Creates the items table if it does not already exist.
     * Column names and types are hardcoded, which the assignment allows.
     */
    private void ensureTable() throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS runescape_items (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                required_level INTEGER NOT NULL,
                weight_kg REAL NOT NULL,
                ge_price INTEGER NOT NULL
            );
            """;

        try (Connection conn = openConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    /**
     * Reads all items from the database.
     */
    public List<RunescapeItem> findAll() throws SQLException {
        String sql = """
            SELECT id, name, type, required_level, weight_kg, ge_price
            FROM runescape_items
            ORDER BY id;
            """;

        List<RunescapeItem> items = new ArrayList<>();

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                RunescapeItem item = new RunescapeItem(
                        rs.getInt("id"),
                        rs.getString("name"),
                        ItemType.fromDatabase(rs.getString("type")),
                        rs.getInt("required_level"),
                        rs.getDouble("weight_kg"),
                        rs.getInt("ge_price")
                );
                items.add(item);
            }
        }

        return items;
    }

    /**
     * Inserts a new item. Fails if ID already exists.
     */
    public void insert(RunescapeItem item) throws SQLException {
        String sql = """
            INSERT INTO runescape_items
            (id, name, type, required_level, weight_kg, ge_price)
            VALUES (?, ?, ?, ?, ?, ?);
            """;

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, item.getId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getType().name());
            ps.setInt(4, item.getRequiredLevel());
            ps.setDouble(5, item.getWeightKg());
            ps.setInt(6, item.getGePrice());

            ps.executeUpdate();
        }
    }

    /**
     * Updates an existing row, matched by ID.
     */
    public void update(RunescapeItem item) throws SQLException {
        String sql = """
            UPDATE runescape_items
            SET name = ?, type = ?, required_level = ?, weight_kg = ?, ge_price = ?
            WHERE id = ?;
            """;

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getName());
            ps.setString(2, item.getType().name());
            ps.setInt(3, item.getRequiredLevel());
            ps.setDouble(4, item.getWeightKg());
            ps.setInt(5, item.getGePrice());
            ps.setInt(6, item.getId());

            ps.executeUpdate();
        }
    }

    /**
     * Deletes an item by ID. No error if the ID does not exist.
     */
    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM runescape_items WHERE id = ?;";

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
