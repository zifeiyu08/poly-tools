package com.zifeiyu.poly;

import java.util.ArrayList;
import java.util.List;

/** 有限域 F_p 上的多项式（p 为素数），系数升序存储。 */
final class FpPoly {
    final int p;
    final int[] c;

    FpPoly(int p, int[] coeffs) {
        this.p = p;
        int n = coeffs.length;
        while (n > 0 && norm(coeffs[n - 1], p) == 0) n--;
        int[] t = new int[n];
        for (int i = 0; i < n; i++) t[i] = norm(coeffs[i], p);
        this.c = t;
    }

    static int norm(int v, int p) {
        int r = v % p;
        if (r < 0) r += p;
        return r;
    }

    static FpPoly zero(int p) {
        return new FpPoly(p, new int[0]);
    }

    static FpPoly one(int p) {
        return new FpPoly(p, new int[]{1});
    }

    static FpPoly constant(int p, int v) {
        return new FpPoly(p, new int[]{v});
    }

    static FpPoly xPoly(int p) {
        return new FpPoly(p, new int[]{0, 1});
    }

    int deg() {
        return c.length - 1;
    }

    boolean isZero() {
        return c.length == 0;
    }

    boolean isConstant() {
        return c.length <= 1;
    }

    int coeff(int i) {
        return (i >= 0 && i < c.length) ? c[i] : 0;
    }

    int lead() {
        return c.length == 0 ? 0 : c[c.length - 1];
    }

    int invInt(int a) {
        return (int) modPow(norm(a, p), p - 2, p);
    }

    static long modPow(long a, long e, int p) {
        long r = 1;
        a %= p;
        if (a < 0) a += p;
        while (e > 0) {
            if ((e & 1) == 1) r = r * a % p;
            a = a * a % p;
            e >>= 1;
        }
        return r;
    }

    FpPoly add(FpPoly o) {
        int n = Math.max(c.length, o.c.length);
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = norm(coeff(i) + o.coeff(i), p);
        return new FpPoly(p, r);
    }

    FpPoly sub(FpPoly o) {
        int n = Math.max(c.length, o.c.length);
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = norm(coeff(i) - o.coeff(i), p);
        return new FpPoly(p, r);
    }

    FpPoly negate() {
        int[] r = new int[c.length];
        for (int i = 0; i < c.length; i++) r[i] = norm(-c[i], p);
        return new FpPoly(p, r);
    }

    FpPoly scale(int s) {
        int[] r = new int[c.length];
        for (int i = 0; i < c.length; i++) r[i] = norm(c[i] * s, p);
        return new FpPoly(p, r);
    }

    FpPoly monic() {
        if (isZero()) return this;
        int inv = invInt(lead());
        return scale(inv);
    }

    FpPoly mul(FpPoly o) {
        if (isZero() || o.isZero()) return zero(p);
        int[] r = new int[c.length + o.c.length - 1];
        for (int i = 0; i < c.length; i++) {
            if (c[i] == 0) continue;
            for (int j = 0; j < o.c.length; j++) {
                if (o.c[j] == 0) continue;
                r[i + j] = norm(r[i + j] + (int) ((long) c[i] * o.c[j] % p), p);
            }
        }
        return new FpPoly(p, r);
    }

    FpPoly[] divmod(FpPoly d) {
        if (d.isZero()) throw new ArithmeticException("除式不能为零");
        if (isZero() || deg() < d.deg()) {
            return new FpPoly[]{zero(p), this};
        }
        int[] rem = c.clone();
        int n = deg();
        int m = d.deg();
        int invLead = invInt(d.lead());
        int[] q = new int[n - m + 1];
        for (int k = n - m; k >= 0; k--) {
            int coef = norm(rem[m + k] * invLead, p);
            q[k] = coef;
            if (coef != 0) {
                for (int j = 0; j <= m; j++) {
                    int idx = k + j;
                    rem[idx] = norm(rem[idx] - (int) ((long) coef * d.c[j] % p), p);
                }
            }
        }
        return new FpPoly[]{new FpPoly(p, q), new FpPoly(p, rem)};
    }

    FpPoly mod(FpPoly d) {
        return divmod(d)[1];
    }

    FpPoly derivative() {
        if (c.length <= 1) return zero(p);
        int[] r = new int[c.length - 1];
        for (int i = 1; i < c.length; i++) {
            r[i - 1] = norm((int) ((long) i * c[i] % p), p);
        }
        return new FpPoly(p, r);
    }

    static FpPoly gcd(FpPoly a, FpPoly b) {
        int p = a.p;
        while (!b.isZero()) {
            FpPoly r = a.mod(b);
            a = b;
            b = r;
        }
        if (a.isZero()) return a;
        return a.monic();
    }

