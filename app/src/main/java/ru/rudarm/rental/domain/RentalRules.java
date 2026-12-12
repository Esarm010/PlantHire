package ru.rudarm.rental.domain;

import java.time.LocalDate;
import java.util.Locale;

public final class RentalRules {
  private RentalRules() {}

  public static String validate(String site, LocalDate start, LocalDate today, int shifts) {
    if (site.trim().length() < 3) return "Укажи название или адрес объекта (от 3 символов)";
    if (site.trim().length() > 160) return "Адрес должен быть короче 161 символа";
    if (start.isBefore(today)) return "Выбери сегодняшнюю или будущую дату";
    if (shifts < 1 || shifts > 30) return "Укажи от 1 до 30 смен";
    return null;
  }

  public static String rub(long value) {
    return String.format(Locale.US, "%,d", value).replace(',', ' ') + " ₽";
  }

  public static long cost(int rate, int shifts) {
    return (long) rate * shifts;
  }
}
