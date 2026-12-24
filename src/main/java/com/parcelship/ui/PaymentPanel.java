package com.parcelship.ui;

import com.parcelship.model.Payment;
import com.parcelship.model.TrackingInfo;
import com.parcelship.service.PaymentService;
import com.parcelship.service.TrackingService;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Shows what a shipment costs and records its cash payment. */
public class PaymentPanel extends JPanel {

    private final transient PaymentService paymentService;
    private final transient TrackingService trackingService;
    private final JTextField trackingField = new JTextField(20);
    private final JTextField amountField = new JTextField(20);
    private final JLabel totalLabel = new JLabel("-");
    private final JLabel statusLabel = new JLabel("-");
    private final JLabel changeLabel = new JLabel("-");

    public PaymentPanel(PaymentService paymentService, TrackingService trackingService) {
        super(new BorderLayout());
        this.paymentService = paymentService;
        this.trackingService = trackingService;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Cash payment"));
        panel.add(UiSupport.form(
                new String[] {"Tracking number", "Total (JOD)", "Payment status",
                    "Amount received (JOD)", "Change (JOD)"},
                new JComponent[] {trackingField, totalLabel, statusLabel, amountField, changeLabel}),
                BorderLayout.CENTER);
        panel.add(UiSupport.row(
                UiSupport.button("Find shipment", this, this::findShipment),
                UiSupport.button("Record payment", this, this::recordPayment)), BorderLayout.SOUTH);
        add(panel, BorderLayout.NORTH);
    }

    private void findShipment() {
        clearResult();
        TrackingInfo info = trackingService.track(trackingField.getText());
        totalLabel.setText(info.shipment().total().toString());
        statusLabel.setText(info.paymentStatus().toString());
    }

    private void recordPayment() {
        clearResult();
        Payment payment = paymentService.pay(trackingField.getText(),
                UiSupport.readDecimal(amountField.getText(), "Amount received"));
        totalLabel.setText(payment.amountDue().toString());
        statusLabel.setText(payment.status().toString());
        changeLabel.setText(payment.change().toString());
        amountField.setText("");
        UiSupport.showInfo(this, "Payment recorded. Change: " + payment.change() + " JOD");
    }

    private void clearResult() {
        totalLabel.setText("-");
        statusLabel.setText("-");
        changeLabel.setText("-");
    }
}
