package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;
import static com.lhm.ocl.Ocl.post;
import static com.lhm.ocl.Ocl.pre;

import com.lhm.item.MedicineItem;
import com.lhm.item.TreatmentItem;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Aggregate root of the Start Treatment Course use case. */
public class TreatmentCourse {

    private final String courseId;
    private final Patient patient;
    private final LocalDate startDate;
    private CourseStatus status = CourseStatus.PLANNED;
    private Practitioner practitioner;
    private final List<TreatmentItem> items = new ArrayList<>();
    private final List<CostEstimate> estimates = new ArrayList<>();
    private BigDecimal restartFee = Money.ZERO;
    private BigDecimal finalCost;
    private LocalDate completionDate;
    private boolean estimateStale; // true when the items or fees changed after the last estimate

    public TreatmentCourse(String courseId, Patient patient, LocalDate startDate) {
        this.courseId = courseId;
        this.patient = patient;
        this.startDate = startDate;
        checkInvariants();
    }

    public String getCourseId() { return courseId; }
    public Patient getPatient() { return patient; }
    public LocalDate getStartDate() { return startDate; }
    public CourseStatus getStatus() { return status; }
    public Practitioner getPractitioner() { return practitioner; }
    public BigDecimal getRestartFee() { return restartFee; }
    public BigDecimal getFinalCost() { return finalCost; }
    public LocalDate getCompletionDate() { return completionDate; }
    public List<TreatmentItem> getItems() { return List.copyOf(items); }
    public List<CostEstimate> getEstimates() { return List.copyOf(estimates); }
    public boolean isEstimateStale() { return estimateStale; }

    public void checkInvariants() {
        inv(status == CourseStatus.PLANNED || items.size() >= 1,
                "ActiveCourseHasItem", "A course past PLANNED needs at least one item (1..*)");
        inv(items.stream().allMatch(i -> i.getCost().signum() > 0),
                "PositiveItemCost", "Every item must cost more than 0");
    }

    public void allocatePractitioner(Practitioner p) {
        pre(practitioner == null, "OneContactPractitioner", "Course already has a practitioner");
        pre(p.isAvailable(), "PractitionerAvailable", p.getName() + " is not available");
        p.assign(courseId);
        practitioner = p;
        post(practitioner == p, "PractitionerAllocated", "Allocation failed");
    }

    public void addItem(TreatmentItem item) {
        pre(status == CourseStatus.PLANNED || status == CourseStatus.ACTIVE,
                "CourseEditable", "Only PLANNED or ACTIVE courses can be edited");
        pre(!(item instanceof MedicineItem m && patient.getRecord().hasAllergy(m.getIngredient())),
                "NoAllergyConflict", "Patient is allergic to this ingredient");
        int before = items.size();
        items.add(item);
        if (status == CourseStatus.ACTIVE) {
            estimateStale = true; // the accepted estimate no longer covers every item
        }
        checkInvariants();
        post(items.size() == before + 1, "ItemAdded", "Item was not added");
        post(status != CourseStatus.ACTIVE || estimateStale, "ReestimateFlagged",
                "An item added to an ACTIVE course must flag the estimate as stale");
    }

    public BigDecimal baseCost() {
        return Money.round(items.stream().map(TreatmentItem::getCost).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public int totalDurationMinutes() {
        return items.stream().mapToInt(TreatmentItem::getDurationMinutes).sum();
    }

    public void recordEstimate(CostEstimate estimate) {
        int before = estimates.size();
        estimates.add(estimate);
        estimateStale = false;
        post(estimates.size() == before + 1 && estimate.getVersion() == estimates.size(),
                "EstimateVersioned", "Estimate versions must be sequential");
    }

    public Optional<CostEstimate> acceptedEstimate() {
        return estimates.stream().filter(e -> e.getStatus() == EstimateStatus.ACCEPTED).reduce((a, b) -> b);
    }

    public void activate() {
        pre(status == CourseStatus.PLANNED, "ActivatePlannedOnly", "Only a PLANNED course can be activated");
        pre(practitioner != null, "PractitionerAllocated", "No practitioner allocated");
        pre(acceptedEstimate().isPresent(), "EstimateAccepted", "Client has not accepted an estimate");
        status = CourseStatus.ACTIVE;
        checkInvariants();
        post(status == CourseStatus.ACTIVE, "CourseActivated", "Activation failed");
    }

    public void suspend() {
        pre(status == CourseStatus.ACTIVE, "SuspendActiveOnly", "Only an ACTIVE course can be suspended");
        status = CourseStatus.SUSPENDED;
    }

    public void cancel() {
        pre(status == CourseStatus.PLANNED || status == CourseStatus.ACTIVE || status == CourseStatus.SUSPENDED,
                "CancelOpenOnly", "Course is already closed");
        status = CourseStatus.CANCELLED;
        release();
    }

    public void restart(BigDecimal fee) {
        pre((status == CourseStatus.SUSPENDED || status == CourseStatus.CANCELLED) && fee.signum() > 0,
                "ValidRestartState", "Course must be SUSPENDED or CANCELLED and the restart fee positive");
        if (status == CourseStatus.CANCELLED && practitioner != null) {
            practitioner.assign(courseId);
        }
        status = CourseStatus.ACTIVE;
        restartFee = Money.round(fee);
        estimateStale = true; // the restart fee is not in the last estimate
        post(status == CourseStatus.ACTIVE && restartFee.compareTo(Money.round(fee)) == 0 && estimateStale,
                "CourseRestartedWithFee", "Restart post-condition failed");
    }

    public void complete(BigDecimal cost, LocalDate when) {
        pre(status == CourseStatus.ACTIVE, "CompleteActiveOnly", "Only an ACTIVE course can be completed");
        pre(cost.signum() >= 0 && !when.isBefore(startDate), "ValidCompletion",
                "Final cost must be >= 0 and the date cannot precede the start");
        pre(!estimateStale, "EstimateCurrent", "Items or fees changed after the last estimate; estimate again first");
        finalCost = Money.round(cost);
        completionDate = when;
        status = CourseStatus.COMPLETED;
        release();
        post(status == CourseStatus.COMPLETED && !completionDate.isBefore(startDate),
                "CourseCompleted", "Completion not recorded");
    }

    private void release() {
        if (practitioner != null) {
            practitioner.release(courseId);
        }
    }
}
