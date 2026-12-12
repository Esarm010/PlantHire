package ru.rudarm.rental.domain;

import java.time.LocalDate;

public final class ShiftPeriod {
  public static LocalDate end(LocalDate start, int shifts) {
    return start.plusDays(shifts - 1L);
  }

  public static boolean includes(LocalDate start, int shifts, LocalDate day) {
    return !day.isBefore(start) && !day.isAfter(end(start, shifts));
  }

  public static String status(LocalDate start, int shifts, LocalDate today) {
    if (today.isBefore(start)) return "Запланирована";
    return includes(start, shifts, today) ? "Идёт аренда" : "Завершена";
  }
}
