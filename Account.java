package banktransfer;

public class Account {

    private final String number;
    private final String holder;
    private final String ifsc;
    private final String pin;
    private double balance;
    private int failedAttempts = 0;
    private boolean locked = false;

    public Account(String number, String holder, String ifsc, String pin, double balance) {
        this.number = number;
        this.holder = holder;
        this.ifsc = ifsc;
        this.pin = pin;
        this.balance = balance;
    }

    public String getNumber() { return number; }
    public String getHolder() { return holder; }
    public String getIfsc() { return ifsc; }
    public double getBalance() { return balance; }
    public boolean isLocked() { return locked; }
    public int getFailedAttempts() { return failedAttempts; }

    public boolean checkPin(String entered) {
        return pin.equals(entered);
    }

    public void registerFailedAttempt() {
        failedAttempts++;
        if (failedAttempts >= 3) {
            locked = true;
        }
    }

    public void resetFailedAttempts() {
        failedAttempts = 0;
    }

    public void debit(double amount) {
        balance -= amount;
    }

    public void credit(double amount) {
        balance += amount;
    }
}