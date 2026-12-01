package com.group4.laundry.ui;

import com.group4.laundry.config.DatabaseConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
/**
 * Shared Orders and Billing design for HEDHREIN and SHANAIAH.
 * A service and its optional add-ons are prepared together before adding an order item.
 * Event handlers are placeholders for the later implementation stage.
 */
public class OrderForm extends javax.swing.JFrame {
    
    public OrderForm() {
    initComponents();
    setLocationRelativeTo(null);
    
    loadCustomers();
    loadShopPolicies();
    loadServices();
    loadAddOns();
    loadOrders();

}

private void loadCustomers() {
    cmbCustomer.removeAllItems();
    cmbCustomer.addItem("Select Customer");

    String sql = "SELECT customer_id, customer_name "
               + "FROM customers ORDER BY customer_name";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            int id = rs.getInt("customer_id");
            String name = rs.getString("customer_name");

            cmbCustomer.addItem(id + " - " + name);
        }

        cmbCustomer.setSelectedIndex(0);

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to load customers: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void loadShopPolicies() {
    cmbShopPolicy.removeAllItems();
    cmbShopPolicy.addItem("Select Policy");

    String sql = "SELECT policy_id, policy_name "
               + "FROM shop_policies "
               + "WHERE policy_name IS NOT NULL "
               + "AND TRIM(policy_name) <> '' "
               + "ORDER BY policy_name";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            int id = rs.getInt("policy_id");
            String name = rs.getString("policy_name");

            cmbShopPolicy.addItem(id + " - " + name);
        }

        cmbShopPolicy.setSelectedIndex(0);

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to load shop policies: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void loadServices() {
    cmbService.removeAllItems();
    cmbService.addItem("Select Service");

    String sql = "SELECT service_id, service_name "
               + "FROM services "
               + "WHERE service_name IS NOT NULL "
               + "AND TRIM(service_name) <> '' "
               + "ORDER BY service_name";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            int id = rs.getInt("service_id");
            String name = rs.getString("service_name");

            cmbService.addItem(id + " - " + name);
        }

        cmbService.setSelectedIndex(0);

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to load services: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void loadAddOns() {
    cmbAddOn.removeAllItems();
    cmbAddOn.addItem("Select Add-on");

    String sql = "SELECT add_on_id, add_on_name "
               + "FROM add_ons "
               + "WHERE is_active = 1 "
               + "AND add_on_name IS NOT NULL "
               + "AND TRIM(add_on_name) <> '' "
               + "ORDER BY add_on_name";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            int id = rs.getInt("add_on_id");
            String name = rs.getString("add_on_name");

            cmbAddOn.addItem(id + " - " + name);
        }

