package com.zifeiyu.poly;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 有理数域上多项式的完全因式分解。
 * 流程：提内容/首项归一 -> 提 x^k -> 平方自由分解 -> 一次因子用有理根剥离
 *       （Zassenhaus 也覆盖，但先用试根更快） -> 剩余部分用 Berlekamp-Zassenhaus。
 */
public final class Factorizer {

    public static final int MAX_FACTOR_DEGREE = 10;

    public static final class Factor {
        public final QPoly poly;
        public final int multiplicity;

        Factor(QPoly poly, int multiplicity) {
            this.poly = poly;
            this.multiplicity = multiplicity;
        }
    }

    public static final class Result {
        public final Rational constant;
        public final List<Factor> factors;
        public final boolean zero;

        Result(Rational constant, List<Factor> factors, boolean zero) {
            this.constant = constant;
            this.factors = factors;
            this.zero = zero;
        }
    }

    static final class Primitive {
        final ZPoly poly;
        final Rational scalar;

        Primitive(ZPoly poly, Rational scalar) {
            this.poly = poly;
            this.scalar = scalar;
        }
    }

    public static Result factor(QPoly input) {
        if (input.isZero()) {
            return new Result(Rational.ZERO, Collections.<Factor>emptyList(), true);
        }
        if (input.isConstant()) {
            return new Result(input.leading(), Collections.<Factor>emptyList(), false);
        }

        Primitive prim = toPrimitive(input);
        Rational scalar = prim.scalar;
        ZPoly z = prim.poly;

        int k = 0;
        while (k <= z.degree() && z.coeff(k).signum() == 0) k++;
        ZPoly rem = z.shrink(k);
        if (rem.isZero()) {
            return new Result(Rational.ZERO, Collections.<Factor>emptyList(), true);
        }

        scalar = scalar.mul(new Rational(rem.leading()));

        List<Factor> list = new ArrayList<>();
        if (k > 0) list.add(new Factor(QPoly.xPoly(), k));

        if (rem.degree() >= 1) {
            QPoly qrem = rem.toQ().monic();
            List<QPart> parts = squareFree(qrem);
            for (QPart part : parts) {
                Primitive pp = toPrimitive(part.poly);
                scalar = scalar.mul(pp.scalar.pow(part.mult));
                List<ZPoly> irreducibles = factorSquareFreePrimitive(pp.poly);
                for (ZPoly f : irreducibles) {
                    list.add(new Factor(f.toQ(), part.mult));
                }
            }
        }

        // 合并相同因子
        List<Factor> merged = new ArrayList<>();
        for (Factor f : list) {
            boolean found = false;
            for (int i = 0; i < merged.size(); i++) {
                if (merged.get(i).poly.equals(f.poly)) {
                    merged.set(i, new Factor(f.poly, merged.get(i).multiplicity + f.multiplicity));
                    found = true;
                    break;
                }
            }
            if (!found) merged.add(f);
        }
        Collections.sort(merged, new Comparator<Factor>() {
            @Override
            public int compare(Factor a, Factor b) {
                int d = a.poly.degree() - b.poly.degree();
                if (d != 0) return d;
                return a.poly.toString().compareTo(b.poly.toString());
            }
        });
        return new Result(scalar, merged, false);
    }

    /* ---------------- 有理 -> 原始整系数 ---------------- */

    static Primitive toPrimitive(QPoly p) {
        if (p.isZero()) {
            return new Primitive(ZPoly.zero(), Rational.ZERO);
        }
        BigInteger lcm = BigInteger.ONE;
        for (int i = 0; i < p.size(); i++) {
            BigInteger d = p.coeff(i).den;
            lcm = lcm.divide(lcm.gcd(d)).multiply(d);
        }
        BigInteger[] co = new BigInteger[p.size()];
        for (int i = 0; i < p.size(); i++) {
            Rational r = p.coeff(i);
            co[i] = r.num.multiply(lcm.divide(r.den));
        }
        BigInteger content = BigInteger.ZERO;
        for (BigInteger x : co) content = content.gcd(x.abs());
        int sign = co[p.degree()].signum() < 0 ? -1 : 1;
        if (sign < 0) {
            for (int i = 0; i < co.length; i++) co[i] = co[i].negate();
        }
        for (int i = 0; i < co.length; i++) co[i] = co[i].divide(content);
        ZPoly primitive = new ZPoly(co);
        Rational scalar = new Rational(BigInteger.valueOf(sign).multiply(content), lcm);
        return new Primitive(primitive, scalar);
    }

    /* ---------------- 平方自由分解 ---------------- */

    static final class QPart {
        final QPoly poly;
        final int mult;

        QPart(QPoly poly, int mult) {
            this.poly = poly;
            this.mult = mult;
        }
    }

