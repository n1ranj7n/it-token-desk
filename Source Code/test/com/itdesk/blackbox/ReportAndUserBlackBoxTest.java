package com.itdesk.blackbox;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.logic.ReportGenerator;
import com.itdesk.logic.ValidationException;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Role;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.service.AuthService;
import com.itdesk.service.UserService;
import com.itdesk.support.Fixtures;
import com.itdesk.support.TestCase;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Black-box tests for the report statistics (R6) and user management (R7). */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ReportAndUserBlackBoxTest {

    private static Token resolved(String no, int hoursToResolve, int slaHours) {
        Token t = Fixtures.token(no);
        t.setStatus(TokenStatus.CLOSED);
        t.setSlaDeadline(Fixtures.T0.plusHours(slaHours));
        t.setResolvedAt(Fixtures.T0.plusHours(hoursToResolve));
        return t;
    }

    @Test
    @TestCase(id = "BB-49", technique = "Equivalence class (report statistics)",
            input = "3 resolved tokens: 2 within SLA (2 h, 4 h), 1 late (30 h vs 24 h)",
            expected = "SLA compliance 66.7 %, average resolution 12.0 h")
    public void bb49_slaComplianceAndAverage() {
        java.util.List<Token> tokens = Arrays.asList(resolved("A", 2, 8), resolved("B", 4, 4), resolved("C", 30, 24));
        assertEquals(66.67, ReportGenerator.slaCompliancePercent(tokens), 0.01);
        assertEquals(12.0, ReportGenerator.averageResolutionHours(tokens), 0.001);
    }

    @Test
    @TestCase(id = "BB-50", technique = "Boundary value (empty input)", input = "no resolved tokens",
            expected = "-1 (shown as N/A), counts all 0")
    public void bb50_emptyReport() {
        assertEquals(-1, ReportGenerator.slaCompliancePercent(Collections.emptyList()), 0);
        assertEquals(-1, ReportGenerator.averageResolutionHours(Collections.emptyList()), 0);
        assertEquals(Integer.valueOf(0), ReportGenerator.countByStatus(Collections.emptyList()).get(TokenStatus.NEW));
    }

    @Test
    @TestCase(id = "BB-51", technique = "Equivalence class (invalid user details)",
            input = "duplicate ID 'emp01', password 'abc', technician with no skills",
            expected = "ValidationException listing 3 errors")
    public void bb51_createUserValidation() {
        UserService users = new UserService(Fixtures.store());
        try {
            users.createUser(Role.TECHNICIAN, "emp01", "Some Name", Department.IT, "abc", EnumSet.noneOf(Category.class));
            fail("Expected ValidationException");
        } catch (ValidationException e) {
            assertEquals(3, e.getErrors().size());
        }
    }

    @Test
    @TestCase(id = "BB-52", technique = "Equivalence class (unlock)", input = "locked account, manager unlocks, user logs in",
            expected = "login succeeds, failed attempts 0")
    public void bb52_unlockRestoresLogin() {
        InMemoryDataStore store = Fixtures.store();
        UserService users = new UserService(store);
        users.createUser(Role.EMPLOYEE, "emp09", "New Joiner", Department.SALES, "welcome1", null);
        store.findUser("emp09").get().lock();
        AuthService auth = new AuthService(store);
        assertFalse(auth.login("emp09", "welcome1").isSuccess());
        users.unlock("emp09");
        assertTrue(auth.login("emp09", "welcome1").isSuccess());
        assertEquals(0, store.findUser("emp09").get().getFailedAttempts());
    }
}
