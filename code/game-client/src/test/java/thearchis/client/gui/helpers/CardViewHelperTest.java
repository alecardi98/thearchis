package thearchis.client.gui.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardType;
import thearchis.common.game.card.Creature;
import thearchis.common.game.card.CreatureSubtype;

@ExtendWith(MockitoExtension.class)
class CardViewHelperTest {

	private CardViewHelper helper;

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
		runOnFxThread(() -> {
			helper = new CardViewHelper();
		});
		assertNotNull(helper);
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				try {
					if (window != null && window.isShowing() && !(window instanceof Stage)) {
						window.hide();
					}
				} catch (RuntimeException ignored) {
				}
			}
		});
	}

	@Test
	@DisplayName("createVisibleCardComponent: omette attacco e difesa per carte non creatura")
	void testCreateVisibleCardComponentForNonCreature() throws Exception {
		Card spell = mock(Card.class);
		when(spell.getId()).thenReturn(888888);
		when(spell.getName()).thenReturn("Fulmine Arcano");
		when(spell.getManaCost()).thenReturn(2);
		when(spell.getRarity()).thenReturn(CardRarity.RARE);
		when(spell.getType()).thenReturn(CardType.SPELL);
		when(spell.getDescription()).thenReturn("Infligge danni");

		AtomicReference<StackPane> paneRef = new AtomicReference<>();
		AtomicReference<Integer> atkNodesCount = new AtomicReference<>();
		AtomicReference<Integer> defNodesCount = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(spell, 180.0, 250.0);
			paneRef.set(pane);
			atkNodesCount.set(pane.lookupAll(".card-attack").size());
			defNodesCount.set(pane.lookupAll(".card-defense").size());
		});
		flushFxThread();

		assertNotNull(paneRef.get());
		assertEquals(0, atkNodesCount.get());
		assertEquals(0, defNodesCount.get());
	}

	@Test
	@DisplayName("createVisibleCardComponent: gestisce creatura leggendaria con sottotipo NONE")
	void testCreateVisibleCardComponentForLegendaryAndNoneSubtype() throws Exception {
		Creature creature = mock(Creature.class);
		when(creature.getId()).thenReturn(777777);
		when(creature.getName()).thenReturn("Titolare");
		when(creature.getManaCost()).thenReturn(7);
		when(creature.getRarity()).thenReturn(CardRarity.LEGENDARY);
		when(creature.getType()).thenReturn(CardType.CREATURE);
		when(creature.getSubtype()).thenReturn(CreatureSubtype.NONE);
		when(creature.getDescription()).thenReturn("Descrizione");
		when(creature.getAtk()).thenReturn(8);
		when(creature.getDef()).thenReturn(8);

		AtomicReference<String> subtypeText = new AtomicReference<>();
		AtomicReference<String> gemStyle = new AtomicReference<>();
		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(creature, 200.0, 280.0);
			for (Node node : pane.lookupAll(".card-subtype")) {
				if (node instanceof Label label) {
					subtypeText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-rarity-gem")) {
				if (node instanceof Circle circle) {
					gemStyle.set(circle.getStyle());
				}
			}
		});
		flushFxThread();

		assertEquals("", subtypeText.get());
		assertNotNull(gemStyle.get());
		assertTrue(gemStyle.get().contains("#f97316"));
	}

	@Test
	@DisplayName("createVisibleCardComponent: traduce correttamente i sottotipi GOD, DEMON e HUMAN")
	void testCreateVisibleCardComponentForGodDemonAndHumanSubtypes() throws Exception {
		Creature godCreature = mock(Creature.class);
		when(godCreature.getId()).thenReturn(666661);
		when(godCreature.getName()).thenReturn("Divinita");
		when(godCreature.getManaCost()).thenReturn(6);
		when(godCreature.getRarity()).thenReturn(CardRarity.LEGENDARY);
		when(godCreature.getType()).thenReturn(CardType.CREATURE);
		when(godCreature.getSubtype()).thenReturn(CreatureSubtype.GOD);
		when(godCreature.getDescription()).thenReturn("Aura divina");
		when(godCreature.getAtk()).thenReturn(6);
		when(godCreature.getDef()).thenReturn(6);

		Creature demonCreature = mock(Creature.class);
		when(demonCreature.getId()).thenReturn(666662);
		when(demonCreature.getName()).thenReturn("Signore Abissale");
		when(demonCreature.getManaCost()).thenReturn(5);
		when(demonCreature.getRarity()).thenReturn(CardRarity.EPIC);
		when(demonCreature.getType()).thenReturn(CardType.CREATURE);
		when(demonCreature.getSubtype()).thenReturn(CreatureSubtype.DEMON);
		when(demonCreature.getDescription()).thenReturn("Patto oscuro");
		when(demonCreature.getAtk()).thenReturn(5);
		when(demonCreature.getDef()).thenReturn(4);

		Creature humanCreature = mock(Creature.class);
		when(humanCreature.getId()).thenReturn(666663);
		when(humanCreature.getName()).thenReturn("Cavaliere");
		when(humanCreature.getManaCost()).thenReturn(3);
		when(humanCreature.getRarity()).thenReturn(CardRarity.RARE);
		when(humanCreature.getType()).thenReturn(CardType.CREATURE);
		when(humanCreature.getSubtype()).thenReturn(CreatureSubtype.HUMAN);
		when(humanCreature.getDescription()).thenReturn("Colpo mirato");
		when(humanCreature.getAtk()).thenReturn(3);
		when(humanCreature.getDef()).thenReturn(3);

		AtomicReference<String> godLabel = new AtomicReference<>();
		AtomicReference<String> demonLabel = new AtomicReference<>();
		AtomicReference<String> humanLabel = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane p1 = helper.createVisibleCardComponent(godCreature, 200.0, 280.0);
			StackPane p2 = helper.createVisibleCardComponent(demonCreature, 200.0, 280.0);
			StackPane p3 = helper.createVisibleCardComponent(humanCreature, 200.0, 280.0);
			for (Node n : p1.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					godLabel.set(l.getText());
				}
			}
			for (Node n : p2.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					demonLabel.set(l.getText());
				}
			}
			for (Node n : p3.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					humanLabel.set(l.getText());
				}
			}
		});
		flushFxThread();

		assertEquals("Divino", godLabel.get());
		assertEquals("Demone", demonLabel.get());
		assertEquals("Umano", humanLabel.get());
	}

	@Test
	@DisplayName("createCardImageView: configura larghezza, proporzioni e smoothing dell'immagine")
	void testCreateCardImageViewConfiguresDimensionsAndSmoothness() throws Exception {
		AtomicReference<ImageView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			ImageView view = helper.createCardImageView("/images/cards/templates/default/defaultCardFront.png", 150.0,
					true);
			viewRef.set(view);
		});
		flushFxThread();

		ImageView view = viewRef.get();
		assertNotNull(view);
		assertEquals(150.0, view.getFitWidth());
		assertTrue(view.isPreserveRatio());
		assertTrue(view.isSmooth());
	}

	@Test
	@DisplayName("createVisibleCardComponent: renderizza tutti i campi e la gemma per una creatura")
	void testCreateVisibleCardComponentForCreature() throws Exception {
		Creature creature = mock(Creature.class);
		when(creature.getId()).thenReturn(999999);
		when(creature.getName()).thenReturn("Drago Antico");
		when(creature.getManaCost()).thenReturn(4);
		when(creature.getRarity()).thenReturn(CardRarity.EPIC);
		when(creature.getType()).thenReturn(CardType.CREATURE);
		when(creature.getSubtype()).thenReturn(CreatureSubtype.BEAST);
		when(creature.getDescription()).thenReturn("Travolge i nemici");
		when(creature.getAtk()).thenReturn(5);
		when(creature.getDef()).thenReturn(6);

		AtomicReference<StackPane> paneRef = new AtomicReference<>();
		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(creature, 200.0, 280.0);
			paneRef.set(pane);
		});
		flushFxThread();

		StackPane pane = paneRef.get();
		assertNotNull(pane);
		assertEquals(1, pane.getChildren().size());
		assertTrue(pane.getChildren().get(0) instanceof StackPane innerCard && innerCard.getChildren().size() == 3);

		AtomicReference<String> manaText = new AtomicReference<>();
		AtomicReference<String> nameText = new AtomicReference<>();
		AtomicReference<String> descText = new AtomicReference<>();
		AtomicReference<String> atkText = new AtomicReference<>();
		AtomicReference<String> defText = new AtomicReference<>();
		AtomicReference<String> subtypeText = new AtomicReference<>();
		AtomicReference<Boolean> hasRarityGem = new AtomicReference<>(false);

		runOnFxThread(() -> {
			for (Node node : pane.lookupAll(".card-mana")) {
				if (node instanceof Label label) {
					manaText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-name")) {
				if (node instanceof Label label) {
					nameText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-description")) {
				if (node instanceof Label label) {
					descText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-attack")) {
				if (node instanceof Label label) {
					atkText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-defense")) {
				if (node instanceof Label label) {
					defText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-subtype")) {
				if (node instanceof Label label) {
					subtypeText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-rarity-gem")) {
				if (node instanceof Circle) {
					hasRarityGem.set(true);
				}
			}
		});

		assertEquals("4", manaText.get());
		assertEquals("Drago Antico", nameText.get());
		assertEquals("Travolge i nemici", descText.get());
		assertEquals("5", atkText.get());
		assertEquals("6", defText.get());
		assertEquals("Bestia", subtypeText.get());
		assertTrue(hasRarityGem.get());
	}

	@Test
	@DisplayName("createVisibleCardComponent: applica dimensioni richieste e scala il font in base al rapporto")
	void testCreateVisibleCardComponentAppliesRequestedDimensionsAndScaling() throws Exception {
		Card card = mock(Card.class);
		when(card.getId()).thenReturn(555551);
		when(card.getName()).thenReturn("Carta Scalabile");
		when(card.getManaCost()).thenReturn(3);
		when(card.getRarity()).thenReturn(CardRarity.COMMON);
		when(card.getType()).thenReturn(CardType.SPELL);
		when(card.getDescription()).thenReturn("Effetto");

		AtomicReference<StackPane> smallPaneRef = new AtomicReference<>();
		AtomicReference<StackPane> largePaneRef = new AtomicReference<>();
		AtomicReference<String> smallManaStyle = new AtomicReference<>();
		AtomicReference<String> largeManaStyle = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane smallPane = helper.createVisibleCardComponent(card, 125.0, 175.0);
			StackPane largePane = helper.createVisibleCardComponent(card, 260.0, 380.0);
			smallPaneRef.set(smallPane);
			largePaneRef.set(largePane);
			for (Node node : smallPane.lookupAll(".card-mana")) {
				if (node instanceof Label label) {
					smallManaStyle.set(label.getStyle());
				}
			}
			for (Node node : largePane.lookupAll(".card-mana")) {
				if (node instanceof Label label) {
					largeManaStyle.set(label.getStyle());
				}
			}
		});
		flushFxThread();

		double targetRatio = 135.0 / 190.0;
		double smallInnerWidth = (125.0 / 175.0 > targetRatio) ? (175.0 * targetRatio) : 125.0;
		double largeInnerWidth = (260.0 / 380.0 > targetRatio) ? (380.0 * targetRatio) : 260.0;
		double expectedSmallManaFont = Math.max(11.0, smallInnerWidth * 0.095);
		double expectedLargeManaFont = Math.max(11.0, largeInnerWidth * 0.095);

		StackPane smallPane = smallPaneRef.get();
		StackPane largePane = largePaneRef.get();
		assertEquals(125.0, smallPane.getPrefWidth());
		assertEquals(175.0, smallPane.getPrefHeight());
		assertEquals(260.0, largePane.getPrefWidth());
		assertEquals(380.0, largePane.getPrefHeight());
		assertTrue(smallManaStyle.get().contains("-fx-font-size: " + expectedSmallManaFont + "px;"));
		assertTrue(largeManaStyle.get().contains("-fx-font-size: " + expectedLargeManaFont + "px;"));
	}

	@Test
	@DisplayName("createVisibleCardComponent: applica i colori corretti alla gemma di rarità")
	void testCreateVisibleCardComponentRarityGemColors() throws Exception {
		Card commonCard = mock(Card.class);
		when(commonCard.getId()).thenReturn(444441);
		when(commonCard.getName()).thenReturn("Comune");
		when(commonCard.getManaCost()).thenReturn(1);
		when(commonCard.getRarity()).thenReturn(CardRarity.COMMON);
		when(commonCard.getType()).thenReturn(CardType.SPELL);
		when(commonCard.getDescription()).thenReturn("Desc");

		Card rareCard = mock(Card.class);
		when(rareCard.getId()).thenReturn(444442);
		when(rareCard.getName()).thenReturn("Rara");
		when(rareCard.getManaCost()).thenReturn(2);
		when(rareCard.getRarity()).thenReturn(CardRarity.RARE);
		when(rareCard.getType()).thenReturn(CardType.SPELL);
		when(rareCard.getDescription()).thenReturn("Desc");

		Card epicCard = mock(Card.class);
		when(epicCard.getId()).thenReturn(444443);
		when(epicCard.getName()).thenReturn("Epica");
		when(epicCard.getManaCost()).thenReturn(3);
		when(epicCard.getRarity()).thenReturn(CardRarity.EPIC);
		when(epicCard.getType()).thenReturn(CardType.SPELL);
		when(epicCard.getDescription()).thenReturn("Desc");

		Card legendaryCard = mock(Card.class);
		when(legendaryCard.getId()).thenReturn(444444);
		when(legendaryCard.getName()).thenReturn("Leggendaria");
		when(legendaryCard.getManaCost()).thenReturn(4);
		when(legendaryCard.getRarity()).thenReturn(CardRarity.LEGENDARY);
		when(legendaryCard.getType()).thenReturn(CardType.SPELL);
		when(legendaryCard.getDescription()).thenReturn("Desc");

		AtomicReference<String> commonStyle = new AtomicReference<>();
		AtomicReference<String> rareStyle = new AtomicReference<>();
		AtomicReference<String> epicStyle = new AtomicReference<>();
		AtomicReference<String> legendaryStyle = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane pCommon = helper.createVisibleCardComponent(commonCard, 200.0, 280.0);
			StackPane pRare = helper.createVisibleCardComponent(rareCard, 200.0, 280.0);
			StackPane pEpic = helper.createVisibleCardComponent(epicCard, 200.0, 280.0);
			StackPane pLegendary = helper.createVisibleCardComponent(legendaryCard, 200.0, 280.0);

			for (Node n : pCommon.lookupAll(".card-rarity-gem")) {
				if (n instanceof Circle c) {
					commonStyle.set(c.getStyle());
				}
			}
			for (Node n : pRare.lookupAll(".card-rarity-gem")) {
				if (n instanceof Circle c) {
					rareStyle.set(c.getStyle());
				}
			}
			for (Node n : pEpic.lookupAll(".card-rarity-gem")) {
				if (n instanceof Circle c) {
					epicStyle.set(c.getStyle());
				}
			}
			for (Node n : pLegendary.lookupAll(".card-rarity-gem")) {
				if (n instanceof Circle c) {
					legendaryStyle.set(c.getStyle());
				}
			}
		});
		flushFxThread();

		assertTrue(commonStyle.get().contains("#e5e7eb"));
		assertTrue(rareStyle.get().contains("#3b82f6"));
		assertTrue(epicStyle.get().contains("#a855f7"));
		assertTrue(legendaryStyle.get().contains("#f97316"));
	}

	@Test
	@DisplayName("createVisibleCardComponent: gestisce tipo, sottotipo e rarità null con fallback")
	void testCreateVisibleCardComponentWithNullTypeAndNullSubtype() throws Exception {
		Creature creature = mock(Creature.class);
		when(creature.getId()).thenReturn(333331);
		when(creature.getName()).thenReturn("Senza Tipo");
		when(creature.getManaCost()).thenReturn(2);
		when(creature.getRarity()).thenReturn(null);
		when(creature.getType()).thenReturn(null);
		when(creature.getSubtype()).thenReturn(null);
		when(creature.getDescription()).thenReturn("Test null");
		when(creature.getAtk()).thenReturn(2);
		when(creature.getDef()).thenReturn(2);

		AtomicReference<String> subtypeText = new AtomicReference<>();
		AtomicReference<String> gemStyle = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(creature, 200.0, 280.0);
			for (Node n : pane.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					subtypeText.set(l.getText());
				}
			}
			for (Node n : pane.lookupAll(".card-rarity-gem")) {
				if (n instanceof Circle c) {
					gemStyle.set(c.getStyle());
				}
			}
		});
		flushFxThread();

		assertEquals("null", subtypeText.get());
		assertTrue(gemStyle.get().contains("#e5e7eb"));
	}

	@Test
	@DisplayName("loadCardImage: restituisce null per percorso null, vuoto o inesistente")
	void testLoadCardImageWithNullBlankOrMissingPathFallsBackToDefault() throws Exception {
		AtomicReference<Image> nullImgRef = new AtomicReference<>();
		AtomicReference<Image> blankImgRef = new AtomicReference<>();
		AtomicReference<Image> missingImgRef = new AtomicReference<>();

		runOnFxThread(() -> {
			nullImgRef.set(helper.loadCardImage(null));
			blankImgRef.set(helper.loadCardImage("   "));
			missingImgRef.set(helper.loadCardImage("/images/cards/non_existent_path_xyz.png"));
		});
		flushFxThread();

		assertNull(nullImgRef.get());
		assertNull(blankImgRef.get());
		assertNull(missingImgRef.get());
	}

	@Test
	@DisplayName("createVisibleCardComponent e loadCardImage: gestisce card null ed immagine vuota")
	void testCreateVisibleCardComponentWithNullCardHandlesGracefullyOrThrowsExpected() throws Exception {
		AtomicReference<Throwable> errorRef = new AtomicReference<>();
		AtomicReference<Image> emptyPathImageRef = new AtomicReference<>();
		runOnFxThread(() -> {
			try {
				helper.createVisibleCardComponent(null, 160.0, 220.0);
			} catch (Throwable t) {
				errorRef.set(t);
			}
			emptyPathImageRef.set(helper.loadCardImage(""));
		});
		flushFxThread();

		assertNotNull(errorRef.get());
		assertNull(emptyPathImageRef.get());
	}

	@Test
	@DisplayName("createVisibleCardComponent: adatta nomi molto lunghi riducendo il font e aggiungendo tooltip")
	void testCreateVisibleCardComponentFitsLongCardNameAndAddsTooltip() throws Exception {
		String longName = "InvocazioneCataclismaticaSupremaDellAbissoEternoSenzaSpaziTroppoLungaDaStareSuUnaRigaSola";
		Card longNameCard = mock(Card.class);
		when(longNameCard.getId()).thenReturn(555559);
		when(longNameCard.getName()).thenReturn(longName);
		when(longNameCard.getManaCost()).thenReturn(6);
		when(longNameCard.getRarity()).thenReturn(CardRarity.EPIC);
		when(longNameCard.getType()).thenReturn(CardType.SPELL);
		when(longNameCard.getDescription()).thenReturn("Effetto");

		AtomicReference<Label> nameLabelRef = new AtomicReference<>();
		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(longNameCard, 150.0, 210.0);
			Scene scene = new Scene(pane);
			scene.getRoot().applyCss();
			scene.getRoot().layout();

			StackPane innerCard = (StackPane) pane.getChildren().get(0);
			VBox cardContainer = (VBox) innerCard.getChildren().get(2);
			for (Node child : cardContainer.getChildren()) {
				if (child instanceof Label label && label.getStyleClass().contains("card-name")) {
					nameLabelRef.set(label);
					break;
				}
			}
		});
		flushFxThread();

		Label nameLabel = nameLabelRef.get();
		assertNotNull(nameLabel);
		assertEquals(longName, nameLabel.getText());
		assertTrue(nameLabel.isWrapText());
		assertTrue(nameLabel.getTranslateY() > 0.0);
		assertNotNull(nameLabel.getTooltip());
		assertEquals(longName, nameLabel.getTooltip().getText());
		assertTrue(nameLabel.getStyle().contains("-fx-font-size: 7.0px;"));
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