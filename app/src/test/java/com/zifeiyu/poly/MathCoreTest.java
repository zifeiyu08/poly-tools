package com.zifeiyu.poly;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MathCoreTest {

    private static QPoly parse(String s) throws Exception {
        return PolyParser.parse(s);
    }

    @Test
    public void parserBasics() throws Exception {
        assertEquals("x^2 - 3x + 2", parse("x^2-3x+2").toString());
        assertEquals("x^3 + x^2 - x - 1", parse("(x-1)(x+1)^2").toString());
        assertEquals("x^2 - 1", parse("f(x) = x² - 1").toString());
        assertEquals("x - 1", parse("2x - 2").monic().toString());
        assertEquals("x^2 - 1", parse("1/2 x^2 - 0.5").scale(new Rational(2)).toString());
        assertEquals("x^2 + 2x + 1", parse("(x+1)^2").toString());
        assertEquals("x", parse("X").toString());
    }

    @Test
    public void parserSqrt() throws Exception {
        assertEquals("3x^2 - 1", parse("√9x^2 - 1").toString());
        assertEquals("3/2", parse("√(9/4)").toString());
    }

    @Test
    public void gcdTwo() throws Exception {
        assertEquals("x - 1", QPoly.gcd(parse("x^3 - 3x + 2"), parse("x^2 - 1")).toString());
        assertEquals("x^2 - 1", QPoly.gcd(parse("x^4 - 1"), parse("x^3 - x^2 - x + 1")).toString());
        assertEquals("1", QPoly.gcd(parse("x^2 + 1"), parse("x^2 - 1")).toString());
        assertEquals("x + 2", QPoly.gcd(parse("2x^2 + 3x - 2"), parse("x^2 - 4")).toString());
    }

    @Test
    public void gcdMany() throws Exception {
        QPoly a = parse("x^3 - 3x + 2");
        QPoly b = parse("x^2 - 1");
        QPoly c = parse("x^2 - 3x + 2");
        QPoly g = QPoly.gcd(QPoly.gcd(a, b), c);
        assertEquals("x - 1", g.toString());
    }

    private static void checkFactor(String input, int expectedCount) throws Exception {
        QPoly p = parse(input);
        Factorizer.Result r = Factorizer.factor(p);
        QPoly rec = QPoly.constPoly(r.constant);
        for (Factorizer.Factor f : r.factors) {
            for (int i = 0; i < f.multiplicity; i++) {
                rec = rec.mul(f.poly);
            }
        }
        assertEquals(input, p, rec);
        assertEquals(input + " 的因子个数", expectedCount, r.factors.size());
    }

    @Test
    public void factorSimple() throws Exception {
        checkFactor("x^2 - 1", 2);
        checkFactor("x^3 - 3x + 2", 2);
        checkFactor("2x^2 + 3x + 1", 2);
        checkFactor("x^4 - 1", 3);
        checkFactor("x^2 + 1", 1);
        checkFactor("x^3 - x^2 - x + 1", 2);
        checkFactor("0.5x^2 - 0.5", 2);
    }

    @Test
    public void factorHard() throws Exception {
        checkFactor("x^4 + 4", 2);
        checkFactor("x^4 + x^2 + 1", 2);
        checkFactor("x^5 - x", 4);
        checkFactor("x^6 - 1", 4);
        checkFactor("4x^2 - 4", 2);
        checkFactor("x^6 + 2x^3 + 1", 2);
    }

    @Test
    public void factorConstantAndZero() throws Exception {
        QPoly six = parse("6");
        Factorizer.Result r6 = Factorizer.factor(six);
        assertEquals(new Rational(6), r6.constant);
        assertEquals(0, r6.factors.size());

        QPoly zero = parse("x - x");
        Factorizer.Result r0 = Factorizer.factor(zero);
        assertEquals(true, r0.zero);
        assertEquals(0, r0.factors.size());
    }
}