    static List<QPart> squareFree(QPoly f) {
        QPoly a = f.monic();
        QPoly b = a.derivative();
        QPoly c = QPoly.gcd(a, b);
        QPoly w = a.divmod(c)[0];
        int i = 1;
        List<QPart> parts = new ArrayList<>();
        while (!w.isConstant()) {
            QPoly y = QPoly.gcd(w, c);
            QPoly z = w.divmod(y)[0];
            if (!z.isConstant()) {
                parts.add(new QPart(z.monic(), i));
            }
            w = y;
            c = c.divmod(y)[0];
            i++;
            if (i > 100) break;
        }
        return parts;
    }

    /* ---------------- 整系数平方自由多项式的分解 ---------------- */

    static List<ZPoly> factorSquareFreePrimitive(ZPoly f) {
        List<ZPoly> out = new ArrayList<>();
        if (f.degree() <= 1) {
            out.add(f);
            return out;
        }
        BigInteger a = f.leading();
        if (a.equals(BigInteger.ONE)) {
            return zassenhaus(f);
        }
        ZPoly monic = toMonic(f, a);
        List<ZPoly> monicFactors = zassenhaus(monic);
        for (ZPoly h : monicFactors) {
            int d = h.degree();
            BigInteger[] co = new BigInteger[d + 1];
            BigInteger ap = BigInteger.ONE;
            for (int i = 0; i <= d; i++) {
                co[i] = h.coeff(i).multiply(ap);
                ap = ap.multiply(a);
            }
            ZPoly H = new ZPoly(co);
            out.add(H.primitivePart());
        }
        return out;
    }

    /** g(x) = a^(n-1) * f(x/a)，首一。 */
    static ZPoly toMonic(ZPoly f, BigInteger a) {
        int n = f.degree();
        BigInteger[] co = new BigInteger[n + 1];
        for (int i = 0; i < n; i++) {
            co[i] = f.coeff(i).multiply(a.pow(n - 1 - i));
        }
        co[n] = BigInteger.ONE;
        return new ZPoly(co);
    }

    /* ---------------- Zassenhaus ---------------- */

    static List<ZPoly> zassenhaus(ZPoly g) {
        List<ZPoly> out = new ArrayList<>();
        if (g.degree() <= 1) {
            out.add(g);
            return out;
        }
        BigInteger bound = coeffBound(g).shiftLeft(1).add(BigInteger.ONE); // 2B+1

        for (int p : PRIMES) {
            FpPoly gp = toFp(g, p);
            if (gp.deg() != g.degree()) continue;
            FpPoly derivative = gp.derivative();
            FpPoly gg = FpPoly.gcd(gp, derivative);
            if (gg.deg() > 0) continue; // 模 p 有重因子，换 p

            List<FpPoly> modFactors = FpPoly.factorSquareFree(gp);
            Lift lift = henselLift(g, modFactors, p, bound);
            recombineRec(g, lift.factors, lift.mod, out);
            return out;
        }
        throw new ArithmeticException("找不到合适的素数，无法分解");
    }

    /** 系数上界（保守）。 */
    static BigInteger coeffBound(ZPoly g) {
        int n = g.degree();
        BigInteger max = BigInteger.ONE;
        for (int i = 0; i <= n; i++) {
            BigInteger a = g.coeff(i).abs();
            if (a.compareTo(max) > 0) max = a;
        }
        return max.multiply(BigInteger.ONE.shiftLeft(n)).multiply(BigInteger.valueOf(n + 1));
    }

    static FpPoly toFp(ZPoly z, int p) {
        int[] c = new int[z.size()];
        BigInteger bp = BigInteger.valueOf(p);
        for (int i = 0; i < c.length; i++) {
            c[i] = z.coeff(i).mod(bp).intValue();
        }
        return new FpPoly(p, c);
    }

    static final class Lift {
        final List<BigInteger[]> factors;
        final BigInteger mod;

        Lift(List<BigInteger[]> factors, BigInteger mod) {
            this.factors = factors;
            this.mod = mod;
        }
    }

