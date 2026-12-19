package com.arematics.advancedchat.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CalculationTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "2+2           | 4",
            "2 + 3 * 4     | 14",
            "(2+3)*4       | 20",
            "3x64          | 192",
            "3×64          | 192",
            "10/4          | 2.5",
            "0.1+0.2       | 0.3",
            "10/3          | 3.33333333",
            "1,5*3         | 4,5",
            "10-2-3        | 5",
            "100/10/2      | 5",
            "17%5          | 2",
            "2^3^2         | 512",
            "-2^2          | -4",
            "2^-1          | 0.5",
            "3*-2          | -6",
            "5-5           | 0",
            "-0.5*0        | 0",
            "1000*1000*100 | 100000000",
            ".5+.5         | 1"
    })
    void solves(String text, String result) {
        assertEquals(result, Calculation.solve(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "5", "-5", "(5)", "2+", "*2", "(2+3", "2+3)", "2 3", "2 3+1", "1/0", "0/0", "9^9^9", "1.2.3+1",
            "1.5+1,5", "2++", "()", "a+b", "1e5+1", "10^15"
    })
    void refuses(String text) {
        assertNull(Calculation.solve(text));
    }

    @Test
    void longInputIsNoProblem() {
        assertNull(Calculation.solve("(".repeat(256)));
        assertEquals("2", Calculation.solve("(".repeat(120) + "1+1" + ")".repeat(120)));
    }

}
