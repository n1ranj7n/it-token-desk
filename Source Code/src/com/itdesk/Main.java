package com.itdesk;

import com.itdesk.data.FileDataStore;
import com.itdesk.service.DemoDataSeeder;
import com.itdesk.ui.AppContext;
import com.itdesk.ui.LoginFrame;
import com.itdesk.ui.UiKit;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Entry point of IT Token Desk.
 * Data is kept in a "data" folder in the current directory. On first run, demo data is created.
 * Run with "--reset" to delete the data folder and start again with fresh demo data.
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) throws IOException {
        Path dataDir = Paths.get("data");
        if (args.length > 0 && "--reset".equals(args[0]) && Files.exists(dataDir)) {
            try (Stream<Path> files = Files.walk(dataDir)) {
                files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
        FileDataStore store = new FileDataStore(dataDir);
        if (store.isEmpty()) {
            DemoDataSeeder.seed(store, LocalDateTime.now().withNano(0));
        }
        AppContext ctx = new AppContext(store, Clock.systemDefaultZone());
        SwingUtilities.invokeLater(() -> {
            UiKit.installLookAndFeel();
            new LoginFrame(ctx).setVisible(true);
        });
    }
}
