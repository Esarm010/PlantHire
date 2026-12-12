package ru.rudarm.rental.ui;

import static org.junit.Assert.*;

import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.rudarm.rental.data.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w393dp-h850dp-port-mdpi")
public class RentalFlowTest {
  private static View find(View view, String text) {
    if (view instanceof TextView && ((TextView) view).getText().toString().equals(text))
      return view;
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        View hit = find(group.getChildAt(i), text);
        if (hit != null) return hit;
      }
    }
    return null;
  }

  private static void tap(MainActivity a, String text) {
    View view = find(a.frame, text);
    assertNotNull(text, view);
    while (!view.isClickable() && view.getParent() instanceof View) view = (View) view.getParent();
    assertTrue(view.performClick());
  }

  @Test
  public void createRotateEditAndDelete() {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity a = controller.get();
    tap(a, "Открыть каталог  →");
    tap(a, "Гусеничный экскаватор");
    tap(a, "Оформить заявку");
    tap(a, "Сохранить заявку");
    assertNotNull(a.form.site.getError());
    a.form.site.setText("Объект на Южной");
    tap(a, "+");
    controller.recreate();
    a = controller.get();
    assertEquals("Объект на Южной", a.form.site.getText().toString());
    assertEquals(2, a.form.shifts);
    tap(a, "Сохранить заявку");
    assertEquals(MainActivity.PROFILE, a.screen());
    assertNotNull(find(a.frame, "48 000 ₽"));
    tap(a, "Изменить");
    a.form.note.setText("Въезд со двора");
    tap(a, "Сохранить изменения");
    Booking b = a.store.list("").get(0);
    assertEquals("Въезд со двора", b.note);
    assertEquals(2, b.shifts);
    tap(a, "Ещё");
    android.app.AlertDialog options =
        org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
    options.getListView().performItemClick(null, 1, 1);
    org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    assertTrue(a.store.list("").isEmpty());
    controller.pause().stop().destroy();
  }

  @Test
  public void accountsAndBookingsStayIsolated() {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
    RentalStore db = a.store;
    assertTrue(db.register("ARMAN", "pass-2026"));
    assertFalse(db.register("arman", "different"));
    assertTrue(db.authenticate("Arman", "pass-2026"));
    assertFalse(db.authenticate("arman", "bad"));
    Booking b = new Booking();
    b.site = "Южная";
    b.start = java.time.LocalDate.now();
    b.shifts = 1;
    b.note = "";
    b.photo = new byte[] {1, 2};
    long id = db.save("", b);
    assertNull(db.get("arman", id));
    assertFalse(db.delete("arman", id));
    b.id = id;
    assertEquals(-1L, db.save("arman", b));
    assertArrayEquals(b.photo, db.get("", id).photo);
  }

  @Test
  public void cameraAttachmentSurvivesRecreationAndRelaunch() {
    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity a = controller.get();
    a.startForm(1, 0);
    a.form.site.setText("Площадка 14");
    android.graphics.Bitmap image =
        android.graphics.Bitmap.createBitmap(20, 20, android.graphics.Bitmap.Config.ARGB_8888);
    a.onActivityResult(
        BookingForm.CAMERA,
        android.app.Activity.RESULT_OK,
        new android.content.Intent().putExtra("data", image));
    controller.recreate();
    a = controller.get();
    tap(a, "Сохранить заявку");
    long id = a.store.list("").get(0).id;
    controller.pause().stop().destroy();
    MainActivity next = Robolectric.buildActivity(MainActivity.class).setup().get();
    assertNotNull(next.store.get("", id).photo);
    next.startForm(1, id);
    tap(next, "Убрать фото");
    tap(next, "Сохранить изменения");
    assertNull(next.store.get("", id).photo);
  }
}