    /** 求 a 关于 modPoly 的逆元（要求 gcd(a, modPoly) = 1）。 */
    static FpPoly inverseMod(FpPoly a, FpPoly modPoly) {
        int p = modPoly.p;
        FpPoly r0 = modPoly;
        FpPoly r1 = a.mod(modPoly);
        FpPoly s0 = zero(p);
        FpPoly s1 = one(p);
        while (!r1.isZero()) {
            FpPoly[] qr = r0.divmod(r1);
            FpPoly q = qr[0];
            FpPoly r2 = qr[1];
            FpPoly s2 = s0.sub(q.mul(s1));
            r0 = r1;
            r1 = r2;
            s0 = s1;
            s1 = s2;
        }
        if (r0.deg() != 0) throw new ArithmeticException("不可逆");
        int inv = r0.invInt(r0.lead());
        return s0.scale(inv).mod(modPoly);
    }

    static FpPoly powMod(FpPoly base, long exp, FpPoly modPoly) {
        FpPoly r = one(base.p);
        FpPoly b = base.mod(modPoly);
        long e = exp;
        while (e > 0) {
            if ((e & 1) == 1) r = r.mul(b).mod(modPoly);
            e >>= 1;
            if (e > 0) b = b.mul(b).mod(modPoly);
        }
        return r;
    }

    /** Berlekamp 分解：f 必须首一且无平方因子。 */
    static List<FpPoly> factorSquareFree(FpPoly f) {
        int p = f.p;
        List<FpPoly> out = new ArrayList<>();
        int n = f.deg();
        if (n <= 0) return out;
        if (n == 1) {
            out.add(f);
            return out;
        }

        FpPoly xp = powMod(xPoly(p), p, f);
        int[][] T = new int[n][n];
        FpPoly v = one(p);
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) T[j][i] = v.coeff(i);
            v = v.mul(xp).mod(f);
        }
        int[][] M = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int val = T[j][i];
                if (i == j) val -= 1;
                M[i][j] = norm(val, p);
            }
        }
        List<int[]> kernel = nullspace(M, p);
        List<FpPoly> basis = new ArrayList<>();
        for (int[] vec : kernel) basis.add(new FpPoly(p, vec));

        split(f, basis, out);
        return out;
    }

    private static void split(FpPoly g, List<FpPoly> basis, List<FpPoly> out) {
        if (g.deg() <= 1) {
            if (g.deg() == 1) out.add(g);
            return;
        }
        for (FpPoly b : basis) {
            FpPoly v = b.mod(g);
            if (v.deg() <= 0) continue;
            for (int s = 0; s < g.p; s++) {
                FpPoly d = gcd(g, v.sub(constant(g.p, s)));
                if (d.deg() > 0 && d.deg() < g.deg()) {
                    split(d, basis, out);
                    split(g.divmod(d)[0], basis, out);
                    return;
                }
            }
        }
        out.add(g);
    }

    private static List<int[]> nullspace(int[][] A, int p) {
        int n = A.length;
        int[][] a = new int[n][n];
        for (int i = 0; i < n; i++) {
            a[i] = A[i].clone();
        }
        int[] pivotCols = new int[n];
        int row = 0;
        for (int col = 0; col < n && row < n; col++) {
            int sel = -1;
            for (int r = row; r < n; r++) {
                if (a[r][col] != 0) {
                    sel = r;
                    break;
                }
            }
            if (sel < 0) continue;
            int[] tmp = a[row];
            a[row] = a[sel];
            a[sel] = tmp;
            int inv = (int) modPow(a[row][col], p - 2, p);
            for (int j = 0; j < n; j++) a[row][j] = (int) ((long) a[row][j] * inv % p);
            for (int r = 0; r < n; r++) {
                if (r != row && a[r][col] != 0) {
                    int factor = a[r][col];
                    for (int j = 0; j < n; j++) {
                        a[r][j] = norm(a[r][j] - (int) ((long) factor * a[row][j] % p), p);
                    }
                }
            }
            pivotCols[row] = col;
            row++;
        }
        boolean[] isPivot = new boolean[n];
        for (int i = 0; i < row; i++) isPivot[pivotCols[i]] = true;

        List<int[]> basis = new ArrayList<>();
        for (int free = 0; free < n; free++) {
            if (isPivot[free]) continue;
            int[] vec = new int[n];
            vec[free] = 1;
            for (int i = 0; i < row; i++) {
                int pc = pivotCols[i];
                vec[pc] = norm(-a[i][free], p);
            }
            basis.add(vec);
        }
        return basis;
    }
}
