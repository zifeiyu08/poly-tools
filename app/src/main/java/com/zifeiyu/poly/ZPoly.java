package com.zifeiyu.poly;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 整数系数多项式，系数升序存储。 */
final class ZPoly {
    private final List<BigInteger> c;

    ZPoly(BigInteger[] coeffs) {
        List<BigInteger> t = new ArrayList<>();
        Collections.addAll(t, coeffs);
        trim(t);
        this.c = Collections.unmodifiableList(t);
    }

    ZPoly(List<BigInteger> coeffs) {
        List<BigInteger> t = new ArrayList<>(coeffs);
        trim(t);
        this.c = Collections.unmodifiableList(t);
    }

    private static void trim(List<BigInteger> t) {
        while (!t.isEmpty() && t.get(t.size() - 1).signum() == 0) {
            t.remove(t.size() - 1);
        }
    }

    static ZPoly zero() {
        return new ZPoly(Collections.<BigInteger>emptyList());
    }

    int size() {
        return c.size();
    }

    int degree() {
        return c.size() - 1;
    }

    boolean isZero() {
        return c.isEmpty();
    }

    BigInteger coeff(int i) {
        return (i >= 0 && i < c.size()) ? c.get(i) : BigInteger.ZERO;
    }

    BigInteger leading() {
        return c.isEmpty() ? BigInteger.ZERO : c.get(c.size() - 1);
    }

    ZPoly negate() {
        List<BigInteger> r = new ArrayList<>(c.size());
        for (BigInteger x : c) r.add(x.negate());
        return new ZPoly(r);
    }

    ZPoly add(ZPoly o) {
        int n = Math.max(c.size(), o.c.size());
        BigInteger[] r = new BigInteger[n];
        for (int i = 0; i < n; i++) r[i] = coeff(i).add(o.coeff(i));
        return new ZPoly(r);
    }

    ZPoly mul(ZPoly o) {
        if (isZero() || o.isZero()) return zero();
        BigInteger[] r = new BigInteger[c.size() + o.c.size() - 1];
        for (int i = 0; i < r.length; i++) r[i] = BigInteger.ZERO;
        for (int i = 0; i < c.size(); i++) {
            for (int j = 0; j < o.c.size(); j++) {
                r[i + j] = r[i + j].add(c.get(i).multiply(o.c.get(j)));
            }
        }
        return new ZPoly(r);
    }

    ZPoly shrink(int k) {
        if (k >= c.size()) return zero();
        return new ZPoly(new ArrayList<>(c.subList(k, c.size())));
    }

    ZPoly derivative() {
        if (c.size() <= 1) return zero();
        BigInteger[] r = new BigInteger[c.size() - 1];
        for (int i = 1; i < c.size(); i++) {
            r[i - 1] = c.get(i).multiply(BigInteger.valueOf(i));
        }
        return new ZPoly(r);
    }

    BigInteger content() {
        if (isZero()) return BigInteger.ZERO;
        BigInteger g = BigInteger.ZERO;
        for (BigInteger x : c) g = g.gcd(x.abs());
        return g;
    }

    /** 除以内容并让首项为正。 */
    ZPoly primitivePart() {
        if (isZero()) return this;
        BigInteger g = content();
        if (g.signum() == 0) g = BigInteger.ONE;
        BigInteger[] r = new BigInteger[c.size()];
        for (int i = 0; i < c.size(); i++) r[i] = c.get(i).divide(g);
        if (r[r.length - 1].signum() < 0) {
            for (int i = 0; i < r.length; i++) r[i] = r[i].negate();
        }
        return new ZPoly(r);
    }

    QPoly toQ() {
        List<Rational> r = new ArrayList<>(c.size());
        for (BigInteger x : c) r.add(new Rational(x));
        return new QPoly(r);
    }

    /** 精确除：不能整除（或商非整系数）返回 null。 */
    ZPoly divExactOrNull(ZPoly d) {
        if (d.isZero()) return null;
        QPoly[] qr = toQ().divmod(d.toQ());
        if (!qr[1].isZero()) return null;
        QPoly q = qr[0];
        BigInteger[] co = new BigInteger[q.size()];
        for (int i = 0; i < q.size(); i++) {
            if (!q.coeff(i).isInteger()) return null;
            co[i] = q.coeff(i).num;
        }
        return new ZPoly(co);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ZPoly)) return false;
        return c.equals(((ZPoly) o).c);
    }

    @Override
    public int hashCode() {
        return c.hashCode();
    }

    @Override
    public String toString() {
        return toQ().toString();
    }
}
