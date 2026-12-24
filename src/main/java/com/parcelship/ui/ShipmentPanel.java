package com.parcelship.ui;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.model.PriceBreakdown;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.service.ShipmentService;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Prices, creates, edits and cancels shipments. */
public class ShipmentPanel extends JPanel {

    private final transient ShipmentService shipmentService;
    private final JTextField customerIdField = new JTextField(16);
    private final JTextField receiverNameField = new JTextField(16);
    private final JTextField receiverPhoneField = new JTextField(16);
    private final JTextField receiverAddressField = new JTextField(16);
    private final JTextField weightField = new JTextField(16);
    private final JTextField lengthField = new JTextField(16);
    private final JTextField widthField = new JTextField(16);
    private final JTextField heightField = new JTextField(16);
    private final JTextField distanceField = new JTextField(16);
    private final JComboBox<ServiceType> serviceBox = new JComboBox<>(ServiceType.values());
    private final JCheckBox insuredBox = new JCheckBox("Insure this parcel");
    private final JTextField declaredValueField = new JTextField(16);
    private final JTextArea priceArea = new JTextArea(7, 24);
    private final DefaultTableModel tableModel = UiSupport.readOnlyModel(
            "Tracking number", "Customer ID", "Receiver", "Weight (kg)", "Service", "Total (JOD)", "Status");
    private final JTable table = UiSupport.table(tableModel);
    private transient List<Shipment> shownShipments = List.of();
    private String selectedNumber;
    private boolean loadingTable;

    public ShipmentPanel(ShipmentService shipmentService) {
        super(new BorderLayout(8, 8));
        this.shipmentService = shipmentService;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(createForm(), BorderLayout.WEST);
        add(createList(), BorderLayout.CENTER);
        insuredBox.addActionListener(event -> declaredValueField.setEnabled(insuredBox.isSelected()));
        table.getSelectionModel().addListSelectionListener(event -> selectShipment());
        clear();
    }

    /** Loads the current shipments and keeps the selected one selected. */
    public void refresh() {
        UiSupport.run(this, () -> {
            loadingTable = true;
            try {
                shownShipments = shipmentService.findAll();
                tableModel.setRowCount(0);
                for (Shipment shipment : shownShipments) {
                    addRow(shipment);
                }
            } finally {
                loadingTable = false;
            }
        });
    }

