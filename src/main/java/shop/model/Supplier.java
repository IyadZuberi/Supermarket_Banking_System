package shop.model;

import bank.model.Address;
import bank.model.ValidationException;

/** A company the shop buys stock from. */
public class Supplier {

    private int id;
    private String name;
    private String phone;
    private Address address;

    protected Supplier() {
        // for JSON
    }

    public Supplier(String name, String phone, Address address) {
        update(name, phone, address);
    }

    public void update(String name, String phone, Address address) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("The supplier name is required.");
        }
        this.name = name.trim();
        this.phone = phone == null ? "" : phone.trim();
        this.address = address == null ? Address.empty() : address;
    }

    public int getId() {
        return id;
    }

    public void assignId(int newId) {
        if (id != 0) {
            throw new IllegalStateException("This supplier already has an id.");
        }
        id = newId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public Address getAddress() {
        return address;
    }

    @Override
    public String toString() {
        return name;
    }
}
