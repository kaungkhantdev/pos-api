package com.astronity.pos.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDate;

@Embeddable
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode()
public class OrderSequenceId implements Serializable {
    @Column(name = "store_id")
    private Long storeId;

    /** which counter, e.g. "pickup" */
    @Column(name = "name", length = 50)
    private String name;

    /** counters restart every day */
    @Column(name = "business_date")
    private LocalDate businessDate;
}
