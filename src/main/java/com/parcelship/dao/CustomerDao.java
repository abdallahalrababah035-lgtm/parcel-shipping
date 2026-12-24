package com.parcelship.dao;

import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Saves and finds customers. */
public interface CustomerDao {

    /** Saves a new ACTIVE customer and returns its id. */
    long insert(String name, String phone, String address, LocalDateTime createdAt);

    void update(long id, String name, String phone, String address);

    void updateStatus(long id, CustomerStatus status);

    Optional<Customer> findById(long id);

    Optional<Customer> findByPhone(String phone);

    /** Finds customers whose name or phone contains the text. */
    List<Customer> search(String text);
}
