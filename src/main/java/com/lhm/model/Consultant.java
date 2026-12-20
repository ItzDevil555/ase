package com.lhm.model;

public class Consultant extends Practitioner {

    public Consultant(String staffId, String name, String speciality, int maxActiveCourses) {
        super(staffId, name, speciality, maxActiveCourses);
    }

    @Override
    public String getRole() { return "Consultant"; }
}
