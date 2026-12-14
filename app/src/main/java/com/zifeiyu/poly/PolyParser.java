package com.zifeiyu.poly;

import java.math.BigInteger;

/** 多项式输入解析：支持 + - * / ^ ( )、隐式乘法、分数、小数、√常数、等号前缀。 */
public final class PolyParser {

    public static final int MAX_DEGREE = 30;

    public static class ParseException extends Exception {
        public ParseException(String msg) {
            super(msg);
        }
    }

    private final String s;
    private int pos;

    private PolyParser(String s) {
        this.s = s;
        this.pos = 0;
    }

    public static QPoly parse(String raw) throws ParseException {
        if (raw == null) throw new ParseException("输入为空");
        String t = normalize(raw);
        if (t.isEmpty()) throw new ParseException("输入为空");
        PolyParser p = new PolyParser(t);
        QPoly r = p.parseExpr();
        p.skipSpaces();
        if (p.pos < p.s.length()) {
            throw new ParseException("第 " + (p.pos + 1) + " 个字符多余：" + p.s.charAt(p.pos));
        }
        if (r.degree() > MAX_DEGREE) {
            throw new ParseException("次数太高（上限 " + MAX_DEGREE + " 次）");
        }
        return r;
    }

    private static String normalize(String raw) throws ParseException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (isSuperscript(ch)) {
                StringBuilder run = new StringBuilder();
                while (i < raw.length() && isSuperscript(raw.charAt(i))) {
                    run.append(superscriptDigit(raw.charAt(i)));
                    i++;
                }
                i--;
                sb.append('^').append(run);
                continue;
            }
            switch (ch) {
                case ' ':
                case '\t':
                case '\n':
                case '\r':
                    break;
                case '−':
                case '–':
                case '—':
                case '﹣':
                case '－':
                    sb.append('-');
                    break;
                case '＋':
                case '﹢':
                    sb.append('+');
                    break;
                case '×':
                case '·':
                case '⋅':
                case '＊':
                    sb.append('*');
                    break;
                case '÷':
                case '／':
                    sb.append('/');
                    break;
                case '（':
                    sb.append('(');
                    break;
                case '）':
                    sb.append(')');
                    break;
                case '＾':
                    sb.append('^');
                    break;
                case 'X':
                case 'ｘ':
                    sb.append('x');
                    break;
                default:
                    sb.append(ch);
            }
        }
        String t = sb.toString();
        while (t.contains("**")) t = t.replace("**", "^");
        int eq = t.indexOf('=');
        if (eq >= 0) {
            String right = t.substring(eq + 1);
            if (right.isEmpty()) throw new ParseException("等号右边没有内容");
            if (right.contains("=")) throw new ParseException("等号太多");
            t = right;
        }
        int eq2 = t.indexOf('=');
        if (eq2 >= 0) throw new ParseException("等号太多");
        return t;
    }

    private static boolean isSuperscript(char ch) {
        return (ch >= '\u2070' && ch <= '\u2079')
                || ch == '\u00B9' || ch == '\u00B2' || ch == '\u00B3';
    }

    private static char superscriptDigit(char ch) {
        switch (ch) {
            case '\u2070': return '0';
            case '\u00B9': return '1';
            case '\u00B2': return '2';
            case '\u00B3': return '3';
            case '\u2074': return '4';
            case '\u2075': return '5';
            case '\u2076': return '6';
            case '\u2077': return '7';
            case '\u2078': return '8';
            case '\u2079': return '9';
            default: return '?';
        }
    }

    private void skipSpaces() {
        while (pos < s.length() && s.charAt(pos) == ' ') pos++;
    }

    private boolean startsPrimary(char ch) {
        return Character.isDigit(ch) || ch == 'x' || ch == '(' || ch == '√' || ch == '.';
    }

    private QPoly parseExpr() throws ParseException {
        QPoly r = parseTerm();
        while (true) {
            skipSpaces();
            if (pos >= s.length()) break;
            char ch = s.charAt(pos);
            if (ch == '+' || ch == '-') {
                pos++;
                QPoly t = parseTerm();
                r = ch == '+' ? r.add(t) : r.sub(t);
            } else {
                break;
            }
        }
        return r;
    }

    private QPoly parseTerm() throws ParseException {
        QPoly r = parseUnary();
        while (true) {
            skipSpaces();
            if (pos >= s.length()) break;
            char ch = s.charAt(pos);
            if (ch == '*' || ch == '/') {
                pos++;
                QPoly t = parseUnary();
                if (ch == '*') {
                    r = r.mul(t);
                } else {
                    if (t.isZero()) throw new ParseException("除数不能为零");
                    if (!t.isConstant()) throw new ParseException("不能除以含 x 的式子");
                    r = r.scale(Rational.ONE.div(t.leading()));
                }
            } else if (startsPrimary(ch)) {
                QPoly t = parseUnary();
                r = r.mul(t);
            } else {
                break;
            }
            if (r.degree() > MAX_DEGREE) {
                throw new ParseException("次数太高（上限 " + MAX_DEGREE + " 次）");
            }
        }
        return r;
    }

    private QPoly parseUnary() throws ParseException {
        skipSpaces();
        if (pos < s.length()) {
            char ch = s.charAt(pos);
            if (ch == '+') {
                pos++;
                return parseUnary();
            }
            if (ch == '-') {
                pos++;
                return parseUnary().negate();
            }
        }
        return parsePower();
    }

    private QPoly parsePower() throws ParseException {
        QPoly base = parsePrimary();
        skipSpaces();
        if (pos < s.length() && s.charAt(pos) == '^') {
            pos++;
            skipSpaces();
            int exp = parseExponent();
            if (base.isZero()) {
                if (exp == 0) throw new ParseException("0 的 0 次方没有意义");
                return QPoly.zero();
            }
            if (base.degree() > 0 && (long) base.degree() * exp > MAX_DEGREE) {
                throw new ParseException("次数太高（上限 " + MAX_DEGREE + " 次）");
            }
            QPoly res = QPoly.constPoly(Rational.ONE);
            QPoly b = base;
            int e = exp;
            while (e > 0) {
                if ((e & 1) == 1) res = res.mul(b);
                e >>= 1;
                if (e > 0) b = b.mul(b);
            }
            base = res;
        }
        return base;
    }

    private int parseExponent() throws ParseException {
        skipSpaces();
        if (pos < s.length() && s.charAt(pos) == '(') {
            pos++;
            QPoly v = parseExpr();
            skipSpaces();
            if (pos >= s.length() || s.charAt(pos) != ')') {
                throw new ParseException("括号不匹配");
            }
            pos++;
            if (!v.isConstant() || v.leading().signum() < 0 || !v.leading().isInteger()) {
                throw new ParseException("指数必须是非负整数");
            }
            try {
                int e = v.leading().num.intValueExact();
                if (e > MAX_DEGREE) throw new ParseException("指数太大（上限 " + MAX_DEGREE + "）");
                return e;
            } catch (ArithmeticException ex) {
                throw new ParseException("指数太大（上限 " + MAX_DEGREE + "）");
            }
        }
        int start = pos;
        while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
        if (start == pos) throw new ParseException("^ 后面需要一个整数");
        String tok = s.substring(start, pos);
        if (tok.length() > 2) throw new ParseException("指数太大（上限 " + MAX_DEGREE + "）");
        int e = Integer.parseInt(tok);
        if (e > MAX_DEGREE) throw new ParseException("指数太大（上限 " + MAX_DEGREE + "）");
        return e;
    }

    private QPoly parsePrimary() throws ParseException {
        skipSpaces();
        if (pos >= s.length()) throw new ParseException("表达式不完整");
        char ch = s.charAt(pos);
        if (ch == '(') {
            pos++;
            QPoly v = parseExpr();
            skipSpaces();
            if (pos >= s.length() || s.charAt(pos) != ')') {
                throw new ParseException("括号不匹配");
            }
            pos++;
            return v;
        }
        if (ch == 'x') {
            pos++;
            return QPoly.xPoly();
        }
        if (ch == '√') {
            pos++;
            skipSpaces();
            QPoly inner;
            if (pos < s.length() && s.charAt(pos) == '(') {
                pos++;
                inner = parseExpr();
                skipSpaces();
                if (pos >= s.length() || s.charAt(pos) != ')') {
                    throw new ParseException("括号不匹配");
                }
                pos++;
            } else {
                inner = parsePrimary();
            }
            if (!inner.isConstant()) throw new ParseException("根号内必须是常数");
            Rational v = inner.leading();
            if (v.signum() < 0) throw new ParseException("负数不能开平方");
            BigInteger sn = sqrtExact(v.num);
            BigInteger sd = sqrtExact(v.den);
            if (sn == null || sd == null) {
                throw new ParseException("根号内不是完全平方数，结果不是有理数");
            }
            return QPoly.constPoly(new Rational(sn, sd));
        }
        if (Character.isDigit(ch) || ch == '.') {
            return QPoly.constPoly(parseNumber());
        }
        throw new ParseException("第 " + (pos + 1) + " 个字符无法识别：" + ch);
    }

    private Rational parseNumber() throws ParseException {
        int start = pos;
        while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
        boolean dot = false;
        if (pos < s.length() && s.charAt(pos) == '.') {
            dot = true;
            pos++;
            while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
        }
        String tok = s.substring(start, pos);
        if (tok.isEmpty() || tok.equals(".")) throw new ParseException("数字格式错误");
        BigInteger num;
        BigInteger den;
        if (!dot) {
            num = new BigInteger(tok);
            den = BigInteger.ONE;
        } else {
            int di = tok.indexOf('.');
            String ip = tok.substring(0, di);
            String fp = tok.substring(di + 1);
            if (ip.isEmpty()) ip = "0";
            if (fp.isEmpty()) {
                num = new BigInteger(ip);
                den = BigInteger.ONE;
            } else {
                num = new BigInteger(ip + fp);
                den = BigInteger.TEN.pow(fp.length());
            }
        }
        return new Rational(num, den);
    }

    private static BigInteger sqrtExact(BigInteger n) {
        if (n.signum() < 0) return null;
        BigInteger r = isqrt(n);
        return r.multiply(r).equals(n) ? r : null;
    }

    private static BigInteger isqrt(BigInteger n) {
        if (n.signum() < 0) return null;
        if (n.compareTo(BigInteger.ONE) <= 0) return n;
        BigInteger x = BigInteger.ONE.shiftLeft((n.bitLength() + 1) / 2);
        while (true) {
            BigInteger y = x.add(n.divide(x)).shiftRight(1);
            if (y.compareTo(x) >= 0) return x;
            x = y;
        }
    }
}
