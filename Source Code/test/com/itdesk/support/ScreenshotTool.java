package com.itdesk.support;

import com.itdesk.data.FileDataStore;
import com.itdesk.model.Category;
import com.itdesk.model.Token;
import com.itdesk.model.User;
import com.itdesk.service.DemoDataSeeder;
import com.itdesk.ui.AppContext;
import com.itdesk.ui.EmployeePanel;
import com.itdesk.ui.LoginFrame;
import com.itdesk.ui.MainFrame;
import com.itdesk.ui.ManagerPanel;
import com.itdesk.ui.RaiseTokenDialog;
import com.itdesk.ui.TokenDetailDialog;
import com.itdesk.ui.UiKit;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Opens the real application windows on a virtual display and saves PNG screenshots
 * for the documentation. Run under xvfb-run. Not part of the application itself.
 */
public final class ScreenshotTool {
    private static File outDir;

    private ScreenshotTool() { }

    public static void main(String[] args) throws Exception {
        outDir = new File(args.length > 0 ? args[0] : "screenshots");
        outDir.mkdirs();
        Path data = Paths.get("build/screenshot-data");
        if (Files.exists(data)) {
            try (Stream<Path> s = Files.walk(data)) {
                s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
        FileDataStore store = new FileDataStore(data);
        DemoDataSeeder.seed(store, LocalDateTime.now().withNano(0));
        AppContext ctx = new AppContext(store, Clock.systemDefaultZone());
        SwingUtilities.invokeAndWait(UiKit::installLookAndFeel);

        // 1. Login
        LoginFrame login = onEdt(() -> new LoginFrame(ctx));
        show(login);
        onEdt(() -> { login.fill("emp01", "pass123", null); return null; });
        shot(login, "01_login");
        String msg = ctx.auth.login("emp04", "wrongpass").getMessage();
        ctx.store.findUser("emp04").get().resetFailedLogins();
        onEdt(() -> { login.fill("emp04", "", msg); return null; });
        shot(login, "02_login_wrong_password");
        login.dispose();

        // 2. Employee
        User vikram = ctx.store.findUser("emp02").get();
        MainFrame emp = onEdt(() -> new MainFrame(ctx, vikram));
        show(emp);
        shot(emp, "03_employee_dashboard");

        User ananya = ctx.store.findUser("emp01").get();
        RaiseTokenDialog raise = onEdt(() -> {
            RaiseTokenDialog d = new RaiseTokenDialog(emp.getDashboard(), ctx, ananya, null);
            d.setModal(false);
            d.fill("Payroll software shows database error", "Since this morning the payroll software shows "
                    + "'database connection failed' for the whole HR team. Salaries must be processed today.",
                    Category.SOFTWARE, 3, 3);
            return d;
        });
        show(raise);
        shot(raise, "04_raise_token_form");
        onEdt(() -> {
            raise.fill("Help", "broken", null, 1, 1);
            raise.showErrorsFor("Help", "broken");
            return null;
        });
        shot(raise, "05_raise_token_validation");
        raise.dispose();

        Token crm = findByTitle(ctx, "CRM crashes");
        TokenDetailDialog empDetail = onEdt(() -> {
            TokenDetailDialog d = new TokenDetailDialog(emp.getDashboard(), ctx, vikram, crm.getTokenNo(), null);
            d.setModal(false);
            return d;
        });
        show(empDetail);
        shot(empDetail, "06_employee_token_detail_resolved");
        empDetail.dispose();
        emp.dispose();

        // 3. Technician
        Token vpn = findByTitle(ctx, "VPN disconnects");
        User techUser = ctx.store.findUser(vpn.getAssignedTo()).get();
        MainFrame tech = onEdt(() -> new MainFrame(ctx, techUser));
        show(tech);
        shot(tech, "07_technician_queue");
        TokenDetailDialog techDetail = onEdt(() -> {
            TokenDetailDialog d = new TokenDetailDialog(tech.getDashboard(), ctx, techUser, vpn.getTokenNo(), null);
            d.setModal(false);
            return d;
        });
        show(techDetail);
        shot(techDetail, "08_technician_token_detail");
        techDetail.dispose();
        tech.dispose();

        // 4. Manager
        User mgr = ctx.store.findUser("mgr01").get();
        MainFrame man = onEdt(() -> new MainFrame(ctx, mgr));
        show(man);
        shot(man, "09_manager_all_tokens_before_sla");
        ctx.tokens.runSlaMonitor();
        ManagerPanel mp = (ManagerPanel) man.getDashboard();
        onEdt(() -> { mp.getTokensTab().refresh(); return null; });
        shot(man, "10_manager_all_tokens_after_sla");
        onEdt(() -> { mp.getTabs().setSelectedIndex(1); return null; });
        shot(man, "11_manager_reports");
        onEdt(() -> { mp.getTabs().setSelectedIndex(2); return null; });
        shot(man, "12_manager_users");
        onEdt(() -> { mp.getTabs().setSelectedIndex(0); return null; });
        Token projector = findByTitle(ctx, "Projector");
        TokenDetailDialog mgrDetail = onEdt(() -> {
            TokenDetailDialog d = new TokenDetailDialog(man.getDashboard(), ctx, mgr, projector.getTokenNo(), null);
            d.setModal(false);
            return d;
        });
        show(mgrDetail);
        shot(mgrDetail, "13_manager_unassigned_token");
        mgrDetail.dispose();
        man.dispose();

        // 5. Employee view after a new token is raised (real flow through the service)
        Token fresh = ctx.tokens.raiseToken(ananya, "Payroll software shows database error",
                "Since this morning the payroll software shows 'database connection failed' for the whole HR team.",
                Category.SOFTWARE, 3, 3);
        MainFrame emp1 = onEdt(() -> new MainFrame(ctx, ananya));
        show(emp1);
        onEdt(() -> { ((EmployeePanel) emp1.getDashboard()).refresh(); return null; });
        shot(emp1, "14_employee_after_raising");
        TokenDetailDialog freshDetail = onEdt(() -> {
            TokenDetailDialog d = new TokenDetailDialog(emp1.getDashboard(), ctx, ananya, fresh.getTokenNo(), null);
            d.setModal(false);
            return d;
        });
        show(freshDetail);
        shot(freshDetail, "15_new_token_auto_assigned");
        System.out.println("Raised " + fresh.getTokenNo() + " -> " + fresh.getPriority() + ", assigned to " + fresh.getAssignedTo());
        System.exit(0);
    }

    private static Token findByTitle(AppContext ctx, String start) {
        for (Token t : ctx.tokens.allTokens()) {
            if (t.getTitle().startsWith(start)) {
                return t;
            }
        }
        throw new IllegalStateException("No token " + start);
    }

    private interface Job<T> {
        T run() throws Exception;
    }

    private static <T> T onEdt(Job<T> job) throws Exception {
        Object[] box = new Object[1];
        Exception[] err = new Exception[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                box[0] = job.run();
            } catch (Exception e) {
                err[0] = e;
            }
        });
        if (err[0] != null) {
            throw err[0];
        }
        @SuppressWarnings("unchecked")
        T t = (T) box[0];
        return t;
    }

    private static void show(Window w) throws Exception {
        onEdt(() -> {
            w.setVisible(true);
            return null;
        });
        Thread.sleep(700);
    }

    private static void shot(Window w, String name) throws Exception {
        onEdt(() -> {
            w.toFront();
            w.repaint();
            return null;
        });
        Thread.sleep(600);
        java.awt.Rectangle r = onEdt(() -> new java.awt.Rectangle(w.getLocationOnScreen(), w.getSize()));
        java.awt.image.MultiResolutionImage mri = new java.awt.Robot().createMultiResolutionScreenCapture(r);
        java.awt.Image best = null;
        for (java.awt.Image v : mri.getResolutionVariants()) {
            if (best == null || v.getWidth(null) > best.getWidth(null)) {
                best = v;
            }
        }
        BufferedImage img = new BufferedImage(best.getWidth(null), best.getHeight(null), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.drawImage(best, 0, 0, null);
        g.dispose();
        ImageIO.write(img, "png", new File(outDir, name + ".png"));
        System.out.println("saved " + name + " " + img.getWidth() + "x" + img.getHeight());
    }
}
