package by.burmaldaculator.app;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import static org.junit.Assert.assertEquals;

@RunWith(Parameterized.class)
public class CalculatorTest {
    @Parameterized.Parameters(name="{0} = {1}")
    public static String[][] cases() {
        return new String[][]{
            {"2+3×4","14"}, {"10−8÷2−3","3"}, {"4÷2×3","6"},
            {"200+10%","220"}, {"200−15%","170"}, {"200×15%","30"}, {"50%","0.5"},
            {"0.1+0.2","0.3"}, {".5+.25","0.75"}, {"1÷3×3","1"}, {"1÷3","0.333333333333"},
            {"3×±2","-6"}, {"12±+2","-10"}, {"3+×7","21"}, {"0.00","0"},
            {"2÷±4","-0.5"}, {"10−20+10%","-11"}, {"1..5×4","6"}
        };
    }

    private final String input, expected;

    public CalculatorTest(String input, String expected) {
        this.input = input;
        this.expected = expected;
    }

    @Test public void keys() {
        Calculator c = new Calculator();
        for (char key : input.toCharArray()) c.press(String.valueOf(key));
        c.press("=");
        assertEquals(expected, c.value());
    }
}
