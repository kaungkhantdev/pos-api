package com.astronity.pos.kitchen.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class StationNotFoundException extends NotFoundException {
    public  StationNotFoundException(Long id)
    {
        super("STATION_NOT_FOUND", "Station with id " + id + " not found");
    }
}
