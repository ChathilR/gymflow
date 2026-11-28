package com.gymflow.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting helpers used from templates as {@code ${@fmt.money(x)}} so money and dates
 * look the same on every page.
 */
@Component("fmt")
public class Fmt {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

    private final String currency;

    public Fmt(@Value("${gymflow.currency:$}") String currency) {
        this.currency = currency;
    }

    public String money(BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        String symbol = currency.length() > 1 ? currency + " " : currency;
        return symbol + format.format(v);
    }

    public String date(LocalDate value) {
        return value == null ? "-" : value.format(DATE);
    }

    public String dateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DATE_TIME);
    }

    public String time(LocalDateTime value) {
        return value == null ? "-" : value.format(TIME);
    }

    /** "BANK_TRANSFER" -> "Bank transfer". */
    public String label(Enum<?> value) {
        if (value == null) {
            return "-";
        }
        String s = value.name().replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public String duration(Long minutes) {
        if (minutes == null) {
            return "In gym";
        }
        return minutes >= 60 ? (minutes / 60) + "h " + (minutes % 60) + "m" : minutes + "m";
    }
}
