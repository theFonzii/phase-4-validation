package com.example.dms_project_phase_3_real;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.sql.SQLException;
import java.util.List;

/**
 * JavaFX controller for the main UI.
 *
 * Responsibilities:
 *  - Let the user choose an SQLite database file.
 *  - Connect to that database and display all items in a table.
 *  - Provide CRUD actions (create, update, delete) using SqliteItemRepository.
 *  - Provide the custom feature: backpack value & weight for selected items.
 */
public class AppController {

    // --- Database / status controls ---

    @FXML
    private TextField dbPathField;

    @FXML
    private Button browseDbButton;

    @FXML
    private Button connectDbButton;

    @FXML
    private Label statusLabel;

    // --- Table & item editor controls ---

    @FXML
    private TableView<RunescapeItem> itemTable;

    @FXML
    private TableColumn<RunescapeItem, Number> idColumn;
    @FXML
    private TableColumn<RunescapeItem, String> nameColumn;
    @FXML
    private TableColumn<RunescapeItem, String> typeColumn;
    @FXML
    private TableColumn<RunescapeItem, Number> levelColumn;
    @FXML
    private TableColumn<RunescapeItem, Number> weightColumn;
    @FXML
    private TableColumn<RunescapeItem, Number> priceColumn;

    @FXML
    private TextField idField;
    @FXML
    private TextField nameField;
    @FXML
    private ComboBox<ItemType> typeComboBox;
    @FXML
    private TextField levelField;
    @FXML
    private TextField weightField;
    @FXML
    private TextField priceField;

    @FXML
    private Button addButton;
    @FXML
    private Button updateButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button clearButton;

    // --- Custom feature controls (backpack summary) ---

    @FXML
    private Button backpackSummaryButton;

    @FXML
    private Label backpackWeightLabel;

    @FXML
    private Label backpackValueLabel;

    // --- Internal state ---

    private final ObservableList<RunescapeItem> items =
            FXCollections.observableArrayList();

    private SqliteItemRepository repository;
    private final BackpackService backpackService = new BackpackService();