    private JPanel createForm() {
        JPanel form = UiSupport.form(
                new String[] {"Customer ID", "Receiver name", "Receiver phone", "Receiver address",
                    "Weight (kg)", "Length (cm)", "Width (cm)", "Height (cm)", "Distance (km)",
                    "Service", "Insurance", "Declared value (JOD)"},
                new JComponent[] {customerIdField, receiverNameField, receiverPhoneField, receiverAddressField,
                    weightField, lengthField, widthField, heightField, distanceField,
                    serviceBox, insuredBox, declaredValueField});
        JPanel buttons = new JPanel(new GridLayout(0, 2, 6, 6));
        buttons.add(UiSupport.button("Calculate price", this, this::calculatePrice));
        buttons.add(UiSupport.button("Create shipment", this, this::create));
        buttons.add(UiSupport.button("Save changes", this, this::saveChanges));
        buttons.add(UiSupport.button("Cancel shipment", this, this::cancelShipment));
        buttons.add(UiSupport.button("Clear", this, this::clear));

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Shipment details"));
        panel.add(form, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createList() {
        priceArea.setEditable(false);
        priceArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane price = new JScrollPane(priceArea);
        price.setBorder(BorderFactory.createTitledBorder("Price"));
        JScrollPane list = new JScrollPane(table);
        list.setBorder(BorderFactory.createTitledBorder("All shipments (select one to edit or cancel)"));

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(list, BorderLayout.CENTER);
        panel.add(price, BorderLayout.SOUTH);
        return panel;
    }

    private void calculatePrice() {
        showPrice(shipmentService.quote(readForm()));
    }

    private void create() {
        ShipmentRequest request = readForm();
        PriceBreakdown price = shipmentService.quote(request);
        Shipment shipment = shipmentService.create(request);
        clear();
        showPrice(price);
        refresh();
        UiSupport.showInfo(this, "Shipment created. Tracking number: " + shipment.trackingNumber()
                + ", total: " + shipment.total() + " JOD");
    }

    private void saveChanges() {
        Shipment shipment = shipmentService.editUnpaid(requireSelected(), readForm());
        clear();
        refresh();
        UiSupport.showInfo(this, shipment.trackingNumber() + " updated. New total: "
                + shipment.total() + " JOD");
    }

    private void cancelShipment() {
        String number = requireSelected();
        String reason = JOptionPane.showInputDialog(this, "Why is " + number + " cancelled?");
        if (reason == null) {
            return;
        }
        BigDecimal refund = shipmentService.cancel(number, reason);
        clear();
        refresh();
        UiSupport.showInfo(this, number + " cancelled. Refund: " + refund + " JOD");
    }

    private void clear() {
        selectedNumber = null;
        table.clearSelection();
        for (JTextField field : List.of(customerIdField, receiverNameField, receiverPhoneField,
                receiverAddressField, weightField, lengthField, widthField, heightField,
                distanceField, declaredValueField)) {
            field.setText("");
        }
        serviceBox.setSelectedItem(ServiceType.STANDARD);
        setInsured(false);
        priceArea.setText("");
    }

    private ShipmentRequest readForm() {
        Parcel parcel = new Parcel(
                UiSupport.readDecimal(weightField.getText(), "Weight"),
                UiSupport.readWholeNumber(lengthField.getText(), "Length"),
                UiSupport.readWholeNumber(widthField.getText(), "Width"),
                UiSupport.readWholeNumber(heightField.getText(), "Height"));
        boolean insured = insuredBox.isSelected();
        return new ShipmentRequest(
                UiSupport.readWholeNumber(customerIdField.getText(), "Customer ID"),
                receiverNameField.getText(),
                receiverPhoneField.getText(),
                receiverAddressField.getText(),
                parcel,
                UiSupport.readWholeNumber(distanceField.getText(), "Distance"),
                (ServiceType) serviceBox.getSelectedItem(),
                insured,
                insured ? UiSupport.readDecimal(declaredValueField.getText(), "Declared value") : null);
    }

    private void showPrice(PriceBreakdown price) {
        priceArea.setText(String.join("\n",
                priceLine("Base price", price.basePrice()),
                priceLine("Distance", price.distanceSurcharge()),
                priceLine("Oversize", price.oversizeSurcharge()),
                priceLine("After service type", price.priceAfterService()),
                String.format("%-20s %9d%%", "Loyalty discount", price.discountPercent()),
                priceLine("Insurance", price.insuranceFee()),
                priceLine("TOTAL (JOD)", price.total())));
    }

    private String priceLine(String label, BigDecimal amount) {
        return String.format("%-20s %10s", label, amount);
    }

    private void addRow(Shipment shipment) {
        ShipmentRequest details = shipment.details();
        tableModel.addRow(new Object[] {shipment.trackingNumber(), details.customerId(), details.receiverName(),
            details.parcel().weightKg(), details.serviceType(), shipment.total(), shipment.status()});
        if (shipment.trackingNumber().equals(selectedNumber)) {
            int row = tableModel.getRowCount() - 1;
            table.setRowSelectionInterval(row, row);
        }
    }

    private void selectShipment() {
        int row = table.getSelectedRow();
        if (loadingTable || row < 0) {
            return;
        }
        Shipment shipment = shownShipments.get(row);
        ShipmentRequest details = shipment.details();
        selectedNumber = shipment.trackingNumber();
        customerIdField.setText(String.valueOf(details.customerId()));
        receiverNameField.setText(details.receiverName());
        receiverPhoneField.setText(details.receiverPhone());
        receiverAddressField.setText(details.receiverAddress());
        weightField.setText(details.parcel().weightKg().toString());
        lengthField.setText(String.valueOf(details.parcel().lengthCm()));
        widthField.setText(String.valueOf(details.parcel().widthCm()));
        heightField.setText(String.valueOf(details.parcel().heightCm()));
        distanceField.setText(String.valueOf(details.distanceKm()));
        serviceBox.setSelectedItem(details.serviceType());
        setInsured(details.insured());
        declaredValueField.setText(details.insured() ? details.declaredValue().toString() : "");
        priceArea.setText("");
    }

    private void setInsured(boolean insured) {
        insuredBox.setSelected(insured);
        declaredValueField.setEnabled(insured);
    }

    private String requireSelected() {
        if (selectedNumber == null) {
            throw new ValidationException("Select a shipment from the table first");
        }
        return selectedNumber;
    }
}
