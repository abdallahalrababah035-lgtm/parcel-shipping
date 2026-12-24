package com.parcelship.ui;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Customer;
import com.parcelship.service.CustomerService;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Registers, finds, updates and deactivates customers. */
public class CustomerPanel extends JPanel {

    private final transient CustomerService customerService;
    private final JTextField nameField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JTextField addressField = new JTextField(24);
    private final JTextField searchField = new JTextField(24);
    private final DefaultTableModel tableModel =
            UiSupport.readOnlyModel("ID", "Name", "Phone", "Address", "Status");
    private final JTable table = UiSupport.table(tableModel);
    private transient List<Customer> shownCustomers = List.of();

    public CustomerPanel(CustomerService customerService) {
        super(new BorderLayout(8, 8));
        this.customerService = customerService;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(createForm(), BorderLayout.NORTH);
        add(createResults(), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> fillForm());
    }

    private JPanel createForm() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Customer details"));
        panel.add(UiSupport.form(
                new String[] {"Name", "Phone", "Address"},
                new JComponent[] {nameField, phoneField, addressField}), BorderLayout.CENTER);
        panel.add(UiSupport.row(
                UiSupport.button("Register", this, this::register),
                UiSupport.button("Update selected", this, this::update),
                UiSupport.button("Deactivate selected", this, this::deactivate),
                UiSupport.button("Clear", this, this::clear)), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createResults() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Find customers"));
        panel.add(UiSupport.row(new JLabel("Name or phone"), searchField,
                UiSupport.button("Search", this, this::search)), BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void register() {
        Customer customer = customerService.register(
                nameField.getText(), phoneField.getText(), addressField.getText());
        show(List.of(customer));
        clear();
        UiSupport.showInfo(this, "Customer registered successfully. ID: " + customer.id());
    }

    private void update() {
        Customer customer = customerService.update(selectedCustomer().id(),
                nameField.getText(), phoneField.getText(), addressField.getText());
        show(List.of(customer));
        clear();
        UiSupport.showInfo(this, "Customer updated successfully");
    }

    private void deactivate() {
        Customer selected = selectedCustomer();
        if (!UiSupport.confirm(this, "Deactivate " + selected.name() + "?")) {
            return;
        }
        show(List.of(customerService.deactivate(selected.id())));
        clear();
        UiSupport.showInfo(this, "Customer deactivated successfully");
    }

    private void search() {
        List<Customer> found = customerService.search(searchField.getText());
        show(found);
        if (found.isEmpty()) {
            UiSupport.showInfo(this, "No customers found");
        }
    }

    private void clear() {
        table.clearSelection();
        nameField.setText("");
        phoneField.setText("");
        addressField.setText("");
    }

    private void show(List<Customer> customers) {
        shownCustomers = customers;
        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[] {
                customer.id(), customer.name(), customer.phone(), customer.address(), customer.status()});
        }
    }

    private void fillForm() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            Customer customer = shownCustomers.get(row);
            nameField.setText(customer.name());
            phoneField.setText(customer.phone());
            addressField.setText(customer.address());
        }
    }

    private Customer selectedCustomer() {
        int row = table.getSelectedRow();
        if (row < 0) {
            throw new ValidationException("Select a customer from the table first");
        }
        return shownCustomers.get(row);
    }
}
