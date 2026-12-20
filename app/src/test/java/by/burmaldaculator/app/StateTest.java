package by.burmaldaculator.app;

import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;

public class StateTest {
    @Test public void recoverAfterDivisionByZero() {
        Calculator c = new Calculator();
        c.press("6");
        c.press("÷");
        c.press("0");
        assertThrows(ArithmeticException.class, () -> c.press("="));
        c.press("back");
        c.press("3");
        assertEquals("6 ÷ 3 =", c.press("="));
        assertEquals("2", c.value());
        c.press("+");
        c.press("1");
        c.press("=");
        assertEquals("3", c.value());
        c.press("5");
        assertEquals("5", c.value());
        c.press("AC");
        assertEquals("0", c.value());
    }

    @Test public void format() {
        assertEquals("−234 567,89", Calculator.format("-234567.89"));
        assertEquals("1 000 000", Calculator.format("1000000"));
    }

    @Test public void importUpdatesPricesAndPreservesOrder() {
        Order order = new Order();
        order.items.add(new Order.Item("Шефбургер",890,"example",2));
        order.items.add(new Order.Item("Чизбургер",590,"example",0));
        order.items.add(new Order.Item("Соус",105,"manual",1));
        assertEquals("≈ 18,85 BYN",order.total().display());
        order.merge(Collections.singletonList(new Order.Item("шефбургер",915,"kfc.by",0)));
        assertEquals(2,order.items.size());
        assertEquals("19,35 BYN",order.total().display());
        assertEquals(3,order.total().count);
    }

    @Test public void sumUsesKopecks() {
        Order order = new Order();
        order.items.add(new Order.Item("Лимонад",10,"manual",3));
        order.items.add(new Order.Item("Твистер",5,"manual",2));
        assertEquals("0,40 BYN",order.total().display());
    }
}
