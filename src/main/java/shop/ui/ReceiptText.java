package shop.ui;

import bank.model.Money;
import shop.model.Receipt;

/** Plain-text receipt. */
final class ReceiptText {

    private ReceiptText() {
    }

    static String format(String shopName, Receipt receipt) {
        StringBuilder out = new StringBuilder();
        out.append(shopName).append('\n');
        out.append("Receipt ").append(receipt.reference()).append("   ").append(receipt.getDate()).append('\n');
        out.append("Paid from account ").append(receipt.getPaidFromAccount()).append("\n\n");
        out.append(String.format("%-26s %4s %10s %10s%n", "Item", "Qty", "Each", "Total"));
        for (Receipt.Line line : receipt.lines()) {
            out.append(String.format("%-26s %4d %10s %10s%n", clip(line.name(), 26), line.quantity(),
                    Money.format(line.unitPriceIncVat()), Money.format(line.lineTotal())));
        }
        out.append('\n');
        out.append(String.format("%-26s %4s %10s %10s%n", "Total", "", "", Money.format(receipt.total())));
        out.append(String.format("%-26s %4s %10s %10s%n", "(VAT included)", "", "",
                Money.format(receipt.vatTotal())));
        return out.toString();
    }

    private static String clip(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 1) + "~";
    }
}
