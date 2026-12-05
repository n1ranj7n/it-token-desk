package com.itdesk.service;

import com.itdesk.data.DataStore;
import com.itdesk.logic.MutableClock;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Role;
import com.itdesk.model.Token;
import com.itdesk.model.User;

import java.time.LocalDateTime;
import java.util.EnumSet;

/**
 * Fills an empty data store with demo users and tokens so the system can be shown straight away.
 * Tokens are created "in the past" with a settable clock, so that some are overdue and the
 * SLA monitor, reports and reopen rules have something to work on.
 * All demo passwords are "pass123".
 */
public final class DemoDataSeeder {
    public static final String DEMO_PASSWORD = "pass123";

    private DemoDataSeeder() { }

    public static void seed(DataStore store, LocalDateTime now) {
        UserService users = new UserService(store);
        users.createUser(Role.IT_MANAGER, "mgr01", "Arjun Mehta", Department.IT, DEMO_PASSWORD, null);
        users.createUser(Role.TECHNICIAN, "tech01", "Kavya Rao", Department.IT, DEMO_PASSWORD,
                EnumSet.of(Category.HARDWARE, Category.PRINTER, Category.NETWORK));
        users.createUser(Role.TECHNICIAN, "tech02", "Rahul Iyer", Department.IT, DEMO_PASSWORD,
                EnumSet.of(Category.SOFTWARE, Category.EMAIL, Category.ACCOUNT_ACCESS));
        users.createUser(Role.TECHNICIAN, "tech03", "Sneha Pillai", Department.IT, DEMO_PASSWORD,
                EnumSet.of(Category.NETWORK, Category.ACCOUNT_ACCESS, Category.HARDWARE));
        User ananya = users.createUser(Role.EMPLOYEE, "emp01", "Ananya Sharma", Department.HR, DEMO_PASSWORD, null);
        User vikram = users.createUser(Role.EMPLOYEE, "emp02", "Vikram Nair", Department.SALES, DEMO_PASSWORD, null);
        User fatima = users.createUser(Role.EMPLOYEE, "emp03", "Fatima Khan", Department.FINANCE, DEMO_PASSWORD, null);
        User rohan = users.createUser(Role.EMPLOYEE, "emp04", "Rohan Das", Department.OPERATIONS, DEMO_PASSWORD, null);
        User meera = users.createUser(Role.EMPLOYEE, "emp05", "Meera Joshi", Department.MARKETING, DEMO_PASSWORD, null);

        User mgr = store.findUser("mgr01").get();
        User kavya = store.findUser("tech01").get();
        User rahul = store.findUser("tech02").get();
        User sneha = store.findUser("tech03").get();

        MutableClock clock = new MutableClock(now.minusHours(200));
        TokenService svc = new TokenService(store, clock);

        // 1. Closed long ago, good rating
        Token t = svc.raiseToken(ananya, "Monitor flickering at HR desk 4",
                "The external monitor flickers every few seconds after the laptop wakes from sleep.",
                Category.HARDWARE, 1, 1);
        clock.set(now.minusHours(196)); svc.startWork(t.getTokenNo(), who(store, t));
        clock.set(now.minusHours(190)); svc.resolve(t.getTokenNo(), who(store, t), "Replaced the HDMI cable and updated the display driver.");
        clock.set(now.minusHours(188)); svc.confirmAndClose(t.getTokenNo(), ananya, 4);

        // 2. Resolved more than 3 days ago, never confirmed -> SLA monitor will auto-close it
        clock.set(now.minusHours(100));
        t = svc.raiseToken(vikram, "Outlook not syncing on mobile",
                "Company email stopped syncing on my phone since Monday. Desktop Outlook works fine.",
                Category.EMAIL, 1, 2);
        clock.set(now.minusHours(97)); svc.startWork(t.getTokenNo(), rahul);
        clock.set(now.minusHours(90)); svc.resolve(t.getTokenNo(), rahul, "Re-registered the device in the mobile device management portal.");

        // 3. On hold waiting for a spare part
        clock.set(now.minusHours(80));
        t = svc.raiseToken(ananya, "Printer on 2nd floor keeps jamming",
                "The shared HR printer jams on every second page. Urgent payroll letters are pending.",
                Category.PRINTER, 2, 1);
        clock.set(now.minusHours(78)); svc.startWork(t.getTokenNo(), kavya);
        clock.set(now.minusHours(70)); svc.putOnHold(t.getTokenNo(), kavya, "Waiting for a spare pickup roller from the vendor");

        // 4. Reopened once, then fixed and closed
        clock.set(now.minusHours(60));
        t = svc.raiseToken(vikram, "Cannot connect to office Wi-Fi",
                "My laptop shows 'No internet, secured' on the office Wi-Fi. Other colleagues are fine.",
                Category.NETWORK, 2, 2);
        User tech4 = who(store, t);
        clock.set(now.minusHours(58)); svc.startWork(t.getTokenNo(), tech4);
        clock.set(now.minusHours(55)); svc.resolve(t.getTokenNo(), tech4, "Forgot and re-added the Wi-Fi profile.");
        clock.set(now.minusHours(50)); svc.reopen(t.getTokenNo(), vikram, "Problem came back after a restart.");
        clock.set(now.minusHours(49)); svc.startWork(t.getTokenNo(), tech4);
        clock.set(now.minusHours(45)); svc.resolve(t.getTokenNo(), tech4, "Updated the Wi-Fi adapter driver and disabled power saving on the adapter.");
        svc.addComment(t.getTokenNo(), tech4, "Root cause was the adapter's power-saving mode dropping the connection.");
        clock.set(now.minusHours(40)); svc.confirmAndClose(t.getTokenNo(), vikram, 3);

        // 5. Assigned but never started -> overdue, SLA monitor will escalate P3 -> P2
        clock.set(now.minusHours(30));
        t = svc.raiseToken(fatima, "Tally licence expired on finance PC",
                "Tally shows 'licence expired' on FIN-PC-02. Month-end entries are blocked.",
                Category.SOFTWARE, 2, 2);

        // 6. Resolved late (outside SLA), awaiting the employee's confirmation
        clock.set(now.minusHours(29));
        t = svc.raiseToken(vikram, "CRM crashes when exporting leads",
                "The CRM desktop app closes without an error whenever I export more than 500 leads to Excel.",
                Category.SOFTWARE, 2, 3);
        clock.set(now.minusHours(26)); svc.startWork(t.getTokenNo(), rahul);
        clock.set(now.minusHours(18)); svc.resolve(t.getTokenNo(), rahul, "Installed CRM patch 4.2.1 which fixes the export memory leak.");

        // 7. Resolved and closed quickly
        clock.set(now.minusHours(10));
        t = svc.raiseToken(meera, "Website CMS login fails",
                "I get 'invalid session' when logging in to the website CMS, so the campaign page cannot go live.",
                Category.ACCOUNT_ACCESS, 2, 3);
        User tech7 = who(store, t);
        clock.set(now.minusHours(9)); svc.startWork(t.getTokenNo(), tech7);
        clock.set(now.minusHours(6)); svc.resolve(t.getTokenNo(), tech7, "Reset the CMS account and cleared the stale SSO session.");
        clock.set(now.minusHours(5)); svc.confirmAndClose(t.getTokenNo(), meera, 5);

        // 8. Critical, in progress, deadline passed -> SLA monitor will flag it as escalated
        clock.set(now.minusHours(6));
        t = svc.raiseToken(fatima, "VPN disconnects every 10 minutes",
                "The VPN drops every 10 minutes for the whole finance team working from home today.",
                Category.NETWORK, 3, 3);
        User tech8 = who(store, t);
        clock.set(now.minusHours(5)); svc.startWork(t.getTokenNo(), tech8);
        svc.addComment(t.getTokenNo(), tech8, "Checking the VPN gateway logs. Looks like a certificate renewal issue.");

        // 9. Category OTHER: nobody is skilled in it, so it waits for the manager
        clock.set(now.minusHours(4));
        svc.raiseToken(rohan, "Projector in conference room B not detected",
                "Laptops do not detect the projector in conference room B. Client meeting at 4 pm.",
                Category.OTHER, 2, 2);

        // 10. Fresh low-priority token, auto-assigned
        clock.set(now.minusHours(3));
        svc.raiseToken(rohan, "Need access to shared Operations drive",
                "Please give me read and write access to the \\\\fileserver\\operations shared folder.",
                Category.ACCOUNT_ACCESS, 1, 2);

        // 11. Cancelled by the employee
        clock.set(now.minusHours(2));
        t = svc.raiseToken(fatima, "Excel macros disabled",
                "Macros in the budget workbook are blocked with a security warning.",
                Category.SOFTWARE, 1, 1);
        clock.set(now.minusHours(1)); svc.cancel(t.getTokenNo(), fatima, "Found the Trust Center setting myself.");

        // 12. Manually assigned by the manager
        clock.set(now.minusMinutes(50));
        t = svc.raiseToken(meera, "Laptop battery drains in one hour",
                "My new laptop battery goes from 100% to 10% in about an hour even with light use.",
                Category.HARDWARE, 1, 2);
        if (!"tech03".equals(t.getAssignedTo())) {
            clock.set(now.minusMinutes(40));
            svc.assignToken(t.getTokenNo(), "tech03", mgr);
        }
    }

    private static User who(DataStore store, Token t) {
        return store.findUser(store.findToken(t.getTokenNo()).get().getAssignedTo()).get();
    }
}
