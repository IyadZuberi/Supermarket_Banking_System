# Supermarket and Banking System

[![Tests](https://github.com/IyadZuberi/Supermarket_Banking_System/actions/workflows/tests.yml/badge.svg)](https://github.com/IyadZuberi/Supermarket_Banking_System/actions/workflows/tests.yml)

A Java 17 desktop application that runs an online supermarket on top of a banking model. The **owner** manages products, suppliers and stock, and orders from suppliers when stock runs low. **Customers** browse a picture catalogue with sale prices, keep a wish list, fill a basket and pay from their bank current account. Every payment, whether a customer buying or the shop paying a supplier, is a real transfer between bank accounts.

![Customer view of the shop](docs/images/store.png)

Built for a Year 2 object-oriented programming module. The first iteration was the supermarket product, supplier and order handling, and the second brought in the banking classes so that a basket could be paid for through a customer's account.

## Features
**Owner**
- Add, edit and remove products in three categories, each with its own class: **food** (weight, weight class, sold-by and use-by dates, luxury flag), **electrical** (guarantee) and **kitchen** (an electrical product that also records its material, and may have no guarantee).
- **Stock control:** each product has a minimum and a maximum level. Anything below its minimum is flagged in red and listed with a suggested order that tops it back up to the maximum.
- **Orders to suppliers:** the shop pays for goods plus a £1.50 delivery charge from its own bank account. Orders arrive two days later and restock the shelves.
- **Supplier directory** with contact details and addresses.
- **Dashboard:** sales to date, items sold, stock value, a best-sellers chart, items needing attention and recent activity.
- **Sale prices:** set a percentage discount (0 to 90) on any product; the catalogue shows the old price struck through with a sale badge.
- **Product pictures:** every product has a drawn picture, and the owner can attach their own image file to replace it.
- **Sales:** every receipt, newest first, with the full receipt text and a CSV export.
- **Shop account:** balance, statement and sales to date. Supplier payments are business payments, so the personal daily cash limit does not apply to them.
- **Audit trail** of owner and customer actions, shown on the dashboard.

**Customer**
- A picture-card catalogue: search, filter by category, in-stock or on-sale, sort by name, price or discount, and open a product for a larger picture and the full price and VAT breakdown.
- **Wish list** that is saved between visits, with one click to move an item to the basket.
- **Basket** with quantities, the running total and the balance that will pay for it.
- **Checkout** pays from the customer's current account and produces a receipt. The account statement shows the receipt reference.

![Owner view: stock and orders](docs/images/owner-stock.png)

## Rules the system enforces
| Area | Rule |
|---|---|
| VAT | Basic food 0%; luxury food, electrical goods and kitchenware 20% |
| Dates | Food cannot be sold after its sold-by date |
| Stock | A product cannot be oversold; the minimum and maximum levels are checked when a product is saved |
| Ordering | An order cannot take stock above the maximum, counting what is already on its way |
| Paying suppliers | The shop only pays from a positive balance that covers the whole order |
| Paying for a basket | Refused if the customer's current account cannot cover it, and **nothing changes** (no stock, no money, basket kept) |
| Accounts | Current accounts allow a £100 overdraft with a £25 fee beyond it; the banking layer also has ISA and savings accounts with their own rules |
| Passwords | Salted PBKDF2 hashes only |

## Screens
| Basket and payment | My account and receipts |
|---|---|
| ![Basket](docs/images/basket.png) | ![My account](docs/images/my-account.png) |

| Dashboard (owner) | Products (owner) |
|---|---|
| ![Dashboard](docs/images/owner-dashboard.png) | ![Products](docs/images/owner-products.png) |

| Sales (owner) | Shop account (owner) |
|---|---|
| ![Sales](docs/images/owner-sales.png) | ![Shop account](docs/images/owner-account.png) |

## Run it
Requirements: JDK 17 or newer and Maven.

```
mvn package
java -jar target/supermarket-banking-system.jar
```

1. On the first start you create the **owner** account.
2. Choose **File > Load demo data** to fill the empty shop with fictional suppliers, 13 products, £5,000 in the shop account and a demo customer (`demo`, password `demo-password`, with £500). These credentials exist only if you load the demo data.
3. Sign out (close the window), start again, and sign in as `demo` to shop, or **Register as a customer** to create your own login. New customers start with an empty account, so use the owner's **Shop account > Pay money into the selected customer's account** to fund them.

Data lives in `~/.supermarket-system`; use `--data FOLDER` to keep it somewhere else.

## Run the tests
```
mvn test
```
88 tests (one skipped on Windows) cover the account rules, VAT and categories, stock levels, supplier orders and deliveries, wish list, checkout (including every refusal and rollback), sale prices, best sellers and stock value, the CSV export, the product drawings, sign-in, and saving and loading the whole shop.

## How it is organised
```
src/main/java/
  bank/   model (accounts, customers, transactions), Bank service, JSON store, password hashing
  shop/
    model/     Product (Food, Electrical, Kitchen), Supplier, Order, Receipt, Basket, ShopUser
    service/   Shop (every business rule), ShopDemo
    ui/        Swing screens for the owner and the customer, product drawings, charts, theme
src/test/java/  unit tests, and the tool that renders the screenshots
```

See [docs/design.md](docs/design.md) for the class structure and how a purchase flows through the system.

## Continuous integration
`.github/workflows/tests.yml` is a GitHub Actions workflow. On every push and pull request GitHub builds the project and runs `mvn verify` on a clean Linux machine, which is what the badge at the top shows.

## Licence
MIT. See [LICENSE](LICENSE).
