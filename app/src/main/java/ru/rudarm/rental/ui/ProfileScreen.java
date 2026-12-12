package ru.rudarm.rental.ui;

import static ru.rudarm.rental.domain.RentalRules.*;

import android.app.*;
import android.content.*;
import android.text.InputType;
import android.widget.*;
import java.util.List;
import ru.rudarm.rental.data.*;
import ru.rudarm.rental.domain.*;

final class ProfileScreen {
  final MainActivity a;
  final Views v;

  ProfileScreen(MainActivity a) {
    this.a = a;
    v = a.v;
  }

  void draw() {
    a.heading("Профиль");
    LinearLayout identity = v.col();
    v.pad(identity, 16, 15, 15);
    v.surface(identity, v.card, 12, true);
    boolean guest = a.owner.isEmpty();
    identity.addView(v.label("АККАУНТ"));
    v.gap(identity, 6);
    identity.addView(v.title(guest ? "Гостевой профиль" : a.owner, 24));
    v.gap(identity, 6);
    identity.addView(
        v.text(
            guest
                ? "Гостевые заявки хранятся на этом устройстве. После входа откроются заявки твоего"
                    + " аккаунта."
                : "Твои заявки сохранены на этом устройстве.",
            14,
            v.muted));
    v.gap(identity, 12);
    LinearLayout actions = v.row();
    if (guest) {
      v.grow(actions, v.action("Войти", true, () -> auth(false)));
      v.gap(actions, 7);
      v.grow(actions, v.action("Регистрация", false, () -> auth(true)));
    } else actions.addView(v.action("Выйти из аккаунта", false, () -> session("")));
    identity.addView(actions);
    a.body.addView(identity);
    v.gap(a.body, 16);
    Switch theme = new Switch(a);
    theme.setText("Тёмная тема");
    theme.setTextSize(16);
    theme.setTextColor(v.ink);
    theme.setMinHeight(v.dp(48));
    theme.setChecked(a.dark);
    theme.setOnCheckedChangeListener(
        (btn, on) -> {
          a.prefs().edit().putBoolean("dark", on).apply();
          a.recreate();
        });
    a.body.addView(theme);
    v.gap(a.body, 8);
    v.divider(a.body);
    v.gap(a.body, 20);
    a.body.addView(v.title("Мои заявки", 25));
    v.gap(a.body, 10);
    List<Booking> all = a.store.list(a.owner);
    if (all.isEmpty()) {
      a.body.addView(v.text("Здесь появятся заявки на аренду техники.", 15, v.muted));
      v.gap(a.body, 12);
      a.body.addView(v.action("Выбрать технику", false, () -> a.tab(MainActivity.CATALOG)));
    }
    if (!all.isEmpty()) booking(all.get(0));
    v.gap(a.body, 10);
    a.body.addView(v.action("Календарь смен", false, () -> a.push(MainActivity.SCHEDULE)));
  }

  private void booking(Booking b) {
    Machine m = Machine.FLEET.get(b.machine);
    LinearLayout box = v.col();
    v.pad(box, 14, 13, 13);
    v.surface(box, v.card, 12, true);
    box.addView(v.label("ЗАЯВКА № " + b.id));
    v.gap(box, 6);
    box.addView(v.title(m.name, 22));
    v.gap(box, 6);
    box.addView(v.medium(b.site, 16, v.ink));
    v.gap(box, 4);
    box.addView(v.text(b.start.format(BookingForm.DATE) + "   ·   Смен: " + b.shifts, 14, v.muted));
    v.gap(box, 9);
    box.addView(v.medium(rub(cost(m.rate, b.shifts)), 18, v.ink));
    if (!b.note.isEmpty()) {
      v.gap(box, 6);
      box.addView(v.text(b.note, 14, v.muted));
    }
    v.gap(box, 11);
    LinearLayout row = v.row();
    v.grow(row, v.action("Изменить", false, () -> a.startForm(b.machine, b.id)));
    v.gap(row, 8);
    v.grow(row, v.action("Ещё", false, () -> options(b, m)));
    box.addView(row);
    v.gap(box, 7);
    box.addView(v.action("Открыть заявку", false, () -> a.openTicket(b.id)));
    a.body.addView(box);
    v.gap(a.body, 10);
  }

