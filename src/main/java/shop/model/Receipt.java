package shop.model;

import bank.model.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The record of one completed purchase. */
public class Receipt {

    /** One product line on a receipt. */
    public record Line(int productId, String name, int quantity, BigDecimal unitPriceIncVat, BigDecimal vatIncluded) {
        public BigDecimal lineTotal() {
            return Money.round(unitPriceIncVat.multiply(BigDecimal.valueOf(quantity)));
        }
    }

    private int id;
    private String username;
    private LocalDate date;
    private String paidFromAccount;
    private final List<Line> lines = new ArrayList<>();

    protected Receipt() {
        // for JSON
    }

    public Receipt(int id, String username, LocalDate date, String paidFromAccount, List<Line> lines) {
        this.id = id;
        this.username = username;
        this.date = date;
        this.paidFromAccount = paidFromAccount;
        this.lines.addAll(lines);
    }

    public int getId() {
        return id;
    }

    public String reference() {
        return String.format("R%05d", id);
    }

    public String getUsername() {
        return username;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getPaidFromAccount() {
        return paidFromAccount;
    }

    public List<Line> lines() {
        return Collections.unmodifiableList(lines);
    }

    public BigDecimal total() {
        BigDecimal sum = Money.ZERO;
        for (Line line : lines) {
            sum = sum.add(line.lineTotal());
        }
        return sum;
    }

    public BigDecimal vatTotal() {
        BigDecimal sum = Money.ZERO;
        for (Line line : lines) {
            sum = sum.add(line.vatIncluded().multiply(BigDecimal.valueOf(line.quantity())));
        }
        return Money.round(sum);
    }
}
