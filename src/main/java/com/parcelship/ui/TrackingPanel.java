package com.parcelship.ui;

import com.parcelship.model.Shipment;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.model.TrackingInfo;
import com.parcelship.service.TrackingService;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Shows where a shipment is and moves it to its next stage. */
public class TrackingPanel extends JPanel {

    private final transient TrackingService trackingService;
    private final JTextField trackingField = new JTextField(20);
    private final JTextField receivedByField = new JTextField(20);
    private final JLabel statusLabel = new JLabel("-");
    private final JLabel paymentLabel = new JLabel("-");
    private final JLabel attemptsLabel = new JLabel("-");
    private final JLabel deliveryLabel = new JLabel("-");
    private final DefaultTableModel historyModel = UiSupport.readOnlyModel("From", "To", "Date and time");

    public TrackingPanel(TrackingService trackingService) {
        super(new BorderLayout(8, 8));
        this.trackingService = trackingService;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(createForm(), BorderLayout.NORTH);
        JScrollPane history = new JScrollPane(UiSupport.table(historyModel));
        history.setBorder(BorderFactory.createTitledBorder("Status history"));
        add(history, BorderLayout.CENTER);
    }

    private JPanel createForm() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Shipment"));
        panel.add(UiSupport.form(
                new String[] {"Tracking number", "Status", "Payment", "Failed attempts", "Delivered",
                    "Received by (for delivery)"},
                new JComponent[] {trackingField, statusLabel, paymentLabel, attemptsLabel, deliveryLabel,
                    receivedByField}), BorderLayout.CENTER);
        panel.add(UiSupport.row(
                UiSupport.button("Track", this, this::track),
                UiSupport.button("Move to next status", this, this::advance),
                UiSupport.button("Confirm delivery", this, this::confirmDelivery),
                UiSupport.button("Record failed attempt", this, this::recordFailedAttempt)), BorderLayout.SOUTH);
        return panel;
    }

    private void track() {
        clearResult();
        TrackingInfo info = trackingService.track(trackingField.getText());
        Shipment shipment = info.shipment();
        statusLabel.setText(shipment.status().toString());
        paymentLabel.setText(info.paymentStatus().toString());
        attemptsLabel.setText(String.valueOf(shipment.failedAttempts()));
        if (shipment.deliveredAt() != null) {
            deliveryLabel.setText(UiSupport.show(shipment.deliveredAt()) + ", received by " + shipment.receivedBy());
        }
        for (StatusHistoryEntry entry : info.history()) {
            historyModel.addRow(new Object[] {
                entry.fromStatus() == null ? "-" : entry.fromStatus(),
                entry.toStatus(),
                UiSupport.show(entry.changedAt())});
        }
    }

    private void advance() {
        showChange(trackingService.advance(trackingField.getText()));
    }

    private void confirmDelivery() {
        Shipment shipment = trackingService.confirmDelivery(trackingField.getText(), receivedByField.getText());
        receivedByField.setText("");
        showChange(shipment);
    }

    private void recordFailedAttempt() {
        showChange(trackingService.recordFailedAttempt(trackingField.getText()));
    }

    private void showChange(Shipment shipment) {
        track();
        UiSupport.showInfo(this, shipment.trackingNumber() + " is now " + shipment.status());
    }

    private void clearResult() {
        for (JLabel label : new JLabel[] {statusLabel, paymentLabel, attemptsLabel, deliveryLabel}) {
            label.setText("-");
        }
        historyModel.setRowCount(0);
    }
}
