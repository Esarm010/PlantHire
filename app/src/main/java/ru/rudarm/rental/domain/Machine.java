package ru.rudarm.rental.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class Machine {
  public final int id, rate;
  public final String name, category, spec, work, description;

  private Machine(
      int id,
      String name,
      String category,
      String spec,
      String work,
      int rate,
      String description) {
    this.id = id;
    this.name = name;
    this.category = category;
    this.spec = spec;
    this.work = work;
    this.rate = rate;
    this.description = description;
  }

  public static final List<Machine> FLEET =
      java.util.Collections.unmodifiableList(
          java.util.Arrays.asList(
              new Machine(
                  0,
                  "Гусеничный экскаватор",
                  "Экскаваторы",
                  "Масса 22 т",
                  "Ковш 1,1 м³",
                  24000,
                  "Для разработки котлованов и траншей. Гусеничная база подходит для работы на"
                      + " рыхлом грунте."),
              new Machine(
                  1,
                  "Фронтальный погрузчик",
                  "Погрузчики",
                  "Нагрузка 5 т",
                  "Ковш 3 м³",
                  20000,
                  "Для погрузки песка, щебня и грунта. Шарнирная рама помогает маневрировать на"
                      + " площадке."),
              new Machine(
                  2,
                  "Карьерный самосвал",
                  "Самосвалы",
                  "Нагрузка 25 т",
                  "Кузов 16 м³",
                  18000,
                  "Для вывоза грунта и доставки инертных материалов на объект. Предусмотри место"
                      + " для разгрузки."),
              new Machine(
                  3,
                  "Автомобильный кран",
                  "Автокраны",
                  "Подъём до 25 т",
                  "Стрела 28 м",
                  32000,
                  "Для монтажа конструкций и перемещения грузов. При оформлении укажи условия"
                      + " подъезда к месту установки.")));

  public static List<Machine> select(String query, int category, int order) {
    String needle = query.trim().toLowerCase(new Locale("ru"));
    List<Machine> result = new ArrayList<>();
    for (Machine m : FLEET) {
      if ((category == 0 || category == m.id + 1)
          && (m.name + " " + m.category + " " + m.spec + " " + m.work)
              .toLowerCase(new Locale("ru"))
              .contains(needle)) result.add(m);
    }
    Comparator<Machine> byRate = Comparator.comparingInt(m -> m.rate);
    if (order == 1) result.sort(byRate);
    if (order == 2) result.sort(byRate.reversed());
    return result;
  }
}
