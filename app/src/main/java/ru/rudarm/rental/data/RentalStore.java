package ru.rudarm.rental.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RentalStore extends SQLiteOpenHelper {
  public RentalStore(Context context) {
    super(context, "rudarm.db", null, 2);
  }

  @Override
  public void onCreate(SQLiteDatabase db) {
    db.execSQL(
        "CREATE TABLE accounts (login TEXT PRIMARY KEY, salt BLOB NOT NULL, hash BLOB NOT NULL)");
    db.execSQL(
        "CREATE TABLE bookings (id INTEGER PRIMARY KEY AUTOINCREMENT, owner TEXT NOT NULL, machine"
            + " INTEGER NOT NULL, site TEXT NOT NULL, start TEXT NOT NULL, shifts INTEGER NOT NULL"
            + " CHECK(shifts BETWEEN 1 AND 30), note TEXT NOT NULL, photo BLOB, remindAt INTEGER"
            + " NOT NULL DEFAULT 0)");
    db.execSQL("CREATE INDEX owner_bookings ON bookings(owner,id)");
    installReminderTrigger(db);
  }

  @Override
  public void onUpgrade(SQLiteDatabase db, int from, int to) {
    if (from == 1 && to == 2) {
      db.execSQL("ALTER TABLE bookings ADD COLUMN remindAt INTEGER NOT NULL DEFAULT 0");
      installReminderTrigger(db);
    } else throw new IllegalStateException("Нет миграции с версии " + from);
  }

  private static void installReminderTrigger(SQLiteDatabase db) {
    db.execSQL(
        "CREATE TRIGGER reset_reminder AFTER UPDATE OF start ON bookings WHEN OLD.start <>"
            + " NEW.start BEGIN UPDATE bookings SET remindAt=0 WHERE id=NEW.id; END");
  }

  public static String loginKey(String login) {
    return login.trim().toLowerCase(Locale.ROOT);
  }

  public boolean register(String login, String password) {
    ContentValues v = new ContentValues();
    byte[] salt = Passwords.salt();
    v.put("login", loginKey(login));
    v.put("salt", salt);
    v.put("hash", Passwords.derive(password, salt));
    return getWritableDatabase()
            .insertWithOnConflict("accounts", null, v, SQLiteDatabase.CONFLICT_IGNORE)
        != -1;
  }

  public boolean authenticate(String login, String password) {
    try (Cursor c =
        getReadableDatabase()
            .rawQuery(
                "SELECT salt,hash FROM accounts WHERE login=?", new String[] {loginKey(login)})) {
      return c.moveToFirst() && Passwords.matches(password, c.getBlob(0), c.getBlob(1));
    }
  }

  public long save(String owner, Booking b) {
    ContentValues v = new ContentValues();
    v.put("owner", owner);
    v.put("machine", b.machine);
    v.put("site", b.site);
    v.put("start", b.start.toString());
    v.put("shifts", b.shifts);
    v.put("note", b.note);
    v.put("photo", b.photo);
    if (b.id == 0) return getWritableDatabase().insertOrThrow("bookings", null, v);
    int n =
        getWritableDatabase()
            .update("bookings", v, "id=? AND owner=?", new String[] {Long.toString(b.id), owner});
    return n == 1 ? b.id : -1;
  }

  public boolean delete(String owner, long id) {
    return getWritableDatabase()
            .delete("bookings", "id=? AND owner=?", new String[] {Long.toString(id), owner})
        == 1;
  }

  public boolean setReminder(String owner, long id, long at) {
    ContentValues values = new ContentValues();
    values.put("remindAt", at);
    return getWritableDatabase()
            .update("bookings", values, "owner=? AND id=?", new String[] {owner, Long.toString(id)})
        == 1;
  }

  public boolean consumeReminder(String owner, long id, long at) {
    ContentValues values = new ContentValues();
    values.put("remindAt", 0);
    return getWritableDatabase()
            .update(
                "bookings",
                values,
                "owner=? AND id=? AND remindAt=?",
                new String[] {owner, Long.toString(id), Long.toString(at)})
        == 1;
  }

  public Booking get(String owner, long id) {
    try (Cursor c =
        getReadableDatabase()
            .rawQuery(
                "SELECT id,machine,site,start,shifts,note,remindAt,photo FROM bookings WHERE"
                    + " owner=? AND id=?",
                new String[] {owner, Long.toString(id)})) {
      return c.moveToFirst() ? booking(c, true) : null;
    }
  }

  public List<Booking> list(String owner) {
    List<Booking> result = new ArrayList<>();
    // Keep image blobs out of the list cursor. Only the detail form needs the photo.
    try (Cursor c =
        getReadableDatabase()
            .rawQuery(
                "SELECT id,machine,site,start,shifts,note,remindAt FROM bookings WHERE owner=?"
                    + " ORDER BY id DESC",
                new String[] {owner})) {
      while (c.moveToNext()) result.add(booking(c, false));
    }
    return result;
  }

  private Booking booking(Cursor c, boolean photo) {
    Booking b = new Booking();
    b.id = c.getLong(0);
    b.machine = c.getInt(1);
    b.site = c.getString(2);
    b.start = LocalDate.parse(c.getString(3));
    b.shifts = c.getInt(4);
    b.note = c.getString(5);
    b.remindAt = c.getLong(6);
    if (photo) b.photo = c.getBlob(7);
    return b;
  }
}
