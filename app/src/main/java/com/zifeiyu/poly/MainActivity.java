package com.zifeiyu.poly;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static final int BG = 0xFF0F1115;
    private static final int CARD = 0xFF171B23;
    private static final int CARD2 = 0xFF1B202B;
    private static final int LINE = 0xFF242A36;
    private static final int TEXT = 0xFFE9EDF5;
    private static final int MUTED = 0xFF8B93A5;
    private static final int ACCENT = 0xFF7AA2FF;
    private static final int ACCENT_SOFT = 0xFF1E2740;
    private static final int INK = 0xFF0B1322;

    private float dens;

    private final List<EditText> fields = new ArrayList<>();
    private final List<LinearLayout> rows = new ArrayList<>();
    private final List<TextView> removeBtns = new ArrayList<>();

    private LinearLayout fieldsBox;
    private LinearLayout resultCard;
    private TextView resultText;
    private TextView addBtn;
    private TextView calcBtn;
    private TextView segGcd;
    private TextView segFactor;
    private EditText activeField;

    private int mode = 0; // 0 = 最大公因式, 1 = 因式分解

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dens = getResources().getDisplayMetrics().density;
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        setContentView(buildUI());
    }

    private int px(float v) {
        return Math.round(v * dens);
    }

    private GradientDrawable shape(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(radius));
        return g;
    }

    private TextView tv(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View buildUI() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(BG);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(16), px(18), px(16), px(48));
        sv.addView(col, new ScrollView.LayoutParams(MATCH, WRAP));

        TextView title = tv("多项式工具", 24, TEXT, true);
        col.addView(title);

        TextView sub = tv("求最大公因式 · 因式分解", 12.5f, MUTED, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        subLp.topMargin = px(4);
        subLp.bottomMargin = px(14);
        col.addView(sub, subLp);

        // 切换条
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(shape(CARD, 12));
        seg.setPadding(px(3), px(3), px(3), px(3));

        segGcd = tv("最大公因式", 13, TEXT, true);
        segGcd.setGravity(Gravity.CENTER);
        segGcd.setPadding(px(16), px(9), px(16), px(9));
        segGcd.setFocusable(false);

        segFactor = tv("因式分解", 13, MUTED, false);
        segFactor.setGravity(Gravity.CENTER);
        segFactor.setPadding(px(16), px(9), px(16), px(9));
        segFactor.setFocusable(false);

        seg.addView(segGcd);
        seg.addView(segFactor);
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        segLp.bottomMargin = px(14);
        col.addView(seg, segLp);

        segGcd.setOnClickListener(v -> setMode(0));
        segFactor.setOnClickListener(v -> setMode(1));

        // 输入卡片
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(shape(CARD, 18));
        card.setPadding(px(14), px(14), px(14), px(14));
        col.addView(card);

        card.addView(tv("输入", 12, MUTED, false));

        fieldsBox = new LinearLayout(this);
        fieldsBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        fbLp.topMargin = px(8);
        card.addView(fieldsBox, fbLp);

        addField();
        addField();

        addBtn = tv("＋ 添加多项式", 13, ACCENT, true);
        addBtn.setPadding(px(4), px(10), px(4), px(4));
        addBtn.setFocusable(false);
        addBtn.setOnClickListener(v -> {
            addField();
            applyMode();
        });
        card.addView(addBtn);

        // 数学符号工具栏
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"x", "x²", "x³", "^", "+", "−", "×", "÷", "(", ")", "√", "=", "1/2", "⌫", "清空"};
        String[] inserts = {"x", "x^2", "x^3", "^", "+", "−", "×", "÷", "(", ")", "√", "=", "1/2", null, null};
        for (int i = 0; i < labels.length; i++) {
            final String ins = inserts[i];
            final boolean isBack = labels[i].equals("⌫");
            final boolean isClear = labels[i].equals("清空");
            TextView b = tv(labels[i], 14, TEXT, false);
            b.setTypeface(Typeface.MONOSPACE);
            b.setGravity(Gravity.CENTER);
            b.setPadding(px(11), px(7), px(11), px(7));
            GradientDrawable bd = shape(CARD2, 9);
            bd.setStroke(px(1), LINE);
            b.setBackground(bd);
            b.setFocusable(false);
            b.setOnClickListener(v -> {
                if (isBack) backspace();
                else if (isClear) clearField();
                else insertAtCursor(ins);
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(WRAP, WRAP);
            blp.rightMargin = px(6);
            bar.addView(b, blp);
        }
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        barLp.topMargin = px(6);
        hsv.addView(bar, new HorizontalScrollView.LayoutParams(WRAP, WRAP));
        card.addView(hsv, barLp);

        calcBtn = tv("求最大公因式", 15, INK, true);
        calcBtn.setGravity(Gravity.CENTER);
        GradientDrawable cb = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF6C86FF, 0xFF4F6DF5});
        cb.setCornerRadius(px(14));
        calcBtn.setBackground(cb);
        calcBtn.setPadding(px(12), px(14), px(12), px(14));
        calcBtn.setFocusable(false);
        calcBtn.setOnClickListener(v -> calculate());
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        cbLp.topMargin = px(12);
        card.addView(calcBtn, cbLp);

        TextView hint = tv("支持 + − × ÷ ^ ( ) √ 与隐式乘法，如 2x、(x-1)(x+2)；分解上限 10 次", 11.5f, MUTED, false);
        hint.setLineSpacing(px(3), 1f);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        hLp.topMargin = px(10);
        card.addView(hint, hLp);

        // 结果卡片
        resultCard = new LinearLayout(this);
        resultCard.setOrientation(LinearLayout.VERTICAL);
        resultCard.setBackground(shape(CARD, 18));
        resultCard.setPadding(px(14), px(14), px(14), px(14));
        LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        rcLp.topMargin = px(14);
        col.addView(resultCard, rcLp);
        resultCard.setVisibility(View.GONE);

        resultCard.addView(tv("结果", 12, MUTED, false));

        resultText = new TextView(this);
        resultText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        resultText.setTypeface(Typeface.MONOSPACE);
        resultText.setTextColor(TEXT);
        resultText.setTextIsSelectable(true);
        resultText.setLineSpacing(px(4), 1f);
        LinearLayout.LayoutParams rtLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        rtLp.topMargin = px(8);
        resultCard.addView(resultText, rtLp);

        TextView copyBtn = tv("复制结果", 13, ACCENT, true);
        copyBtn.setPadding(px(2), px(10), px(2), px(2));
        copyBtn.setFocusable(false);
        copyBtn.setOnClickListener(v -> copyResult());
        resultCard.addView(copyBtn);

        applyMode();
        return sv;
    }

    private void addField() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        EditText et = new EditText(this);
        et.setHint("例：x^3 - 3x + 2");
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        et.setTypeface(Typeface.MONOSPACE);
        GradientDrawable eb = shape(CARD2, 12);
        eb.setStroke(px(1), LINE);
        et.setBackground(eb);
        et.setPadding(px(12), px(11), px(12), px(11));
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        row.addView(et, etLp);

        TextView rm = tv("×", 18, MUTED, false);
        rm.setPadding(px(10), px(2), px(4), px(2));
        rm.setFocusable(false);
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        rmLp.leftMargin = px(4);
        row.addView(rm, rmLp);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        rowLp.bottomMargin = px(8);
        row.setLayoutParams(rowLp);

        et.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) activeField = (EditText) v;
        });
        et.setOnClickListener(v -> activeField = (EditText) v);
        rm.setOnClickListener(v -> removeField(et));

        fields.add(et);
        rows.add(row);
        removeBtns.add(rm);
        fieldsBox.addView(row);
        if (activeField == null) activeField = et;
    }

    private void removeField(EditText et) {
        int idx = fields.indexOf(et);
        if (idx < 0 || fields.size() <= 1) return;
        fields.remove(idx);
        LinearLayout row = rows.remove(idx);
        removeBtns.remove(idx);
        fieldsBox.removeView(row);
        if (activeField == et) activeField = fields.get(0);
        applyMode();
    }

    private void setMode(int m) {
        if (mode == m) return;
        mode = m;
        resultCard.setVisibility(View.GONE);
        applyMode();
    }

    private void applyMode() {
        boolean factorMode = mode == 1;

        segGcd.setBackground(shape(!factorMode ? ACCENT_SOFT : CARD, 9));
        segGcd.setTextColor(!factorMode ? TEXT : MUTED);
        segGcd.setTypeface(!factorMode ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);

        segFactor.setBackground(shape(factorMode ? ACCENT_SOFT : CARD, 9));
        segFactor.setTextColor(factorMode ? TEXT : MUTED);
        segFactor.setTypeface(factorMode ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);

        calcBtn.setText(factorMode ? "因式分解" : "求最大公因式");
        addBtn.setVisibility(factorMode ? View.GONE : View.VISIBLE);

        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setVisibility((factorMode && i > 0) ? View.GONE : View.VISIBLE);
        }
        boolean showRemove = !factorMode && rows.size() > 1;
        for (TextView rb : removeBtns) {
            rb.setVisibility(showRemove ? View.VISIBLE : View.GONE);
        }
        if (factorMode && activeField != null && fields.indexOf(activeField) > 0) {
            activeField = fields.get(0);
        }
    }

    private EditText targetField() {
        if (activeField == null || !fields.contains(activeField)) {
            activeField = fields.get(0);
        }
        return activeField;
    }

    private void insertAtCursor(String text) {
        if (text == null) return;
        EditText f = targetField();
        Editable e = f.getText();
        int start = Math.max(0, f.getSelectionStart());
        int end = Math.max(0, f.getSelectionEnd());
        if (start > end) {
            int t = start;
            start = end;
            end = t;
        }
        if (start > e.length()) start = e.length();
        if (end > e.length()) end = e.length();
        e.replace(start, end, text);
        int pos = Math.min(start + text.length(), e.length());
        f.setSelection(pos);
        f.requestFocus();
    }

    private void backspace() {
        EditText f = targetField();
        Editable e = f.getText();
        int start = Math.max(0, f.getSelectionStart());
        int end = Math.max(0, f.getSelectionEnd());
        if (start > end) {
            int t = start;
            start = end;
            end = t;
        }
        if (start > e.length()) start = e.length();
        if (end > e.length()) end = e.length();
        if (start == end) {
            if (start == 0) return;
            e.delete(start - 1, end);
            f.setSelection(start - 1);
        } else {
            e.delete(start, end);
            f.setSelection(start);
        }
        f.requestFocus();
    }

    private void clearField() {
        EditText f = targetField();
        f.setText("");
        f.requestFocus();
    }

    private void calculate() {
        resultCard.setVisibility(View.GONE);
        if (mode == 0) {
            List<QPoly> polys = new ArrayList<>();
            for (int i = 0; i < fields.size(); i++) {
                if (rows.get(i).getVisibility() != View.VISIBLE) continue;
                String text = fields.get(i).getText().toString().trim();
                if (text.isEmpty()) continue;
                try {
                    polys.add(PolyParser.parse(text));
                } catch (PolyParser.ParseException e) {
                    toast("多项式 " + (i + 1) + "：" + e.getMessage());
                    return;
                }
            }
            if (polys.size() < 2) {
                toast("请至少输入两个非空的多项式");
                return;
            }
            try {
                QPoly g = polys.get(0);
                for (int i = 1; i < polys.size(); i++) {
                    g = QPoly.gcd(g, polys.get(i));
                    if (!g.isZero() && g.degree() == 0) break;
                }
                showResult(g.isZero() ? "0" : g.monic().toString());
            } catch (Exception e) {
                toast("计算出错：" + e.getMessage());
            }
        } else {
            String text = fields.get(0).getText().toString().trim();
            if (text.isEmpty()) {
                toast("请先输入一个多项式");
                return;
            }
            try {
                QPoly p = PolyParser.parse(text);
                if (p.degree() > Factorizer.MAX_FACTOR_DEGREE) {
                    toast("因式分解次数上限为 " + Factorizer.MAX_FACTOR_DEGREE + " 次");
                    return;
                }
                Factorizer.Result r = Factorizer.factor(p);
                showResult(formatFactor(r));
            } catch (PolyParser.ParseException e) {
                toast(e.getMessage());
            } catch (Exception e) {
                toast("计算出错：" + e.getMessage());
            }
        }
    }

    private static String formatFactor(Factorizer.Result r) {
        if (r.zero) return "0";
        if (r.factors.isEmpty()) return r.constant.toString();
        StringBuilder sb = new StringBuilder();
        if (!r.constant.isOne()) {
            if (r.constant.equals(Rational.MINUS_ONE)) {
                sb.append("-");
            } else {
                sb.append(r.constant.toString()).append("·");
            }
        }
        for (int i = 0; i < r.factors.size(); i++) {
            if (i > 0) sb.append("·");
            Factorizer.Factor f = r.factors.get(i);
            QPoly p = f.poly;
            if (p.degree() == 1 && p.coeff(0).isZero() && p.coeff(1).isOne()) {
                sb.append("x");
            } else {
                sb.append("(").append(p.toString()).append(")");
            }
            if (f.multiplicity > 1) sb.append("^").append(f.multiplicity);
        }
        return sb.toString();
    }

    private void showResult(String text) {
        resultText.setText(text);
        resultCard.setVisibility(View.VISIBLE);
    }

    private void copyResult() {
        String text = resultText.getText().toString();
        if (text.isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("poly", text));
            toast("已复制");
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
