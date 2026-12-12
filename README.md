<h1 align="center">Supermarket and Banking System</h1>

<p align="center">
  <b>A Java 17 desktop online supermarket built on a banking model: every payment is a real transfer between bank accounts.</b>
</p>

<p align="center">
  <a href="https://github.com/IyadZuberi/Supermarket_Banking_System/actions/workflows/tests.yml"><img alt="Tests" src="https://github.com/IyadZuberi/Supermarket_Banking_System/actions/workflows/tests.yml/badge.svg"></a>
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white">
  <img alt="Maven" src="https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white">
  <img alt="Swing" src="https://img.shields.io/badge/UI-Swing-blue">
  <img alt="Licence MIT" src="https://img.shields.io/badge/licence-MIT-green">
</p>

<p align="center">
  <img src="docs/images/store.png" width="900" alt="Customer view of the shop">
</p>

---

## Table of contents
- [What it does](#what-it-does)
- [Features](#features)
- [Rules the system enforces](#rules-the-system-enforces)
- [Screens](#screens)
- [Architecture](#architecture)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Tech stack](#tech-stack)
- [Roadmap](#roadmap)
- [Team](#team)
- [Licence](#licence)

---

## What it does

The **owner** manages products, suppliers and stock, and orders from suppliers when stock runs low. **Customers** browse a picture catalogue with sale prices, keep a wish list, fill a basket and pay from their bank current account. Every payment, whether a customer buying or the shop paying a supplier, is a real transfer between bank accounts.

Built as an object-oriented design project. The first iteration was the supermarket product, supplier and order handling, and the second brought in the banking classes so that a basket could be paid for through a customer's account.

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

## Architecture

```mermaid
flowchart LR
  subgraph UI["shop/ui (Swing)"]
    O["Owner screens<br/>products, stock, suppliers,<br/>sales, shop account"]
    C["Customer screens<br/>catalogue, wish list,<br/>basket, my account"]
  end
  O --> SH
  C --> SH
  SH["shop/service/Shop<br/>every business rule<br/>VAT, stock levels, orders, checkout"] --> P["shop/model<br/>Product: Food, Electrical, Kitchen<br/>Supplier, Order, Receipt, Basket"]
  SH -- "every payment is a transfer" --> BK["bank/<br/>Bank service, accounts,<br/>PBKDF2 passwords"]
  BK --> J[("JSON store<br/>~/.supermarket-system")]
  SH --> J
```

A refused payment changes nothing: no stock, no money, and the basket is kept. [`docs/design.md`](docs/design.md) walks through how a purchase flows through the system.

## Getting started
Requirements: JDK 17 or newer and Maven.
Requirements: JDK 17 or newer and Maven.

```
mvn package
java -jar target/supermarket-banking-system.jar
```

1. On the first start you create the **owner** account.
2. Choose **File > Load demo data** to fill the empty shop with fictional suppliers, 13 products, £5,000 in the shop account and a demo customer (`demo`, password `demo-password`, with £500). These credentials exist only if you load the demo data.
3. Sign out (close the window), start again, and sign in as `demo` to shop, or **Register as a customer** to create your own login. New customers start with an empty account, so use the owner's **Shop account > Pay money into the selected customer's account** to fund them.

Data lives in `~/.supermarket-system`; use `--data FOLDER` to keep it somewhere else.

### Run the tests
```
mvn test
```
88 tests (one skipped on Windows) cover the account rules, VAT and categories, stock levels, supplier orders and deliveries, wish list, checkout (including every refusal and rollback), sale prices, best sellers and stock value, the CSV export, the product drawings, sign-in, and saving and loading the whole shop.

## Project structure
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

## Tech stack

| Layer | Choice |
|---|---|
| Language | Java 17 |
| UI | Swing with FlatLaf, Java2D charts, generated product drawings |
| Persistence | JSON via Jackson (atomic saves) |
| Security | Salted PBKDF2 password hashes |
| Build and tests | Maven, JUnit 5, GitHub Actions |

## Roadmap

- [x] Owner tools: products, suppliers, stock control, supplier orders, sale prices, dashboard
- [x] Customer shop: catalogue, wish list, basket, checkout from a bank account
- [x] Roll-back on every refused payment, with tests
- [x] Automated tests and CI
- [ ] More product categories (each is one subclass of `Product`)
- [ ] A database instead of JSON files, if data volume ever needs it

## Team

Built by [@IyadZuberi](https://github.com/IyadZuberi).

## Licence
MIT. See [LICENSE](LICENSE).
