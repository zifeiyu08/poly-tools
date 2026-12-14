package com.zifeiyu.poly;

import java.math.BigInteger;

/** 有理数（分数）。 */
public final class Rational implements Comparable<Rational> {
    public static final Rational ZERO = new Rational(BigInteger.ZERO, BigInteger.ONE);
    public static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);
    public static final Rational MINUS_ONE = new Rational(BigInteger.ONE.negate(), BigInteger.ONE);

    public final BigInteger num;
    public final BigInteger den; // 始终 > 0，且 gcd(num, den) = 1

    public Rational(BigInteger n, BigInteger d) {
        if (d == null) throw new ArithmeticException("除数不能为零");
        if (d.signum() == 0) throw new ArithmeticException("除数不能为零");
        if (d.signum() < 0) {
            n = n.negate();
            d = d.negate();
        }
        BigInteger g = n.gcd(d);
        if (g.signum() == 0) g = BigInteger.ONE;
        this.num = n.divide(g);
        this.den = d.divide(g);
    }

    public Rational(long n) {
        this(BigInteger.valueOf(n), BigInteger.ONE);
    }

    public Rational(BigInteger n) {
        this(n, BigInteger.ONE);
    }

    public static Rational of(long n, long d) {
        return new Rational(BigInteger.valueOf(n), BigInteger.valueOf(d));
    }

    public boolean isZero() {
        return num.signum() == 0;
    }

    public boolean isOne() {
        return num.equals(den);
    }

    public boolean isInteger() {
        return den.equals(BigInteger.ONE);
    }

    public int signum() {
        return num.signum();
    }

    public Rational add(Rational o) {
        return new Rational(num.multiply(o.den).add(o.num.multiply(den)), den.multiply(o.den));
    }

    public Rational sub(Rational o) {
        return new Rational(num.multiply(o.den).subtract(o.num.multiply(den)), den.multiply(o.den));
    }

    public Rational mul(Rational o) {
        return new Rational(num.multiply(o.num), den.multiply(o.den));
    }

    public Rational div(Rational o) {
        if (o.isZero()) throw new ArithmeticException("除数不能为零");
        return new Rational(num.multiply(o.den), den.multiply(o.num));
    }

    public Rational negate() {
        return new Rational(num.negate(), den);
    }

    public Rational abs() {
        return num.signum() < 0 ? negate() : this;
    }

    public Rational inv() {
        if (isZero()) throw new ArithmeticException("除数不能为零");
        return new Rational(den, num);
    }

    public Rational pow(int e) {
        if (e < 0) return inv().pow(-e);
        Rational r = ONE;
        Rational b = this;
        int n = e;
        while (n > 0) {
            if ((n & 1) == 1) r = r.mul(b);
            n >>= 1;
            if (n > 0) b = b.mul(b);
        }
        return r;
    }

    @Override
    public int compareTo(Rational o) {
        return num.multiply(o.den).compareTo(o.num.multiply(den));
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Rational)) return false;
        Rational r = (Rational) o;
        return num.equals(r.num) && den.equals(r.den);
    }

    @Override
    public int hashCode() {
        return 31 * num.hashCode() + den.hashCode();
    }

    @Override
    public String toString() {
        return den.equals(BigInteger.ONE) ? num.toString() : num + "/" + den;
    }
}
