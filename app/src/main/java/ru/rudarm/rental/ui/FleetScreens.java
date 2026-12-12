package ru.rudarm.rental.ui;

import static ru.rudarm.rental.domain.RentalRules.rub;

import android.app.AlertDialog;
import android.text.*;
import android.view.Gravity;
import android.widget.*;
import java.util.List;
import ru.rudarm.rental.R;
import ru.rudarm.rental.domain.Machine;

final class FleetScreens {
  final MainActivity a;
  final Views v;
  LinearLayout results, chips;
  TextView count;
  final String[] orders = {"По умолчанию", "Сначала дешевле", "Сначала дороже"};

  FleetScreens(MainActivity a) {
    this.a = a;
    v = a.v;
  }

  void catalog() {
    a.heading("Каталог");
    LinearLayout search = v.row();
    EditText f = v.field("Поиск по технике", 90, true);
    f.setText(a.query);
    f.setSelection(f.length());
    f.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
    f.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(v.muted));
    f.setCompoundDrawablePadding(v.dp(8));
    v.grow(search, f);
    v.gap(search, 8);
    search.addView(
        v.iconButton(R.drawable.ic_filter, "Сортировка", this::sort), v.dp(50), v.dp(50));
    a.body.addView(search);
    v.gap(a.body, 10);
    HorizontalScrollView strip = new HorizontalScrollView(a);
    strip.setHorizontalScrollBarEnabled(false);
    chips = v.row();
    strip.addView(chips);
    a.body.addView(strip);
    filterChips();
    v.gap(a.body, 16);
    count = v.text("", 13, v.muted);
    a.body.addView(count);
    v.gap(a.body, 10);
    results = v.col();
    a.body.addView(results);
    update();
    f.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int start, int old, int after) {}

          public void onTextChanged(CharSequence s, int start, int before, int after) {
            a.query = s.toString();
            update();
          }

          public void afterTextChanged(Editable e) {}
        });
  }

  private void filterChips() {
    chips.removeAllViews();
    for (int i = 0; i <= Machine.FLEET.size(); i++) {
      int index = i;
      boolean selected = a.category == i;
      TextView t =
          v.medium(
              i == 0 ? "Все" : Machine.FLEET.get(i - 1).category,
              14,
              selected ? v.onButton : v.ink);
      v.pad(t, 14, 12, 12);
      v.surface(t, selected ? v.button : v.card, 20, !selected);
      t.setSelected(selected);
      v.click(
          t,
          () -> {
            a.category = index;
            filterChips();
            update();
          });
      chips.addView(t);
      v.gap(chips, 6);
    }
  }

  private void sort() {
    new AlertDialog.Builder(a)
        .setTitle("Сортировка")
        .setSingleChoiceItems(
            orders,
            a.sort,
            (d, w) -> {
              a.sort = w;
              d.dismiss();
              update();
            })
        .show();
  }

  private void update() {
    List<Machine> found = Machine.select(a.query, a.category, a.sort);
    count.setText("Найдено: " + found.size() + "   ·   " + orders[a.sort]);
    results.removeAllViews();
    if (found.isEmpty()) {
      results.addView(v.title("Техника не найдена", 23));
      v.gap(results, 6);
      results.addView(v.text("Измени запрос или выбери другую категорию.", 15, v.muted));
    }
    for (Machine m : found) {
      LinearLayout tile = v.col();
      v.surface(tile, v.card, 14, true);
      tile.addView(v.photo(m.id), -1, v.dp(145));
      LinearLayout info = v.col();
      v.pad(info, 14, 12, 14);
      info.addView(v.label(m.category.toUpperCase(new java.util.Locale("ru"))));
      v.gap(info, 5);
      info.addView(v.title(m.name, 23));
      v.gap(info, 7);
      info.addView(v.text(m.spec + "   ·   " + m.work, 14, v.muted));
      v.gap(info, 12);
      LinearLayout bottom = v.row();
      v.grow(bottom, v.medium(rub(m.rate) + " / смена", 16, v.ink));
      bottom.addView(v.icon(R.drawable.ic_arrow, v.accent), v.dp(20), v.dp(20));
      info.addView(bottom);
      tile.addView(info);
      v.click(tile, () -> a.openMachine(m.id));
      results.addView(tile);
      v.gap(results, 12);
    }
  }

  void detail() {
    Machine m = Machine.FLEET.get(a.machine);
    a.body.addView(v.label(m.category.toUpperCase(new java.util.Locale("ru"))));
    v.gap(a.body, 8);
    a.heading(m.name);
    ImageView picture = v.photo(m.id);
    v.surface(picture, v.card, 14, false);
    a.body.addView(picture, -1, v.dp(205));
    v.gap(a.body, 18);
    LinearLayout facts = v.row();
    fact(facts, m.spec);
    v.gap(facts, 8);
    fact(facts, m.work);
    a.body.addView(facts);
    v.gap(a.body, 20);
    a.body.addView(v.title("О технике", 24));
    v.gap(a.body, 7);
    a.body.addView(v.text(m.description, 16, v.muted));
    v.gap(a.body, 20);
    v.divider(a.body);
    v.gap(a.body, 16);
    a.body.addView(v.medium(rub(m.rate) + " / смена", 23, v.ink));
    v.gap(a.body, 4);
    a.body.addView(v.text("8 часов работы с оператором", 14, v.muted));
    a.foot("Оформить заявку", () -> a.startForm(m.id, 0));
  }

  private void fact(LinearLayout row, String value) {
    TextView t = v.medium(value, 15, v.ink);
    t.setGravity(Gravity.CENTER);
    v.pad(t, 6, 14, 14);
    v.surface(t, v.tint, 9, false);
    v.grow(row, t);
  }
}
