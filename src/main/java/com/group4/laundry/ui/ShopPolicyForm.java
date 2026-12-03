package com.group4.laundry.ui;
/** Shop policy editor with background persistence and validation. */
public class ShopPolicyForm extends javax.swing.JFrame {
    private final com.group4.laundry.service.ShopPolicyService policyService =
            new com.group4.laundry.service.ShopPolicyService();
    private java.util.List<com.group4.laundry.model.ShopPolicy> displayedPolicies = java.util.List.of();
    private com.group4.laundry.model.ShopPolicy selectedPolicy;
    private boolean policyBusy;
    public ShopPolicyForm() {
        initComponents();
        jTable1.getTableHeader().setResizingAllowed(false);
        javax.swing.table.TableCellRenderer headerRenderer =
                jTable1.getTableHeader().getDefaultRenderer();
        jTable1.getTableHeader().setDefaultRenderer((table, value, selected, focused, row, column) -> {
            java.awt.Component header = headerRenderer.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            if (header instanceof javax.swing.JLabel label) {
                label.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            }
            return header;
        });
        setLocationRelativeTo(null);
        // Keep handwritten actions outside the NetBeans-generated layout blocks.
        setTitle("Shop Policies | Group 4");
        jTable1.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jTable1.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !policyBusy) selectPolicy();
        });
        jButton1.addActionListener(event -> savePolicy(false));
        jButton2.addActionListener(event -> savePolicy(true));
        jButton3.addActionListener(event -> clearPolicy());
        jButton4.addActionListener(event -> refreshPolicies());
        refreshPolicies();
    }

    private void selectPolicy() {
        int row = jTable1.getSelectedRow();
        if (row < 0) { selectedPolicy = null; return; }
        var policy = displayedPolicies.get(jTable1.convertRowIndexToModel(row));
        selectedPolicy = policy;
        txtPolicyName.setText(policy.name());
        txtFreeStorageDays.setText(Integer.toString(policy.freeStorageDays()));
        jTextField1.setText(Integer.toString(policy.reminderAfterDays()));
        jTextField2.setText(policy.storageFeePerDay() == null ? "" : policy.storageFeePerDay().toPlainString());
        jTextField3.setText(Integer.toString(policy.reviewAfterDays()));
    }

    private void clearPolicy() {
        selectedPolicy = null;
        jTable1.clearSelection();
        txtPolicyName.setText("");
        txtFreeStorageDays.setText("");
        jTextField1.setText("");
        jTextField2.setText("");
        jTextField3.setText("");
    }

    private void setPolicyBusy(boolean busy) {
        policyBusy = busy;
        jButton1.setEnabled(!busy);
        jButton2.setEnabled(!busy);
        jButton3.setEnabled(!busy);
        jButton4.setEnabled(!busy);
        jTable1.setEnabled(!busy);
        txtPolicyName.setEnabled(!busy);
        txtFreeStorageDays.setEnabled(!busy);
        jTextField1.setEnabled(!busy);
        jTextField2.setEnabled(!busy);
        jTextField3.setEnabled(!busy);
    }

    private void refreshPolicies() {
        if (policyBusy) return;
        setPolicyBusy(true);
        new javax.swing.SwingWorker<java.util.List<com.group4.laundry.model.ShopPolicy>, Void>() {
            @Override protected java.util.List<com.group4.laundry.model.ShopPolicy> doInBackground() throws Exception {
                return policyService.listPolicies();
            }
            @Override protected void done() {
                try {
                    displayedPolicies = get();
                    var table = (javax.swing.table.DefaultTableModel) jTable1.getModel();
                    table.setRowCount(0);
                    for (var policy : displayedPolicies) {
                        table.addRow(new Object[] { policy.name(), policy.freeStorageDays(),
                            policy.reminderAfterDays(), policy.storageFeePerDay(), policy.reviewAfterDays() });
                    }
                    clearPolicy();
                } catch (Exception ex) {
                    showPolicyError("Could not load policies. Check the database connection, then press Refresh.");
                } finally { setPolicyBusy(false); }
            }
        }.execute();
    }

    private void savePolicy(boolean update) {
        if (policyBusy) return;
        final com.group4.laundry.model.ShopPolicy policy;
        try {
            if (update && selectedPolicy == null) {
                throw new IllegalArgumentException("Select a policy from the table first.");
            }
            policy = com.group4.laundry.service.ShopPolicyService.validate(
                    new com.group4.laundry.model.ShopPolicy(update ? selectedPolicy.id() : 0,
                    txtPolicyName.getText(), Integer.parseInt(txtFreeStorageDays.getText().trim()),
                    Integer.parseInt(jTextField1.getText().trim()),
                    new java.math.BigDecimal(jTextField2.getText().trim()),
                    Integer.parseInt(jTextField3.getText().trim())));
        } catch (NumberFormatException ex) {
            showPolicyError("Enter whole numbers for all day fields and a numeric storage fee.");
            return;
        } catch (IllegalArgumentException ex) {
            showPolicyError(ex.getMessage());
            return;
        }
        final var original = selectedPolicy;
        setPolicyBusy(true);
        new javax.swing.SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                if (update) policyService.update(policy, original); else policyService.add(policy);
                return null;
            }
            @Override protected void done() {
                boolean saved = false;
                try {
                    get();
                    saved = true;
                    clearPolicy();
                    javax.swing.JOptionPane.showMessageDialog(ShopPolicyForm.this,
                            update ? "Policy updated." : "Policy added.");
                } catch (Exception ex) {
                    showPolicyError("Save could not be confirmed. The record may have changed. Refresh before retrying.");
                } finally { setPolicyBusy(false); }
                if (saved) refreshPolicies();
            }
        }.execute();
    }

    private void showPolicyError(String message) {
        javax.swing.JOptionPane.showMessageDialog(this, message, "Shop Policies",
                javax.swing.JOptionPane.WARNING_MESSAGE);
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        pnlPolicyDetails = new javax.swing.JPanel();
        lblFreeStorageDays1 = new javax.swing.JLabel();
        txtPolicyName = new javax.swing.JTextField();
        lblFreeStorageDays = new javax.swing.JLabel();
        txtFreeStorageDays = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jTextField1 = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        jTextField2 = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        jTextField3 = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Shop Policies | Group 4");
        getContentPane().setLayout(new javax.swing.BoxLayout(getContentPane(), javax.swing.BoxLayout.Y_AXIS));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        jLabel1.setText("SHOP POLICIES\n");
        jLabel1.setAlignmentX(0.5F);
        jLabel1.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        getContentPane().add(jLabel1);

        pnlPolicyDetails.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Policy Details", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14)));
        pnlPolicyDetails.setLayout(new java.awt.GridLayout(0, 2, 12, 8));

        lblFreeStorageDays1.setText("Policy name:");
        pnlPolicyDetails.add(lblFreeStorageDays1);
        pnlPolicyDetails.add(txtPolicyName);

        lblFreeStorageDays.setText("Free storage days:");
        pnlPolicyDetails.add(lblFreeStorageDays);
        pnlPolicyDetails.add(txtFreeStorageDays);

        jLabel2.setText("Reminder after (days):");
        pnlPolicyDetails.add(jLabel2);
        pnlPolicyDetails.add(jTextField1);

        jLabel3.setText("Storage fee per day:");
        pnlPolicyDetails.add(jLabel3);
        pnlPolicyDetails.add(jTextField2);

        jLabel4.setText("Review after (days):");
        pnlPolicyDetails.add(jLabel4);
        pnlPolicyDetails.add(jTextField3);

        getContentPane().add(pnlPolicyDetails);

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Policy name", "Free days", "Reminder days", "Fee per day", "Review days"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jTable1.getTableHeader().setReorderingAllowed(false);
        jScrollPane1.setViewportView(jTable1);

        getContentPane().add(jScrollPane1);

        jButton1.setText("Add Policy");
        jPanel1.add(jButton1);

        jButton2.setText("Update Policy");
        jPanel1.add(jButton2);

        jButton3.setText("Clear");
        jPanel1.add(jButton3);

        jButton4.setText("Refresh");
        jPanel1.add(jButton4);

        getContentPane().add(jPanel1);

        setSize(new java.awt.Dimension(455, 480));
    }// </editor-fold>//GEN-END:initComponents
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField2;
    private javax.swing.JTextField jTextField3;
    private javax.swing.JLabel lblFreeStorageDays;
    private javax.swing.JLabel lblFreeStorageDays1;
    private javax.swing.JPanel pnlPolicyDetails;
    private javax.swing.JTextField txtFreeStorageDays;
    private javax.swing.JTextField txtPolicyName;
    // End of variables declaration//GEN-END:variables
}
