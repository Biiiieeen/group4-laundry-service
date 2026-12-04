package com.group4.laundry.ui;

import com.group4.laundry.dao.BillingDAO;
import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.service.BillingService;
import java.math.BigDecimal;
import java.sql.*;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import com.group4.laundry.config.DatabaseConnection;

/**
 * Shared Orders and Billing design for HEDHREIN and SHANAIAH.
 * A service and its optional add-ons are prepared together before adding an order item.
 * Event handlers are placeholders for the later implementation stage.
 */
public class OrderForm extends javax.swing.JFrame {
    public OrderForm() {
        initComponents();
        tblSelectedAddOns.getTableHeader().setResizingAllowed(false);
        tblOrderItems.getTableHeader().setResizingAllowed(false);
        tblOrders.getTableHeader().setResizingAllowed(false);
        tblSelectedAddOns.getTableHeader().setReorderingAllowed(false);
        tblOrderItems.getTableHeader().setReorderingAllowed(false);
        tblOrders.getTableHeader().setReorderingAllowed(false);
        customerSearch = new SearchableCustomerCombo(cmbCustomer);
        setLocationRelativeTo(null);
        initializeBilling();
        loadCustomers(); loadShopPolicies(); loadOrders();
    }

    private SearchableCustomerCombo customerSearch;
    private List<AddOnSelection> activeAddOns = new ArrayList<>();
    private final List<AddOnSelection> pendingAddOns = new ArrayList<>();
    private record ServiceChoice(int id, String name, BigDecimal price, BigDecimal capacity) {}
    private record OrderItem(ServiceChoice service, BigDecimal weight, BigDecimal charge,
                             List<AddOnSelection> extras) {}
    private final List<ServiceChoice> services = new ArrayList<>();
    private final List<OrderItem> items = new ArrayList<>();
    private int editingIndex = -1;

    private void initializeBilling() {
        loadActiveAddOns();
        cmbAddOn.addActionListener(e -> updateAddOnUnitPrice());
        loadServices();
        txtStorageFee.setToolTipText("New order: storage fees not yet assessed.");
        calculateBilling();
    }

