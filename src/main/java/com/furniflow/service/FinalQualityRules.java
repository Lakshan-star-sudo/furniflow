package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import java.util.*;

/** Final inspection is a product/batch gate, not a manufacturing operation. */
public final class FinalQualityRules {
    private FinalQualityRules() {}
    public static boolean isFinal(String name) {
        if (name == null) return false;
        String n = name.trim().toLowerCase(Locale.ROOT);
        return n.equals("final inspection") || n.equals("final quality inspection") || n.equals("final quality") || n.equals("final qc");
    }
    public static QualityCheck latest(List<QualityCheck> history) {
        return history.stream().max(Comparator.comparing(QualityCheck::getQualityCheckId)).orElse(null);
    }
    /** A pending final marker is allowed at handoff; every real manufacturing stage must be complete. */
    public static List<ProductionStage> completedManufacturing(WorkOrderItem item, JobRepository jobs,
            ProductionStageRepository stages) {
        if (!"COMPLETED".equals(item.getStatus())) throw new IllegalArgumentException("Complete the work-order item before final inspection");
        if (item.getQuantity() == null || item.getQuantity() <= 0) throw new IllegalArgumentException("Invalid finished quantity");
        if (item.getOrderProduct().getProduct().getProductType() != ProductType.MANUFACTURED)
            throw new IllegalArgumentException("Only manufactured furniture enters final inspection");
        var workJobs = jobs.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId());
        if (workJobs.isEmpty()) throw new IllegalArgumentException("No production jobs recorded");
        var all = new ArrayList<ProductionStage>();
        boolean hasManufacturing = false;
        for (Job job : workJobs) {
            if (!"COMPLETED".equals(job.getStatus())) throw new IllegalArgumentException("Complete all production jobs before final inspection");
            var steps = stages.findByJob_JobId(job.getJobId());
            if (steps.isEmpty()) throw new IllegalArgumentException("Every job must have production stages");
            for (var step : steps) {
                if (!isFinal(step.getStageName())) {
                    hasManufacturing = true;
                    if (!"COMPLETED".equals(step.getStatus())) throw new IllegalArgumentException("Complete all manufacturing stages before final inspection");
                }
                all.add(step);
            }
        }
        if (!hasManufacturing) throw new IllegalArgumentException("Record at least one completed manufacturing operation");
        return all;
    }
    public static void requireIntermediateClear(List<ProductionStage> all, QualityCheckRepository checks, QualityReworkRepository reworks) {
        for (var step : all) {
            if (isFinal(step.getStageName())) continue;
            var latest = latest(checks.findByProductionStage_StageId(step.getStageId()));
            if (latest != null && !"PASSED".equals(latest.getResult()))
                throw new IllegalArgumentException("Resolve and re-inspect failed intermediate checks before final inspection");
            if (reworks.findByStage_StageIdOrderByReworkIdDesc(step.getStageId()).stream().anyMatch(r -> !"COMPLETED".equals(r.getStatus())))
                throw new IllegalArgumentException("Complete outstanding intermediate rework before final inspection");
        }
    }
    public static final List<String> CHECKLIST = List.of("dimensions", "stability", "finish", "joints", "specifications");
    public static String inspectionRemarks(String result, String notes, Map<String,String> checklist) {
        if (checklist == null || !checklist.keySet().equals(new HashSet<>(CHECKLIST)))
            throw new IllegalArgumentException("Complete all five final inspection criteria");
        if (checklist.values().stream().anyMatch(v -> !Set.of("PASS", "FAIL", "NA").contains(v == null ? "" : v)))
            throw new IllegalArgumentException("Each criterion must be PASS, FAIL or NA");
        boolean failed = checklist.containsValue("FAIL");
        if (checklist.values().stream().allMatch("NA"::equals) || failed != "FAILED".equals(result))
            throw new IllegalArgumentException("Overall result must match the checklist, with at least one applicable criterion");
        if (checklist.containsValue("NA") && (notes == null || notes.isBlank()))
            throw new IllegalArgumentException("Explain any not-applicable criteria in the remarks");
        if (notes != null && notes.trim().length() > 140) throw new IllegalArgumentException("Final inspection notes must not exceed 140 characters");
        String summary = "[Final QC: " + String.join(", ", CHECKLIST.stream().map(k -> k + "=" + checklist.get(k)).toList()) + "]";
        String text = summary + (notes == null || notes.isBlank() ? "" : " " + notes.trim());
        if (text.length() > 255) throw new IllegalArgumentException("Inspection notes are too long; use shorter remarks (maximum 140 characters)");
        return text;
    }
}
