package com.parcelship.ui;

import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;

/** The main window with one tab for each part of the work. */
public class MainFrame extends JFrame {

    public MainFrame(CustomerPanel customers, ShipmentPanel shipments, PaymentPanel payments,
            TrackingPanel tracking, ReportPanel reports) {
        super("Parcel Shipping Management System");
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Customers", customers);
        tabs.addTab("Shipments", shipments);
        tabs.addTab("Payments", payments);
        tabs.addTab("Tracking", tracking);
        tabs.addTab("Reports", reports);
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == shipments) {
                shipments.refresh();
            }
        });
        add(tabs);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1100, 680);
        setLocationRelativeTo(null);
    }
}