    private void loadServices() {
        services.clear();
        cmbService.removeAllItems();
        cmbService.addItem("Select Service");
        try (var connection = DatabaseConnection.open();
             var statement = connection.prepareStatement(
                 "SELECT service_id, service_name, price_per_kg, max_kg_per_load FROM services ORDER BY service_name, service_id");
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                services.add(new ServiceChoice(rows.getInt(1), rows.getString(2), rows.getBigDecimal(3), rows.getBigDecimal(4)));
                cmbService.addItem(rows.getString(2));
            }
        } catch (SQLException ex) {
            services.clear();
            cmbService.removeAllItems();
            cmbService.addItem("Select Service");
            showBillingError(ex);
        }
    }

    private void showBillingError(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Billing Error", JOptionPane.ERROR_MESSAGE);
    }

    private void addSelectedAddOn() {
        int index = cmbAddOn.getSelectedIndex() - 1;
        if (cmbService.getSelectedIndex() <= 0 || index < 0 || index >= activeAddOns.size()) {
            JOptionPane.showMessageDialog(this, "Select a service and an add-on first.");
            return;
        }
        try {
            spnQuantity.commitEdit();
            int quantity = ((Number) spnQuantity.getValue()).intValue();
            AddOnSelection extra = new BillingDAO().getAddOnSelection(activeAddOns.get(index).getAddOnId(), quantity);
            if (pendingAddOns.stream().anyMatch(a -> a.getAddOnId() == extra.getAddOnId())) {
                JOptionPane.showMessageDialog(this, "Add-on already selected. Remove it first to change quantity.");
                return;
            }
            BillingService.calculateAddOnCharge(quantity, extra.getUnitPrice());
            pendingAddOns.add(extra);
            renderPending();
            cmbAddOn.setSelectedIndex(0);
            spnQuantity.setValue(1);
        } catch (Exception ex) { showBillingError(ex); }
    }

    private void renderPending() {
        DefaultTableModel model = (DefaultTableModel) tblSelectedAddOns.getModel();
        model.setRowCount(0);
        for (AddOnSelection extra : pendingAddOns) {
            model.addRow(new Object[]{extra.getAddOnName(), extra.getQuantity(), extra.getUnitPrice(),
                BillingService.calculateAddOnCharge(extra.getQuantity(), extra.getUnitPrice())});
        }
    }

    private void clearItem() {
        editingIndex = -1;
        cmbService.setSelectedIndex(0);
        txtWeight.setText("");
        cmbAddOn.setSelectedIndex(0);
        spnQuantity.setValue(1);
        pendingAddOns.clear();
        renderPending();
        btnAddToOrder.setText("Add to Order");
    }

    private BigDecimal extrasTotal(List<AddOnSelection> extras) {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (AddOnSelection extra : extras) {
            total = total.add(BillingService.calculateAddOnCharge(extra.getQuantity(), extra.getUnitPrice()));
        }
        return total;
    }

    private void addToOrder() {
        int index = cmbService.getSelectedIndex() - 1;
        if (index < 0 || index >= services.size()) {
            JOptionPane.showMessageDialog(this, "Please select a laundry service.");
            return;
        }
        try {
            ServiceChoice service = services.get(index);
            BigDecimal weight = new BigDecimal(txtWeight.getText().trim());
            BillingService.validateLoadCapacity(weight, service.capacity());
            BigDecimal charge = BillingService.calculateServiceCharge(weight, service.price());
            OrderItem item = new OrderItem(service, weight, charge, List.copyOf(pendingAddOns));
            if (editingIndex >= 0) items.set(editingIndex, item); else items.add(item);
            clearItem();
            renderOrderItems();
        } catch (IllegalArgumentException ex) { showBillingError(ex); }
    }

    private void renderOrderItems() {
        DefaultTableModel model = (DefaultTableModel) tblOrderItems.getModel();
        model.setRowCount(0);
        for (int i = 0; i < items.size(); i++) {
            OrderItem item = items.get(i);
            String extras = item.extras().stream().map(a -> a.getAddOnName() + " x " + a.getQuantity())
                .collect(java.util.stream.Collectors.joining(", "));
            model.addRow(new Object[]{i + 1, item.service().name(), item.weight(), extras,
                item.charge().add(extrasTotal(item.extras()))});
        }
        calculateBilling();
    }

    private void calculateBilling() {
        BigDecimal service = BigDecimal.ZERO.setScale(2);
        BigDecimal extras = BigDecimal.ZERO.setScale(2);
        for (OrderItem item : items) {
            service = service.add(item.charge());
            extras = extras.add(extrasTotal(item.extras()));
        }
        BigDecimal storage = BigDecimal.ZERO.setScale(2);
        txtServiceSubtotal.setText(service.toPlainString());
        txtAddOnSubtotal.setText(extras.toPlainString());
        txtStorageFee.setText(storage.toPlainString());
        txtTotalAmount.setText(BillingService.calculateTotal(service, extras, storage).toPlainString());
        txtCashReceived.setText("0.00");
        txtChange.setText("0.00");
    }

    private int selectedOrderItem() {
        int row = tblOrderItems.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an order item.");
            return -1;
        }
        return tblOrderItems.convertRowIndexToModel(row);
    }

    private void editItem() {
        int row = selectedOrderItem();
        if (row < 0) return;
        OrderItem item = items.get(row);
        int serviceIndex = services.indexOf(item.service());
        if (serviceIndex < 0) { JOptionPane.showMessageDialog(this, "Service is no longer available."); return; }
        clearItem();
        editingIndex = row;
        cmbService.setSelectedIndex(serviceIndex + 1);
        txtWeight.setText(item.weight().toPlainString());
        pendingAddOns.addAll(item.extras());
        renderPending();
        btnAddToOrder.setText("Update Item");
    }

    private void updateAddOnUnitPrice() {

    int selectedIndex = cmbAddOn.getSelectedIndex();

    if (selectedIndex <= 0
            || selectedIndex > activeAddOns.size()) {

        txtUnitPrice.setText("0.00");
        return;
    }

    AddOnSelection selectedAddOn =
            activeAddOns.get(selectedIndex - 1);

    txtUnitPrice.setText(
            selectedAddOn.getUnitPrice().toPlainString()
    );
}
    private void loadActiveAddOns() {

    cmbAddOn.removeAllItems();
    cmbAddOn.addItem("Select Add-On");

    try {
        BillingDAO billingDAO = new BillingDAO();

        activeAddOns = billingDAO.getActiveAddOns();

        for (AddOnSelection addOn : activeAddOns) {
            cmbAddOn.addItem(addOn.getAddOnName());
        }

    } catch (SQLException | IllegalArgumentException ex) {

        activeAddOns.clear();

        JOptionPane.showMessageDialog(
                this,
                "Unable to load add-ons: " + ex.getMessage(),
                "Billing Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}


private void loadCustomers() {
    List<String> choices = new ArrayList<>();

    String sql = "SELECT customer_id, customer_name "
               + "FROM customers ORDER BY customer_name";

    try (Connection conn = DatabaseConnection.open();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            int id = rs.getInt("customer_id");
            String name = rs.getString("customer_name");

            choices.add(id + " - " + name);
        }

        customerSearch.setCustomers(choices);

    } catch (SQLException e) {
        customerSearch.setCustomers(List.of());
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

    if (!customerSearch.hasSelectedCustomer() ||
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

    private void saveIntegratedOrder() {
        if (items.isEmpty() || !customerSearch.hasSelectedCustomer() || cmbShopPolicy.getSelectedIndex() <= 0) {
            JOptionPane.showMessageDialog(this, "Select a customer, policy, and at least one order item."); return;
        }
        try (Connection conn = DatabaseConnection.open()) {
            conn.setAutoCommit(false);
            try {
                int customer = Integer.parseInt(cmbCustomer.getSelectedItem().toString().split(" - ",2)[0]);
                int policy = Integer.parseInt(cmbShopPolicy.getSelectedItem().toString().split(" - ",2)[0]);
                int orderId;
                try (PreparedStatement ps=conn.prepareStatement("INSERT INTO orders (customer_id,policy_id,order_date,status) VALUES (?,?,NOW(),'PENDING')", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1,customer); ps.setInt(2,policy); ps.executeUpdate();
                    try(ResultSet keys=ps.getGeneratedKeys()){ if(!keys.next()) throw new SQLException("Missing order ID"); orderId=keys.getInt(1); }
                }
                for(OrderItem item:items) {
                    BigDecimal weight=item.weight().setScale(3,RoundingMode.UNNECESSARY);
                    try(PreparedStatement ps=conn.prepareStatement("INSERT INTO order_details (order_id,service_id,weight_kg,unit_price,load_capacity_kg) VALUES (?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1,orderId); ps.setInt(2,item.service().id()); ps.setBigDecimal(3,weight); ps.setBigDecimal(4,item.service().price()); ps.setBigDecimal(5,item.service().capacity()); ps.executeUpdate();
                        try(ResultSet keys=ps.getGeneratedKeys()) {
                            if(!keys.next()) throw new SQLException("Missing item ID"); int detail=keys.getInt(1);
                            for(AddOnSelection extra:item.extras()) {
                                new BillingDAO().getAddOnSelection(extra.getAddOnId(),extra.getQuantity());
                                try(PreparedStatement a=conn.prepareStatement("INSERT INTO order_detail_add_ons (detail_id,add_on_id,quantity,unit_price) VALUES (?,?,?,?)")) {
                                    a.setInt(1,detail); a.setInt(2,extra.getAddOnId()); a.setInt(3,extra.getQuantity()); a.setBigDecimal(4,extra.getUnitPrice()); a.executeUpdate();
                                }
                            }
                        }
                    }
                }
                conn.commit(); items.clear(); clearItem(); renderOrderItems(); loadOrders(); JOptionPane.showMessageDialog(this,"Order #"+orderId+" saved.");
            } catch(Exception ex) { conn.rollback(); throw ex; }
        } catch(Exception ex) { showBillingError(ex); }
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

        pnlPayment = new javax.swing.JPanel();
        lblCashReceived = new javax.swing.JLabel();
        txtCashReceived = new javax.swing.JTextField();
        lblChange = new javax.swing.JLabel();
        txtChange = new javax.swing.JTextField();
        btnCalculateChange = new javax.swing.JButton();
        btnGenerateReceipt1 = new javax.swing.JButton();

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

        pnlPayment.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Payment Details", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N

        lblCashReceived.setText("Cash Received:");

        txtCashReceived.setHorizontalAlignment(javax.swing.JTextField.RIGHT);
        txtCashReceived.setText("0.00");
        txtCashReceived.addActionListener(this::txtCashReceivedActionPerformed);

        lblChange.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblChange.setText("Change:");

        txtChange.setEditable(false);
        txtChange.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        txtChange.setHorizontalAlignment(javax.swing.JTextField.RIGHT);
        txtChange.setText("0.00");

        btnCalculateChange.setText("Calculate Change");
        btnCalculateChange.addActionListener(this::btnCalculateChangeActionPerformed);

        btnGenerateReceipt1.setText("Generate Receipt");
        btnGenerateReceipt1.addActionListener(this::btnGenerateReceipt1ActionPerformed);

        javax.swing.GroupLayout pnlPaymentLayout = new javax.swing.GroupLayout(pnlPayment);
        pnlPayment.setLayout(pnlPaymentLayout);
        pnlPaymentLayout.setHorizontalGroup(
            pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPaymentLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                        .addComponent(btnCalculateChange, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, pnlPaymentLayout.createSequentialGroup()
                            .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                .addComponent(lblChange, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(lblCashReceived, javax.swing.GroupLayout.DEFAULT_SIZE, 105, Short.MAX_VALUE))
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(txtChange, javax.swing.GroupLayout.DEFAULT_SIZE, 130, Short.MAX_VALUE)
                                .addComponent(txtCashReceived))))
                    .addComponent(btnGenerateReceipt1, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );
        pnlPaymentLayout.setVerticalGroup(
            pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPaymentLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCashReceived)
                    .addComponent(txtCashReceived, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtChange, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblChange))
                .addGap(18, 18, 18)
                .addComponent(btnCalculateChange)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnGenerateReceipt1)
                .addContainerGap())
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
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(pnlBillingSummary, javax.swing.GroupLayout.DEFAULT_SIZE, 278, Short.MAX_VALUE)
                                .addComponent(pnlPayment, javax.swing.GroupLayout.DEFAULT_SIZE, 278, Short.MAX_VALUE)))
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
                        .addGroup(layout.createSequentialGroup()
                            .addComponent(pnlBillingSummary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGap(6, 6, 6)
                            .addComponent(pnlPayment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGap(8, 8, 8)
                    .addComponent(pnlOrderRecords, 0, 138, Short.MAX_VALUE)
                    .addGap(8, 8, 8)
                    .addComponent(pnlOrderActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGap(12, 12, 12))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddAddOnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddAddOnActionPerformed
        addSelectedAddOn();
    }//GEN-LAST:event_btnAddAddOnActionPerformed

    private void btnRemoveAddOnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveAddOnActionPerformed
        int row = tblSelectedAddOns.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Please select an add-on to remove."); return; }
        pendingAddOns.remove(tblSelectedAddOns.convertRowIndexToModel(row));
        renderPending();
    }//GEN-LAST:event_btnRemoveAddOnActionPerformed

    private void btnClearItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearItemActionPerformed
        clearItem();
    }//GEN-LAST:event_btnClearItemActionPerformed

    private void btnAddToOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddToOrderActionPerformed
        addToOrder();
    }//GEN-LAST:event_btnAddToOrderActionPerformed

    private void btnEditItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditItemActionPerformed
        editItem();
    }//GEN-LAST:event_btnEditItemActionPerformed

    private void btnRemoveItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveItemActionPerformed
        int row = selectedOrderItem();
        if (row < 0) return;
        items.remove(row);
        clearItem();
        renderOrderItems();
    }//GEN-LAST:event_btnRemoveItemActionPerformed

    private void btnClearOrderItemsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearOrderItemsActionPerformed
        items.clear();
        clearItem();
        renderOrderItems();
    }//GEN-LAST:event_btnClearOrderItemsActionPerformed

    private void btnSearchOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchOrdersActionPerformed
        loadOrders(txtSearchOrders.getText().trim());
    }//GEN-LAST:event_btnSearchOrdersActionPerformed

    private void btnSaveOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveOrderActionPerformed
        saveIntegratedOrder();
    }//GEN-LAST:event_btnSaveOrderActionPerformed

    private void btnEditOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditOrderActionPerformed
        editSavedOrder();
    }//GEN-LAST:event_btnEditOrderActionPerformed

    private void btnCancelOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelOrderActionPerformed
        cancelSavedOrder();
    }//GEN-LAST:event_btnCancelOrderActionPerformed

    private void btnRefreshOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshOrdersActionPerformed
        loadCustomers(); loadShopPolicies(); loadOrders();
    }//GEN-LAST:event_btnRefreshOrdersActionPerformed

    private void txtCashReceivedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCashReceivedActionPerformed
        btnCalculateChangeActionPerformed(evt);
    }//GEN-LAST:event_txtCashReceivedActionPerformed

    private void btnCalculateChangeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCalculateChangeActionPerformed
        txtChange.setText("0.00");

