package ru.rudarm.rental.ui;

import static ru.rudarm.rental.domain.RentalRules.rub;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import ru.rudarm.rental.R;
import ru.rudarm.rental.data.*;
import ru.rudarm.rental.domain.*;

public final class MainActivity extends Activity {
  static final int HOME = 0,
      CATALOG = 1,
      DETAIL = 2,
      FORM = 3,
      PROFILE = 4,
      SCHEDULE = 5,
      TICKET = 6,
      WEATHER = 7;
  final ArrayList<Integer> stack = new ArrayList<>();
  int machine, category, sort;
  long bookingId;
  java.time.LocalDate scheduleDay;
  String query = "", owner;
  RentalStore store;
  Views v;
  LinearLayout frame, body;
  ScrollView scroll;
  BookingForm form;
  boolean dark;
  private Bundle pendingDraft;
  private int restoreScroll;

  SharedPreferences prefs() {
    return getSharedPreferences("settings", MODE_PRIVATE);
  }

  @Override
  public void onCreate(Bundle state) {
    dark =
        prefs()
            .getBoolean(
                "dark",
                (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES);
    if (dark) setTheme(R.style.NightTheme);
    super.onCreate(state);
    v = new Views(this, dark);
    store = new RentalStore(this);
    owner = prefs().getString("owner", "");
    if (state != null) {
      ArrayList<Integer> saved = state.getIntegerArrayList("stack");
      if (saved != null) stack.addAll(saved);
      if (state.containsKey("scheduleDay"))
        scheduleDay = java.time.LocalDate.ofEpochDay(state.getLong("scheduleDay"));
      machine = state.getInt("machine");
      category = state.getInt("category");
      sort = state.getInt("sort");
      query = state.getString("query", "");
      bookingId = state.getLong("booking");
      pendingDraft = state.getBundle("draft");
      restoreScroll = state.getInt("scroll");
    }
    if (stack.isEmpty()) stack.add(HOME);
    if (state == null && getIntent() != null && owner.equals(getIntent().getStringExtra("owner"))) {
      long id = getIntent().getLongExtra("ticket", 0);
      if (id > 0 && store.get(owner, id) != null) {
        bookingId = id;
        stack.add(SCHEDULE);
        stack.add(TICKET);
      }
    }
    render();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putIntegerArrayList("stack", new ArrayList<>(stack));
    if (scheduleDay != null) out.putLong("scheduleDay", scheduleDay.toEpochDay());
    out.putInt("machine", machine);
    out.putInt("category", category);
    out.putInt("sort", sort);
    out.putString("query", query);
    out.putLong("booking", bookingId);
    out.putInt("scroll", scroll.getScrollY());
    if (form != null) out.putBundle("draft", form.snapshot());
  }

  @Override
  protected void onDestroy() {
    store.close();
    super.onDestroy();
  }

  int screen() {
    return stack.get(stack.size() - 1);
  }

  void tab(int next) {
    stack.clear();
    stack.add(HOME);
    if (next != HOME) stack.add(next);
    render();
  }

  void push(int next) {
    stack.add(next);
    render();
  }

  void openTicket(long id) {
    bookingId = id;
    push(TICKET);
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] perms, int[] grants) {
    super.onRequestPermissionsResult(code, perms, grants);
    if (code == 82 && screen() == TICKET) {
      if (grants.length > 0 && grants[0] == android.content.pm.PackageManager.PERMISSION_GRANTED)
        new PlanningScreens(this).chooseReminder();
      else say("Уведомления отключены в настройках Android");
    }
  }

  void openMachine(int id) {
    machine = id;
    push(DETAIL);
  }

  void startForm(int id, long booking) {
    machine = id;
    bookingId = booking;
    pendingDraft = null;
    push(FORM);
  }

  @Override
  public void onBackPressed() {
    if (form != null && form.changed()) {
      new AlertDialog.Builder(this)
          .setTitle("Выйти без сохранения?")
          .setNegativeButton("Продолжить", null)
          .setPositiveButton(
              "Выйти",
              (d, w) -> {
                form.discardTemp();
                back();
              })
          .show();
    } else back();
  }

  private void back() {
    if (stack.size() < 2) {
      super.onBackPressed();
      return;
    }
    stack.remove(stack.size() - 1);
    render();
  }

