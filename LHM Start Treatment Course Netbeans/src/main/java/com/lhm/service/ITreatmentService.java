package com.lhm.service;

import com.lhm.model.Patient;
import com.lhm.model.TreatmentCourse;
import java.time.LocalDate;

public interface ITreatmentService {
    TreatmentCourse createCourse(String courseId, Patient patient, LocalDate startDate);

    TreatmentCourse getCourse(String courseId);
}
