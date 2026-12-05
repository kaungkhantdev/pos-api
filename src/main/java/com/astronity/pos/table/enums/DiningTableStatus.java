package com.astronity.pos.table.enums;

/** dining_tables.status, stored lowercase like the column default ('available') */
public enum DiningTableStatus {
    available,
    occupied,
    reserved,
    /** the guests asked for the bill */
    billing
}
