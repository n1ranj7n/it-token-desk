package com.itdesk.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** An IT team member who works on tokens. Skilled in one or more categories. */
public class Technician extends User {
    private final Set<Category> skills = EnumSet.noneOf(Category.class);

    public Technician(String userId, String name, Set<Category> skills) {
        super(userId, name, Department.IT);
        this.skills.addAll(skills);
    }

    @Override
    public Role getRole() { return Role.TECHNICIAN; }

    public Set<Category> getSkills() { return Collections.unmodifiableSet(skills); }

    public void setSkills(Set<Category> newSkills) {
        skills.clear();
        skills.addAll(newSkills);
    }

    public boolean hasSkill(Category category) { return skills.contains(category); }
}
