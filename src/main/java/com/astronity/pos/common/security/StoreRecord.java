package com.astronity.pos.common.security;

import com.astronity.pos.common.exception.NotFoundException;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.customer.exception.CustomerNotFoundException;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.exception.KitchenTicketNotFoundException;
import com.astronity.pos.kitchen.exception.ModifierNotFoundException;
import com.astronity.pos.kitchen.exception.StationNotFoundException;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.exception.CategoryNotFoundException;
import com.astronity.pos.menu.exception.ProductNotFoundException;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.exception.OrderNotFoundException;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.exception.PrinterNotFoundException;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.exception.DiningTableNotFoundException;

import java.util.function.Function;

/**
 * Records that belong to a store. Rules name them in lower case, like
 * {@code @permissions.hasFor('printer', #id, 'settings')}.
 */
public enum StoreRecord {
    category(Category.class, "store.id", CategoryNotFoundException::new),
    customer(Customer.class, "store.id", CustomerNotFoundException::new),
    ingredient(Ingredient.class, "store.id", IngredientNotFoundException::new),
    modifier(Modifier.class, "store.id", ModifierNotFoundException::new),
    order(Order.class, "store.id", OrderNotFoundException::new),
    printer(Printer.class, "store.id", PrinterNotFoundException::new),
    product(Product.class, "store.id", ProductNotFoundException::new),
    station(Station.class, "store.id", StationNotFoundException::new),
    table(DiningTable.class, "store.id", DiningTableNotFoundException::new),
    ticket(KitchenTicket.class, "station.store.id", KitchenTicketNotFoundException::new);

    final String storeIdQuery;
    final Function<Long, NotFoundException> notFound;

    StoreRecord(Class<?> entity, String storeId, Function<Long, NotFoundException> notFound) {
        this.storeIdQuery = "SELECT r." + storeId + " FROM " + entity.getName() + " r WHERE r.id = :id";
        this.notFound = notFound;
    }
}
