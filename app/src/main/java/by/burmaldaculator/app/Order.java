package by.burmaldaculator.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Order {
    final List<Item> items = new ArrayList<>();
    static class Item {
        String name, source;
        int cents, qty;
        Item(String name, int cents, String source, int qty) {
            this.name = name;
            this.cents = cents;
            this.source = source;
            this.qty = qty;
        }
        boolean example() { return "example".equals(source); }
        String price(int units) { return (example() ? "≈ " : "") + money((long) cents * units); }
        int group() {
            String text = name.toLowerCase(Locale.ROOT);
            if (text.contains("бургер") || text.contains("burger")) return 1;
            if (text.matches(".*(ролл|твистер|боксмастер|twister).*")) return 2;
            if (text.matches(".*(куриц|крыл|стрипс|ножк|наггет|баскет|байт|филе).*")) return 3;
            if (text.matches(".*(карто|фри|кетчуп|соус|сырные|снэк).*")) return 4;
            if (text.matches(".*(чай|кофе|капучино|американо|латте|лимонад|кола|спрайт|вода|морс|сок|мохито|пепси|напиток|cola|pepsi).*")) return 5;
            return 6;
        }
    }

    static String money(long cents) {
        return (cents / 100) + "," + (cents % 100 < 10 ? "0" : "") + (cents % 100);
    }
    Item find(String name) {
        for (Item item : items) if (item.name.equalsIgnoreCase(name)) return item;
        return null;
    }
    void merge(List<Item> incoming) {
        if (incoming.isEmpty()) return;
        for (Item item : incoming) {
            Item old = find(item.name);
            if (old == null) items.add(item);
            else { old.cents = item.cents; old.source = item.source; }
        }
        items.removeIf(i -> i.example() && i.qty == 0);
    }
    static class Bill {
        int count;
        long cents;
        boolean estimated;
        String display() { return (estimated ? "≈ " : "") + money(cents) + " BYN"; }
    }
    Bill total() {
        Bill bill = new Bill();
        for (Item item : items) {
            bill.count += item.qty;
            bill.cents += (long) item.cents * item.qty;
            bill.estimated |= item.qty > 0 && item.example();
        }
        return bill;
    }
}
