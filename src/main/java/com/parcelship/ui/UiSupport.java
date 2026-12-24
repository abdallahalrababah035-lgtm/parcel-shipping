package com.parcelship.ui;

import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.DataAccessException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Small helpers shared by the screens: layout, reading typed values and showing messages. */
final class UiSupport {

    private static final String TITLE = "Parcel Shipping";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private UiSupport() {
        // Static methods only
    }

    /** Runs a button action and shows any expected error as a message. */
    static void run(Component parent, Runnable action) {
        try {
            action.run();
        } catch (ValidationException | NotFoundException | BusinessRuleException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), TITLE, JOptionPane.WARNING_MESSAGE);
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), TITLE, JOptionPane.ERROR_MESSAGE);
        }
    }

    static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE, JOptionPane.INFORMATION_MESSAGE);
    }

    static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, TITLE, JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    static JButton button(String text, Component parent, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> run(parent, action));
        return button;
    }

    static JPanel row(JComponent... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent component : components) {
            row.add(component);
        }
        return row;
    }

    /** Places each label beside its field, one pair per line. */
    static JPanel form(String[] labels, JComponent[] fields) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints position = new GridBagConstraints();
        position.insets = new Insets(4, 6, 4, 6);
        position.anchor = GridBagConstraints.WEST;
        position.fill = GridBagConstraints.HORIZONTAL;
        for (int line = 0; line < labels.length; line++) {
            position.gridy = line;
            position.gridx = 0;
            position.weightx = 0;
            form.add(new JLabel(labels[line]), position);
            position.gridx = 1;
            position.weightx = 1;
            form.add(fields[line], position);
        }
        return form;
    }

    static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    static BigDecimal readDecimal(String text, String label) {
        String cleaned = text.trim();
        if (!cleaned.matches("-?[0-9]{1,9}([.][0-9]{1,9})?")) {
            throw new ValidationException(label + " must be a number");
        }
        return new BigDecimal(cleaned);
    }

    static int readWholeNumber(String text, String label) {
        String cleaned = text.trim();
        if (!cleaned.matches("-?[0-9]{1,9}")) {
            throw new ValidationException(label + " must be a whole number");
        }
        return Integer.parseInt(cleaned);
    }

    static LocalDate readDate(String text, String label) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + " must look like 2026-12-31");
        }
    }

    static String show(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME);
    }
}
