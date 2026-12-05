package com.astronity.pos.kitchen.entity;

import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "stations")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Station {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_stations_store"
            )
    )
    private Store store;

    @Column
    private String name;

    @Column(length = 50)
    private String type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "printer_id",
            foreignKey = @ForeignKey(
                    name = "fk_stations_printer"
            )
    )
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Printer printer;
}
