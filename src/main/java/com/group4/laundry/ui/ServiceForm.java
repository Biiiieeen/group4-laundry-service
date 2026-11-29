package com.group4.laundry.ui;
import com.group4.laundry.model.Service;
import com.group4.laundry.service.ServiceManager;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
/** Empty module. Planned tables: services. */
public class ServiceForm extends javax.swing.JFrame {
    private final ServiceManager serviceManager =
            new ServiceManager();

    private DefaultTableModel tableModel;
    private boolean busy = false;

    public ServiceForm() {
        initComponents();
        setLocationRelativeTo(null);
        initializeServiceForm();
    }
private void initializeServiceForm() {

        jTextField2.setEditable(false);

        tableModel =
                (DefaultTableModel) tblServices.getModel();

        tableModel.setRowCount(0);

        tblServices.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        tblServices.setAutoCreateRowSorter(true);

        // Hide the duplicate ADD button.
        btnAdd3.setVisible(false);

        // Connect action buttons.
        btnAdd1.addActionListener(e -> addService());
        btnUpdate.addActionListener(e -> updateService());
        btnDelete.addActionListener(e -> deleteService());
        btnClear.addActionListener(e -> clearFields());

        btnAdd5.addActionListener(e -> {
            jTextField5.setText("");
            loadServices("");
        });

        jTextField5.addActionListener(e ->
                loadServices(jTextField5.getText()));

        // Populate fields when selecting a table row.
        tblServices.getSelectionModel()
                .addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting() && !busy) {
                selectService();
            }
        });

        clearFields();
        loadServices("");
    }

    // Retrieve services from the database.
    private void loadServices(String keyword) {

        runDatabaseTask(
                () -> serviceManager.searchServices(keyword),
                services -> {
                    clearFields();
                    displayServices(services);
                }
        );
    }

    // Display service records in the JTable.
    private void displayServices(List<Service> services) {

        tableModel.setRowCount(0);

        for (Service service : services) {

            tableModel.addRow(new Object[]{
                service.getServiceId(),
                service.getServiceName(),
                service.getPricePerKg(),
                service.getMaxKgPerLoad()
            });
        }
    }

    // Add a new service.
    private void addService() {

        String name = jTextField1.getText();
        String price = jTextField3.getText();
        String capacity = jTextField4.getText();

        runDatabaseTask(
                () -> serviceManager.addService(
                        name, price, capacity),
                success -> {

                    if (success) {
                        showMessage(
                                "Service added successfully.");

                        clearFields();
                        jTextField5.setText("");
                        loadServices("");
                    } else {
                        showMessage("Service was not added.");
                    }
                }
        );
    }

    // Update the selected service.
    private void updateService() {

        if (jTextField2.getText().isBlank()) {
            showMessage("Please select a service to update.");
            return;
        }

        int id = Integer.parseInt(jTextField2.getText());

        String name = jTextField1.getText();
        String price = jTextField3.getText();
        String capacity = jTextField4.getText();

        runDatabaseTask(
                () -> serviceManager.updateService(
                        id, name, price, capacity),
                success -> {

                    if (success) {
                        showMessage(
                                "Service updated successfully.");

                        clearFields();
                        jTextField5.setText("");
                        loadServices("");
                    } else {
                        showMessage(
                                "No service was updated.");
                    }
                }
        );
    }

    // Safely delete a selected service.
    private void deleteService() {

        if (jTextField2.getText().isBlank()) {
            showMessage("Please select a service to delete.");
            return;
        }

        int id = Integer.parseInt(jTextField2.getText());

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this service?",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        runDatabaseTask(
                () -> serviceManager.deleteService(id),
                success -> {

                    if (success) {
                        showMessage(
                                "Service deleted successfully.");

                        clearFields();
                        jTextField5.setText("");
                        loadServices("");
                    } else {
                        showMessage(
                                "Service was not deleted.");
                    }
                }
        );
    }

    // Populate the input fields from the selected row.
    private void selectService() {

        int selectedRow = tblServices.getSelectedRow();

        if (selectedRow == -1) {
            return;
        }

        int row = tblServices.convertRowIndexToModel(
                selectedRow);

        jTextField2.setText(
                tableModel.getValueAt(row, 0).toString());

        jTextField1.setText(
                tableModel.getValueAt(row, 1).toString());

        jTextField3.setText(
                tableModel.getValueAt(row, 2).toString());

        jTextField4.setText(
                tableModel.getValueAt(row, 3).toString());
    }

    // Clear all service input fields.
    private void clearFields() {

        tblServices.clearSelection();

        jTextField2.setText("");
        jTextField1.setText("");
        jTextField3.setText("");
        jTextField4.setText("");

        jTextField1.requestFocusInWindow();
    }

    // Display information messages.
    private void showMessage(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Service Management",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // Disable controls during database operations.
    private void setBusy(boolean value) {

        busy = value;

        btnAdd1.setEnabled(!value);
        btnUpdate.setEnabled(!value);
        btnDelete.setEnabled(!value);
        btnClear.setEnabled(!value);
        btnSearch.setEnabled(!value);
        btnAdd5.setEnabled(!value);

        jTextField1.setEnabled(!value);
        jTextField3.setEnabled(!value);
        jTextField4.setEnabled(!value);
        jTextField5.setEnabled(!value);

        tblServices.setEnabled(!value);
    }

    // Execute database operations outside the Swing EDT.
    private <T> void runDatabaseTask(
            Callable<T> task,
            Consumer<T> onSuccess) {

        if (busy) {
            return;
        }

        setBusy(true);

        new SwingWorker<T, Void>() {

            @Override
            protected T doInBackground() throws Exception {

                return task.call();
            }

            @Override
            protected void done() {

                try {

                    T result = get();

                    setBusy(false);
                    onSuccess.accept(result);

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();
                    setBusy(false);

                    showMessage("Operation interrupted.");

                } catch (ExecutionException ex) {

                    setBusy(false);

                    Throwable cause = ex.getCause();

                    String message;

                    if (cause instanceof IllegalArgumentException
                            || cause instanceof IllegalStateException) {

                        message = cause.getMessage();

                    } else {

                        message = "Database operation failed. "
                                + cause.getMessage();
                    }

                    JOptionPane.showMessageDialog(
                            ServiceForm.this,
                            message,
                            "Operation Failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }

        }.execute();
    }


    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        btnAdd2 = new javax.swing.JButton();
        btnAdd4 = new javax.swing.JButton();
        jLabel20 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jLabel1 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jTextField1 = new javax.swing.JTextField();
        jTextField2 = new javax.swing.JTextField();
        jTextField3 = new javax.swing.JTextField();
        jTextField4 = new javax.swing.JTextField();
        btnUpdate = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        btnAdd1 = new javax.swing.JButton();
        jLabel6 = new javax.swing.JLabel();
        jTextField5 = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        btnAdd3 = new javax.swing.JButton();
        btnAdd5 = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblServices = new javax.swing.JTable();

        btnAdd2.setText("ADD");

        btnAdd4.setText("ADD");

        jLabel20.setText("Service Name: ");

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(jTable1);

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Services | Group 4");

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel1.setText("SERVICE MANAGEMENT");

        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        jLabel2.setText("Service ID: ");

        jLabel3.setText("Service Name: ");

        jLabel4.setText("Price per kg:");

        jLabel5.setText("Max kg per load:");

        jTextField2.addActionListener(this::jTextField2ActionPerformed);

        btnUpdate.setText("UPDATE");

        btnDelete.setText("DELETE");

        btnClear.setText("CLEAR");

        btnAdd1.setText("ADD");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap(23, Short.MAX_VALUE)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel3)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(29, 29, 29))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(23, 23, 23)
                        .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jTextField4, javax.swing.GroupLayout.PREFERRED_SIZE, 406, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextField3, javax.swing.GroupLayout.PREFERRED_SIZE, 406, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, 406, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 406, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(62, 62, 62))
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(180, 180, 180)
                .addComponent(btnAdd1)
                .addGap(18, 18, 18)
                .addComponent(btnUpdate)
                .addGap(18, 18, 18)
                .addComponent(btnDelete)
                .addGap(18, 18, 18)
                .addComponent(btnClear)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(jTextField3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextField4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnUpdate)
                    .addComponent(btnDelete)
                    .addComponent(btnClear)
                    .addComponent(btnAdd1))
                .addContainerGap(16, Short.MAX_VALUE))
        );

        jLabel6.setText("Search: ");

        btnSearch.setText("SEARCH");
        btnSearch.addActionListener(this::btnSearchActionPerformed);

        btnAdd3.setText("ADD");

        btnAdd5.setText("REFRESH");

        tblServices.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Service ID", "Service Name", "Price per kg", "Max kg per load"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.Object.class, java.lang.Object.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane2.setViewportView(tblServices);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(215, 215, 215)
                        .addComponent(jLabel1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(40, 40, 40)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jScrollPane2))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jTextField5, javax.swing.GroupLayout.PREFERRED_SIZE, 394, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnAdd5)))))
                .addContainerGap(35, Short.MAX_VALUE))
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(324, 324, 324)
                    .addComponent(btnAdd3)
                    .addContainerGap(311, Short.MAX_VALUE)))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(jTextField5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch)
                    .addComponent(btnAdd5))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 138, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(20, Short.MAX_VALUE))
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(228, 228, 228)
                    .addComponent(btnAdd3)
                    .addContainerGap(230, Short.MAX_VALUE)))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jTextField2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField2ActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed

    loadServices(jTextField5.getText());
    }//GEN-LAST:event_btnSearchActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd1;
    private javax.swing.JButton btnAdd2;
    private javax.swing.JButton btnAdd3;
    private javax.swing.JButton btnAdd4;
    private javax.swing.JButton btnAdd5;
    private javax.swing.JButton btnAdd6;
    private javax.swing.JButton btnAdd7;
    private javax.swing.JButton btnAdd8;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnClear1;
    private javax.swing.JButton btnClear2;
    private javax.swing.JButton btnClear3;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnDelete1;
    private javax.swing.JButton btnDelete2;
    private javax.swing.JButton btnDelete3;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JButton btnUpdate1;
    private javax.swing.JButton btnUpdate2;
    private javax.swing.JButton btnUpdate3;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField10;
    private javax.swing.JTextField jTextField11;
    private javax.swing.JTextField jTextField12;
    private javax.swing.JTextField jTextField13;
    private javax.swing.JTextField jTextField14;
    private javax.swing.JTextField jTextField15;
    private javax.swing.JTextField jTextField16;
    private javax.swing.JTextField jTextField17;
    private javax.swing.JTextField jTextField2;
    private javax.swing.JTextField jTextField3;
    private javax.swing.JTextField jTextField4;
    private javax.swing.JTextField jTextField5;
    private javax.swing.JTextField jTextField6;
    private javax.swing.JTextField jTextField7;
    private javax.swing.JTextField jTextField8;
    private javax.swing.JTextField jTextField9;
    private javax.swing.JTable tblServices;
    // End of variables declaration//GEN-END:variables
}
