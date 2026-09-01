package com.wms.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cycle_counts")
@Getter
@Setter
@NoArgsConstructor
public class CycleCount extends BaseEntity {

    @Column(name = "cycle_count_number", nullable = false, unique = true, length = 50)
    private String cycleCountNumber;

    @ManyToOne
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    /** OPEN -> COUNTED -> POSTED. */
    @Column(name = "count_status", nullable = false, length = 30)
    private String countStatus = "OPEN";

    @ManyToOne
    @JoinColumn(name = "counted_by")
    private User countedBy;

    @ManyToOne
    @JoinColumn(name = "posted_by")
    private User postedBy;

    @Column(name = "posted_at")
    private LocalDateTime postedAt;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @OneToMany(mappedBy = "cycleCount", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<CycleCountLine> lines = new ArrayList<>();
}
