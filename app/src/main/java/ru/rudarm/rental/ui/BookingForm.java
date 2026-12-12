package ru.rudarm.rental.ui;

import static ru.rudarm.rental.domain.RentalRules.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import ru.rudarm.rental.data.Booking;
import ru.rudarm.rental.domain.*;

final class BookingForm {
  static final int PICK = 20, CAMERA = 21;
  static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
  final MainActivity a;
  final Views v;
  final Machine machine;
  final Booking initial;
  final Bundle restored;
  EditText site, note;
  TextView date, quantity, price;
  LinearLayout photoArea;
  LocalDate start;
  int shifts;
  String temp;
  boolean removed;

  BookingForm(MainActivity a, Bundle restored) {
    this.a = a;
    this.v = a.v;
    this.restored = restored;
    machine = Machine.FLEET.get(a.machine);
    Booking existing = a.bookingId == 0 ? null : a.store.get(a.owner, a.bookingId);
    if (existing == null) {
      existing = new Booking();
      existing.start = LocalDate.now();
      existing.shifts = 1;
      existing.note = "";
      existing.site = "";
    }
    initial = existing;
    start = restored == null ? initial.start : LocalDate.parse(restored.getString("date"));
    shifts = restored == null ? initial.shifts : restored.getInt("shifts");
    if (restored != null) {
      temp = restored.getString("temp");
      removed = restored.getBoolean("removed");
    }
  }

  void draw() {
    a.heading(a.bookingId == 0 ? "Заявка на аренду" : "Изменить заявку");
    LinearLayout summary = v.row();
    v.surface(summary, v.card, 12, true);
    v.pad(summary, 10, 10, 10);
    ImageView thumb = v.photo(machine.id);
    v.surface(thumb, v.tint, 8, false);
    summary.addView(thumb, v.dp(72), v.dp(60));
    v.gap(summary, 12);
    LinearLayout desc = v.col();
    desc.addView(v.medium(machine.name, 17, v.ink));
    v.gap(desc, 4);
    desc.addView(v.text(rub(machine.rate) + " за смену", 14, v.muted));
    v.grow(summary, desc);
    a.body.addView(summary);
    label("Объект");
    site = v.field("Адрес или название площадки", 160, true);
    site.setText(restored == null ? initial.site : restored.getString("site"));
    a.body.addView(site);
    label("Начало аренды");
    date = v.action(start.format(DATE), false, this::pickDate);
    a.body.addView(date);
    label("Количество смен");
    LinearLayout control = v.row();
    TextView minus = v.action("−", false, () -> step(-1)),
        plus = v.action("+", false, () -> step(1));
    minus.setContentDescription("Уменьшить число смен");
    plus.setContentDescription("Увеличить число смен");
    control.addView(minus, v.dp(52), -2);
    quantity = v.medium("", 16, v.ink);
    quantity.setGravity(Gravity.CENTER);
    v.grow(control, quantity);
    control.addView(plus, v.dp(52), -2);
    a.body.addView(control);
    label("Комментарий");
    note = v.field("Условия подъезда, задачи на объекте…", 600, false);
    note.setMinLines(2);
    note.setMaxLines(5);
    note.setText(restored == null ? initial.note : restored.getString("note"));
    a.body.addView(note);
    label("Фото площадки");
    photoArea = v.col();
    a.body.addView(photoArea);
    drawPhoto();
    v.gap(a.body, 16);
    v.divider(a.body);
    v.gap(a.body, 14);
    LinearLayout total = v.row();
    v.grow(total, v.text("Стоимость аренды", 15, v.muted));
    price = v.medium("", 21, v.ink);
    total.addView(price);
    a.body.addView(total);
    step(0);
    a.foot(a.bookingId == 0 ? "Сохранить заявку" : "Сохранить изменения", this::save);
  }

  private void label(String s) {
    v.gap(a.body, 16);
    a.body.addView(v.medium(s, 15, v.ink));
    v.gap(a.body, 6);
  }

  private void pickDate() {
    DatePickerDialog d =
        new DatePickerDialog(
            a,
            (picker, y, m, day) -> {
              start = LocalDate.of(y, m + 1, day);
              date.setText(start.format(DATE));
            },
            start.getYear(),
            start.getMonthValue() - 1,
            start.getDayOfMonth());
    d.getDatePicker()
        .setMinDate(
            LocalDate.now()
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli());
    d.show();
  }

  private void step(int n) {
    shifts = Math.max(1, Math.min(30, shifts + n));
    quantity.setText(shifts + " × 8 ч");
    price.setText(rub(cost(machine.rate, shifts)));
  }

