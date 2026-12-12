package ru.rudarm.rental.data;

import android.app.*;
import android.content.*;
import android.net.Uri;
import ru.rudarm.rental.R;
import ru.rudarm.rental.ui.MainActivity;

public final class Reminders extends BroadcastReceiver {
  static final String FIRE = "ru.rudarm.rental.REMINDER", CHANNEL = "rentals";

  private static PendingIntent intent(Context c, String owner, long id, long at) {
    Intent i =
        new Intent(c, Reminders.class)
            .setAction(FIRE)
            .setData(Uri.parse("rudarm://reminder/" + id))
            .putExtra("owner", owner)
            .putExtra("id", id)
            .putExtra("at", at);
    return PendingIntent.getBroadcast(
        c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  public static void cancel(Context c, String owner, long id) {
    c.getSystemService(AlarmManager.class).cancel(intent(c, owner, id, 0));
    c.getSystemService(NotificationManager.class).cancel("rental-" + id, 1);
  }

  public static void schedule(Context c, String owner, long id, long at) {
    c.getSystemService(AlarmManager.class)
        .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, owner, id, at));
  }

  public static void restore(Context c) {
    String owner = c.getSharedPreferences("settings", 0).getString("owner", "");
    try (RentalStore db = new RentalStore(c)) {
      for (Booking b : db.list(owner)) {
        if (b.remindAt > System.currentTimeMillis()) schedule(c, owner, b.id, b.remindAt);
        else if (b.remindAt > 0) db.consumeReminder(owner, b.id, b.remindAt);
      }
    }
  }

  @Override
  public void onReceive(Context c, Intent i) {
    if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
        || Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) {
      restore(c);
      return;
    }
    if (!FIRE.equals(i.getAction())) return;
    long id = i.getLongExtra("id", 0), at = i.getLongExtra("at", 0);
    String owner = i.getStringExtra("owner");
    if (at <= 0 || !c.getSharedPreferences("settings", 0).getString("owner", "").equals(owner))
      return;
    try (RentalStore db = new RentalStore(c)) {
      if (!db.consumeReminder(owner, id, at)) return;
      NotificationManager manager = c.getSystemService(NotificationManager.class);
      manager.createNotificationChannel(
          new NotificationChannel(
              CHANNEL, "Напоминания об аренде", NotificationManager.IMPORTANCE_DEFAULT));
      if (!manager.areNotificationsEnabled()) return;
      Intent open =
          new Intent(c, MainActivity.class)
              .setData(Uri.parse("rudarm://booking/" + id))
              .putExtra("ticket", id)
              .putExtra("owner", owner);
      PendingIntent action =
          PendingIntent.getActivity(
              c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      manager.notify(
          "rental-" + id,
          1,
          new Notification.Builder(c, CHANNEL)
              .setSmallIcon(R.drawable.ic_catalog)
              .setContentTitle("Напоминание об аренде")
              .setContentText("Открыть заявку № " + id)
              .setAutoCancel(true)
              .setVisibility(Notification.VISIBILITY_PRIVATE)
              .setContentIntent(action)
              .build());
    }
  }
}
