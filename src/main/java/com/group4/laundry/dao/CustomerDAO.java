
package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // ADD CUSTOMER
    public boolean addCustomer(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers "
                   + "(customer_name, contact_number, address) "
                   + "VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, customer.getCustomerName());
            stmt.setString(2, customer.getContactNumber());
            stmt.setString(3, customer.getAddress());

            return stmt.executeUpdate() > 0;
        }
    }

    // GET ALL CUSTOMERS
    public List<Customer> getAllCustomers() throws SQLException {
        List<Customer> customers = new ArrayList<>();

        String sql = "SELECT * FROM customers ORDER BY customer_id";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Customer customer = new Customer(
                    rs.getInt("customer_id"),
                    rs.getString("customer_name"),
                    rs.getString("contact_number"),
                    rs.getString("address")
                );

                customers.add(customer);
            }
        }

        return customers;
    }

    // SEARCH CUSTOMER
    public List<Customer> searchCustomer(String keyword)
            throws SQLException {

        List<Customer> customers = new ArrayList<>();

        String sql = "SELECT * FROM customers "
                   + "WHERE customer_name LIKE ? "
                   + "OR contact_number LIKE ? "
                   + "ORDER BY customer_id";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            stmt.setString(1, search);
            stmt.setString(2, search);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    customers.add(new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("contact_number"),
                        rs.getString("address")
                    ));
                }
            }
        }

        return customers;
    }

    // UPDATE CUSTOMER
    public boolean updateCustomer(Customer customer)
            throws SQLException {

        String sql = "UPDATE customers SET "
                   + "customer_name = ?, "
                   + "contact_number = ?, "
                   + "address = ? "
                   + "WHERE customer_id = ?";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, customer.getCustomerName());
            stmt.setString(2, customer.getContactNumber());
            stmt.setString(3, customer.getAddress());
            stmt.setInt(4, customer.getCustomerId());

            return stmt.executeUpdate() > 0;
        }
    }

    // DELETE CUSTOMER
    public boolean deleteCustomer(int customerId)
            throws SQLException {

        String sql = "DELETE FROM customers WHERE customer_id = ?";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);

            return stmt.executeUpdate() > 0;
        }
    }
}
