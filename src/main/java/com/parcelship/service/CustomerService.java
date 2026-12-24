package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.CustomerDao;
import com.parcelship.dao.ShipmentDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import com.parcelship.validation.ContactValidator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Registers, updates, finds and deactivates customers. */
public class CustomerService {

    private final CustomerDao customerDao;
    private final ShipmentDao shipmentDao;
    private final ContactValidator contactValidator;
    private final Clock clock;

    public CustomerService(CustomerDao customerDao, ShipmentDao shipmentDao,
            ContactValidator contactValidator, Clock clock) {
        this.customerDao = customerDao;
        this.shipmentDao = shipmentDao;
        this.contactValidator = contactValidator;
        this.clock = clock;
    }

    /** REQ-001 */
    public Customer register(String name, String phone, String address) {
        String validName = contactValidator.validateName(name);
        String validPhone = contactValidator.validatePhone(phone);
        String validAddress = contactValidator.validateAddress(address);
        if (customerDao.findByPhone(validPhone).isPresent()) {
            throw phoneAlreadyExists();
        }
        long id = customerDao.insert(validName, validPhone, validAddress, LocalDateTime.now(clock));
        return find(id);
    }

    /** REQ-002: a customer may keep the same phone number. */
    public Customer update(long id, String name, String phone, String address) {
        find(id);
        String validName = contactValidator.validateName(name);
        String validPhone = contactValidator.validatePhone(phone);
        String validAddress = contactValidator.validateAddress(address);
        Optional<Customer> phoneOwner = customerDao.findByPhone(validPhone);
        if (phoneOwner.isPresent() && phoneOwner.get().id() != id) {
            throw phoneAlreadyExists();
        }
        customerDao.update(id, validName, validPhone, validAddress);
        return find(id);
    }

    /** REQ-003 */
    public List<Customer> search(String text) {
        String validText = contactValidator.validateText(text, "Search text",
                BusinessRules.SEARCH_MIN_LENGTH, BusinessRules.SEARCH_MAX_LENGTH);
        return customerDao.search(validText);
    }

    /** REQ-004 */
    public Customer deactivate(long id) {
        Customer customer = find(id);
        if (!customer.isActive()) {
            throw new BusinessRuleException("Customer is already inactive");
        }
        if (shipmentDao.countActiveByCustomer(id) > 0) {
            throw new BusinessRuleException("Customer has active shipments");
        }
        customerDao.updateStatus(id, CustomerStatus.INACTIVE);
        return find(id);
    }

    private Customer find(long id) {
        return customerDao.findById(id).orElseThrow(() -> new NotFoundException("Customer not found"));
    }

    private BusinessRuleException phoneAlreadyExists() {
        return new BusinessRuleException("Phone number already exists");
    }
}
