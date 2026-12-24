package com.parcelship.dao;

import com.parcelship.model.StatusHistoryEntry;
import java.util.List;

/** Keeps every status change of a shipment. */
public interface StatusHistoryDao {

    void insert(StatusHistoryEntry entry);

    /** The changes of one shipment, oldest first. */
    List<StatusHistoryEntry> findByShipmentId(long shipmentId);
}
