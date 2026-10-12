package com.astronity.pos.store.entity;

import com.astronity.pos.store.enums.PrinterConnection;
import com.astronity.pos.store.enums.PrinterPurpose;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "printers")
@Setter
@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Printer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "store_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_printers_store"
            )
    )
    private Store store;

    @Column()
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrinterConnection connection;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrinterPurpose purpose;
}
