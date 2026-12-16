package com.furniflow.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "quality_reworks", uniqueConstraints = @UniqueConstraint(name = "uk_quality_rework_failed_check", columnNames = "failed_check_id"))
public class QualityRework {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reworkId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private ProductionStage stage;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "failed_check_id", nullable = false, unique = true)
    private QualityCheck failedCheck;
    @Column(nullable = false, length = 20)
    private String status = "OPEN";
    @Column(nullable = false, length = 2000)
    private String correctiveAction;
    @Column(length = 2000)
    private String completionNotes;
    @Column(length = 255)
    private String completedBy;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    public Long getReworkId(){return reworkId;}
    public ProductionStage getStage(){return stage;}
    public void setStage(ProductionStage x){stage=x;}
    public QualityCheck getFailedCheck(){return failedCheck;}
    public void setFailedCheck(QualityCheck x){failedCheck=x;}
    public String getStatus(){return status;}
    public void setStatus(String x){status=x;}
    public String getCorrectiveAction(){return correctiveAction;}
    public void setCorrectiveAction(String x){correctiveAction=x;}
    public String getCompletionNotes(){return completionNotes;}
    public void setCompletionNotes(String x){completionNotes=x;}
    public String getCompletedBy(){return completedBy;}
    public void setCompletedBy(String x){completedBy=x;}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public void setCreatedAt(LocalDateTime x){createdAt=x;}
    public LocalDateTime getCompletedAt(){return completedAt;}
    public void setCompletedAt(LocalDateTime x){completedAt=x;}
}
