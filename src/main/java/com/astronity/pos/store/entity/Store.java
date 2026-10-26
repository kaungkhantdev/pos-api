
package com.astronity.pos.store.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "stores")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    @Column(nullable = false)
    private String phone;

    @Column(name = "tax_id", nullable = false, columnDefinition = "TEXT")
    private String taxId;

    @Column(nullable = false)
    private String currency = "THB";

    @Column(name = "tax_rate", nullable = false, precision = 8, scale = 2)
    private BigDecimal taxRate = new BigDecimal(0.07);

    @Column(name = "prices_include_tax", nullable = false)
    private Boolean pricesIncludeTax = true;

    @Column(name = "receipt_header", columnDefinition = "TEXT")
    private String receiptHeader;

    @Column(name = "receipt_footer", columnDefinition = "TEXT")
    private String receiptFooter;

    @Column(name = "paper_size", length = 40)
    private String paperSize;

    @Column(name = "receipt_copies", nullable = false)
    private Integer receiptCopies = 1;

    @Column(name = "auto_print_ticket", nullable = false)
    private Boolean autoPrintTicket = false;

    @Column(name = "auto_print_receipt", nullable = false)
    private Boolean autoPrintReceipt = false;

    @Column(name = "open_drawer_on_cash", nullable = false)
    private Boolean openDrawerOnCash = false;
}
