package com.itdesk.support;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.logic.MutableClock;
import com.itdesk.logic.PasswordHasher;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Employee;
import com.itdesk.model.ITManager;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.User;

import java.time.LocalDateTime;
import java.util.EnumSet;

/** Small helpers shared by the tests. */
public final class Fixtures {
    public static final LocalDateTime T0 = LocalDateTime.of(2026, 10, 19, 10, 0);
    public static final String PASSWORD = "secret1";

    private Fixtures() { }

    public static Technician tech(String id, Category... skills) {
        EnumSet<Category> set = EnumSet.noneOf(Category.class);
        for (Category c : skills) {
            set.add(c);
        }
        return new Technician(id, "Tech " + id, set);
    }

    public static <U extends User> U withPassword(U user) {
        String salt = PasswordHasher.newSalt();
        user.setCredentials(PasswordHasher.hash(PASSWORD, salt), salt);
        return user;
    }

    /** A store with one manager, one employee and two technicians. */
    public static InMemoryDataStore store() {
        InMemoryDataStore s = new InMemoryDataStore();
        s.saveUser(withPassword(new ITManager("mgr01", "Manager")));
        s.saveUser(withPassword(new Employee("emp01", "Employee One", Department.HR)));
        s.saveUser(withPassword(new Employee("emp02", "Employee Two", Department.SALES)));
        s.saveUser(withPassword(tech("tech01", Category.HARDWARE, Category.NETWORK)));
        s.saveUser(withPassword(tech("tech02", Category.SOFTWARE, Category.NETWORK)));
        return s;
    }

    public static MutableClock clock() { return new MutableClock(T0); }

    public static Token token(String no) {
        return new Token(no, "Sample token", "Sample description text", Category.HARDWARE,
                Department.HR, "emp01", 2, 2, T0);
    }

    public static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }
}
