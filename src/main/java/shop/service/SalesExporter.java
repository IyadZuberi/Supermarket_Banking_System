package shop.service;

import shop.model.Receipt;

import java.util.List;

/** Turns receipts into CSV that opens in a spreadsheet, one row per product line. */
public final class SalesExporter {

    private SalesExporter() {
    }

    public static String toCsv(List<Receipt> receipts) {
        StringBuilder out = new StringBuilder();
        out.append("Receipt,Date,Customer,Product,Quantity,Unit price,Line total\r\n");
        for (Receipt receipt : receipts) {
            for (Receipt.Line line : receipt.lines()) {
                out.append(receipt.reference()).append(',')
                        .append(receipt.getDate()).append(',')
                        .append(escape(receipt.getUsername())).append(',')
                        .append(escape(line.name())).append(',')
                        .append(line.quantity()).append(',')
                        .append(line.unitPriceIncVat().toPlainString()).append(',')
                        .append(line.lineTotal().toPlainString()).append("\r\n");
            }
        }
        return out.toString();
    }

    static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
