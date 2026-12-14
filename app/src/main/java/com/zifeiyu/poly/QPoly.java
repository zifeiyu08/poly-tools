package com.zifeiyu.poly;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 有理数域上的多项式，系数按次数升序存储；零多项式为空列表。 */
public final class QPoly {
    private final List<Rational> c;

    public QPoly(List<Rational> coeffs) {
        List<Rational> t = new ArrayList<>(coeffs);
        while (!t.isEmpty() && t.get(t.size() - 1).isZero()) t.remove(t.size() - 1);
        this.c = Collections.unmodifiableList(t);
    }

    public static QPoly zero() {
        return new QPoly(Collections.<Rational>emptyList());
    }

    public static QPoly constPoly(Rational r) {
        List<Rational> l = new ArrayList<>();
        l.add(r);
        return new QPoly(l);
    }

    public static QPoly xPoly() {
        List<Rational> l = new ArrayList<>();
        l.add(Rational.ZERO);
        l.add(Rational.ONE);
        return new QPoly(l);
    }

    public static QPoly of(Rational... cs) {
        List<Rational> l = new ArrayList<>();
        Collections.addAll(l, cs);
        return new QPoly(l);
    }

    public int degree() {
        return c.size() - 1;
    }

    public boolean isZero() {
        return c.isEmpty();
    }

    public boolean isConstant() {
        return c.size() <= 1;
    }

    public int size() {
        return c.size();
    }

    public Rational coeff(int i) {
        return (i >= 0 && i < c.size()) ? c.get(i) : Rational.ZERO;
    }

    public Rational leading() {
        return c.isEmpty() ? Rational.ZERO : c.get(c.size() - 1);
    }

    public QPoly add(QPoly o) {
        int n = Math.max(c.size(), o.c.size());
        List<Rational> r = new ArrayList<>(n);
        for (int i = 0; i < n; i++) r.add(coeff(i).add(o.coeff(i)));
        return new QPoly(r);
    }

    public QPoly sub(QPoly o) {
        int n = Math.max(c.size(), o.c.size());
        List<Rational> r = new ArrayList<>(n);
        for (int i = 0; i < n; i++) r.add(coeff(i).sub(o.coeff(i)));
        return new QPoly(r);
    }

    public QPoly negate() {
        List<Rational> r = new ArrayList<>(c.size());
        for (Rational x : c) r.add(x.negate());
        return new QPoly(r);
    }

    public QPoly scale(Rational s) {
        if (s.isZero() || isZero()) return zero();
        List<Rational> r = new ArrayList<>(c.size());
        for (Rational x : c) r.add(x.mul(s));
        return new QPoly(r);
    }

    public QPoly mul(QPoly o) {
        if (isZero() || o.isZero()) return zero();
        int n = degree() + o.degree() + 1;
        List<Rational> r = new ArrayList<>(Collections.nCopies(n, Rational.ZERO));
        for (int i = 0; i < c.size(); i++) {
            for (int j = 0; j < o.c.size(); j++) {
                r.set(i + j, r.get(i + j).add(c.get(i).mul(o.c.get(j))));
            }
        }
        return new QPoly(r);
    }

    public QPoly[] divmod(QPoly d) {
        if (d.isZero()) throw new ArithmeticException("除式不能为零");
        if (isZero() || degree() < d.degree()) {
            return new QPoly[]{zero(), this};
        }
        int n = degree();
        int m = d.degree();
        List<Rational> rem = new ArrayList<>(c);
        List<Rational> q = new ArrayList<>(Collections.nCopies(n - m + 1, Rational.ZERO));
        Rational dLead = d.leading();
        for (int k = n - m; k >= 0; k--) {
            Rational coef = rem.get(m + k).div(dLead);
            q.set(k, coef);
            if (!coef.isZero()) {
                for (int j = 0; j <= m; j++) {
                    int idx = k + j;
                    rem.set(idx, rem.get(idx).sub(coef.mul(d.coeff(j))));
                }
            }
        }
        return new QPoly[]{new QPoly(q), new QPoly(rem)};
    }

    public QPoly mod(QPoly d) {
        return divmod(d)[1];
    }

    public QPoly monic() {
        if (isZero()) return this;
        return scale(leading().inv());
    }

    public QPoly derivative() {
        if (c.size() <= 1) return zero();
        List<Rational> r = new ArrayList<>();
        for (int i = 1; i < c.size(); i++) {
            r.add(c.get(i).mul(new Rational(i)));
        }
        return new QPoly(r);
    }

    /** 最大公因式（首一），gcd(0,0)=0。 */
    public static QPoly gcd(QPoly a, QPoly b) {
        a = a.monic();
        b = b.monic();
        while (!b.isZero()) {
            QPoly r = a.mod(b);
            a = b;
            b = r.monic();
        }
        return a.monic();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof QPoly)) return false;
        QPoly p = (QPoly) o;
        return c.equals(p.c);
    }

    @Override
    public int hashCode() {
        return c.hashCode();
    }

    @Override
    public String toString() {
        if (isZero()) return "0";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (int i = degree(); i >= 0; i--) {
            Rational a = coeff(i);
            if (a.isZero()) continue;
            boolean neg = a.signum() < 0;
            Rational abs = a.abs();
            String numStr;
            String varStr;
            if (i == 0) {
                numStr = abs.toString();
                varStr = "";
            } else {
                numStr = (abs.isOne() && abs.isInteger()) ? "" : abs.toString();
                varStr = (i == 1) ? "x" : "x^" + i;
            }
            if (first) {
                if (neg) sb.append("-");
            } else {
                sb.append(neg ? " - " : " + ");
            }
            sb.append(numStr).append(varStr);
            first = false;
        }
        return sb.toString();
    }
}
