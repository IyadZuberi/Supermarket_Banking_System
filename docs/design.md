# Design

## Layers
```
Swing screens (shop.ui)      show data, collect input, report errors
        |
Shop (shop.service)          every business rule: pricing, stock, orders, checkout, sign-in
        |
Bank (bank.service)          customers, accounts, transfers, interest and fees
        |
Model and storage            Product, Account, Order, Receipt ... saved as JSON (bank.store)
```
The screens never decide anything. They call `Shop`, and show either the result or the `BankException` message it throws, so every rule can be tested without a window.

## Classes
```mermaid
classDiagram
    class Product {
        <<abstract>>
        id, name, description
        costPrice, priceExVat
        stock, minStock, maxStock
        priceIncVat()
        needsReorder()
        recommendedOrder()
        isSellableOn(day)
    }
    class FoodProduct {
        weightGrams, soldBy, useBy, luxury
        weightClass()
    }
    class ElectricalProduct {
        guaranteeMonths
    }
    class KitchenProduct {
        material
    }
    Product <|-- FoodProduct
    Product <|-- ElectricalProduct
    ElectricalProduct <|-- KitchenProduct

    class Shop {
        placeOrder()
        receiveDueOrders()
        checkout()
        registerCustomer()
    }
    class Supplier
    class Order
    class Receipt
    class ShopUser
    class Basket

    Shop "1" o-- "*" Product
    Shop "1" o-- "*" Supplier
    Shop "1" o-- "*" Order
    Shop "1" o-- "*" Receipt
    Shop "1" o-- "*" ShopUser
    Product "*" --> "1" Supplier
    Order "*" --> "1" Product
    Receipt "1" *-- "*" Line

    class Bank {
        transfer()
        deposit()
        withdraw()
    }
    class Account {
        <<abstract>>
        deposit() withdraw()
    }
    class CurrentAccount
    class IsaAccount
    class SavingsAccount
    class Customer

    Account <|-- CurrentAccount
    Account <|-- IsaAccount
    Account <|-- SavingsAccount
    Bank "1" o-- "*" Customer
    Customer "1" o-- "*" Account
    Shop "1" *-- "1" Bank
    ShopUser --> Customer : bankCustomerId
```
Kitchenware extends electrical goods because a kettle carries a guarantee, but crockery does not, so a guarantee of zero months is valid for it.

## How a purchase flows
```mermaid
sequenceDiagram
    participant C as Customer screen
    participant S as Shop
    participant B as Bank
    C->>S: checkout(user, basket)
    S->>S: check each product: exists, in date, in stock
    S->>S: add up the prices including VAT
    S->>S: customer's current account covers the total?
    alt something fails
        S-->>C: BankException (nothing has changed)
    else all checks pass
        S->>B: transfer(customer account, shop account, total, receipt ref)
        S->>S: reduce stock, keep receipt, clear basket
        S-->>C: Receipt
    end
```
All validation happens before the first change, which is what makes a refused purchase safe.

## Ordering stock
```mermaid
sequenceDiagram
    participant O as Owner screen
    participant S as Shop
    participant A as Shop account
    O->>S: placeOrder(product, quantity)
    S->>S: quantity within the maximum (counting goods already on order)?
    S->>A: balance covers goods + delivery?
    S->>A: withdraw(total, "Order n: supplier")
    Note over S: expected delivery = today + 2 days
    O->>S: receiveDueOrders()
    S->>S: add the stock for every order whose date has arrived
```

## Decisions
- **Money is `BigDecimal`.** Prices, VAT, balances and totals are rounded to pence, never floating point.
- **Prices are stored without VAT.** The shelf price is derived from the VAT rate of the product class, so changing a rule means changing one class.
- **Products draw their own pictures.** `ProductArt` draws each product from simple Java2D shapes (13 named drawings plus a fallback per category), so the project ships no one else's photographs. An owner can attach their own image, which is copied into `<data folder>/images` and used in place of the drawing.
- **One saved file.** The shop, its bank and every login are saved together in `shop.json`, written atomically, and kept private to the user where the operating system supports it.
- **Time is injectable.** `Shop` reads "today" from the bank's clock, so delivery dates, sold-by dates and statements are tested with fixed days.
