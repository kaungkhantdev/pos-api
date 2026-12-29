package com.astronity.pos.kitchen.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class KitchenTicketNotFoundException extends NotFoundException {
    public KitchenTicketNotFoundException(Long id) {
        super("KITCHEN_TICKET_NOT_FOUND", "Kitchen ticket " + id + " not found");
    }
}
