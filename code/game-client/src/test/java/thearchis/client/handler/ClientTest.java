package thearchis.client.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;

import static org.mockito.Mockito.times;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import thearchis.client.gui.ClientObserver;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.AuthenticationRequest;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.request.collection.CraftDisenchantRequest;
import thearchis.common.message.request.deckbuilder.BattleDeckRequest;
import thearchis.common.message.request.deckbuilder.DeckBuilderRequest;
import thearchis.common.message.request.deckbuilder.ModifyDeckRequest;
import thearchis.common.message.request.shop.BuyRequest;
import thearchis.common.message.request.shop.ShopRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

class ClientTest {

	private Client client;

	@BeforeEach
	void setUp() {
		client = new Client();
	}

	private Client createAuthenticatedSpyClient() {
		Client spyClient = spy(new Client());
		spyClient.getGameState().setUser(mock(User.class));
		return spyClient;
	}

	@Test
	@DisplayName("sendMessage: con socket disconnesso gestisce l'assenza senza lanciare eccezioni")
	void testSendMessageNotConnected() {
		assertDoesNotThrow(() -> client.sendMessage("TestMessage"));
	}

	@Test
	@DisplayName("sendMessage: non invia Message null")
	void testSendMessageNullMessage() {
		assertDoesNotThrow(() -> client.sendMessage(null));
	}

	@Test
	@DisplayName("Tutti i metodi sendRequest: non sollevano eccezioni anche senza connessione attiva")
	void testSendRequestsNotConnected() {
		client.getGameState().setUser(mock(User.class));
		assertDoesNotThrow(() -> {
			client.sendRegisterRequest("user", "pass");
			client.sendLoginRequest("user", "pass");
			client.sendCollectionRequest();
			client.sendCraftRequest(1);
			client.sendDisenchantRequest(1);
			client.sendBackNavigationRequest();
			client.sendShopRequest();
			client.sendBuyRequest(CardSet.CLASSIC_SET);
			client.sendDeckBuilderRequest();
			client.sendModifyDeckRequest(mock(Deck.class));
			client.sendBattleDeckRequest(HeroName.AETHELGARD);
		});
	}

	@Test
	@DisplayName("serverDisconnection: chiamate successive non sollevano eccezioni")
	void testServerDisconnectionManyCalls() {
		assertDoesNotThrow(() -> client.serverDisconnection());
		assertDoesNotThrow(() -> client.serverDisconnection());
	}

