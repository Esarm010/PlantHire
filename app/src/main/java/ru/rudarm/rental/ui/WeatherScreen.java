package ru.rudarm.rental.ui;

import android.content.SharedPreferences;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import ru.rudarm.rental.data.Forecast;

final class WeatherScreen {
  final MainActivity a;
  final Views v;
  final SharedPreferences cache;
  LinearLayout days;
  TextView status, button;

  WeatherScreen(MainActivity a) {
    this.a = a;
    v = a.v;
    cache = a.getSharedPreferences("weather", 0);
  }

  void draw() {
    a.body.addView(v.label("МОСКВА"));
    v.gap(a.body, 7);
    a.heading("Погода на три дня");
    days = v.col();
    a.body.addView(days);
    status = v.text("", 14, v.muted);
    a.body.addView(status);
    v.gap(a.body, 12);
    button = v.action("Обновить прогноз", true, this::refresh);
    a.body.addView(button);
    v.gap(a.body, 14);
    a.body.addView(v.text("Данные Open-Meteo", 13, v.muted));
    boolean has = display();
    if (!has || System.currentTimeMillis() - cache.getLong("time", 0) > 3600000) refresh();
  }

  boolean display() {
    days.removeAllViews();
    try {
      for (Forecast.Day d : Forecast.parse(cache.getString("json", ""))) {
        LinearLayout row = v.col();
        v.pad(row, 14, 13, 13);
        v.surface(row, v.card, 12, true);
        row.addView(
            v.medium(
                d.date.format(DateTimeFormatter.ofPattern("d MMMM, EEEE", new Locale("ru"))),
                17,
                v.ink));
        v.gap(row, 8);
        row.addView(v.title(Math.round(d.low) + "…" + Math.round(d.high) + " °C", 26));
        v.gap(row, 5);
        row.addView(
            v.text(
                d.rain == null
                    ? "Нет данных о вероятности осадков"
                    : "Вероятность осадков " + d.rain + " %",
                15,
                v.muted));
        days.addView(row);
        v.gap(days, 9);
      }
      String saved =
          Instant.ofEpochMilli(cache.getLong("time", 0))
              .atZone(ZoneId.of("Europe/Moscow"))
              .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm"));
      status.setText("Получено " + saved + " МСК");
      return true;
    } catch (Exception e) {
      status.setText("Сохранённого прогноза пока нет.");
      return false;
    }
  }

  void refresh() {
    button.setEnabled(false);
    button.setText("Загрузка…");
    LinearLayout active = a.body;
    new Thread(
            () -> {
              String raw = null;
              try {
                raw = Forecast.fetch();
              } catch (Exception ignored) {
              }
              String result = raw;
              a.runOnUiThread(
                  () -> {
                    if (result != null)
                      cache
                          .edit()
                          .putString("json", result)
                          .putLong("time", System.currentTimeMillis())
                          .apply();
                    if (a.isDestroyed() || a.body != active) return;
                    boolean has = display();
                    if (result == null)
                      status.setText(
                          (has ? status.getText() + "\n" : "")
                              + "Не удалось обновить прогноз. Проверь подключение.");
                    button.setEnabled(true);
                    button.setText("Обновить прогноз");
                  });
            },
            "weather")
        .start();
  }
}
