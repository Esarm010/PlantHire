package ru.rudarm.rental.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import ru.rudarm.rental.R;

final class Views {
  final Context ctx;
  final int bg, card, ink, muted, line, accent, tint, button, onButton;
  static final int[] IMAGES = {
    R.drawable.fleet_0, R.drawable.fleet_1, R.drawable.fleet_2, R.drawable.fleet_3
  };

  Views(Context ctx, boolean dark) {
    this.ctx = ctx;
    bg = c(dark ? "#1C1E1B" : "#F5F1EA");
    card = c(dark ? "#252822" : "#FFFCF6");
    ink = c(dark ? "#F5F1E8" : "#282B26");
    muted = c(dark ? "#C0BAAD" : "#625E54");
    line = c(dark ? "#46483E" : "#DAD3C6");
    accent = c(dark ? "#DBB486" : "#80582F");
    tint = c(dark ? "#3E392F" : "#EDE4D5");
    button = c(dark ? "#DEBE94" : "#30372E");
    onButton = c(dark ? "#272923" : "#FFF9ED");
  }

  static int c(String s) {
    return Color.parseColor(s);
  }

  int dp(float n) {
    return (int) (ctx.getResources().getDisplayMetrics().density * n + 0.5f);
  }

  LinearLayout col() {
    LinearLayout l = new LinearLayout(ctx);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(ctx);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  void pad(View v, int h, int t, int b) {
    v.setPadding(dp(h), dp(t), dp(h), dp(b));
  }

  void gap(LinearLayout l, int n) {
    l.addView(new View(ctx), new LinearLayout.LayoutParams(dp(n), dp(n)));
  }

  void grow(LinearLayout row, View v) {
    row.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
  }

  void divider(LinearLayout l) {
    View v = new View(ctx);
    v.setBackgroundColor(line);
    l.addView(v, -1, dp(1));
  }

  GradientDrawable shape(int color, int radius, boolean border) {
    GradientDrawable s = new GradientDrawable();
    s.setColor(color);
    s.setCornerRadius(dp(radius));
    if (border) s.setStroke(dp(1), line);
    return s;
  }

  void surface(View v, int color, int radius, boolean border) {
    v.setBackground(shape(color, radius, border));
    v.setClipToOutline(true);
  }

  void click(View v, Runnable r) {
    v.setForeground(
        new RippleDrawable(
            ColorStateList.valueOf(0x288A785E), null, shape(Color.WHITE, 10, false)));
    v.setFocusable(true);
    v.setOnClickListener(x -> r.run());
  }

  TextView text(String value, int sp, int color) {
    TextView t = new TextView(ctx);
    t.setText(value);
    t.setTextColor(color);
    t.setTextSize(sp);
    t.setIncludeFontPadding(false);
    return t;
  }

  TextView medium(String s, int size, int color) {
    TextView v = text(s, size, color);
    v.setTypeface(Typeface.create("sans-serif-medium", 0));
    return v;
  }

  TextView title(String s, int size) {
    TextView v = text(s, size, ink);
    v.setTypeface(Typeface.create("serif", 0));
    return v;
  }

  TextView label(String s) {
    TextView v = medium(s, 11, accent);
    v.setLetterSpacing(0.13f);
    return v;
  }

  TextView action(String s, boolean primary, Runnable run) {
    TextView t = medium(s, 15, primary ? onButton : ink);
    t.setGravity(Gravity.CENTER);
    t.setMinHeight(dp(50));
    pad(t, 14, 9, 9);
    surface(t, primary ? button : card, 10, !primary);
    click(t, run);
    return t;
  }

  EditText field(String hint, int max, boolean single) {
    EditText f = new EditText(ctx);
    f.setSingleLine(single);
    f.setTextSize(16);
    f.setTextColor(ink);
    f.setHintTextColor(muted);
    f.setHint(hint);
    f.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
    surface(f, card, 9, true);
    f.setMinHeight(dp(50));
    pad(f, 13, 10, 10);
    return f;
  }

  ImageView icon(int id, int color) {
    ImageView i = new ImageView(ctx);
    i.setImageResource(id);
    i.setColorFilter(color);
    i.setScaleType(ImageView.ScaleType.FIT_CENTER);
    return i;
  }

  ImageView photo(int id) {
    ImageView i = new ImageView(ctx);
    i.setImageResource(IMAGES[id]);
    i.setScaleType(ImageView.ScaleType.CENTER_CROP);
    return i;
  }

  ImageView iconButton(int id, String name, Runnable r) {
    ImageView i = icon(id, ink);
    pad(i, 12, 12, 12);
    surface(i, card, 12, true);
    i.setContentDescription(name);
    click(i, r);
    return i;
  }
}
