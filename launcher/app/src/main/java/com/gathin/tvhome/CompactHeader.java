package com.gathin.tvhome;

import android.content.Context;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

/** Clock and cached weather share a single focusable pill when weather is available. */
final class CompactHeader extends LinearLayout {
    static final String SHOW_DATE = "top_bar_minimal_date";

    private final TextClock clock;
    private final TextClock date;
    private final LinearLayout weather;
    private final WeatherIcon icon;
    private final TextView temperature;
    private final View beforeDate;
    private final View beforeWeather;
    private boolean compact;
    private boolean showTime;
    private boolean showDate;
    private boolean timeValid;
    private boolean hasWeather;

    CompactHeader(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackgroundResource(R.drawable.top_bar_minimal_bg);
        setPaddingRelative(dp(11), 0, dp(11), 0);

        clock = new TextClock(context);
        clock.setFormat12Hour("h:mm a");
        clock.setFormat24Hour("HH:mm");
        textStyle(clock, 14);
        addView(clock);

        beforeWeather = divider();
        weather = new LinearLayout(context);
        weather.setGravity(Gravity.CENTER_VERTICAL);
        icon = new WeatherIcon(context);
        weather.addView(icon, new LayoutParams(dp(16), dp(16)));
        temperature = new TextView(context);
        textStyle(temperature, 14);
        LayoutParams temperatureParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        temperatureParams.setMarginStart(dp(3));
        weather.addView(temperature, temperatureParams);
        addView(weather);

        beforeDate = divider();
        date = new TextClock(context);
        String shortDate = DateFormat.getBestDateTimePattern(getResources().getConfiguration().getLocales().get(0), "MMMd");
        date.setFormat12Hour(shortDate);
        date.setFormat24Hour(shortDate);
        date.setMaxWidth(dp(104));
        date.setEllipsize(TextUtils.TruncateAt.END);
        textStyle(date, 13);
        addView(date);
        updateVisibility();
    }

    void configure(boolean compact, boolean showTime, boolean showDate) {
        this.compact = compact;
        this.showTime = showTime;
        this.showDate = showDate;
        updateVisibility();
    }

    boolean compact() {
        return compact;
    }

    void timeValid(boolean valid) {
        timeValid = valid;
        updateVisibility();
    }

    void weather(CharSequence degrees, String code, CharSequence summary) {
        hasWeather = degrees != null;
        if (hasWeather) {
            icon.setCode(code);
            temperature.setText(degrees);
        }
        setContentDescription(summary);
        updateVisibility();
    }

    private void updateVisibility() {
        boolean time = compact && timeValid && showTime;
        boolean calendar = compact && timeValid && showDate;
        boolean weatherVisible = compact && hasWeather;
        clock.setVisibility(time ? VISIBLE : GONE);
        date.setVisibility(calendar ? VISIBLE : GONE);
        beforeDate.setVisibility((time || weatherVisible) && calendar ? VISIBLE : GONE);
        beforeWeather.setVisibility(time && weatherVisible ? VISIBLE : GONE);
        weather.setVisibility(weatherVisible ? VISIBLE : GONE);
        setVisibility(time || calendar || weatherVisible ? VISIBLE : GONE);
        setFocusable(weatherVisible);
        setClickable(weatherVisible);
    }

    private View divider() {
        View divider = new View(getContext());
        divider.setBackgroundColor(0x55C6D9EF);
        LayoutParams params = new LayoutParams(dp(1), dp(12));
        params.setMarginStart(dp(8));
        params.setMarginEnd(dp(8));
        addView(divider, params);
        return divider;
    }

    private static void textStyle(TextView view, int size) {
        view.setTextColor(TopBarStyle.FOCUSED_INK);
        view.setTextSize(size);
        view.setSingleLine(true);
        view.setIncludeFontPadding(false);
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
