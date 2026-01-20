package ru.spb.itmo.pirsbd.asashina.storage;

public class ProductData {

    private final String id;
    private final String name;
    private final String description;
    private final float price;

    public ProductData(String id, String name, String description, float price) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public float getPrice() {
        return price;
    }
}
