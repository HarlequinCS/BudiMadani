package com.example.budimadani;

import androidx.annotation.NonNull;

/** Latest fuel price row from api.data.gov.my (series_type = level). */
public final class FuelPrices {

    private final String date;
    private final double ron95;
    private final double ron97;
    private final double diesel;
    /** BUDI 95 / BUDI MADANI subsidised RON95 rate (RM/L). */
    private final double ron95Budi95;

    public FuelPrices(@NonNull String date, double ron95, double ron97, double diesel,
                      double ron95Budi95) {
        this.date = date;
        this.ron95 = ron95;
        this.ron97 = ron97;
        this.diesel = diesel;
        this.ron95Budi95 = ron95Budi95;
    }

    @NonNull
    public String getDate() {
        return date;
    }

    public double getRon95() {
        return ron95;
    }

    public double getRon97() {
        return ron97;
    }

    public double getDiesel() {
        return diesel;
    }

    public double getRon95Budi95() {
        return ron95Budi95;
    }
}
