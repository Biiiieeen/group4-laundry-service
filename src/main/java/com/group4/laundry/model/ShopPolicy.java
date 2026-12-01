package com.group4.laundry.model;

import java.math.BigDecimal;

/** Named storage settings. Orders retain their own stored fee and free-day snapshots. */
public record ShopPolicy(int id, String name, int freeStorageDays, int reminderAfterDays,
                         BigDecimal storageFeePerDay, int reviewAfterDays) { }
