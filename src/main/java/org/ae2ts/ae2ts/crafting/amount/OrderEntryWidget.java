package org.ae2ts.ae2ts.crafting.amount;

public interface OrderEntryWidget {
    void ae2ts$enableOrderEntry();
    String ae2ts$orderText();
    void ae2ts$setOrderText(String text);
    default OrderAmount ae2ts$orderAmount() { return OrderAmount.parse(ae2ts$orderText()); }
}