  private void options(Booking b, Machine m) {
    new AlertDialog.Builder(a)
        .setTitle("Заявка № " + b.id)
        .setItems(
            new String[] {"Поделиться заявкой", "Удалить заявку"},
            (d, w) -> {
              if (w == 0) {
                String text =
                    "РудАрм · Заявка № "
                        + b.id
                        + "\n"
                        + m.name
                        + "\nОбъект: "
                        + b.site
                        + "\nНачало: "
                        + b.start.format(BookingForm.DATE)
                        + "\nСмен: "
                        + b.shifts
                        + "\nСтоимость: "
                        + rub(cost(m.rate, b.shifts))
                        + (b.note.isEmpty() ? "" : "\n" + b.note);
                a.startActivity(
                    Intent.createChooser(
                        new Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text),
                        "Поделиться заявкой"));
              } else
                new AlertDialog.Builder(a)
                    .setTitle("Удалить заявку № " + b.id + "?")
                    .setMessage(b.site)
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton(
                        "Удалить",
                        (dialog, which) -> {
                          ru.rudarm.rental.data.Reminders.cancel(a, a.owner, b.id);
                          a.store.delete(a.owner, b.id);
                          a.tab(MainActivity.PROFILE);
                        })
                    .show();
            })
        .show();
  }

  private void session(String key) {
    for (Booking booking : a.store.list(a.owner))
      if (booking.remindAt > 0) Reminders.cancel(a, a.owner, booking.id);
    a.owner = key;
    a.prefs().edit().putString("owner", key).apply();
    Reminders.restore(a);
    a.tab(MainActivity.PROFILE);
  }

  private void auth(boolean register) {
    LinearLayout content = v.col();
    v.pad(content, 22, 10, 4);
    EditText login = v.field("Логин", 32, true), pass = v.field("Пароль", 128, true);
    pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    content.addView(login);
    v.gap(content, 8);
    content.addView(pass);
    v.gap(content, 8);
    if (register)
      content.addView(
          v.text(
              "Логин от 3 символов, пароль от 8. Аккаунт действует на этом устройстве.",
              13,
              v.muted));
    AlertDialog dialog =
        new AlertDialog.Builder(a)
            .setTitle(register ? "Регистрация" : "Вход")
            .setView(content)
            .setNegativeButton("Отмена", null)
            .setPositiveButton(register ? "Создать" : "Войти", null)
            .show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            view -> {
              String name = RentalStore.loginKey(login.getText().toString()),
                  password = pass.getText().toString();
              if (!name.matches("[\\p{L}0-9._-]{3,32}")) {
                login.setError("От 3 до 32 букв, цифр или знаков . _ -");
                return;
              }
              if (password.length() < (register ? 8 : 1)) {
                pass.setError(register ? "Минимум 8 символов" : "Введи пароль");
                return;
              }
              view.setEnabled(false);
              dialog.setCancelable(false);
              dialog.getButton(-2).setEnabled(false);
              Context context = a.getApplicationContext();
              new Thread(
                      () -> {
                        boolean ok = false;
                        try (RentalStore db = new RentalStore(context)) {
                          ok =
                              register
                                  ? db.register(name, password)
                                  : db.authenticate(name, password);
                        } catch (android.database.SQLException ignored) {
                        }
                        final boolean accepted = ok;
                        a.runOnUiThread(
                            () -> {
                              if (a.isFinishing() || a.isDestroyed()) return;
                              view.setEnabled(true);
                              dialog.setCancelable(true);
                              dialog.getButton(-2).setEnabled(true);
                              if (accepted) {
                                dialog.dismiss();
                                session(name);
                              } else if (register)
                                login.setError("Не удалось создать аккаунт. Попробуй другой логин");
                              else pass.setError("Проверь логин и пароль");
                            });
                      },
                      "local-account")
                  .start();
            });
  }
}
