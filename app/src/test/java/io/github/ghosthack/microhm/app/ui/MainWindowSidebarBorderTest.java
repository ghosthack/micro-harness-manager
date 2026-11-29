package io.github.ghosthack.microhm.app.ui;

import io.github.ghosthack.microhm.app.host.FakeSessionHost;
import io.github.ghosthack.microhm.app.mcp.McpService;
import io.github.ghosthack.microhm.app.registry.RegistryPaths;
import io.github.ghosthack.microhm.app.registry.SessionRegistry;
import io.github.ghosthack.microhm.app.session.SessionEvents;
import io.github.ghosthack.microhm.app.session.SessionLabeller;
import io.github.ghosthack.microhm.app.session.SessionLauncher;
import io.github.ghosthack.microhm.app.settings.AppSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Drives a real {@link MainWindow} (never shown) and pins the session list's
 * installed border both ways: hidden focus decoration installs the neutral
 * boundary without a left edge (see {@link SidebarScrollBorderTest} for its
 * painted shape), keeping the same one-pixel insets as the look-and-feel border
 * it replaces; the visible opt-out restores the stock look-and-feel border.
 * Needs a display: {@code MainWindow} is a {@code JFrame}.
 */
final class MainWindowSidebarBorderTest {

    @TempDir
    Path dir;

    private String previousRegistryOverride;
    private MainWindow window;

    @BeforeEach
    void pointSettingsAtTempDir() {
        // AppSettings resolves settings.properties beside the registry file
        previousRegistryOverride = System.getProperty(RegistryPaths.OVERRIDE_PROPERTY);
        System.setProperty(RegistryPaths.OVERRIDE_PROPERTY, dir.resolve("sessions.json").toString());
    }

    @AfterEach
    void tearDown() throws Exception {
        if (window != null) {
            SwingUtilities.invokeAndWait(window::shutdown);
        }
        if (previousRegistryOverride == null) {
            System.clearProperty(RegistryPaths.OVERRIDE_PROPERTY);
        } else {
            System.setProperty(RegistryPaths.OVERRIDE_PROPERTY, previousRegistryOverride);
        }
    }

    @Test
    void sidebarListKeepsItsBoundaryWithoutALeftEdge() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "MainWindow is a JFrame");
        AppSettings.saveSidebarFocusBorderHidden(true);

        openWindow();

        Border border = onEdt(window::sidebarScrollBorderForTesting);
        CompoundBorder compound =
                assertInstanceOf(CompoundBorder.class, border, "the matte replaces the LaF border");
        assertEquals(new Insets(1, 1, 1, 1),
                onEdt(() -> border.getBorderInsets(new JPanel())), "viewport geometry is unchanged");
        EmptyBorder outside =
                assertInstanceOf(EmptyBorder.class, compound.getOutsideBorder(), "outer spacer");
        assertEquals(new Insets(0, 1, 0, 0),
                onEdt(() -> outside.getBorderInsets(new JPanel())), "left edge is empty, not painted");
        MatteBorder inside =
                assertInstanceOf(MatteBorder.class, compound.getInsideBorder(), "inner matte");
        assertEquals(onEdt(() -> UIManager.getColor("Component.borderColor")),
                onEdt(inside::getMatteColor), "matte follows the theme's border color");
    }

    @Test
    void sidebarListRestoresStockBorderWhenFocusRingVisible() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "MainWindow is a JFrame");
        AppSettings.saveSidebarFocusBorderHidden(false);

        openWindow();

        assertSame(onEdt(() -> UIManager.getBorder("ScrollPane.border")),
                onEdt(window::sidebarScrollBorderForTesting),
                "the visible opt-out restores the stock LaF border");
    }

    private void openWindow() throws Exception {
        SessionRegistry registry = SessionRegistry.load(dir.resolve("sessions.json"));
        FakeSessionHost host = new FakeSessionHost();
        window = onEdt(() -> new MainWindow(registry, host,
                SessionLauncher.withoutMcp(registry, host, SessionLabeller.NONE),
                new McpService(McpService.NO_TOOLS), new SessionEvents()));
    }

    private static <T> T onEdt(Callable<T> call) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                result.set(call.call());
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) {
            throw failure.get();
        }
        return result.get();
    }
}
