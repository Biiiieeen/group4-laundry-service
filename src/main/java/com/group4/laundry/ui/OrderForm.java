package com.group4.laundry.ui;

import com.group4.laundry.dao.BillingDAO;
import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.service.BillingService;
import java.math.BigDecimal;
import java.sql.SQLException;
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
        setLocationRelativeTo(null);
        initializeBilling();
    }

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
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnSearchOrdersActionPerformed

    private void btnSaveOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveOrderActionPerformed
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnSaveOrderActionPerformed

    private void btnEditOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditOrderActionPerformed
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnEditOrderActionPerformed

    private void btnCancelOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelOrderActionPerformed
        // Functionality will be implemented in a later stage.
    }//GEN-LAST:event_btnCancelOrderActionPerformed

    private void btnRefreshOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshOrdersActionPerformed
        // Functionality will be implemented in a later stage.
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
