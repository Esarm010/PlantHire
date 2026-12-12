package ru.rudarm.rental.ui;

import static ru.rudarm.rental.domain.RentalRules.*;
import static ru.rudarm.rental.ui.BookingForm.DATE;

import android.app.*;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import ru.rudarm.rental.data.*;
import ru.rudarm.rental.domain.*;

final class PlanningScreens {
  final MainActivity a;
  final Views v;

  PlanningScreens(MainActivity a) {
    this.a = a;
    v = a.v;
  }

  void schedule() {
    a.heading("Календарь смен");
    LinearLayout row = v.row();
    LocalDate selected = a.scheduleDay;
    v.grow(
        row,
        v.action(
            selected == null ? "Выбрать дату" : selected.format(DATE),
            false,
            () -> {
              LocalDate d = selected == null ? LocalDate.now() : selected;
              new DatePickerDialog(
                      a,
                      (picker, y, m, day) -> {
                        a.scheduleDay = LocalDate.of(y, m + 1, day);
                        a.render();
                      },
                      d.getYear(),
                      d.getMonthValue() - 1,
                      d.getDayOfMonth())
                  .show();
            }));
    if (selected != null) {
      v.gap(row, 8);
      v.grow(
          row,
          v.action(
              "Все даты",
              false,
              () -> {
                a.scheduleDay = null;
                a.render();
              }));
    }
    a.body.addView(row);
    v.gap(a.body, 10);
    a.body.addView(v.action("Погода в Москве", false, () -> a.push(MainActivity.WEATHER)));
    v.gap(a.body, 20);
    a.body.addView(v.title(selected == null ? "Все заявки" : "Смены на выбранную дату", 23));
    v.gap(a.body, 10);
    List<Booking> all = a.store.list(a.owner);
    all.sort(Comparator.comparing((Booking b) -> b.start).thenComparingLong(b -> b.id));
    int count = 0;
    for (Booking b : all) {
      if (selected != null && !ShiftPeriod.includes(b.start, b.shifts, selected)) continue;
      count++;
      LinearLayout box = v.col();
      v.pad(box, 15, 14, 14);
      v.surface(box, v.card, 12, true);
      box.addView(v.label(status(b).toUpperCase(new Locale("ru"))));
      v.gap(box, 6);
      box.addView(v.title(Machine.FLEET.get(b.machine).name, 22));
      v.gap(box, 6);
      box.addView(v.medium(b.site, 16, v.ink));
      v.gap(box, 6);
      box.addView(v.text(period(b) + "   ·   № " + b.id, 14, v.muted));
      v.click(box, () -> a.openTicket(b.id));
      a.body.addView(box);
      v.gap(a.body, 9);
    }
    if (count == 0) {
      a.body.addView(
          v.text(selected == null ? "Заявок пока нет." : "На этот день смен нет.", 16, v.muted));
      v.gap(a.body, 12);
      a.body.addView(v.action("Выбрать технику", true, () -> a.tab(MainActivity.CATALOG)));
    }
  }

  String status(Booking b) {
    return ShiftPeriod.status(b.start, b.shifts, LocalDate.now());
  }

  String period(Booking b) {
    return b.start.format(DATE)
        + (b.shifts > 1 ? " — " + ShiftPeriod.end(b.start, b.shifts).format(DATE) : "");
  }

  void ticket() {
    Booking b = a.store.get(a.owner, a.bookingId);
    if (b == null) {
      a.heading("Заявка недоступна");
      return;
    }
    a.body.addView(v.label(status(b).toUpperCase(new Locale("ru"))));
    v.gap(a.body, 7);
    a.heading("Заявка № " + b.id);
    Machine m = Machine.FLEET.get(b.machine);
    ImageView im = v.photo(m.id);
    v.surface(im, v.tint, 12, false);
    a.body.addView(im, -1, v.dp(145));
    v.gap(a.body, 12);
    a.body.addView(v.title(m.name, 24));
    v.gap(a.body, 10);
    line("Объект", b.site);
    line("Даты аренды", period(b));
    line("Расчёт", b.shifts + " × " + rub(m.rate) + " = " + rub(cost(m.rate, b.shifts)));
    if (!b.note.isEmpty()) line("Комментарий", b.note);
    if (b.photo != null) {
      ImageView site = new ImageView(a);
      site.setImageBitmap(BitmapFactory.decodeByteArray(b.photo, 0, b.photo.length));
      site.setAdjustViewBounds(true);
      a.body.addView(site, -1, v.dp(150));
    }
    boolean enabled = b.remindAt > System.currentTimeMillis();
    String time =
        enabled
            ? Instant.ofEpochMilli(b.remindAt)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM в HH:mm"))
            : "";
    a.body.addView(
        v.action(
            enabled ? "Напоминание " + time : "Поставить напоминание",
            false,
            () -> {
              if (enabled) {
                new AlertDialog.Builder(a)
                    .setTitle("Отключить напоминание?")
                    .setNegativeButton("Назад", null)
                    .setPositiveButton(
                        "Отключить",
                        (d, w) -> {
                          a.store.setReminder(a.owner, b.id, 0);
                          Reminders.cancel(a, a.owner, b.id);
                          a.render();
                        })
                    .show();
                return;
              }
              if (Build.VERSION.SDK_INT >= 33
                  && a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                      != PackageManager.PERMISSION_GRANTED) {
                a.requestPermissions(
                    new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 82);
                return;
              }
              chooseReminder();
            }));
    a.foot("Изменить заявку", () -> a.startForm(b.machine, b.id));
  }

  void chooseReminder() {
    Booking b = a.store.get(a.owner, a.bookingId);
    if (b == null) return;
    if (!a.getSystemService(NotificationManager.class).areNotificationsEnabled()) {
      a.say("Включи уведомления в настройках Android");
      return;
    }
    List<String> labels = new ArrayList<>();
    List<Long> times = new ArrayList<>();
    long now = System.currentTimeMillis();
    labels.add("Через 1 минуту");
    times.add(now + 60000);
    long morning = b.start.atTime(8, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    if (morning > now) {
      labels.add("В день аренды в 08:00");
      times.add(morning);
    }
    new AlertDialog.Builder(a)
        .setTitle("Когда напомнить?")
        .setItems(
            labels.toArray(new String[0]),
            (d, w) -> {
              long at = times.get(w);
              if (at <= System.currentTimeMillis()) at = System.currentTimeMillis() + 1000;
              if (a.store.setReminder(a.owner, b.id, at)) {
                Reminders.schedule(a, a.owner, b.id, at);
                a.render();
              }
            })
        .show();
  }

  void line(String label, String s) {
    a.body.addView(v.text(label, 13, v.muted));
    v.gap(a.body, 3);
    a.body.addView(v.medium(s, 17, v.ink));
    v.gap(a.body, 12);
  }
}
