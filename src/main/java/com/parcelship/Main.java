package com.parcelship;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqlitePaymentDao;
import com.parcelship.dao.sqlite.SqliteReportDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.dao.sqlite.SqliteStatusHistoryDao;
import com.parcelship.exception.DataAccessException;
import com.parcelship.service.CustomerService;
import com.parcelship.service.PaymentService;
import com.parcelship.service.PricingService;
import com.parcelship.service.ReportService;
import com.parcelship.service.ShipmentLookup;
import com.parcelship.service.ShipmentService;
import com.parcelship.service.TrackingService;
import com.parcelship.ui.CustomerPanel;
import com.parcelship.ui.MainFrame;
import com.parcelship.ui.PaymentPanel;
import com.parcelship.ui.ReportPanel;
import com.parcelship.ui.ShipmentPanel;
import com.parcelship.ui.TrackingPanel;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.nio.file.Path;
import java.time.Clock;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts the application: opens the database, connects the classes and shows the window. */
public final class Main {

    private static final Path DATABASE_FILE = Path.of("parcels.db");

    private Main() {
        // Entry point only
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        useSystemLook();
        try {
            Database database = new Database(DATABASE_FILE);
            Runtime.getRuntime().addShutdownHook(new Thread(database::close));
            createWindow(database).setVisible(true);
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Parcel Shipping", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static MainFrame createWindow(Database database) {
        Clock clock = Clock.systemDefaultZone();
        SqliteCustomerDao customerDao = new SqliteCustomerDao(database);
        SqliteShipmentDao shipmentDao = new SqliteShipmentDao(database);
        SqlitePaymentDao paymentDao = new SqlitePaymentDao(database);
        SqliteStatusHistoryDao historyDao = new SqliteStatusHistoryDao(database);

        ContactValidator contactValidator = new ContactValidator();
        PricingService pricingService = new PricingService(new ParcelValidator());
        ShipmentLookup lookup = new ShipmentLookup(shipmentDao, paymentDao);
        CustomerService customerService = new CustomerService(customerDao, shipmentDao, contactValidator, clock);
        ShipmentService shipmentService = new ShipmentService(shipmentDao, customerDao, paymentDao, historyDao,
                lookup, pricingService, contactValidator, database, clock);
        PaymentService paymentService = new PaymentService(paymentDao, lookup, clock);
        TrackingService trackingService = new TrackingService(shipmentDao, historyDao, lookup,
                contactValidator, database, clock);
        ReportService reportService = new ReportService(new SqliteReportDao(database), clock);

        return new MainFrame(
                new CustomerPanel(customerService),
                new ShipmentPanel(shipmentService),
                new PaymentPanel(paymentService, trackingService),
                new TrackingPanel(trackingService),
                new ReportPanel(reportService));
    }

    private static void useSystemLook() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // The default Java look is used instead
        }
    }
}