        cmbAddOn.setSelectedIndex(0);

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to load add-ons: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void addServiceItem() {

    String selectedService =
        (String) cmbService.getSelectedItem();

    if (selectedService == null ||
        cmbService.getSelectedIndex() <= 0) {

        JOptionPane.showMessageDialog(
            this, "Please select a laundry service.");
        return;
    }

    BigDecimal weight;

    try {
        weight = new BigDecimal(txtWeight.getText().trim());

        if (weight.compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(
                this, "Weight must be greater than zero.");
            return;
        }

    } catch (NumberFormatException e) {
        JOptionPane.showMessageDialog(
            this, "Please enter a valid weight.");
        return;
    }

    if (tblSelectedAddOns.getRowCount() > 0) {
        JOptionPane.showMessageDialog(
            this,
            "Add-on calculations are not implemented yet.");
        return;
    }

    int serviceId;

    try {
        serviceId = Integer.parseInt(
            selectedService.split(" - ", 2)[0]
        );

    } catch (NumberFormatException e) {
        JOptionPane.showMessageDialog(
            this, "Invalid service selection.");
        return;
    }

    String sql =
        "SELECT service_name, price_per_kg, max_kg_per_load "
      + "FROM services WHERE service_id = ?";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setInt(1, serviceId);

        try (ResultSet rs = stmt.executeQuery()) {

            if (!rs.next()) {
                JOptionPane.showMessageDialog(
                    this, "Service not found.");
                return;
            }

            String serviceName =
                rs.getString("service_name");

            BigDecimal price =
                rs.getBigDecimal("price_per_kg");

            BigDecimal maxWeight =
                rs.getBigDecimal("max_kg_per_load");

            if (price == null ||
                price.compareTo(BigDecimal.ZERO) < 0) {
                JOptionPane.showMessageDialog(
                    this, "Invalid service price.");
                return;
            }

            if (maxWeight != null &&
                weight.compareTo(maxWeight) > 0) {
                JOptionPane.showMessageDialog(
                    this,
                    "Maximum weight per load is "
                    + maxWeight + " kg.");
                return;
            }

            BigDecimal amount = weight.multiply(price)
                .setScale(2, RoundingMode.HALF_UP);

            DefaultTableModel model =
                (DefaultTableModel) tblOrderItems.getModel();

            model.addRow(new Object[] {
                model.getRowCount() + 1,
                serviceName,
                weight.stripTrailingZeros().toPlainString(),
                "None",
                amount.toPlainString()
            });

            JOptionPane.showMessageDialog(
                this, "Service added to order!");
        }

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Database error: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void saveOrder() {

    // Check customer selection
    if (cmbCustomer.getSelectedIndex() <= 0) {
        JOptionPane.showMessageDialog(
            this, "Please select a customer.");
        return;
    }

    // Check shop policy selection
    if (cmbShopPolicy.getSelectedIndex() <= 0) {
        JOptionPane.showMessageDialog(
            this, "Please select a shop policy.");
        return;
    }

    DefaultTableModel model =
            (DefaultTableModel) tblOrderItems.getModel();

    // Check if the order contains items
    if (model.getRowCount() == 0) {
        JOptionPane.showMessageDialog(
            this, "Please add at least one order item.");
        return;
    }

    // Add-on saving will be integrated later
    if (tblSelectedAddOns.getRowCount() > 0) {
        JOptionPane.showMessageDialog(
            this,
            "Saving orders with add-ons is not supported yet.");
        return;
    }

    int customerId;
    int policyId;

    try {
        String customer =
                (String) cmbCustomer.getSelectedItem();

        String policy =
                (String) cmbShopPolicy.getSelectedItem();

        customerId = Integer.parseInt(
                customer.split(" - ", 2)[0]);

        policyId = Integer.parseInt(
                policy.split(" - ", 2)[0]);

    } catch (RuntimeException e) {
        JOptionPane.showMessageDialog(
            this, "Invalid customer or policy selection.");
        return;
    }

    // Insert into orders table
    String orderSql =
            "INSERT INTO orders "
            + "(customer_id, policy_id, order_date, status, "
            + "free_days_of_ready, fee_per_day_if_ready) "
            + "SELECT ?, ?, NOW(), 'PENDING', "
            + "free_storage_days, storage_fee_per_day "
            + "FROM shop_policies WHERE policy_id = ?";

    // Get service information
    String serviceSql =
            "SELECT service_id, price_per_kg, max_kg_per_load "
            + "FROM services WHERE service_name = ?";

    // Insert into order_details table
    String detailSql =
            "INSERT INTO order_details "
            + "(order_id, service_id, weight_kg, "
            + "unit_price, load_capacity_kg) "
            + "VALUES (?, ?, ?, ?, ?)";

    try (Connection conn = DatabaseConnection.open()) {

        // Start transaction
        conn.setAutoCommit(false);

        try {
            int orderId;

            // Save order information
            try (PreparedStatement stmt =
                    conn.prepareStatement(
                            orderSql,
                            Statement.RETURN_GENERATED_KEYS)) {

                stmt.setInt(1, customerId);
                stmt.setInt(2, policyId);
                stmt.setInt(3, policyId);

                if (stmt.executeUpdate() != 1) {
                    throw new SQLException(
                            "Unable to create order. Policy not found.");
                }

                try (ResultSet keys = stmt.getGeneratedKeys()) {

                    if (!keys.next()) {
                        throw new SQLException(
                                "Unable to generate an Order ID.");
                    }

                    orderId = keys.getInt(1);
                }
            }

            // Save all order items
            try (PreparedStatement serviceStmt =
                    conn.prepareStatement(serviceSql);
                 PreparedStatement detailStmt =
                    conn.prepareStatement(detailSql)) {

                for (int i = 0; i < model.getRowCount(); i++) {

                    String addOns = String.valueOf(
                            model.getValueAt(i, 3)).trim();

                    // Reject add-ons until integration is ready
                    if (!addOns.equalsIgnoreCase("None")) {
                        throw new SQLException(
                                "Order item " + (i + 1)
                                + " contains add-ons. "
                                + "Add-on saving is not ready yet.");
                    }

                    String serviceName = String.valueOf(
                            model.getValueAt(i, 1));

                    BigDecimal weight = new BigDecimal(
                            String.valueOf(model.getValueAt(i, 2)))
                            .setScale(3, RoundingMode.UNNECESSARY);

                    if (weight.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new SQLException(
                                "Invalid weight in item " + (i + 1));
                    }

                    serviceStmt.setString(1, serviceName);

                    try (ResultSet rs =
                            serviceStmt.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "Service not found: " + serviceName);
                        }

                        int serviceId =
                                rs.getInt("service_id");

                        BigDecimal price =
                                rs.getBigDecimal("price_per_kg");

                        BigDecimal capacity =
                                rs.getBigDecimal("max_kg_per_load");

                        if (rs.next()) {
                            throw new SQLException(
                                    "Duplicate service name: "
                                    + serviceName);
                        }

                        if (price == null ||
                                price.compareTo(BigDecimal.ZERO) < 0) {
                            throw new SQLException(
                                    "Invalid price for " + serviceName);
                        }

                        if (capacity != null &&
                                weight.compareTo(capacity) > 0) {
                            throw new SQLException(
                                    "Weight exceeds maximum capacity for "
                                    + serviceName);
                        }

                        // Check that the displayed price is correct
                        BigDecimal expectedAmount =
                                weight.multiply(price)
                                .setScale(2, RoundingMode.HALF_UP);

                        BigDecimal displayedAmount =
                                new BigDecimal(String.valueOf(
                                        model.getValueAt(i, 4)));

                        if (expectedAmount.compareTo(displayedAmount) != 0) {
                            throw new SQLException(
                                    "Price changed for " + serviceName
                                    + ". Remove and add the item again.");
                        }

                        // Store order detail
                        detailStmt.setInt(1, orderId);
                        detailStmt.setInt(2, serviceId);
                        detailStmt.setBigDecimal(3, weight);
                        detailStmt.setBigDecimal(4, price);

                        if (capacity == null) {
                            detailStmt.setNull(
                                    5, java.sql.Types.DECIMAL);
                        } else {
                            detailStmt.setBigDecimal(5, capacity);
                        }

                        detailStmt.executeUpdate();
                    }
                }
            }

            // Save all changes permanently
            conn.commit();
            model.setRowCount(0);
            loadOrders();

            JOptionPane.showMessageDialog(
                    this,
                    "Order #" + orderId + " saved successfully!");

        } catch (Exception e) {

            // Cancel the transaction if an error occurs
            try {
                conn.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save order: " + e.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE);
        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                "Database connection error: " + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}



private void loadOrders() {
    loadOrders("");
}

private void loadOrders(String keyword) {

    DefaultTableModel model =
            (DefaultTableModel) tblOrders.getModel();

    model.setRowCount(0);

    String sql =
        "SELECT o.order_id, c.customer_name, "
      + "p.policy_name, o.order_date, o.status, "
      + "COALESCE((SELECT SUM(d.weight_kg * d.unit_price) "
      + "FROM order_details d "
      + "WHERE d.order_id = o.order_id), 0) "
      + "+ COALESCE((SELECT SUM(a.quantity * a.unit_price) "
      + "FROM order_details d "
      + "JOIN order_detail_add_ons a "
      + "ON a.detail_id = d.detail_id "
      + "WHERE d.order_id = o.order_id), 0) "
      + "AS total_amount "
      + "FROM orders o "
      + "JOIN customers c ON o.customer_id = c.customer_id "
      + "JOIN shop_policies p ON o.policy_id = p.policy_id "
      + "WHERE CAST(o.order_id AS CHAR) LIKE ? "
      + "OR c.customer_name LIKE ? "
      + "OR p.policy_name LIKE ? "
      + "OR COALESCE(o.status, '') LIKE ? "
      + "ORDER BY o.order_id DESC";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        String search = "%" + keyword.trim() + "%";

        for (int i = 1; i <= 4; i++) {
            stmt.setString(i, search);
        }

        try (ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                BigDecimal total =
                    rs.getBigDecimal("total_amount");

                java.sql.Timestamp date =
                    rs.getTimestamp("order_date");

                model.addRow(new Object[] {
                    rs.getInt("order_id"),
                    rs.getString("customer_name"),
                    rs.getString("policy_name"),
                    total.setScale(
                        2, RoundingMode.HALF_UP
                    ).toPlainString(),
                    date == null ? "" : date.toString(),
                    rs.getString("status")
                });
            }
        }

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to load orders: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private int getSelectedOrderId() {

    int selectedRow = tblOrders.getSelectedRow();

    if (selectedRow == -1) {
        JOptionPane.showMessageDialog(
            this,
            "Please select an order from Order Records."
        );
        return -1;
    }

    int modelRow =
        tblOrders.convertRowIndexToModel(selectedRow);

    return Integer.parseInt(
        String.valueOf(
            tblOrders.getModel().getValueAt(modelRow, 0)
        )
    );
}


private void cancelSavedOrder() {

    int orderId = getSelectedOrderId();

    if (orderId == -1) {
        return;
    }

    int confirm = JOptionPane.showConfirmDialog(
        this,
        "Cancel Order #" + orderId + "?",
        "Confirm Cancellation",
        JOptionPane.YES_NO_OPTION
    );

    if (confirm != JOptionPane.YES_OPTION) {
        return;
    }

    String sql =
        "UPDATE orders SET status = 'CANCELLED' "
      + "WHERE order_id = ? AND status = 'PENDING'";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setInt(1, orderId);

        int updated = stmt.executeUpdate();

        if (updated == 1) {
            JOptionPane.showMessageDialog(
                this,
                "Order #" + orderId + " cancelled."
            );
        } else {
            JOptionPane.showMessageDialog(
                this,
                "Only PENDING orders can be cancelled."
            );
        }

        loadOrders(txtSearchOrders.getText().trim());

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to cancel order: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


private void editSavedOrder() {

    int orderId = getSelectedOrderId();

    if (orderId == -1) {
        return;
    }

    if (cmbCustomer.getSelectedIndex() <= 0 ||
        cmbShopPolicy.getSelectedIndex() <= 0) {

        JOptionPane.showMessageDialog(
            this,
            "Select the new customer and shop policy first."
        );
        return;
    }

    int customerId;
    int policyId;

    try {
        String customer =
            (String) cmbCustomer.getSelectedItem();

        String policy =
            (String) cmbShopPolicy.getSelectedItem();

        customerId = Integer.parseInt(
            customer.split(" - ", 2)[0]
        );

        policyId = Integer.parseInt(
            policy.split(" - ", 2)[0]
        );

    } catch (RuntimeException e) {
        JOptionPane.showMessageDialog(
            this, "Invalid customer or policy."
        );
        return;
    }

    int confirm = JOptionPane.showConfirmDialog(
        this,
        "Update the customer and policy for Order #"
        + orderId + "?\nService items will not change.",
        "Confirm Edit",
        JOptionPane.YES_NO_OPTION
    );

    if (confirm != JOptionPane.YES_OPTION) {
        return;
    }

    String sql =
        "UPDATE orders o "
      + "JOIN shop_policies p ON p.policy_id = ? "
      + "SET o.customer_id = ?, o.policy_id = ?, "
      + "o.free_days_of_ready = p.free_storage_days, "
      + "o.fee_per_day_if_ready = p.storage_fee_per_day "
      + "WHERE o.order_id = ? "
      + "AND o.status = 'PENDING'";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setInt(1, policyId);
        stmt.setInt(2, customerId);
        stmt.setInt(3, policyId);
        stmt.setInt(4, orderId);

        int updated = stmt.executeUpdate();

        if (updated == 1) {
            JOptionPane.showMessageDialog(
                this, "Order information updated!"
            );
        } else {
            JOptionPane.showMessageDialog(
                this,
                "Order could not be updated. "
                + "Only PENDING orders can be edited."
            );
        }

        loadOrders(txtSearchOrders.getText().trim());

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(
            this,
            "Unable to edit order: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblCustomer = new javax.swing.JLabel();
        cmbCustomer = new javax.swing.JComboBox<>();
        lblShopPolicy = new javax.swing.JLabel();
        cmbShopPolicy = new javax.swing.JComboBox<>();
        pnlOrderInformation = new javax.swing.JPanel();
        lblService = new javax.swing.JLabel();
        cmbService = new javax.swing.JComboBox<>();
        lblWeight = new javax.swing.JLabel();
        txtWeight = new javax.swing.JTextField();
        lblAddOn = new javax.swing.JLabel();
        cmbAddOn = new javax.swing.JComboBox<>();
        lblQuantity = new javax.swing.JLabel();
        spnQuantity = new javax.swing.JSpinner();
        lblUnitPrice = new javax.swing.JLabel();
        txtUnitPrice = new javax.swing.JTextField();
        btnAddAddOn = new javax.swing.JButton();
        btnRemoveAddOn = new javax.swing.JButton();
        tblSelectedAddOns = new javax.swing.JTable();
        scrSelectedAddOns = new javax.swing.JScrollPane();
        lblItemHint = new javax.swing.JLabel();
        btnClearItem = new javax.swing.JButton();
        btnAddToOrder = new javax.swing.JButton();
        pnlServiceEditor = new javax.swing.JPanel();
        tblOrderItems = new javax.swing.JTable();
        scrOrderItems = new javax.swing.JScrollPane();
        btnEditItem = new javax.swing.JButton();
        btnRemoveItem = new javax.swing.JButton();
        btnClearOrderItems = new javax.swing.JButton();
        pnlOrderItems = new javax.swing.JPanel();
        lblServiceSubtotal = new javax.swing.JLabel();
        txtServiceSubtotal = new javax.swing.JTextField();
        lblAddOnSubtotal = new javax.swing.JLabel();
        txtAddOnSubtotal = new javax.swing.JTextField();
        lblStorageFee = new javax.swing.JLabel();
        txtStorageFee = new javax.swing.JTextField();
        lblTotalAmount = new javax.swing.JLabel();
        txtTotalAmount = new javax.swing.JTextField();
        pnlBillingSummary = new javax.swing.JPanel();
        lblSearchOrders = new javax.swing.JLabel();
        txtSearchOrders = new javax.swing.JTextField();
        btnSearchOrders = new javax.swing.JButton();
        tblOrders = new javax.swing.JTable();
        scrOrders = new javax.swing.JScrollPane();
        pnlOrderRecords = new javax.swing.JPanel();
        btnSaveOrder = new javax.swing.JButton();
        btnEditOrder = new javax.swing.JButton();
        btnCancelOrder = new javax.swing.JButton();
        btnRefreshOrders = new javax.swing.JButton();
        pnlOrderActions = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Orders & Billing | Group 4");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblTitle.setHorizontalAlignment(0);
        lblTitle.setText("ORDERS & BILLING");

        lblCustomer.setText("Customer:");

        cmbCustomer.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select Customer" }));

        lblShopPolicy.setText("Shop Policy:");

        cmbShopPolicy.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select Policy" }));

        pnlOrderInformation.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Order Information", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));

        javax.swing.GroupLayout pnlOrderInformationLayout = new javax.swing.GroupLayout(pnlOrderInformation);
        pnlOrderInformation.setLayout(pnlOrderInformationLayout);
        pnlOrderInformationLayout.setHorizontalGroup(
            pnlOrderInformationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderInformationLayout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addComponent(cmbCustomer, 0, 320, Short.MAX_VALUE)
                    .addGap(28, 28, 28)
                    .addComponent(lblShopPolicy, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addComponent(cmbShopPolicy, 0, 320, Short.MAX_VALUE)
                    .addGap(12, 12, 12))
        );
        pnlOrderInformationLayout.setVerticalGroup(
            pnlOrderInformationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderInformationLayout.createSequentialGroup()
                    .addGap(6, 6, 6)
                    .addGroup(pnlOrderInformationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(cmbCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblShopPolicy, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(cmbShopPolicy, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8))
        );

        lblService.setText("Laundry Service:");

        cmbService.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select Service" }));

        lblWeight.setText("Weight (kg):");

        txtWeight.setToolTipText("Enter the weight for this service, for example 3.5.");

        lblAddOn.setText("Add-on (optional):");

        cmbAddOn.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select Add-on" }));

        lblQuantity.setText("Quantity:");

        spnQuantity.setModel(new javax.swing.SpinnerNumberModel(1, 1, null, 1));

        lblUnitPrice.setText("Unit Price:");

        txtUnitPrice.setEditable(false);
        txtUnitPrice.setHorizontalAlignment(4);
        txtUnitPrice.setText("0.00");

        btnAddAddOn.setText("Add Add-on");
        btnAddAddOn.addActionListener(this::btnAddAddOnActionPerformed);

        btnRemoveAddOn.setText("Remove Add-on");
        btnRemoveAddOn.addActionListener(this::btnRemoveAddOnActionPerformed);

        tblSelectedAddOns.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {},
            new String [] { "Add-on", "Quantity", "Unit Price", "Amount" }
        ) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        });

        scrSelectedAddOns.setViewportView(tblSelectedAddOns);

        lblItemHint.setText("Add-ons apply to the service above. Leave the list empty if none are needed.");

        btnClearItem.setText("Clear Item");
        btnClearItem.addActionListener(this::btnClearItemActionPerformed);

        btnAddToOrder.setText("Add to Order");
        btnAddToOrder.addActionListener(this::btnAddToOrderActionPerformed);

        pnlServiceEditor.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Service & Optional Add-ons", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));

        javax.swing.GroupLayout pnlServiceEditorLayout = new javax.swing.GroupLayout(pnlServiceEditor);
        pnlServiceEditor.setLayout(pnlServiceEditorLayout);
        pnlServiceEditorLayout.setHorizontalGroup(
            pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlServiceEditorLayout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addGroup(pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(pnlServiceEditorLayout.createSequentialGroup()
                            .addComponent(lblService, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(cmbService, 0, 420, Short.MAX_VALUE)
                            .addGap(24, 24, 24)
                            .addComponent(lblWeight, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(txtWeight, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(pnlServiceEditorLayout.createSequentialGroup()
                            .addComponent(lblAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(cmbAddOn, 0, 250, Short.MAX_VALUE)
                            .addGap(16, 16, 16)
                            .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(6, 6, 6)
                            .addComponent(spnQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 65, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(16, 16, 16)
                            .addComponent(lblUnitPrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(6, 6, 6)
                            .addComponent(txtUnitPrice, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(16, 16, 16)
                            .addComponent(btnAddAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(6, 6, 6)
                            .addComponent(btnRemoveAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(scrSelectedAddOns, 0, 980, Short.MAX_VALUE)
                        .addGroup(pnlServiceEditorLayout.createSequentialGroup()
                            .addComponent(lblItemHint, 0, 560, Short.MAX_VALUE)
                            .addGap(12, 12, 12)
                            .addComponent(btnClearItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(btnAddToOrder, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGap(12, 12, 12))
        );
        pnlServiceEditorLayout.setVerticalGroup(
            pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlServiceEditorLayout.createSequentialGroup()
                    .addGap(6, 6, 6)
                    .addGroup(pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblService, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(cmbService, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblWeight, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtWeight, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8)
                    .addGroup(pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(cmbAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(spnQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblUnitPrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtUnitPrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnAddAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnRemoveAddOn, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(6, 6, 6)
                    .addComponent(scrSelectedAddOns, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addGroup(pnlServiceEditorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblItemHint, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnClearItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnAddToOrder, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8))
        );

        tblOrderItems.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {},
            new String [] { "#", "Service", "Weight (kg)", "Add-ons", "Line Total" }
        ) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        });

        scrOrderItems.setViewportView(tblOrderItems);

        btnEditItem.setText("Edit Item");
        btnEditItem.addActionListener(this::btnEditItemActionPerformed);

        btnRemoveItem.setText("Remove Item");
        btnRemoveItem.addActionListener(this::btnRemoveItemActionPerformed);

        btnClearOrderItems.setText("Clear Items");
        btnClearOrderItems.addActionListener(this::btnClearOrderItemsActionPerformed);

        pnlOrderItems.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Order Items", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));

        javax.swing.GroupLayout pnlOrderItemsLayout = new javax.swing.GroupLayout(pnlOrderItems);
        pnlOrderItems.setLayout(pnlOrderItemsLayout);
        pnlOrderItemsLayout.setHorizontalGroup(
            pnlOrderItemsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderItemsLayout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addGroup(pnlOrderItemsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(scrOrderItems, 0, 690, Short.MAX_VALUE)
                        .addGroup(pnlOrderItemsLayout.createSequentialGroup()
                            .addComponent(btnEditItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(btnRemoveItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(btnClearOrderItems, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(0, 0, Short.MAX_VALUE)))
                    .addGap(12, 12, 12))
        );
        pnlOrderItemsLayout.setVerticalGroup(
            pnlOrderItemsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderItemsLayout.createSequentialGroup()
                    .addGap(4, 4, 4)
                    .addComponent(scrOrderItems, 0, 64, Short.MAX_VALUE)
                    .addGap(6, 6, 6)
                    .addGroup(pnlOrderItemsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(btnEditItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnRemoveItem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnClearOrderItems, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8))
        );

        lblServiceSubtotal.setText("Service Subtotal:");

        txtServiceSubtotal.setEditable(false);
        txtServiceSubtotal.setHorizontalAlignment(4);
        txtServiceSubtotal.setText("0.00");

        lblAddOnSubtotal.setText("Add-on Subtotal:");

        txtAddOnSubtotal.setEditable(false);
        txtAddOnSubtotal.setHorizontalAlignment(4);
        txtAddOnSubtotal.setText("0.00");

        lblStorageFee.setText("Storage Fee:");

        txtStorageFee.setEditable(false);
        txtStorageFee.setHorizontalAlignment(4);
        txtStorageFee.setText("0.00");

        lblTotalAmount.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblTotalAmount.setText("Total Amount:");

        txtTotalAmount.setFont(new java.awt.Font("Segoe UI", 1, 16));
        txtTotalAmount.setEditable(false);
        txtTotalAmount.setHorizontalAlignment(4);
        txtTotalAmount.setText("0.00");

        pnlBillingSummary.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Billing Summary", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));

        javax.swing.GroupLayout pnlBillingSummaryLayout = new javax.swing.GroupLayout(pnlBillingSummary);
        pnlBillingSummary.setLayout(pnlBillingSummaryLayout);
        pnlBillingSummaryLayout.setHorizontalGroup(
            pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlBillingSummaryLayout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblServiceSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblAddOnSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblStorageFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblTotalAmount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(12, 12, 12)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(txtServiceSubtotal, 0, 92, Short.MAX_VALUE)
                        .addComponent(txtAddOnSubtotal, 0, 92, Short.MAX_VALUE)
                        .addComponent(txtStorageFee, 0, 92, Short.MAX_VALUE)
                        .addComponent(txtTotalAmount, 0, 92, Short.MAX_VALUE))
                    .addGap(12, 12, 12))
        );
        pnlBillingSummaryLayout.setVerticalGroup(
            pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlBillingSummaryLayout.createSequentialGroup()
                    .addGap(4, 4, 4)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblServiceSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtServiceSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(6, 6, 6)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblAddOnSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtAddOnSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(6, 6, 6)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblStorageFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtStorageFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(6, 6, 6)
                    .addGroup(pnlBillingSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblTotalAmount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtTotalAmount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8))
        );

        lblSearchOrders.setText("Search:");

        txtSearchOrders.setToolTipText("Search by order ID or customer name.");

        btnSearchOrders.setText("Search");
        btnSearchOrders.addActionListener(this::btnSearchOrdersActionPerformed);

        tblOrders.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {},
            new String [] { "Order ID", "Customer", "Policy", "Total", "Order Date", "Status" }
        ) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        });

        scrOrders.setViewportView(tblOrders);

        pnlOrderRecords.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Order Records", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));

        javax.swing.GroupLayout pnlOrderRecordsLayout = new javax.swing.GroupLayout(pnlOrderRecords);
        pnlOrderRecords.setLayout(pnlOrderRecordsLayout);
        pnlOrderRecordsLayout.setHorizontalGroup(
            pnlOrderRecordsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderRecordsLayout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addGroup(pnlOrderRecordsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(pnlOrderRecordsLayout.createSequentialGroup()
                            .addComponent(lblSearchOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(8, 8, 8)
                            .addComponent(txtSearchOrders, 0, 650, Short.MAX_VALUE)
                            .addGap(8, 8, 8)
                            .addComponent(btnSearchOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(scrOrders, 0, 980, Short.MAX_VALUE))
                    .addGap(12, 12, 12))
        );
        pnlOrderRecordsLayout.setVerticalGroup(
            pnlOrderRecordsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderRecordsLayout.createSequentialGroup()
                    .addGap(4, 4, 4)
                    .addGroup(pnlOrderRecordsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblSearchOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtSearchOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnSearchOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(6, 6, 6)
                    .addComponent(scrOrders, 0, 74, Short.MAX_VALUE)
                    .addGap(8, 8, 8))
        );

        btnSaveOrder.setText("Save Order");
        btnSaveOrder.addActionListener(this::btnSaveOrderActionPerformed);

        btnEditOrder.setText("Edit Order");
        btnEditOrder.addActionListener(this::btnEditOrderActionPerformed);

        btnCancelOrder.setText("Cancel Order");
        btnCancelOrder.addActionListener(this::btnCancelOrderActionPerformed);

        btnRefreshOrders.setText("Refresh");
        btnRefreshOrders.addActionListener(this::btnRefreshOrdersActionPerformed);

        javax.swing.GroupLayout pnlOrderActionsLayout = new javax.swing.GroupLayout(pnlOrderActions);
        pnlOrderActions.setLayout(pnlOrderActionsLayout);
        pnlOrderActionsLayout.setHorizontalGroup(
            pnlOrderActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderActionsLayout.createSequentialGroup()
                    .addGap(0, 0, Short.MAX_VALUE)
                    .addComponent(btnSaveOrder, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(10, 10, 10)
                    .addComponent(btnEditOrder, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(10, 10, 10)
                    .addComponent(btnCancelOrder, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(10, 10, 10)
                    .addComponent(btnRefreshOrders, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
        pnlOrderActionsLayout.setVerticalGroup(
            pnlOrderActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlOrderActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSaveOrder, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEditOrder, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCancelOrder, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRefreshOrders, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(16, 16, 16)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblTitle, 0, 1000, Short.MAX_VALUE)
                        .addComponent(pnlOrderInformation, 0, 1000, Short.MAX_VALUE)
                        .addComponent(pnlServiceEditor, 0, 1000, Short.MAX_VALUE)
                        .addGroup(layout.createSequentialGroup()
                            .addComponent(pnlOrderItems, 0, 710, Short.MAX_VALUE)
                            .addGap(12, 12, 12)
                            .addComponent(pnlBillingSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 278, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addComponent(pnlOrderRecords, 0, 1000, Short.MAX_VALUE)
                        .addComponent(pnlOrderActions, 0, 1000, Short.MAX_VALUE))
                    .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(12, 12, 12)
                    .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addComponent(pnlOrderInformation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addComponent(pnlServiceEditor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(8, 8, 8)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(pnlOrderItems, 0, 138, Short.MAX_VALUE)
                        .addComponent(pnlBillingSummary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8)
                    .addComponent(pnlOrderRecords, 0, 138, Short.MAX_VALUE)
                    .addGap(8, 8, 8)
                    .addComponent(pnlOrderActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(12, 12, 12))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddAddOnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddAddOnActionPerformed
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnAddAddOnActionPerformed

    private void btnRemoveAddOnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveAddOnActionPerformed
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnRemoveAddOnActionPerformed

    private void btnClearItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearItemActionPerformed
                
cmbService.setSelectedIndex(0);
txtWeight.setText("");

cmbAddOn.setSelectedIndex(0);
spnQuantity.setValue(1);
txtUnitPrice.setText("0.00");

DefaultTableModel addOnModel =
        (DefaultTableModel) tblSelectedAddOns.getModel();

addOnModel.setRowCount(0);

    }//GEN-LAST:event_btnClearItemActionPerformed

    private void btnAddToOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddToOrderActionPerformed
       addServiceItem();
    }//GEN-LAST:event_btnAddToOrderActionPerformed

    private void btnEditItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditItemActionPerformed
    int selectedRow = tblOrderItems.getSelectedRow();
    if (selectedRow == -1) {
    JOptionPane.showMessageDialog(
        this, "Please select an order item to edit.");
    return;
}

String selectedService = (String) cmbService.getSelectedItem();

if (selectedService == null || cmbService.getSelectedIndex() <= 0) {
    JOptionPane.showMessageDialog(
        this, "Please select a laundry service.");
    return;
}

BigDecimal weight;

try {
    weight = new BigDecimal(txtWeight.getText().trim());

    if (weight.compareTo(BigDecimal.ZERO) <= 0) {
        JOptionPane.showMessageDialog(
            this, "Weight must be greater than zero.");
        return;
    }
} catch (NumberFormatException e) {
    JOptionPane.showMessageDialog(
        this, "Please enter a valid weight.");
    return;
}

int serviceId;

try {
    serviceId = Integer.parseInt(
        selectedService.split(" - ", 2)[0]
    );
} catch (NumberFormatException e) {
    JOptionPane.showMessageDialog(
        this, "Invalid service selection.");
    return;
}

String sql = "SELECT service_name, price_per_kg, max_kg_per_load "
           + "FROM services WHERE service_id = ?";

try (Connection conn = DatabaseConnection.open();
     PreparedStatement stmt = conn.prepareStatement(sql)) {

    stmt.setInt(1, serviceId);

    try (ResultSet rs = stmt.executeQuery()) {

        if (!rs.next()) {
            JOptionPane.showMessageDialog(
                this, "Service not found.");
            return;
        }

        String serviceName = rs.getString("service_name");
        BigDecimal price = rs.getBigDecimal("price_per_kg");
        BigDecimal maxWeight = rs.getBigDecimal("max_kg_per_load");

        if (price == null || price.signum() < 0) {
            JOptionPane.showMessageDialog(
                this, "Invalid service price.");
            return;
        }

        if (maxWeight != null && weight.compareTo(maxWeight) > 0) {
            JOptionPane.showMessageDialog(
                this, "Maximum weight per load is " + maxWeight + " kg.");
            return;
        }

        BigDecimal amount = weight.multiply(price)
                .setScale(2, RoundingMode.HALF_UP);

        DefaultTableModel model =
                (DefaultTableModel) tblOrderItems.getModel();

        int row = tblOrderItems.convertRowIndexToModel(selectedRow);

        model.setValueAt(serviceName, row, 1);
        model.setValueAt(weight.stripTrailingZeros().toPlainString(), row, 2);
        model.setValueAt("None", row, 3);
        model.setValueAt(amount.toPlainString(), row, 4);

        JOptionPane.showMessageDialog(
            this, "Order item updated successfully!");
    }

} catch (SQLException e) {
    JOptionPane.showMessageDialog(
        this,
        "Database error: " + e.getMessage(),
        "Database Error",
        JOptionPane.ERROR_MESSAGE
    );
    }
    }//GEN-LAST:event_btnEditItemActionPerformed

    private void btnRemoveItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveItemActionPerformed
        int selectedRow = tblOrderItems.getSelectedRow();

    if (selectedRow == -1) {
        JOptionPane.showMessageDialog(
            this,
            "Please select an item to remove."
        );
        return;
    }

    DefaultTableModel model =
        (DefaultTableModel) tblOrderItems.getModel();

    int modelRow = tblOrderItems.convertRowIndexToModel(selectedRow);
    model.removeRow(modelRow);

    for (int i = 0; i < model.getRowCount(); i++) {
        model.setValueAt(i + 1, i, 0);
    }

    JOptionPane.showMessageDialog(
        this,
        "Item removed successfully!"
    );
    }//GEN-LAST:event_btnRemoveItemActionPerformed

    private void btnClearOrderItemsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearOrderItemsActionPerformed
        DefaultTableModel model =
        (DefaultTableModel) tblOrderItems.getModel();

    if (model.getRowCount() == 0) {
        JOptionPane.showMessageDialog(
            this,
            "There are no items to clear."
        );
        return;
    }

    int confirm = JOptionPane.showConfirmDialog(
        this,
        "Are you sure you want to clear all order items?",
        "Confirm Clear",
        JOptionPane.YES_NO_OPTION
    );

    if (confirm == JOptionPane.YES_OPTION) {
        model.setRowCount(0);

        JOptionPane.showMessageDialog(
            this,
            "All order items cleared!"
        );
    }
    }//GEN-LAST:event_btnClearOrderItemsActionPerformed

    private void btnSearchOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchOrdersActionPerformed
         loadOrders(txtSearchOrders.getText().trim());
    }//GEN-LAST:event_btnSearchOrdersActionPerformed

    private void btnSaveOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveOrderActionPerformed
    saveOrder();
    }//GEN-LAST:event_btnSaveOrderActionPerformed

    private void btnEditOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditOrderActionPerformed
       editSavedOrder();
    }//GEN-LAST:event_btnEditOrderActionPerformed

    private void btnCancelOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelOrderActionPerformed
    cancelSavedOrder();
    }//GEN-LAST:event_btnCancelOrderActionPerformed

    private void btnRefreshOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshOrdersActionPerformed
    txtSearchOrders.setText("");
    loadOrders();
    }//GEN-LAST:event_btnRefreshOrdersActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddAddOn;
    private javax.swing.JButton btnAddToOrder;
    private javax.swing.JButton btnCancelOrder;
    private javax.swing.JButton btnClearItem;
    private javax.swing.JButton btnClearOrderItems;
    private javax.swing.JButton btnEditItem;
    private javax.swing.JButton btnEditOrder;
    private javax.swing.JButton btnRefreshOrders;
    private javax.swing.JButton btnRemoveAddOn;
    private javax.swing.JButton btnRemoveItem;
    private javax.swing.JButton btnSaveOrder;
    private javax.swing.JButton btnSearchOrders;
    private javax.swing.JComboBox<String> cmbAddOn;
    private javax.swing.JComboBox<String> cmbCustomer;
    private javax.swing.JComboBox<String> cmbService;
    private javax.swing.JComboBox<String> cmbShopPolicy;
    private javax.swing.JLabel lblAddOn;
    private javax.swing.JLabel lblAddOnSubtotal;
    private javax.swing.JLabel lblCustomer;
    private javax.swing.JLabel lblItemHint;
    private javax.swing.JLabel lblQuantity;
    private javax.swing.JLabel lblSearchOrders;
    private javax.swing.JLabel lblService;
    private javax.swing.JLabel lblServiceSubtotal;
    private javax.swing.JLabel lblShopPolicy;
    private javax.swing.JLabel lblStorageFee;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotalAmount;
    private javax.swing.JLabel lblUnitPrice;
    private javax.swing.JLabel lblWeight;
    private javax.swing.JPanel pnlBillingSummary;
    private javax.swing.JPanel pnlOrderActions;
    private javax.swing.JPanel pnlOrderInformation;
    private javax.swing.JPanel pnlOrderItems;
    private javax.swing.JPanel pnlOrderRecords;
    private javax.swing.JPanel pnlServiceEditor;
    private javax.swing.JScrollPane scrOrderItems;
    private javax.swing.JScrollPane scrOrders;
    private javax.swing.JScrollPane scrSelectedAddOns;
    private javax.swing.JSpinner spnQuantity;
    private javax.swing.JTable tblOrderItems;
    private javax.swing.JTable tblOrders;
    private javax.swing.JTable tblSelectedAddOns;
    private javax.swing.JTextField txtAddOnSubtotal;
    private javax.swing.JTextField txtSearchOrders;
    private javax.swing.JTextField txtServiceSubtotal;
    private javax.swing.JTextField txtStorageFee;
    private javax.swing.JTextField txtTotalAmount;
    private javax.swing.JTextField txtUnitPrice;
    private javax.swing.JTextField txtWeight;
    // End of variables declaration//GEN-END:variables
}
