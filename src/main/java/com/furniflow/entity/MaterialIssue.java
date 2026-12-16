package com.furniflow.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A single, immutable material-issue event for a manufacturing work order. */
@Entity
@Table(name = "material_issues", uniqueConstraints =
    @UniqueConstraint(name="uk_material_issue_work_order", columnNames="work_order_id"))
public class MaterialIssue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long issueId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="work_order_id", nullable=false, unique=true)
    private WorkOrder workOrder;
    @Column(nullable=false)
    private LocalDateTime issuedAt;
    public Long getIssueId(){return issueId;}
    public WorkOrder getWorkOrder(){return workOrder;}
    public void setWorkOrder(WorkOrder value){workOrder=value;}
    public LocalDateTime getIssuedAt(){return issuedAt;}
    public void setIssuedAt(LocalDateTime value){issuedAt=value;}
}
