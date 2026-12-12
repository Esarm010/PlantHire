package ru.rudarm.rental.ui;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import ru.rudarm.rental.data.*;
import ru.rudarm.rental.domain.ShiftPeriod;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PlanningTest {
  @Test
  public void periodIncludesEveryBookedDay() {
    LocalDate d = LocalDate.of(2026, 12, 31);
    assertEquals("Запланирована", ShiftPeriod.status(d, 2, d.minusDays(1)));
    assertTrue(ShiftPeriod.includes(d, 2, d.plusDays(1)));
    assertEquals("Идёт аренда", ShiftPeriod.status(d, 2, d));
    assertEquals("Завершена", ShiftPeriod.status(d, 2, d.plusDays(2)));
  }

  @Test
  public void migrateV1AndChangeReminder() {
    Context c = RuntimeEnvironment.getApplication();
    c.deleteDatabase("rudarm.db");
    try (SQLiteDatabase old = c.openOrCreateDatabase("rudarm.db", 0, null)) {
      old.execSQL(
          "CREATE TABLE bookings(id INTEGER PRIMARY KEY,owner TEXT,machine INTEGER,site TEXT,start"
              + " TEXT,shifts INTEGER,note TEXT,photo BLOB)");
      old.execSQL("INSERT INTO bookings VALUES(3,'',0,'Объект','2026-12-11',2,'',NULL)");
      old.setVersion(1);
    }
    try (RentalStore db = new RentalStore(c)) {
      Booking b = db.get("", 3);
      assertEquals("Объект", b.site);
      assertEquals(0, b.remindAt);
      assertFalse(db.setReminder("other", 3, 100));
      assertTrue(db.setReminder("", 3, 100));
      assertFalse(db.consumeReminder("", 3, 99));
      b.start = b.start.plusDays(1);
      db.save("", b);
      assertEquals(0, db.get("", 3).remindAt);
    }
  }

  @Test
  public void alarmDeliveryIsOneShotAndScoped() {
    Context c = RuntimeEnvironment.getApplication();
    try (RentalStore db = new RentalStore(c)) {
      Booking b = new Booking();
      b.site = "Площадка";
      b.note = "";
      b.start = LocalDate.now();
      b.shifts = 1;
      long id = db.save("", b), at = System.currentTimeMillis() + 60000;
      db.setReminder("", id, at);
      Reminders.schedule(c, "", id, at);
      assertNotNull(
          Shadows.shadowOf(c.getSystemService(android.app.AlarmManager.class))
              .getNextScheduledAlarm());
      Reminders receiver = new Reminders();
      Intent fire =
          new Intent("ru.rudarm.rental.REMINDER")
              .putExtra("id", id)
              .putExtra("at", at)
              .putExtra("owner", "other");
      receiver.onReceive(c, fire);
      assertEquals(at, db.get("", id).remindAt);
      receiver.onReceive(c, fire.putExtra("owner", ""));
      assertEquals(0, db.get("", id).remindAt);
      assertFalse(db.consumeReminder("", id, at));
    }
  }

  @Test
  public void forecastRejectsPartialResponses() throws Exception {
    String json =
        "{\"daily\":{\"time\":[\"2026-12-11\"],\"temperature_2m_max\":[3],\"temperature_2m_min\":[-1],\"precipitation_probability_max\":[null]}}";
    assertNull(Forecast.parse(json).get(0).rain);
    assertEquals(-1, Forecast.parse(json).get(0).low, 0.01);
    assertThrows(org.json.JSONException.class, () -> Forecast.parse(json.replace("[3]", "[]")));
  }
}
