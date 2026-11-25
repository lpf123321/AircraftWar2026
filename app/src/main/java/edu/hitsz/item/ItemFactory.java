package edu.hitsz.item;

public class ItemFactory {
    public static BaseItem createItem(String type, int x, int y, int speedX, int speedY) {
        switch (type) {
            case "HpItem":
                return new HpItem(x, y, speedX, speedY);
            case "FireItem":
                return new FireItem(x, y, speedX, speedY);
            case "BombItem":
                return new BombItem(x, y, speedX, speedY);
            case "FreezeItem":
                return new FreezeItem(x, y, speedX, speedY);
            case "SuperFireItem":
                return new SuperFireItem(x, y, speedX, speedY);
            default:
                return null;
        }
    }
}

