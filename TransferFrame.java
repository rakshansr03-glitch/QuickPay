package banktransfer;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class TransferFrame extends JFrame {

    private static final Color NAVY = new Color(15, 32, 67);
    private static final Color BLUE = new Color(41, 98, 255);
    private static final Color GREEN = new Color(0, 150, 90);
    private static final Color RED = new Color(200, 40, 50);
    private static final Color BG = new Color(240, 244, 250);
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("dd MMM, hh:mm:ss a");

    private final BankService service = new BankService();

    private final AccountCard card1 = new AccountCard(new Color(41, 98, 255), new Color(20, 50, 140));
    private final AccountCard card2 = new AccountCard(new Color(0, 160, 120), new Color(0, 90, 80));

    private final JTextField fromField = new JTextField(14);
    private final JPasswordField pinField = new JPasswordField(14);
    private final JTextField toField = new JTextField(14);
    private final JTextField ifscField = new JTextField(14);
    private final JTextField amountField = new JTextField(14);
    private final JTextField remarkField = new JTextField(14);
    private final JLabel beneficiaryLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel("Ready. Enter transfer details.");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Txn ID", "Time", "From", "To", "Amount (Rs.)", "Status", "Note"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public TransferFrame() {
        setTitle("QuickPay - Secure Fund Transfer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 12));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        center.add(buildCards(), BorderLayout.NORTH);
        center.add(buildForm(), BorderLayout.CENTER);
        center.add(buildHistory(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        statusLabel.setOpaque(true);
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        statusLabel.setBackground(Color.WHITE);
        add(statusLabel, BorderLayout.SOUTH);

        refreshCards();
        setSize(980, 760);
        setLocationRelativeTo(null);
    }

    // ---------- UI building ----------
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, NAVY, getWidth(), 0, BLUE));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("QuickPay  |  Secure Fund Transfer");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Instant transfers between your accounts with full validation");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(200, 215, 255));

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(title);
        text.add(sub);
        header.add(text, BorderLayout.WEST);
        return header;
    }

    private JPanel buildCards() {
        JPanel p = new JPanel(new GridLayout(1, 2, 20, 0));
        p.setOpaque(false);
        p.add(card1);
        p.add(card2);
        p.setPreferredSize(new Dimension(100, 130));
        return p;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 222, 235)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        addField(form, c, "From Account No.", fromField, 0, 0);
        addField(form, c, "PIN", pinField, 1, 0);
        addField(form, c, "To Account No.", toField, 0, 1);
        addField(form, c, "Receiver IFSC", ifscField, 1, 1);
        addField(form, c, "Amount (Rs.)", amountField, 0, 2);
        addField(form, c, "Remark (optional)", remarkField, 1, 2);

        beneficiaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        c.gridx = 0; c.gridy = 3; c.gridwidth = 4;
        form.add(beneficiaryLabel, c);

        // Buttons
        JButton transferBtn = styledButton("Transfer Money", GREEN);
        JButton clearBtn = styledButton("Clear", new Color(110, 120, 140));
        JButton demoBtn = styledButton("Fill Demo", BLUE);
        JButton resetBtn = styledButton("Reset Demo Data", RED);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btns.setOpaque(false);
        btns.add(transferBtn);
        btns.add(demoBtn);
        btns.add(clearBtn);
        btns.add(resetBtn);
        c.gridy = 4;
        form.add(btns, c);

        // ---------- Event handlers ----------
        transferBtn.addActionListener(e -> doTransfer());
        amountField.addActionListener(e -> doTransfer());   // Enter key
        clearBtn.addActionListener(e -> clearForm());
        demoBtn.addActionListener(e -> fillDemo());
        resetBtn.addActionListener(e -> resetAll());

        toField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateBeneficiary(); }
            public void removeUpdate(DocumentEvent e) { updateBeneficiary(); }
            public void changedUpdate(DocumentEvent e) { updateBeneficiary(); }
        });
        return form;
    }

    private void addField(JPanel p, GridBagConstraints c, String label,
                          JComponent field, int col, int row) {
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        c.gridwidth = 1;
        c.gridx = col * 2; c.gridy = row; c.weightx = 0;
        p.add(l, c);
        c.gridx = col * 2 + 1; c.weightx = 1;
        p.add(field, c);
    }

    private JButton styledButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(160, 38));
        return b;
    }

    private JScrollPane buildHistory() {
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                String status = String.valueOf(t.getValueAt(row, 5));
                if (!sel) {
                    setForeground(status.equals("SUCCESS") ? new Color(0, 110, 60) : RED);
                    setBackground(status.equals("SUCCESS")
                            ? new Color(232, 248, 238) : new Color(253, 235, 236));
                }
                return this;
            }
        });
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createTitledBorder("Transaction History"));
        sp.setPreferredSize(new Dimension(100, 170));
        return sp;
    }

    // ---------- Actions ----------
    private void doTransfer() {
        String from = fromField.getText();
        String pin = new String(pinField.getPassword());
        String to = toField.getText();
        String ifsc = ifscField.getText();
        String amount = amountField.getText();

        try {
            double amt = service.validate(from, pin, to, ifsc, amount);

            String summary = "From      : " + from.trim() + "  (" + service.getHolderName(from) + ")"
                    + "\nTo        : " + to.trim() + "  (" + service.getHolderName(to) + ")"
                    + "\nAmount    : Rs. " + String.format("%.2f", amt)
                    + "\n\nDo you want to proceed?";
            int choice = JOptionPane.showConfirmDialog(this, summary,
                    "Confirm Transfer", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                setStatus("Transfer cancelled by user.", false);
                loadHistory();
                return;
            }

            Transaction t = service.transfer(from, pin, to, ifsc, amount, remarkField.getText());
            showReceipt(t);
            setStatus("Transfer successful. Ref: " + t.getId(), true);
            clearForm();
        } catch (TransferException ex) {
            setStatus(ex.getMessage(), false);
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Transfer Failed", JOptionPane.ERROR_MESSAGE);
        }
        pinField.setText("");
        refreshCards();
        loadHistory();
    }

    private void showReceipt(Transaction t) {
        String r = "      TRANSFER SUCCESSFUL\n"
                + "-----------------------------------\n"
                + "Reference : " + t.getId()
                + "\nDate/Time : " + t.getTime().format(TIME_FMT)
                + "\nFrom      : " + t.getFrom() + " (" + service.getHolderName(t.getFrom()) + ")"
                + "\nTo        : " + t.getTo() + " (" + service.getHolderName(t.getTo()) + ")"
                + "\nAmount    : Rs. " + t.getAmountText()
                + "\nNote      : " + t.getNote()
                + "\n-----------------------------------\nThank you for using QuickPay!";
        JTextArea area = new JTextArea(r);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, area, "Receipt", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateBeneficiary() {
        String name = service.getHolderName(toField.getText());
        if (name != null) {
            beneficiaryLabel.setForeground(GREEN);
            beneficiaryLabel.setText("Beneficiary: " + name);
        } else if (toField.getText().trim().length() >= 9) {
            beneficiaryLabel.setForeground(RED);
            beneficiaryLabel.setText("No account found with this number");
        } else {
            beneficiaryLabel.setText(" ");
        }
    }

    private void fillDemo() {
        fromField.setText("100200300");
        pinField.setText("1234");
        toField.setText("400500600");
        ifscField.setText("QPAY0001002");
        amountField.setText("2500");
        remarkField.setText("Rent share");
        setStatus("Demo data filled. Click Transfer Money.", true);
    }

    private void clearForm() {
        fromField.setText("");
        pinField.setText("");
        toField.setText("");
        ifscField.setText("");
        amountField.setText("");
        remarkField.setText("");
        beneficiaryLabel.setText(" ");
    }

    private void resetAll() {
        service.reset();
        clearForm();
        refreshCards();
        loadHistory();
        setStatus("Demo data has been reset.", true);
    }

    private void setStatus(String msg, boolean ok) {
        statusLabel.setText((ok ? "OK:  " : "ERROR:  ") + msg);
        statusLabel.setForeground(ok ? new Color(0, 110, 60) : RED);
    }

    private void refreshCards() {
        List<Account> list = service.getAccounts();
        card1.show(list.get(0));
        card2.show(list.get(1));
    }

    private void loadHistory() {
        tableModel.setRowCount(0);
        List<Transaction> list = service.getHistory();
        for (int i = list.size() - 1; i >= 0; i--) {   // newest first
            Transaction t = list.get(i);
            tableModel.addRow(new Object[]{
                t.getId(), t.getTime().format(TIME_FMT), t.getFrom(), t.getTo(),
                t.getAmountText(), t.getStatus(), t.getNote()
            });
        }
    }

    // ---------- Custom bank card component ----------
    private static class AccountCard extends JPanel {

        private final Color c1;
        private final Color c2;
        private final JLabel holder = new JLabel();
        private final JLabel number = new JLabel();
        private final JLabel ifsc = new JLabel();
        private final JLabel balance = new JLabel();

        AccountCard(Color c1, Color c2) {
            this.c1 = c1;
            this.c2 = c2;
            setOpaque(false);
            setLayout(new GridLayout(4, 1));
            setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
            for (JLabel l : new JLabel[]{holder, number, ifsc, balance}) {
                l.setForeground(Color.WHITE);
                add(l);
            }
            holder.setFont(new Font("Segoe UI", Font.BOLD, 18));
            number.setFont(new Font("Monospaced", Font.BOLD, 15));
            ifsc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            balance.setFont(new Font("Segoe UI", Font.BOLD, 22));
        }

        void show(Account a) {
            holder.setText(a.getHolder() + (a.isLocked() ? "  [LOCKED]" : ""));
            number.setText("A/C  " + a.getNumber());
            ifsc.setText("IFSC  " + a.getIfsc());
            balance.setText("Rs. " + String.format("%,.2f", a.getBalance()));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g2.setColor(new Color(255, 255, 255, 35));
            g2.fillOval(getWidth() - 110, -40, 160, 160);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}