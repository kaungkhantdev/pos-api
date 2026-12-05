package com.astronity.pos.kitchen.entity;

import com.astronity.pos.kitchen.enums.TicketStatus;
import com.astronity.pos.order.entity.Order;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** What one station (Kitchen, Bar…) has to make for one send of an order. Never changed after sending. */
@Entity
@Table(
        name = "kitchen_tickets",
        indexes = @Index(name = "idx_kitchen_tickets_station_status", columnList = "station_id, status")
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class KitchenTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_kitchen_tickets_order"))
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false, foreignKey = @ForeignKey(name = "fk_kitchen_tickets_station"))
    private Station station;

    /** e.g. KOT-1042 */
    @Column(name = "ticket_no", nullable = false)
    private String ticketNo;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.queued;

    @Builder.Default
    @Column(name = "is_priority", nullable = false)
    private Boolean isPriority = false;

    @Builder.Default
    @Column(name = "sort_position", nullable = false)
    private Integer sortPosition = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ready_at")
    private LocalDateTime readyAt;

    @Column(name = "served_at")
    private LocalDateTime servedAt;

    @Builder.Default
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<KitchenTicketItem> items = new ArrayList<>();
}
