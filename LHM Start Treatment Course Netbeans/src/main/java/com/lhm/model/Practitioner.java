package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;
import static com.lhm.ocl.Ocl.pre;

import java.util.ArrayList;
import java.util.List;

public class Practitioner {

    private final String staffId;
    private final String name;
    private final String speciality;
    private final int maxActiveCourses;
    private final List<String> activeCourses = new ArrayList<>();

    public Practitioner(String staffId, String name, String speciality, int maxActiveCourses) {
        inv(maxActiveCourses >= 1, "ValidCaseload", "Caseload must be at least 1");
        this.staffId = staffId;
        this.name = name;
        this.speciality = speciality;
        this.maxActiveCourses = maxActiveCourses;
    }

    public String getStaffId() { return staffId; }
    public String getName() { return name; }
    public String getSpeciality() { return speciality; }
    public String getRole() { return "Practitioner"; }
    public List<String> getActiveCourses() { return List.copyOf(activeCourses); }

    public boolean isAvailable() {
        return activeCourses.size() < maxActiveCourses;
    }

    public void assign(String courseId) {
        pre(isAvailable(), "PractitionerAvailable", name + " has no free capacity");
        activeCourses.add(courseId);
    }

    public void release(String courseId) {
        activeCourses.remove(courseId);
    }
}
