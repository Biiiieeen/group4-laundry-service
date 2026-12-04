package com.group4.laundry.ui;

import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SearchableCustomerComboTest {
    private JComboBox<String> combo;
    private SearchableCustomerCombo search;

    private void setup() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            combo = new JComboBox<>();
            search = new SearchableCustomerCombo(combo);
            search.setCustomers(List.of("3 - ABIGAN, RIZALYN MAE", "8 - AÑONUEVO, KENU", "40 - VILLARAZA, SHANAIAH"));
        });
    }

    private void type(String query) throws Exception {
        SwingUtilities.invokeAndWait(() -> ((JTextField) combo.getEditor().getEditorComponent()).setText(query));
        SwingUtilities.invokeAndWait(() -> { });
    }

    @Test void filtersByPartialNameIgnoringCaseAndKeepsCustomerId() throws Exception {
        setup(); type("shana");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, combo.getItemCount());
            assertEquals("40 - VILLARAZA, SHANAIAH", combo.getItemAt(1));
            assertFalse(search.hasSelectedCustomer());
            combo.setSelectedIndex(1);
            assertTrue(search.hasSelectedCustomer());
        });
        SwingUtilities.invokeAndWait(() -> assertTrue(search.hasSelectedCustomer()));
    }

    @Test void clearsFilterAndRejectsUnmatchedTypedNames() throws Exception {
        setup(); type("not a customer");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, combo.getItemCount());
            assertFalse(search.hasSelectedCustomer());
        });
        type("");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(4, combo.getItemCount());
            assertFalse(search.hasSelectedCustomer());
        });
    }

    @Test void editingSelectedNameCannotSaveTheOldCustomer() throws Exception {
        setup();
        SwingUtilities.invokeAndWait(() -> combo.setSelectedIndex(1));
        type("Kenu");
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(search.hasSelectedCustomer());
            assertEquals("8 - AÑONUEVO, KENU", combo.getItemAt(1));
        });
    }

    @Test void refreshReplacesOptionsWithoutKeepingAStaleSelection() throws Exception {
        setup();
        SwingUtilities.invokeAndWait(() -> {
            combo.setSelectedIndex(1);
            search.setCustomers(List.of("50 - New Customer"));
            assertFalse(search.hasSelectedCustomer());
            assertEquals(2, combo.getItemCount());
        });
    }
}
