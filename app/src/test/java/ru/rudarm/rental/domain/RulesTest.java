package ru.rudarm.rental.domain;

import static org.junit.Assert.*;

import java.time.LocalDate;
import org.junit.Test;

public class RulesTest {
  @Test
  public void searchAndPriceOrder() {
    assertEquals(2, Machine.select("САМОСВАЛ", 0, 0).get(0).id);
    assertTrue(Machine.select("кран", 1, 0).isEmpty());
    assertEquals(18000, Machine.select("", 0, 1).get(0).rate);
    assertEquals(32000, Machine.select("", 0, 2).get(0).rate);
  }

  @Test
  public void datesAndShiftLimits() {
    LocalDate now = LocalDate.of(2026, 12, 11);
    assertNull(RentalRules.validate("Объект", now, now, 1));
    assertNull(RentalRules.validate("Объект", now, now, 30));
    assertNotNull(RentalRules.validate(" ", now, now, 2));
    assertNotNull(RentalRules.validate("Объект", now.minusDays(1), now, 2));
    assertNotNull(RentalRules.validate("Объект", now, now, 31));
    assertEquals(72000L, RentalRules.cost(24000, 3));
  }
}
