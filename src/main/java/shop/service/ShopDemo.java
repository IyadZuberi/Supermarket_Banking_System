package shop.service;

import bank.model.Address;
import bank.model.Money;
import shop.model.ElectricalProduct;
import shop.model.FoodProduct;
import shop.model.KitchenProduct;
import shop.model.Supplier;

import java.time.LocalDate;

import static bank.model.Money.of;

/** Fictional suppliers, products and a demo customer, so a new installation has something to show. */
public final class ShopDemo {

    public static final String DEMO_USERNAME = "demo";
    public static final String DEMO_PASSWORD = "demo-password";

    private ShopDemo() {
    }

    /** Adds the demo data to an empty shop. */
    public static void populate(Shop shop) {
        LocalDate today = shop.today();

        Supplier food = shop.addSupplier(new Supplier("Northfield Foods Ltd", "0113 555 0141",
                new Address("Unit 4, Mill Park", "", "Leeds", "LS10 1AA", "UK")));
        Supplier electrical = shop.addSupplier(new Supplier("BrightHome Electricals", "0121 555 0162",
                new Address("18 Canal Wharf", "", "Birmingham", "B1 2JT", "UK")));
        Supplier kitchen = shop.addSupplier(new Supplier("Hearth & Table Housewares", "0114 555 0177",
                new Address("2 Foundry Lane", "", "Sheffield", "S1 4QR", "UK")));

        shop.addProduct(new FoodProduct("Wholemeal Bread", "Sliced wholemeal loaf", food.getId(),
                of("0.80"), of("1.35"), 40, 15, 80, 800, today.plusDays(5), today.plusDays(3), false));
        shop.addProduct(new FoodProduct("Plain Flour", "Fine milled flour for baking", food.getId(),
                of("0.55"), of("0.95"), 60, 20, 120, 1500, today.plusDays(300), today.plusDays(280), false));
        shop.addProduct(new FoodProduct("Milk Chocolate Bar", "Creamy milk chocolate", food.getId(),
                of("1.10"), of("1.99"), 55, 20, 100, 200, today.plusDays(200), today.plusDays(180), true));
        shop.addProduct(new FoodProduct("Chopped Tomatoes", "Tinned chopped tomatoes", food.getId(),
                of("0.35"), of("0.69"), 90, 30, 150, 400, today.plusDays(600), today.plusDays(560), false));
        shop.addProduct(new FoodProduct("Free-range Eggs", "Box of 12 free-range eggs", food.getId(),
                of("1.60"), of("2.45"), 4, 10, 60, 720, today.plusDays(21), today.plusDays(14), false));
        shop.addProduct(new FoodProduct("Wildflower Honey", "Jar of runny honey", food.getId(),
                of("2.40"), of("4.20"), 25, 8, 40, 340, today.plusDays(700), today.plusDays(650), true));

        shop.addProduct(new ElectricalProduct("Smart Speaker", "Voice-controlled speaker", electrical.getId(),
                of("22.00"), of("39.99"), 14, 5, 25, 24));
        shop.addProduct(new ElectricalProduct("LED Desk Lamp", "Dimmable desk lamp", electrical.getId(),
                of("9.50"), of("18.99"), 20, 6, 30, 12));
        shop.addProduct(new ElectricalProduct("USB-C Charger 65W", "Fast laptop and phone charger", electrical.getId(),
                of("8.20"), of("16.50"), 30, 10, 50, 12));
        shop.addProduct(new ElectricalProduct("Wireless Mouse", "Quiet wireless mouse", electrical.getId(),
                of("5.60"), of("11.99"), 24, 8, 40, 12));

        shop.addProduct(new KitchenProduct("Stainless Steel Kettle", "1.7 litre rapid-boil kettle", kitchen.getId(),
                of("17.50"), of("32.99"), 12, 4, 20, 24, "Stainless steel"));
        shop.addProduct(new KitchenProduct("Porcelain Dinner Set", "16-piece dinner set", kitchen.getId(),
                of("14.00"), of("27.50"), 10, 3, 18, 0, "Porcelain"));
        shop.addProduct(new KitchenProduct("Non-stick Frying Pan", "28 cm frying pan", kitchen.getId(),
                of("6.80"), of("13.99"), 18, 6, 30, 12, "Aluminium"));

        shop.search("chocolate", null).get(0).setDiscountPercent(20);
        shop.search("kettle", null).get(0).setDiscountPercent(15);

        shop.bank().deposit(shop.shopAccount().getAccountNumber(), of("5000"));

        shop.registerCustomer(DEMO_USERNAME, DEMO_PASSWORD.toCharArray(), "Sam", "Taylor",
                LocalDate.of(1994, 6, 18), new Address("12 Park Terrace", "", "London", "SW4 7AA", "UK"));
        var demo = shop.authenticate(DEMO_USERNAME, DEMO_PASSWORD.toCharArray()).orElseThrow();
        shop.bank().deposit(shop.currentAccountOf(demo).getAccountNumber(), Money.of("500"));
    }
}
