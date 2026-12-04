
package com.group4.laundry.service;

import com.group4.laundry.dao.CustomerDAO;
import com.group4.laundry.model.Customer;

import java.sql.SQLException;
import java.util.List;

public class CustomerService {

    private final CustomerDAO customerDAO;

    public CustomerService() {
        this.customerDAO = new CustomerDAO();
    }

    // VALIDATE CUSTOMER INFORMATION
    private void validateCustomer(Customer customer) {

        if (customer == null) {
            throw new IllegalArgumentException(
                "Customer information is required."
            );
        }

        if (customer.getCustomerName() == null
                || customer.getCustomerName().isBlank()) {
            throw new IllegalArgumentException(
                "Customer name is required."
            );
        }

        if (customer.getCustomerName().length() > 100) {
            throw new IllegalArgumentException(
                "Customer name must not exceed 100 characters."
            );
        }

        if (customer.getContactNumber() != null
                && customer.getContactNumber().length() > 20) {
            throw new IllegalArgumentException(
                "Contact number must not exceed 20 characters."
            );
        }

        if (customer.getAddress() != null
                && customer.getAddress().length() > 255) {
            throw new IllegalArgumentException(
                "Address must not exceed 255 characters."
            );
        }
    }

    // ADD CUSTOMER
    public boolean addCustomer(Customer customer)
            throws SQLException {

        validateCustomer(customer);
        return customerDAO.addCustomer(customer);
    }

    // GET ALL CUSTOMERS
    public List<Customer> getAllCustomers()
            throws SQLException {

        return customerDAO.getAllCustomers();
    }

    // SEARCH CUSTOMER
    public List<Customer> searchCustomer(String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            return getAllCustomers();
        }

        return customerDAO.searchCustomer(keyword.trim());
    }

    // UPDATE CUSTOMER
    public boolean updateCustomer(Customer customer)
            throws SQLException {

        validateCustomer(customer);

        if (customer.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                "Invalid customer ID."
            );
        }

        return customerDAO.updateCustomer(customer);
    }

    // DELETE CUSTOMER
    public boolean deleteCustomer(int customerId)
            throws SQLException {

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                "Invalid customer ID."
            );
        }

        return customerDAO.deleteCustomer(customerId);
    }
}