  void say(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  void render() {
    form = null;
    getWindow().setStatusBarColor(v.bg);
    getWindow().setNavigationBarColor(v.bg);
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            dark
                ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    frame = v.col();
    frame.setBackgroundColor(v.bg);
    frame.setFocusableInTouchMode(true);
    setContentView(frame);
    boolean sub = screen() == DETAIL || screen() == FORM || screen() >= SCHEDULE;
    LinearLayout head = v.row();
    v.pad(head, 20, 8, 8);
    if (sub) {
      head.addView(
          v.iconButton(R.drawable.ic_back, "Назад", this::onBackPressed), v.dp(44), v.dp(44));
      v.gap(head, 12);
    } else {
      ImageView mark = new ImageView(this);
      mark.setImageResource(R.drawable.mark);
      v.surface(mark, Views.c("#292C27"), 7, false);
      head.addView(mark, v.dp(32), v.dp(32));
      v.gap(head, 10);
    }
    v.grow(head, v.medium("РудАрм", 19, v.ink));
    head.addView(v.label("АРЕНДА ТЕХНИКИ"));
    frame.addView(head);
    v.divider(frame);
    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setVerticalScrollBarEnabled(false);
    frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    FrameLayout center = new FrameLayout(this);
    scroll.addView(center);
    body = v.col();
    v.pad(body, 20, 22, 22);
    int width = Math.min(getResources().getDisplayMetrics().widthPixels, v.dp(740));
    center.addView(
        body, new FrameLayout.LayoutParams(width, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    switch (screen()) {
      case HOME:
        home();
        break;
      case CATALOG:
        new FleetScreens(this).catalog();
        break;
      case DETAIL:
        new FleetScreens(this).detail();
        break;
      case FORM:
        form = new BookingForm(this, pendingDraft);
        pendingDraft = null;
        form.draw();
        break;
      case SCHEDULE:
        new PlanningScreens(this).schedule();
        break;
      case TICKET:
        new PlanningScreens(this).ticket();
        break;
      case WEATHER:
        new WeatherScreen(this).draw();
        break;
      case PROFILE:
        new ProfileScreen(this).draw();
        break;
      default:
        throw new IllegalStateException();
    }
    if (!sub) nav();
    if (restoreScroll != 0) {
      int y = restoreScroll;
      restoreScroll = 0;
      ScrollView target = scroll;
      target.post(() -> target.scrollTo(0, y));
    }
  }

  void heading(String text) {
    body.addView(v.title(text, 34));
    v.gap(body, 16);
  }

  void foot(String text, Runnable run) {
    v.divider(frame);
    LinearLayout bar = v.col();
    v.pad(bar, 20, 8, 8);
    bar.addView(v.action(text, true, run));
    frame.addView(bar);
  }

  private void nav() {
    v.divider(frame);
    LinearLayout bar = v.row();
    v.pad(bar, 8, 3, 3);
    int[] pages = {HOME, CATALOG, PROFILE},
        icons = {R.drawable.ic_home, R.drawable.ic_catalog, R.drawable.ic_profile};
    String[] names = {"Главная", "Каталог", "Профиль"};
    for (int i = 0; i < pages.length; i++) {
      int next = pages[i];
      boolean active = next == screen();
      LinearLayout item = v.col();
      item.setGravity(Gravity.CENTER);
      v.pad(item, 4, 5, 5);
      item.addView(v.icon(icons[i], active ? v.accent : v.muted), v.dp(20), v.dp(20));
      v.gap(item, 3);
      TextView caption = v.medium(names[i], 12, active ? v.accent : v.muted);
      caption.setGravity(Gravity.CENTER);
      item.addView(caption);
      if (active) v.surface(item, v.tint, 10, false);
      v.click(item, () -> tab(next));
      item.setSelected(active);
      v.grow(bar, item);
    }
    frame.addView(bar);
  }

  private void home() {
    body.addView(v.label("ПАРК ТЕХНИКИ"));
    v.gap(body, 7);
    body.addView(v.title("Техника для\nтвоего объекта", 38));
    v.gap(body, 17);
    FrameLayout cover = new FrameLayout(this);
    v.surface(cover, v.tint, 14, false);
    cover.addView(v.photo(0), -1, -1);
    TextView tag = v.medium("Экскаваторы", 13, Color.WHITE);
    v.pad(tag, 12, 7, 7);
    v.surface(tag, 0xCC30352E, 20, false);
    FrameLayout.LayoutParams tagPos =
        new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT);
    tagPos.setMargins(v.dp(13), 0, 0, v.dp(12));
    cover.addView(tag, tagPos);
    v.click(cover, () -> openMachine(0));
    cover.setContentDescription("Гусеничный экскаватор, подробнее");
    body.addView(
        cover,
        -1,
        v.dp(
            getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE
                ? 190
                : 188));
    v.gap(body, 12);
    body.addView(v.action("Открыть каталог  →", true, () -> tab(CATALOG)));
    v.gap(body, 26);
    body.addView(v.action("Календарь смен", false, () -> push(SCHEDULE)));
    v.gap(body, 16);
    body.addView(v.title("Виды техники", 25));
    v.gap(body, 8);
    for (Machine m : Machine.FLEET) {
      LinearLayout row = v.row();
      v.pad(row, 2, 12, 12);
      v.grow(row, v.medium(m.category, 16, v.ink));
      row.addView(v.text(rub(m.rate) + " / смена", 14, v.muted));
      v.gap(row, 10);
      row.addView(v.icon(R.drawable.ic_chevron, v.accent), v.dp(16), v.dp(16));
      v.click(
          row,
          () -> {
            category = m.id + 1;
            query = "";
            tab(CATALOG);
          });
      body.addView(row);
      v.divider(body);
    }
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (result == RESULT_OK && form != null) form.receive(request, data);
  }
}
