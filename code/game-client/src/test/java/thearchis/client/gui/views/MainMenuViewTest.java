package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.handler.Client;

@ExtendWith(MockitoExtension.class)
class MainMenuViewTest {

	@Mock
	private Client client;

	private Stage stage;
	private MainMenuView view;

	@BeforeAll
	static void initJavaFx() throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		try {
			Platform.startup(() -> {
				Platform.setImplicitExit(false);
				latch.countDown();
			});
		} catch (IllegalStateException e) {
			Platform.setImplicitExit(false);
			latch.countDown();
		}
		assertTrue(latch.await(5, TimeUnit.SECONDS), "JavaFX toolkit did not start in time");
	}

	@BeforeEach
	void setUp() throws Exception {
		AtomicReference<Stage> stageRef = new AtomicReference<>();
		AtomicReference<MainMenuView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage s = new Stage();
			MainMenuView v = new MainMenuView(s, client);
			v.start();
			stageRef.set(s);
			viewRef.set(v);
		});

		stage = stageRef.get();
		view = viewRef.get();
		assertNotNull(stage, "Stage should not be null after setUp");
		assertNotNull(view, "MainMenuView should not be null after setUp");
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (Window window : openWindows) {
				try {
					if (window.isShowing()) {
						window.hide();
					}
				} catch (RuntimeException ignored) {
				}
			}
		});
	}

	@Test
	void testStartInitializesStageAndButtons() throws Exception {
		AtomicReference<String> titleRef = new AtomicReference<>();
		AtomicReference<Boolean> showingRef = new AtomicReference<>();
		AtomicReference<Button> findMatchBtnRef = new AtomicReference<>();
		AtomicReference<Button> collectionBtnRef = new AtomicReference<>();
		AtomicReference<Button> decksBtnRef = new AtomicReference<>();
		AtomicReference<Button> shopBtnRef = new AtomicReference<>();
		AtomicReference<Button> logoutBtnRef = new AtomicReference<>();

		runOnFxThread(() -> {
			titleRef.set(stage.getTitle());
			showingRef.set(stage.isShowing());
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn) {
					if ("Cerca Partita".equals(btn.getText())) {
						findMatchBtnRef.set(btn);
					} else if ("Collezione".equals(btn.getText())) {
						collectionBtnRef.set(btn);
					} else if ("Mazzi".equals(btn.getText())) {
						decksBtnRef.set(btn);
					} else if ("Shop".equals(btn.getText())) {
						shopBtnRef.set(btn);
					} else if ("Logout".equals(btn.getText())) {
						logoutBtnRef.set(btn);
					}
				}
			}
		});

		assertEquals("Thearchis®", titleRef.get());
		assertTrue(showingRef.get());
		assertNotNull(findMatchBtnRef.get());
		assertNotNull(collectionBtnRef.get());
		assertNotNull(decksBtnRef.get());
		assertNotNull(shopBtnRef.get());
		assertNotNull(logoutBtnRef.get());
	}

	@Test
	void testCollectionButtonSendsRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Collezione".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendCollectionRequest();
	}

	@Test
	void testLogoutButtonSendsBackNavigationRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Logout".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendBackNavigationRequest();
	}

	private void runOnFxThread(FxRunnable action) throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<Throwable> errorRef = new AtomicReference<>();
		Platform.runLater(() -> {
			try {
				action.run();
			} catch (Throwable t) {
				errorRef.set(t);
			} finally {
				latch.countDown();
			}
		});
		assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for JavaFX Application Thread");
		if (errorRef.get() != null) {
			if (errorRef.get() instanceof Exception ex) {
				throw ex;
			}
			if (errorRef.get() instanceof Error err) {
				throw err;
			}
			throw new RuntimeException(errorRef.get());
		}
	}

	private void flushFxThread() throws Exception {
		runOnFxThread(() -> {
		});
	}

	@FunctionalInterface
	private interface FxRunnable {
		void run() throws Exception;
	}

}