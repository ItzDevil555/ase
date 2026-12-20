package com.lhm.service;

import static com.lhm.ocl.Ocl.pre;

import com.lhm.model.Patient;
import com.lhm.model.Practitioner;
import com.lhm.model.TreatmentCourse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TreatmentManagementComponent implements ITreatmentService {

    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<>();
    private final List<Practitioner> practitioners = new ArrayList<>();
    private final AuditTrail audit;

    public TreatmentManagementComponent(AuditTrail audit) { this.audit = audit; }

    public void registerPractitioner(Practitioner practitioner) { practitioners.add(practitioner); }

    public List<Practitioner> getPractitioners() { return List.copyOf(practitioners); }

    @Override
    public TreatmentCourse createCourse(String courseId, Patient patient, LocalDate startDate) {
        pre(!courses.containsKey(courseId), "UniqueCourseId", courseId + " already exists");
        TreatmentCourse course = new TreatmentCourse(courseId, patient, startDate);
        courses.put(courseId, course);
        patient.addCourse(course);
        audit.record("COURSE_CREATED", courseId, patient.getPatientId());
        return course;
    }

    @Override
    public TreatmentCourse getCourse(String courseId) {
        TreatmentCourse course = courses.get(courseId);
        pre(course != null, "CourseExists", "Unknown course " + courseId);
        return course;
    }

    public List<TreatmentCourse> listAllCourses() { return List.copyOf(courses.values()); }

    /** Loops until a practitioner with free capacity is found. */
    public Practitioner allocatePractitioner(TreatmentCourse course) {
        for (Practitioner practitioner : practitioners) {
            if (practitioner.isAvailable()) {
                course.allocatePractitioner(practitioner);
                audit.record("PRACTITIONER_ALLOCATED", course.getCourseId(), practitioner.getName());
                return practitioner;
            }
        }
        pre(false, "PractitionerAvailable", "No practitioner has free capacity");
        return null;
    }
}