  Bundle snapshot() {
    Bundle b = new Bundle();
    b.putString("site", site.getText().toString());
    b.putString("note", note.getText().toString());
    b.putString("date", start.toString());
    b.putInt("shifts", shifts);
    b.putString("temp", temp);
    b.putBoolean("removed", removed);
    return b;
  }

  boolean changed() {
    return !site.getText().toString().equals(initial.site)
        || !note.getText().toString().equals(initial.note)
        || shifts != initial.shifts
        || !start.equals(initial.start)
        || temp != null
        || (removed && initial.photo != null);
  }

  private void save() {
    String s = site.getText().toString().trim();
    String error = validate(s, start, LocalDate.now(), shifts);
    if (error != null) {
      if (s.length() < 3) {
        site.setError(error);
        site.requestFocus();
      } else a.say(error);
      return;
    }
    Booking b = new Booking();
    b.id = a.bookingId;
    b.machine = machine.id;
    b.start = start;
    b.shifts = shifts;
    b.site = s;
    b.note = note.getText().toString().trim();
    try {
      b.photo = photoBytes();
      if (a.store.save(a.owner, b) < 0) {
        a.say("Заявка больше недоступна");
        return;
      }
    } catch (IOException | android.database.SQLException ex) {
      a.say("Не удалось сохранить заявку. Проверь фото и свободное место");
      return;
    }
    if (b.id != 0 && !initial.start.equals(start))
      ru.rudarm.rental.data.Reminders.cancel(a, a.owner, b.id);
    discardTemp();
    a.tab(MainActivity.PROFILE);
    a.say("Заявка сохранена");
  }

  private byte[] photoBytes() throws IOException {
    if (temp != null) return Files.readAllBytes(new File(temp).toPath());
    return removed ? null : initial.photo;
  }

  void discardTemp() {
    if (temp != null) {
      new File(temp).delete();
      temp = null;
    }
  }

  private void drawPhoto() {
    photoArea.removeAllViews();
    try {
      byte[] bytes = photoBytes();
      if (bytes != null) {
        ImageView im = new ImageView(a);
        im.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
        im.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.surface(im, v.tint, 10, false);
        photoArea.addView(im, -1, v.dp(145));
        v.gap(photoArea, 7);
        photoArea.addView(
            v.action(
                "Убрать фото",
                false,
                () -> {
                  discardTemp();
                  removed = true;
                  drawPhoto();
                }));
        return;
      }
    } catch (IOException ex) {
      discardTemp();
      a.say("Фото недоступно. Выбери его ещё раз");
    }
    LinearLayout row = v.row();
    v.grow(row, v.action("Галерея", false, () -> launch(PICK)));
    v.gap(row, 8);
    v.grow(row, v.action("Камера", false, () -> launch(CAMERA)));
    photoArea.addView(row);
  }

  private void launch(int request) {
    Intent i =
        request == PICK
            ? new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("image/*")
            : new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
    try {
      a.startActivityForResult(i, request);
    } catch (ActivityNotFoundException ex) {
      a.say("На устройстве нет подходящего приложения");
    }
  }

  void receive(int request, Intent data) {
    if (data == null || (request != PICK && request != CAMERA)) return;
    File created = null;
    try {
      Bitmap bitmap;
      if (request == PICK) {
        Uri uri = data.getData();
        if (uri == null) return;
        bitmap = thumbnail(uri);
      } else {
        Object obj = data.getExtras() == null ? null : data.getExtras().get("data");
        bitmap = obj instanceof Bitmap ? (Bitmap) obj : null;
      }
      if (bitmap == null) throw new IOException();
      created = File.createTempFile("site-", ".jpg", a.getCacheDir());
      try (OutputStream out = new FileOutputStream(created)) {
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)) throw new IOException();
      }
      discardTemp();
      temp = created.getAbsolutePath();
      removed = false;
      drawPhoto();
    } catch (IOException | RuntimeException ex) {
      if (created != null) created.delete();
      a.say("Не удалось открыть фото");
    }
  }

  private Bitmap thumbnail(Uri uri) throws IOException {
    BitmapFactory.Options opts = new BitmapFactory.Options();
    opts.inJustDecodeBounds = true;
    try (InputStream in = a.getContentResolver().openInputStream(uri)) {
      BitmapFactory.decodeStream(in, null, opts);
    }
    if (opts.outWidth <= 0 || opts.outHeight <= 0) throw new IOException();
    opts.inJustDecodeBounds = false;
    opts.inSampleSize = 1;
    while (Math.max(opts.outWidth, opts.outHeight) / opts.inSampleSize > 900)
      opts.inSampleSize *= 2;
    try (InputStream in = a.getContentResolver().openInputStream(uri)) {
      return BitmapFactory.decodeStream(in, null, opts);
    }
  }
}
