package ru.rudarm.rental.data;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.json.*;

public final class Forecast {
  public static final String URL_MOSCOW =
      "https://api.open-meteo.com/v1/forecast?latitude=55.75&longitude=37.62&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Europe%2FMoscow&forecast_days=3";

  public static final class Day {
    public final LocalDate date;
    public final double low, high;
    public final Integer rain;

    Day(LocalDate day, double low, double high, Integer rain) {
      this.date = day;
      this.low = low;
      this.high = high;
      this.rain = rain;
    }
  }

  public static List<Day> parse(String json) throws JSONException {
    JSONObject d = new JSONObject(json).getJSONObject("daily");
    JSONArray dates = d.getJSONArray("time"),
        lo = d.getJSONArray("temperature_2m_min"),
        hi = d.getJSONArray("temperature_2m_max"),
        rain = d.getJSONArray("precipitation_probability_max");
    if (dates.length() == 0
        || dates.length() != lo.length()
        || dates.length() != hi.length()
        || dates.length() != rain.length()) throw new JSONException("Неполный прогноз");
    List<Day> days = new ArrayList<>();
    for (int i = 0; i < dates.length(); i++)
      days.add(
          new Day(
              LocalDate.parse(dates.getString(i)),
              lo.getDouble(i),
              hi.getDouble(i),
              rain.isNull(i) ? null : rain.getInt(i)));
    return days;
  }

  public static String fetch() throws IOException, JSONException {
    HttpURLConnection conn = (HttpURLConnection) new URL(URL_MOSCOW).openConnection();
    conn.setConnectTimeout(7000);
    conn.setReadTimeout(7000);
    try {
      if (conn.getResponseCode() != 200) throw new IOException("Сервис временно недоступен");
      try (BufferedReader r =
          new BufferedReader(
              new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
        StringBuilder json = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) {
          json.append(line);
          if (json.length() > 65536) throw new IOException("Слишком большой ответ");
        }
        String value = json.toString();
        parse(value);
        return value;
      }
    } finally {
      conn.disconnect();
    }
  }
}