	@Test
	@DisplayName("Richieste post-login: con user null non chiamano sendMessage")
	void testPostLoginRequestsWithNullUser() throws Exception {
		Client spyClient = spy(new Client());

		GameState mockGameState = mock(GameState.class);
		when(mockGameState.getUser()).thenReturn(null);

		Field gameStateField = Client.class.getDeclaredField("gameState");
		gameStateField.setAccessible(true);
		gameStateField.set(spyClient, mockGameState);

		spyClient.sendCollectionRequest();
		spyClient.sendCraftRequest(42);
		spyClient.sendDisenchantRequest(42);
		spyClient.sendBackNavigationRequest();
		spyClient.sendShopRequest();
		spyClient.sendBuyRequest(CardSet.CLASSIC_SET);
		spyClient.sendDeckBuilderRequest();
		spyClient.sendModifyDeckRequest(mock(Deck.class));
		spyClient.sendBattleDeckRequest(HeroName.AETHELGARD);

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendRegisterRequest: con credenziali null/vuote non chiama sendMessage")
	void testSendRegisterRequestsBadCredentials() {
		Client spyClient = spy(new Client());

		spyClient.sendRegisterRequest(null, "psw");
		spyClient.sendRegisterRequest("user", null);
		spyClient.sendRegisterRequest(null, null);
		spyClient.sendRegisterRequest("", "psw");
		spyClient.sendRegisterRequest("user", "");
		spyClient.sendRegisterRequest("", "");
		spyClient.sendRegisterRequest("   ", "psw");
		spyClient.sendRegisterRequest("user", "   ");

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendRegisterRequest: con credenziali valide costruisce il Message REGISTER_REQUEST corretto")
	void testSendRegisterRequestSuccess() {
		Client spyClient = spy(new Client());
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendRegisterRequest("user", "psw");

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.REGISTER_REQUEST, sent.getType());
		assertInstanceOf(AuthenticationRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendLoginRequest: con credenziali null/vuote non chiama sendMessage")
	void testSendLoginRequestsBadCredentials() {
		Client spyClient = spy(new Client());

		spyClient.sendLoginRequest(null, "psw");
		spyClient.sendLoginRequest("user", null);
		spyClient.sendLoginRequest(null, null);
		spyClient.sendLoginRequest("", "psw");
		spyClient.sendLoginRequest("user", "");
		spyClient.sendLoginRequest("", "");
		spyClient.sendLoginRequest("   ", "psw");
		spyClient.sendLoginRequest("user", "   ");

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendLoginRequest: con credenziali valide costruisce il Message LOGIN_REQUEST corretto")
	void testSendLoginRequestSuccess() {
		Client spyClient = spy(new Client());
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendLoginRequest("user", "psw");

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.LOGIN_REQUEST, sent.getType());
		assertInstanceOf(AuthenticationRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendCollectionRequest: con user autenticato costruisce il Message COLLECTION_REQUEST corretto")
	void testSendCollectionRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendCollectionRequest();

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.COLLECTION_REQUEST, sent.getType());
		assertInstanceOf(CollectionRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendCraftRequest: con cardId < Card.MINIMUM_ID non chiama sendMessage")
	void testSendCraftRequestsInvalidCardId() {
		Client spyClient = createAuthenticatedSpyClient();

		spyClient.sendCraftRequest(Card.MINIMUM_ID - 1);

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendCraftRequest: con cardId valido costruisce il Message CRAFT_REQUEST corretto")
	void testSendCraftRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendCraftRequest(Card.MINIMUM_ID);

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.CRAFT_REQUEST, sent.getType());
		assertInstanceOf(CraftDisenchantRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendDisenchantRequest: con cardId < Card.MINIMUM_ID non chiama sendMessage")
	void testSendDisenchantRequestsInvalidCardId() {
		Client spyClient = createAuthenticatedSpyClient();

		spyClient.sendDisenchantRequest(Card.MINIMUM_ID - 1);

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendDisenchantRequest: con cardId valido costruisce il Message DISENCHANT_REQUEST corretto")
	void testSendDisenchantRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendDisenchantRequest(Card.MINIMUM_ID);

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.DISENCHANT_REQUEST, sent.getType());
		assertInstanceOf(CraftDisenchantRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendShopRequest: con user autenticato costruisce il Message SHOP_REQUEST corretto")
	void testSendShopRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendShopRequest();

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.SHOP_REQUEST, sent.getType());
		assertInstanceOf(ShopRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendBuyRequest: con set null o non acquistabile non chiama sendMessage")
	void testSendBuyRequestsInvalidSet() {
		Client spyClient = createAuthenticatedSpyClient();

		spyClient.sendBuyRequest(null);
		for (CardSet set : CardSet.values()) {
			if (!set.isSetBuyable()) {
				spyClient.sendBuyRequest(set);
			}
		}

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendBuyRequest: con set validi costruisce i Message BUY_REQUEST corretti")
	void testSendBuyRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		List<CardSet> buyableSets = java.util.Arrays.stream(CardSet.values()).filter(CardSet::isSetBuyable).toList();

		for (CardSet set : buyableSets) {
			spyClient.sendBuyRequest(set);
		}

		verify(spyClient, times(buyableSets.size())).sendMessage(msgCaptor.capture());
		List<Object> sentMessages = msgCaptor.getAllValues();
		assertEquals(buyableSets.size(), sentMessages.size());

		for (int i = 0; i < buyableSets.size(); i++) {
			assertInstanceOf(Message.class, sentMessages.get(i));
			Message sent = (Message) sentMessages.get(i);
			assertEquals(MessageType.BUY_REQUEST, sent.getType());
			assertInstanceOf(BuyRequest.class, sent.getData());
			assertEquals(buyableSets.get(i), ((BuyRequest) sent.getData()).getSet());
		}
	}

	@Test
	@DisplayName("sendDeckBuilderRequest: con user autenticato costruisce il Message DECKBUILDER_REQUEST corretto")
	void testSendDeckBuilderRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendDeckBuilderRequest();

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.DECKBUILDER_REQUEST, sent.getType());
		assertInstanceOf(DeckBuilderRequest.class, sent.getData());
	}

	@Test
	@DisplayName("sendModifyDeckRequest: con deck null non chiama sendMessage")
	void testSendModifyDeckRequestNullDeck() {
		Client spyClient = createAuthenticatedSpyClient();

		spyClient.sendModifyDeckRequest(null);

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendModifyDeckRequest: con deck valido costruisce il Message MODIFYDECK_REQUEST corretto")
	void testSendModifyDeckRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		Deck mockDeck = mock(Deck.class);
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendModifyDeckRequest(mockDeck);

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.MODIFYDECK_REQUEST, sent.getType());
		assertInstanceOf(ModifyDeckRequest.class, sent.getData());
		assertEquals(mockDeck, ((ModifyDeckRequest) sent.getData()).getDeck());
	}

	@Test
	@DisplayName("sendBattleDeckRequest: con hero null o non giocabile non chiama sendMessage")
	void testSendBattleDeckRequestInvalidHero() {
		Client spyClient = createAuthenticatedSpyClient();

		spyClient.sendBattleDeckRequest(null);
		spyClient.sendBattleDeckRequest(HeroName.NONE);

		verify(spyClient, never()).sendMessage(any());
	}

	@Test
	@DisplayName("sendBattleDeckRequest: con hero valido costruisce il Message BATTLEDECK_REQUEST corretto")
	void testSendBattleDeckRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		HeroName playableHero = java.util.Arrays.stream(HeroName.values()).filter(HeroName::isPlayable).findFirst()
				.orElseThrow();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendBattleDeckRequest(playableHero);

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.BATTLEDECK_REQUEST, sent.getType());
		assertInstanceOf(BattleDeckRequest.class, sent.getData());
		assertEquals(playableHero, ((BattleDeckRequest) sent.getData()).getHero());
	}

	@Test
	@DisplayName("sendBackNavigationRequest: costruisce il Message BACKNAVIGATION_REQUEST corretto")
	void testSendBackNavigationRequestSuccess() {
		Client spyClient = createAuthenticatedSpyClient();
		ArgumentCaptor<Object> msgCaptor = ArgumentCaptor.forClass(Object.class);

		spyClient.sendBackNavigationRequest();

		verify(spyClient).sendMessage(msgCaptor.capture());
		assertInstanceOf(Message.class, msgCaptor.getValue());

		Message sent = (Message) msgCaptor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_REQUEST, sent.getType());
		assertInstanceOf(BackNavigationRequest.class, sent.getData());
	}

	@Test
	@DisplayName("clearUser: ripristina il GameState con defaultUser")
	void testClearUser() {
		GameState previousGameState = client.getGameState();
		User customUser = new User("custom", 10, new Collection(0), new DeckList(), 1, 0);
		previousGameState.setUser(customUser);

		client.clearUser();

		assertNotSame(previousGameState, client.getGameState());
		assertNotNull(client.getGameState().getUser());
		assertEquals("defaultUser", client.getGameState().getUser().getNickname());
	}

	@Test
	@DisplayName("addObserver e notifyObservers: notifica tutti gli observer registrati")
	void testAddAndNotifyObservers() {
		ClientObserver obs1 = mock(ClientObserver.class);
		ClientObserver obs2 = mock(ClientObserver.class);
		OperationResult<Void> result = new OperationResult<>(OperationStatus.REGISTER_OK, null);

		client.addObserver(obs1);
		client.addObserver(obs2);
		client.notifyObservers(result);

		verify(obs1, times(1)).onServerResponse(result);
		verify(obs2, times(1)).onServerResponse(result);
	}

	@Test
	@DisplayName("addObserver: ignora observer null senza sollevare eccezioni")
	void testAddNullObserver() {
		OperationResult<Void> result = new OperationResult<>(OperationStatus.REGISTER_OK, null);

		assertDoesNotThrow(() -> {
			client.addObserver(null);
			client.notifyObservers(result);
		});
	}

	@Test
	@DisplayName("notifyObservers: con result null non notifica gli observer")
	void testNotifyObserversNullResult() {
		ClientObserver observer = mock(ClientObserver.class);
		client.addObserver(observer);

		assertDoesNotThrow(() -> client.notifyObservers(null));
		verify(observer, never()).onServerResponse(any());
	}

	@Test
	@DisplayName("removeObserver: l'observer rimosso non riceve più notifiche")
	void testRemoveObserver() {
		ClientObserver observer = mock(ClientObserver.class);
		OperationResult<Void> result = new OperationResult<>(OperationStatus.LOGIN_OK, null);

		client.addObserver(observer);
		client.removeObserver(observer);
		client.notifyObservers(result);

		verify(observer, never()).onServerResponse(any());
	}

}