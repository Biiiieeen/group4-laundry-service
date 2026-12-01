package com.group4.laundry.ui;
/** Dashboard with background, read-only order totals. */
public class MainDashboard extends javax.swing.JFrame {
    private boolean summaryLoading;
    public MainDashboard() {
        initComponents();
        setSize(960, 520);
        setMinimumSize(new java.awt.Dimension(900, 520));
        setLocationRelativeTo(null);
        // Refresh on opening/returning to the dashboard without blocking Swing.
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowActivated(java.awt.event.WindowEvent event) {
                refreshSummary();
            }
        });
    }

    private void refreshSummary() {
        if (summaryLoading) return;
        summaryLoading = true;
        refreshSummaryButton.setEnabled(false);
        ordersCardValue.setText("—");
        processingCardValue.setText("—");
        pickupCardValue.setText("—");
        summaryNote.setText("Loading dashboard summary...");
        salesCardValue.setText("—");
        salesCardDetail.setText("Payment records unavailable");
        new javax.swing.SwingWorker<com.group4.laundry.dao.DashboardDAO.Summary, Void>() {
            @Override protected com.group4.laundry.dao.DashboardDAO.Summary doInBackground() throws Exception {
                // DATETIME values represent local shop times.
                return new com.group4.laundry.dao.DashboardDAO().loadSummary(
                        java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")));
            }
            @Override protected void done() {
                try {
                    var summary = get();
                    ordersCardValue.setText(Long.toString(summary.ordersToday()));
                    processingCardValue.setText(Long.toString(summary.processing()));
                    pickupCardValue.setText(Long.toString(summary.ready()));
                    summaryNote.setText("Updated " + java.time.LocalTime.now().withNano(0) + " | Shop day: Asia/Shanghai");
                } catch (Exception ex) {
                    ordersCardValue.setText("—");
                    processingCardValue.setText("—");
                    pickupCardValue.setText("—");
                    summaryNote.setText("Summary unavailable. Check the database configuration and connection.");
                } finally {
                    summaryLoading = false;
                    refreshSummaryButton.setEnabled(true);
                }
            }
        }.execute();
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        titleLabel = new javax.swing.JLabel();
        navigationPanel = new javax.swing.JPanel();
        customerFormButton = new javax.swing.JButton();
        serviceFormButton = new javax.swing.JButton();
        addOnFormButton = new javax.swing.JButton();
        orderFormButton = new javax.swing.JButton();
        processingFormButton = new javax.swing.JButton();
        shopPolicyFormButton = new javax.swing.JButton();
        overviewPanel = new javax.swing.JPanel();
        introPanel = new javax.swing.JPanel();
        welcomeLabel = new javax.swing.JLabel();
        overviewSubtitle = new javax.swing.JLabel();
        summaryPanel = new javax.swing.JPanel();
        salesCard = new javax.swing.JPanel();
        salesCardValue = new javax.swing.JLabel();
        salesCardDetail = new javax.swing.JLabel();
        ordersCard = new javax.swing.JPanel();
        ordersCardValue = new javax.swing.JLabel();
        ordersCardDetail = new javax.swing.JLabel();
        processingCard = new javax.swing.JPanel();
        processingCardValue = new javax.swing.JLabel();
        processingCardDetail = new javax.swing.JLabel();
        pickupCard = new javax.swing.JPanel();
        pickupCardValue = new javax.swing.JLabel();
        pickupCardDetail = new javax.swing.JLabel();
        workflowPanel = new javax.swing.JPanel();
        workflowSteps = new javax.swing.JPanel();
        bookingStep = new javax.swing.JLabel();
        processingStep = new javax.swing.JLabel();
        pickupStep = new javax.swing.JLabel();
        summaryNote = new javax.swing.JLabel();
        refreshSummaryButton = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Laundry Service Management System | Group 4");

        titleLabel.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        titleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        titleLabel.setText("LAUNDRY SERVICE MANAGEMENT SYSTEM");
        titleLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 10, 10));
        getContentPane().add(titleLabel, java.awt.BorderLayout.NORTH);

        navigationPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        navigationPanel.setLayout(new java.awt.GridLayout(6, 1, 0, 8));

        customerFormButton.setText("Customers");
        customerFormButton.addActionListener(this::customerFormButtonActionPerformed);
        navigationPanel.add(customerFormButton);

        serviceFormButton.setText("Services");
        serviceFormButton.addActionListener(this::serviceFormButtonActionPerformed);
        navigationPanel.add(serviceFormButton);

        addOnFormButton.setText("Service Add-ons");
        addOnFormButton.addActionListener(this::addOnFormButtonActionPerformed);
        navigationPanel.add(addOnFormButton);

        orderFormButton.setText("Orders & Billing");
        orderFormButton.addActionListener(this::orderFormButtonActionPerformed);
        navigationPanel.add(orderFormButton);

        processingFormButton.setText("Processing");
        processingFormButton.addActionListener(this::processingFormButtonActionPerformed);
        navigationPanel.add(processingFormButton);

        shopPolicyFormButton.setText("Shop Policies");
        shopPolicyFormButton.addActionListener(this::shopPolicyFormButtonActionPerformed);
        navigationPanel.add(shopPolicyFormButton);

        getContentPane().add(navigationPanel, java.awt.BorderLayout.WEST);

        overviewPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        overviewPanel.setLayout(new java.awt.BorderLayout(0, 12));

        introPanel.setLayout(new java.awt.GridLayout(2, 1, 0, 5));

        welcomeLabel.setText("Daily Summary");
        welcomeLabel.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        introPanel.add(welcomeLabel);

        overviewSubtitle.setText("Select a module to manage laundry records.");
        overviewSubtitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        introPanel.add(overviewSubtitle);

        overviewPanel.add(introPanel, java.awt.BorderLayout.NORTH);

        summaryPanel.setLayout(new java.awt.GridLayout(2, 2, 14, 12));

        salesCard.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Today's sales", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N
        salesCard.setLayout(new java.awt.GridLayout(2, 1, 0, 0));

        salesCardValue.setText("—");
        salesCardValue.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        salesCardValue.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        salesCard.add(salesCardValue);

        salesCardDetail.setText("Sales recorded today");
        salesCardDetail.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        salesCard.add(salesCardDetail);

        summaryPanel.add(salesCard);

        ordersCard.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Today's orders", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N
        ordersCard.setLayout(new java.awt.GridLayout(2, 1, 0, 0));

        ordersCardValue.setText("—");
        ordersCardValue.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        ordersCardValue.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        ordersCard.add(ordersCardValue);

        ordersCardDetail.setText("Orders received today");
        ordersCardDetail.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        ordersCard.add(ordersCardDetail);

        summaryPanel.add(ordersCard);

        processingCard.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "In processing", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N
        processingCard.setLayout(new java.awt.GridLayout(2, 1, 0, 0));

        processingCardValue.setText("—");
        processingCardValue.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        processingCardValue.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        processingCard.add(processingCardValue);

        processingCardDetail.setText("Orders being washed, dried or folded");
        processingCardDetail.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        processingCard.add(processingCardDetail);

        summaryPanel.add(processingCard);

        pickupCard.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Ready for pickup", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N
        pickupCard.setLayout(new java.awt.GridLayout(2, 1, 0, 0));

        pickupCardValue.setText("—");
        pickupCardValue.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        pickupCardValue.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        pickupCard.add(pickupCardValue);

        pickupCardDetail.setText("Orders awaiting collection");
        pickupCardDetail.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        pickupCard.add(pickupCardDetail);

        summaryPanel.add(pickupCard);

        overviewPanel.add(summaryPanel, java.awt.BorderLayout.CENTER);

        workflowPanel.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Laundry Workflow", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14))); // NOI18N
        workflowPanel.setLayout(new java.awt.BorderLayout(0, 8));

        workflowSteps.setLayout(new java.awt.GridLayout(1, 3, 12, 0));

        bookingStep.setText("<html><b>1. Book an order</b><br>Customer, services &amp; billing</html>");
        bookingStep.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        bookingStep.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        workflowSteps.add(bookingStep);

        processingStep.setText("<html><b>2. Process laundry</b><br>Wash, dry &amp; fold</html>");
        processingStep.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        processingStep.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        workflowSteps.add(processingStep);

        pickupStep.setText("<html><b>3. Complete pickup</b><br>Mark ready &amp; claimed</html>");
        pickupStep.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pickupStep.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        workflowSteps.add(pickupStep);

        workflowPanel.add(workflowSteps, java.awt.BorderLayout.CENTER);
        workflowPanel.add(summaryNote, java.awt.BorderLayout.SOUTH);
        refreshSummaryButton.setText("Refresh summary");
        refreshSummaryButton.addActionListener(this::refreshSummaryButtonActionPerformed);
        workflowPanel.add(refreshSummaryButton, java.awt.BorderLayout.NORTH);

        overviewPanel.add(workflowPanel, java.awt.BorderLayout.SOUTH);

        getContentPane().add(overviewPanel, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents
    private void customerFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_customerFormButtonActionPerformed
        new CustomerForm().setVisible(true);
    }//GEN-LAST:event_customerFormButtonActionPerformed
    private void serviceFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_serviceFormButtonActionPerformed
        new ServiceForm().setVisible(true);
    }//GEN-LAST:event_serviceFormButtonActionPerformed
    private void addOnFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addOnFormButtonActionPerformed
        new AddOnForm().setVisible(true);
    }//GEN-LAST:event_addOnFormButtonActionPerformed
    private void orderFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_orderFormButtonActionPerformed
        new OrderForm().setVisible(true);
    }//GEN-LAST:event_orderFormButtonActionPerformed
    private void processingFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_processingFormButtonActionPerformed
        new ProcessingForm().setVisible(true);
    }//GEN-LAST:event_processingFormButtonActionPerformed
    private void shopPolicyFormButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_shopPolicyFormButtonActionPerformed
        new ShopPolicyForm().setVisible(true);
    }//GEN-LAST:event_shopPolicyFormButtonActionPerformed
    private void refreshSummaryButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_refreshSummaryButtonActionPerformed
        refreshSummary();
    }//GEN-LAST:event_refreshSummaryButtonActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton addOnFormButton;
    private javax.swing.JLabel bookingStep;
    private javax.swing.JButton customerFormButton;
    private javax.swing.JPanel introPanel;
    private javax.swing.JPanel navigationPanel;
    private javax.swing.JButton orderFormButton;
    private javax.swing.JPanel ordersCard;
    private javax.swing.JLabel ordersCardDetail;
    private javax.swing.JLabel ordersCardValue;
    private javax.swing.JPanel overviewPanel;
    private javax.swing.JLabel overviewSubtitle;
    private javax.swing.JPanel pickupCard;
    private javax.swing.JLabel pickupCardDetail;
    private javax.swing.JLabel pickupCardValue;
    private javax.swing.JLabel pickupStep;
    private javax.swing.JPanel processingCard;
    private javax.swing.JLabel processingCardDetail;
    private javax.swing.JLabel processingCardValue;
    private javax.swing.JButton processingFormButton;
    private javax.swing.JLabel processingStep;
    private javax.swing.JPanel salesCard;
    private javax.swing.JLabel salesCardDetail;
    private javax.swing.JLabel salesCardValue;
    private javax.swing.JButton serviceFormButton;
    private javax.swing.JButton shopPolicyFormButton;
    private javax.swing.JButton refreshSummaryButton;
    private javax.swing.JLabel summaryNote;
    private javax.swing.JPanel summaryPanel;
    private javax.swing.JLabel titleLabel;
    private javax.swing.JLabel welcomeLabel;
    private javax.swing.JPanel workflowPanel;
    private javax.swing.JPanel workflowSteps;
    // End of variables declaration//GEN-END:variables
}
