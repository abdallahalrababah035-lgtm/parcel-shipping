package com.parcelship.ui;

import com.parcelship.model.PeriodReport;
import com.parcelship.service.ReportService;
import java.awt.BorderLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Shows shipment and revenue totals for a period. */
public class ReportPanel extends JPanel {

    private final transient ReportService reportService;
    private final JTextField fromField = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 20);
    private final JTextField toField = new JTextField(LocalDate.now().toString(), 20);
    private final JLabel createdLabel = new JLabel("-");
    private final JLabel deliveredLabel = new JLabel("-");
    private final JLabel revenueLabel = new JLabel("-");

    public ReportPanel(ReportService reportService) {
        super(new BorderLayout());
        this.reportService = reportService;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Period report (1 to 31 days)"));
        panel.add(UiSupport.form(
                new String[] {"From (yyyy-mm-dd)", "To (yyyy-mm-dd)", "Shipments created",
                    "Shipments delivered", "Revenue (JOD)"},
                new JComponent[] {fromField, toField, createdLabel, deliveredLabel, revenueLabel}),
                BorderLayout.CENTER);
        panel.add(UiSupport.row(UiSupport.button("Generate report", this, this::generate)), BorderLayout.SOUTH);
        add(panel, BorderLayout.NORTH);
    }

    private void generate() {
        createdLabel.setText("-");
        deliveredLabel.setText("-");
        revenueLabel.setText("-");
        PeriodReport report = reportService.generate(
                UiSupport.readDate(fromField.getText(), "From date"),
                UiSupport.readDate(toField.getText(), "To date"));
        createdLabel.setText(String.valueOf(report.createdShipments()));
        deliveredLabel.setText(String.valueOf(report.deliveredShipments()));
        revenueLabel.setText(report.revenue().toString());
    }
}