    /**
     * Called by JavaFX after FXML is loaded.
     * Wires up table columns and combo box.
     */
    @FXML
    private void initialize() {
        // Table column bindings
        idColumn.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getId()));
        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getName()));
        typeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getType().name()));
        levelColumn.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getRequiredLevel()));
        weightColumn.setCellValueFactory(data ->
                new SimpleDoubleProperty(data.getValue().getWeightKg()));
        priceColumn.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getGePrice()));

        itemTable.setItems(items);

        // Populate combo box with enum values
        typeComboBox.getItems().setAll(ItemType.values());
        typeComboBox.setValue(ItemType.OTHER);

        // When user selects a row, show it in the editor
        itemTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSel, newSel) -> showItemInEditor(newSel)
        );

        setStatus("Select a SQLite database and click Connect.");
    }

    // --- Database connection ---

    @FXML
    private void onBrowseDbClicked() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose SQLite Database");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("SQLite Database (*.db, *.sqlite)", "*.db", "*.sqlite")
        );
        File file = chooser.showOpenDialog(dbPathField.getScene().getWindow());
        if (file != null) {
            dbPathField.setText(file.getAbsolutePath());
        }
    }

    @FXML
    private void onConnectDbClicked() {
        String path = dbPathField.getText().trim();
        if (path.isEmpty()) {
            showError("Database path is required.",
                    "Please choose or type the path to an SQLite .db file.");
            return;
        }

        try {
            repository = new SqliteItemRepository(path);
            loadItemsFromDatabase();
            setStatus("Connected to database: " + path);
        } catch (SQLException e) {
            showError("Database error while connecting.", e.getMessage());
        }
    }

    private void loadItemsFromDatabase() {
        if (repository == null) {
            return;
        }

        try {
            List<RunescapeItem> all = repository.findAll();
            items.setAll(all);
        } catch (SQLException e) {
            showError("Database error while loading items.", e.getMessage());
        }
    }

    // --- CRUD actions ---

    @FXML
    private void onAddClicked() {
        if (!ensureConnected()) return;

        try {
            RunescapeItem item = readItemFromEditor();
            repository.insert(item);
            items.add(item);
            itemTable.getSelectionModel().select(item);
            setStatus("Item " + item.getId() + " inserted.");
        } catch (ValidationException ve) {
            showError("Invalid input", ve.getMessage());
        } catch (SQLException se) {
            showError("Database error while inserting.", se.getMessage());
        }
    }

    @FXML
    private void onUpdateClicked() {
        if (!ensureConnected()) return;

        RunescapeItem selected = itemTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No item selected.",
                    "Select an item in the table before updating.");
            return;
        }

        try {
            RunescapeItem edited = readItemFromEditor();
            repository.update(edited);

            // reflect in observable list
            int idx = items.indexOf(selected);
            items.set(idx, edited);
            itemTable.getSelectionModel().select(edited);

            setStatus("Item " + edited.getId() + " updated.");
        } catch (ValidationException ve) {
            showError("Invalid input", ve.getMessage());
        } catch (SQLException se) {
            showError("Database error while updating.", se.getMessage());
        }
    }

    @FXML
    private void onDeleteClicked() {
        if (!ensureConnected()) return;

        RunescapeItem selected = itemTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No item selected.",
                    "Select an item in the table before deleting.");
            return;
        }

        try {
            repository.deleteById(selected.getId());
            items.remove(selected);
            clearEditor();
            setStatus("Item " + selected.getId() + " deleted.");
        } catch (SQLException se) {
            showError("Database error while deleting.", se.getMessage());
        }
    }

    @FXML
    private void onClearClicked() {
        clearEditor();
        itemTable.getSelectionModel().clearSelection();
        setStatus("Editor cleared.");
    }

    // --- Custom feature: backpack value & weight ---

    @FXML
    private void onBackpackSummaryClicked() {
        var selectedItems = itemTable.getSelectionModel().getSelectedItems();

        if (selectedItems == null || selectedItems.isEmpty()) {
            showError("No items selected.",
                    "Hold Ctrl (Cmd on Mac) to select multiple items in the table.");
            return;
        }

        double totalWeight = backpackService.calculateTotalWeight(selectedItems);
        int totalValue = backpackService.calculateTotalValue(selectedItems);

        backpackWeightLabel.setText(String.format("Total Weight: %.2f kg", totalWeight));
        backpackValueLabel.setText("Total GE Value: " + totalValue + " gp");

        setStatus("Backpack summary updated for " + selectedItems.size() + " items.");
    }

    // --- Helper methods ---

    private boolean ensureConnected() {
        if (repository == null) {
            showError("Not connected to a database.",
                    "Choose a database file and click Connect first.");
            return false;
        }
        return true;
    }

    private void showItemInEditor(RunescapeItem item) {
        if (item == null) {
            clearEditor();
            return;
        }

        idField.setText(String.valueOf(item.getId()));
        nameField.setText(item.getName());
        typeComboBox.setValue(item.getType());
        levelField.setText(String.valueOf(item.getRequiredLevel()));
        weightField.setText(String.valueOf(item.getWeightKg()));
        priceField.setText(String.valueOf(item.getGePrice()));
    }

    private void clearEditor() {
        idField.clear();
        nameField.clear();
        typeComboBox.setValue(ItemType.OTHER);
        levelField.clear();
        weightField.clear();
        priceField.clear();
    }

    /**
     * Reads and validates the user input from text fields.
     * Throws ValidationException with a helpful message if invalid.
     */
    private RunescapeItem readItemFromEditor() throws ValidationException {
        try {
            int id = Integer.parseInt(idField.getText().trim());
            if (id <= 0) {
                throw new NumberFormatException("ID must be positive.");
            }

            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                throw new ValidationException("Name cannot be blank.");
            }

            ItemType type = typeComboBox.getValue();
            if (type == null) {
                type = ItemType.OTHER;
            }

            int requiredLevel = Integer.parseInt(levelField.getText().trim());
            if (requiredLevel < 0) {
                throw new NumberFormatException("Required level must be >= 0.");
            }

            double weight = Double.parseDouble(weightField.getText().trim());
            if (weight < 0) {
                throw new NumberFormatException("Weight must be >= 0.");
            }

            int gePrice = Integer.parseInt(priceField.getText().trim());
            if (gePrice < 0) {
                throw new NumberFormatException("GE price must be >= 0.");
            }

            return new RunescapeItem(id, name, type, requiredLevel, weight, gePrice);

        } catch (NumberFormatException nfe) {
            throw new ValidationException("Invalid numeric value: " + nfe.getMessage());
        }
    }

    private void showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
        setStatus(header);
    }

    private void setStatus(String text) {
        if (statusLabel != null) {
            statusLabel.setText(text);
        }
    }
}