    /** 线性 Hensel 提升，提升到模 > target。 */
    static Lift henselLift(ZPoly g, List<FpPoly> factors, int p, BigInteger target) {
        int n = g.degree();
        List<BigInteger[]> lifted = new ArrayList<>();
        for (FpPoly fp : factors) {
            BigInteger[] co = new BigInteger[fp.c.length];
            for (int i = 0; i < co.length; i++) co[i] = BigInteger.valueOf(fp.c[i]);
            lifted.add(co);
        }
        BigInteger mod = BigInteger.valueOf(p);
        BigInteger pBig = BigInteger.valueOf(p);

        while (mod.compareTo(target) <= 0) {
            BigInteger[] prod = new BigInteger[]{BigInteger.ONE};
            for (BigInteger[] lf : lifted) prod = mulPoly(prod, lf);

            BigInteger[] R = new BigInteger[n + 1];
            for (int i = 0; i <= n; i++) {
                BigInteger gi = i < g.size() ? g.coeff(i) : BigInteger.ZERO;
                BigInteger pi = i < prod.length ? prod[i] : BigInteger.ZERO;
                BigInteger diff = gi.subtract(pi);
                R[i] = diff.divide(mod);
            }

            int[] rmod = new int[n + 1];
            for (int i = 0; i <= n; i++) rmod[i] = R[i].mod(pBig).intValue();
            FpPoly Rp = new FpPoly(p, rmod);

            List<FpPoly> liftedModP = new ArrayList<>();
            for (BigInteger[] lf : lifted) {
                int[] c = new int[lf.length];
                for (int i = 0; i < lf.length; i++) c[i] = lf[i].mod(pBig).intValue();
                liftedModP.add(new FpPoly(p, c));
            }

            List<BigInteger[]> next = new ArrayList<>();
            for (int i = 0; i < lifted.size(); i++) {
                FpPoly fi = liftedModP.get(i);
                FpPoly Gi = FpPoly.one(p);
                for (int j = 0; j < lifted.size(); j++) {
                    if (j != i) Gi = Gi.mul(liftedModP.get(j));
                }
                FpPoly inv = FpPoly.inverseMod(Gi.mod(fi), fi);
                FpPoly Ri = Rp.mod(fi);
                FpPoly delta = Ri.mul(inv).mod(fi);

                BigInteger[] lf = lifted.get(i);
                BigInteger[] nf = new BigInteger[lf.length];
                for (int k = 0; k < lf.length; k++) {
                    BigInteger dk = k < delta.c.length ? BigInteger.valueOf(delta.c[k]) : BigInteger.ZERO;
                    nf[k] = lf[k].add(mod.multiply(dk));
                }
                next.add(nf);
            }
            lifted = next;
            mod = mod.multiply(pBig);
        }
        return new Lift(lifted, mod);
    }

    static void recombineRec(ZPoly f, List<BigInteger[]> lifted, BigInteger mod, List<ZPoly> out) {
        if (f.degree() <= 0) return;
        if (lifted.size() <= 1) {
            out.add(f);
            return;
        }
        int r = lifted.size();
        int total = 1 << r;
        BigInteger half = mod.shiftRight(1);
        for (int mask = 1; mask < total - 1; mask++) {
            BigInteger[] prod = new BigInteger[]{BigInteger.ONE};
            for (int i = 0; i < r; i++) {
                if ((mask & (1 << i)) != 0) prod = mulMod(prod, lifted.get(i), mod);
            }
            for (int i = 0; i < prod.length; i++) {
                BigInteger v = prod[i].mod(mod);
                if (v.compareTo(half) > 0) v = v.subtract(mod);
                prod[i] = v;
            }
            ZPoly cand = new ZPoly(prod);
            if (cand.degree() <= 0) continue;
            if (cand.leading().signum() < 0) continue;
            ZPoly q = f.divExactOrNull(cand);
            if (q == null) continue;

            List<BigInteger[]> sub = new ArrayList<>();
            List<BigInteger[]> rest = new ArrayList<>();
            for (int i = 0; i < r; i++) {
                if ((mask & (1 << i)) != 0) sub.add(lifted.get(i));
                else rest.add(lifted.get(i));
            }
            recombineRec(cand, sub, mod, out);
            recombineRec(q, rest, mod, out);
            return;
        }
        out.add(f);
    }

    /* ---------------- BigInteger 多项式乘法 ---------------- */

    static BigInteger[] mulPoly(BigInteger[] a, BigInteger[] b) {
        if (a.length == 0 || b.length == 0) return new BigInteger[0];
        BigInteger[] r = new BigInteger[a.length + b.length - 1];
        for (int i = 0; i < r.length; i++) r[i] = BigInteger.ZERO;
        for (int i = 0; i < a.length; i++) {
            if (a[i].signum() == 0) continue;
            for (int j = 0; j < b.length; j++) {
                if (b[j].signum() == 0) continue;
                r[i + j] = r[i + j].add(a[i].multiply(b[j]));
            }
        }
        return r;
    }

    static BigInteger[] mulMod(BigInteger[] a, BigInteger[] b, BigInteger m) {
        BigInteger[] r = mulPoly(a, b);
        for (int i = 0; i < r.length; i++) r[i] = r[i].mod(m);
        return r;
    }

    /* ---------------- 素数表 ---------------- */

    private static final int[] PRIMES = generatePrimes(20000);

    private static int[] generatePrimes(int limit) {
        boolean[] comp = new boolean[limit + 1];
        List<Integer> list = new ArrayList<>();
        for (int i = 2; i <= limit; i++) {
            if (!comp[i]) {
                list.add(i);
                if ((long) i * i <= limit) {
                    for (int j = i * i; j <= limit; j += i) comp[j] = true;
                }
            }
        }
        int[] r = new int[list.size()];
        for (int i = 0; i < r.length; i++) r[i] = list.get(i);
        return r;
    }
}
