package ru.rudarm.rental.data;

import java.time.LocalDate;

public final class Booking {
  public long id;
  public long remindAt;
  public int machine, shifts;
  public String site, note;
  public LocalDate start;
  public byte[] photo;
}
