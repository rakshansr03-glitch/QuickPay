package banktransfer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BankService {

    public static final double PER_TRANSFER_LIMIT = 50000;
    public static final double MIN_BALANCE = 500;

    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private final List<Transaction> history = new ArrayList<>();
    private int nextTxn = 1001;

    public BankService() {
        loadAccounts();
    }

    private void loadAccounts() {
        accounts.clear();
        accounts.put("100200300",
                new Account("100200300", "Rahul Sharma", "QPAY0001001", "1234", 25000));
        accounts.put("400500600",
                new Account("400500600", "Priya Nair", "QPAY0001002", "5678", 12000));
    }

    public void reset() {
        loadAccounts();
        history.clear();
        nextTxn = 1001;
    }

    public List<Account> getAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public List<Transaction> getHistory() {
        return history;
    }

    public String getHolderName(String number) {
        Account a = accounts.get(number.trim());
        return a == null ? null : a.getHolder();
    }

    /** Validates everything. Logs a FAILED entry if validation fails. */
    public double validate(String fromNo, String pin, String toNo,
                           String ifsc, String amountText) throws TransferException {
        try {
            return check(fromNo.trim(), pin, toNo.trim(), ifsc.trim(), amountText.trim());
        } catch (TransferException e) {
            history.add(new Transaction("TXN" + (nextTxn++), fromNo.trim(), toNo.trim(),
                    amountText.trim(), "FAILED", e.getMessage()));
            throw e;
        }
    }

    private double check(String fromNo, String pin, String toNo,
                         String ifsc, String amountText) throws TransferException {
        // 1. Sender
        if (!fromNo.matches("\\d{9}")) {
            throw new TransferException("Sender account number must be 9 digits.");
        }
        Account from = accounts.get(fromNo);
        if (from == null) {
            throw new TransferException("Sender account not found.");
        }
        if (from.isLocked()) {
            throw new TransferException("Sender account is LOCKED after 3 wrong PIN attempts.");
        }
        if (pin.isEmpty()) {
            throw new TransferException("Please enter your PIN.");
        }
        if (!from.checkPin(pin)) {
            from.registerFailedAttempt();
            if (from.isLocked()) {
                throw new TransferException("Incorrect PIN. Account has been LOCKED.");
            }
            throw new TransferException("Incorrect PIN. Attempts left: "
                    + (3 - from.getFailedAttempts()));
        }
        from.resetFailedAttempts();

        // 2. Receiver
        if (!toNo.matches("\\d{9}")) {
            throw new TransferException("Receiver account number must be 9 digits.");
        }
        Account to = accounts.get(toNo);
        if (to == null) {
            throw new TransferException("Receiver account not found.");
        }
        if (to == from) {
            throw new TransferException("Sender and receiver cannot be the same account.");
        }
        if (!to.getIfsc().equalsIgnoreCase(ifsc)) {
            throw new TransferException("IFSC code does not match the receiver account.");
        }

        // 3. Amount
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            throw new TransferException("Enter a valid amount.");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new TransferException("Amount must be greater than zero.");
        }
        amount = Math.round(amount * 100.0) / 100.0;
        if (amount > PER_TRANSFER_LIMIT) {
            throw new TransferException("Limit exceeded. Maximum per transfer is Rs. "
                    + String.format("%.2f", PER_TRANSFER_LIMIT));
        }
        if (from.getBalance() - amount < MIN_BALANCE) {
            throw new TransferException("Insufficient balance. You can transfer up to Rs. "
                    + String.format("%.2f", Math.max(0, from.getBalance() - MIN_BALANCE))
                    + " (minimum balance Rs. " + (int) MIN_BALANCE + ").");
        }
        return amount;
    }

    /** Validates again, then performs the transfer. */
    public Transaction transfer(String fromNo, String pin, String toNo,
                                String ifsc, String amountText, String remark)
            throws TransferException {
        double amount = validate(fromNo, pin, toNo, ifsc, amountText);
        Account from = accounts.get(fromNo.trim());
        Account to = accounts.get(toNo.trim());

        from.debit(amount);
        to.credit(amount);

        String note = (remark == null || remark.trim().isEmpty()) ? "Fund transfer" : remark.trim();
        Transaction t = new Transaction("TXN" + (nextTxn++), from.getNumber(), to.getNumber(),
                String.format("%.2f", amount), "SUCCESS", note);
        history.add(t);
        return t;
    }
}
}
