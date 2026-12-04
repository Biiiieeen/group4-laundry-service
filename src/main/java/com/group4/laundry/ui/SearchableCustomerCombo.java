package com.group4.laundry.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Filters loaded customers while requiring a real selection before saving. */
final class SearchableCustomerCombo {
    private final JComboBox<String> combo;
    private final JTextField editor;
    private List<String> customers = List.of();
    private boolean updating;
    private long revision;

    SearchableCustomerCombo(JComboBox<String> combo) {
        this.combo = combo;
        combo.setEditable(true);
        combo.setMaximumRowCount(10);
        editor = (JTextField) combo.getEditor().getEditorComponent();
        editor.setToolTipText("Type part of a customer name, then select a match");
        editor.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { changed(); }
            public void removeUpdate(DocumentEvent e) { changed(); }
            public void changedUpdate(DocumentEvent e) { changed(); }
        });
    }

    void setCustomers(List<String> customers) {
        this.customers = List.copyOf(customers);
        ++revision;
        filter("");
    }

    boolean hasSelectedCustomer() {
        Object selected = combo.getSelectedItem();
        return combo.getSelectedIndex() > 0 && selected != null
                && customers.contains(selected)
                && selected.equals(editor.getText());
    }

    private void changed() {
        if (updating) return;
        long request = ++revision;
        SwingUtilities.invokeLater(() -> {
            if (request != revision || hasSelectedCustomer()) return;
            filter(editor.getText());
        });
    }

    private void filter(String query) {
        updating = true;
        int caret = editor.getCaretPosition();
        try {
            List<String> matches = new ArrayList<>();
            matches.add("Select Customer");
            String search = query.strip().toLowerCase(Locale.ROOT);
            for (String customer : customers) {
                if (customer.toLowerCase(Locale.ROOT).contains(search)) matches.add(customer);
            }
            combo.setModel(new DefaultComboBoxModel<>(matches.toArray(String[]::new)));
            combo.setSelectedIndex(-1);
            editor.setText(query);
            editor.setCaretPosition(Math.min(caret, query.length()));
            if (combo.isShowing() && editor.isFocusOwner()) combo.setPopupVisible(matches.size() > 1);
        } finally {
            updating = false;
        }
    }
}
