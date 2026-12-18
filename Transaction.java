package banktransfer;

import java.time.LocalDateTime;

public class Transaction {

    private final String id;
    private final LocalDateTime time;
    private final String from;
    private final String to;
    private final String amountText;
    private final String status;   // SUCCESS or FAILED
    private final String note;

    public Transaction(String id, String from, String to,
                       String amountText, String status, String note) {
        this.id = id;
        this.time = LocalDateTime.now();
        this.from = from;
        this.to = to;
        this.amountText = amountText;
        this.status = status;
        this.note = note;
    }

    public String getId() { return id; }
    public LocalDateTime getTime() { return time; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getAmountText() { return amountText; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
}