try {
    BigDecimal totalAmount =
            new BigDecimal(txtTotalAmount.getText().trim());

    BigDecimal cashReceived =
            new BigDecimal(txtCashReceived.getText().trim());

    BigDecimal change = BillingService.calculateChange(
            totalAmount, cashReceived);

    txtChange.setText(change.toPlainString());

} catch (NumberFormatException ex) {
    JOptionPane.showMessageDialog(this,
            "Please enter a valid cash amount.",
            "Payment Error",
            JOptionPane.ERROR_MESSAGE);

} catch (IllegalArgumentException ex) {
    JOptionPane.showMessageDialog(this,
            ex.getMessage(),
            "Payment Error",
            JOptionPane.ERROR_MESSAGE);
}
    }//GEN-LAST:event_btnCalculateChangeActionPerformed

    private void btnGenerateReceipt1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateReceipt1ActionPerformed
    txtChange.setText("0.00");
try {
    if (tblOrderItems.getRowCount() == 0) {
        throw new IllegalArgumentException(
            "Please add an order first."
        );
    }

    BigDecimal totalAmount = new BigDecimal(
        txtTotalAmount.getText().trim()
    );

    BigDecimal cashReceived = new BigDecimal(
        txtCashReceived.getText().trim()
    );

    BigDecimal change = BillingService.calculateChange(
        totalAmount, cashReceived
    );

    txtChange.setText(change.toPlainString());

    StringBuilder sb = new StringBuilder();

    sb.append("GROUP 4 LAUNDRY SERVICE\n");
    sb.append("TRANSACTION PREVIEW\n");
    sb.append("Not a saved payment\n");
    sb.append("-----------------------------------\n");

    sb.append("Date: ");
    sb.append(java.time.LocalDateTime.now().format(
        java.time.format.DateTimeFormatter.ofPattern(
            "MM/dd/yyyy hh:mm a"
        )
    ));
    sb.append("\n");

    sb.append("Customer: ");
    sb.append(cmbCustomer.getSelectedItem());
    sb.append("\n");

    sb.append("-----------------------------------\n");
    sb.append("ORDER DETAILS\n");
    sb.append("-----------------------------------\n");

    for (int i = 0; i < tblOrderItems.getRowCount(); i++) {

        sb.append("Item ").append(i + 1).append("\n");

        sb.append("Service: ")
          .append(tblOrderItems.getValueAt(i, 1))
          .append("\n");

        sb.append("Weight: ")
          .append(tblOrderItems.getValueAt(i, 2))
          .append(" kg\n");

        sb.append("Add-ons: ")
          .append(tblOrderItems.getValueAt(i, 3))
          .append("\n");

        sb.append("Line Total: PHP ")
          .append(tblOrderItems.getValueAt(i, 4))
          .append("\n\n");
    }

    sb.append("-----------------------------------\n");
    sb.append("BILLING SUMMARY\n");
    sb.append("-----------------------------------\n");

    sb.append(String.format("%-20s %14s%n",
        "Service Subtotal:", txtServiceSubtotal.getText()));

    sb.append(String.format("%-20s %14s%n",
        "Add-on Subtotal:", txtAddOnSubtotal.getText()));

    sb.append(String.format("%-20s %14s%n",
        "Storage Fee:", txtStorageFee.getText()));

    sb.append("-----------------------------------\n");

    sb.append(String.format("%-20s %14s%n",
        "TOTAL AMOUNT:", totalAmount.toPlainString()));

    sb.append(String.format("%-20s %14s%n",
        "Cash Received:", cashReceived.toPlainString()));

    sb.append(String.format("%-20s %14s%n",
        "CHANGE:", change.toPlainString()));

    sb.append("-----------------------------------\n");
    sb.append("All amounts are in PHP.\n");
    sb.append("\n");
    sb.append("Thank you for choosing our service!\n");

    ReceiptForm receipt = new ReceiptForm();
    receipt.setReceiptText(sb.toString());
    receipt.setLocationRelativeTo(this);
    receipt.setVisible(true);

} catch (NumberFormatException ex) {

    JOptionPane.showMessageDialog(
        this,
        "Please enter a valid cash amount.",
        "Payment Error",
        JOptionPane.ERROR_MESSAGE
    );

} catch (IllegalArgumentException ex) {

    JOptionPane.showMessageDialog(
        this,
        ex.getMessage(),
        "Receipt Error",
        JOptionPane.ERROR_MESSAGE
    );
}
    }//GEN-LAST:event_btnGenerateReceipt1ActionPerformed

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
    private javax.swing.JPanel pnlPayment;
    private javax.swing.JLabel lblCashReceived;
    private javax.swing.JTextField txtCashReceived;
    private javax.swing.JLabel lblChange;
    private javax.swing.JTextField txtChange;
    private javax.swing.JButton btnCalculateChange;
    private javax.swing.JButton btnGenerateReceipt1;
    // End of variables declaration//GEN-END:variables
}
