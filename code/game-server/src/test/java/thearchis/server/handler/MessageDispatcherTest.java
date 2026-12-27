package thearchis.server.handler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.card.CardSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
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
import thearchis.server.controller.AuthenticationController;
import thearchis.server.controller.BackNavigationController;
import thearchis.server.controller.CollectionController;
import thearchis.server.controller.DeckBuilderController;
import thearchis.server.controller.MatchController;
import thearchis.server.controller.ShopController;
import thearchis.server.db.MongoDBManager;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageDispatcherTest {

	@Mock
	private ClientHandler mockClientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private Server mockServer;
	@Mock
	private MongoDBManager mockDbManager;

	private MockedStatic<Server> mockedServer;
	private MockedConstruction<AuthenticationController> mockedAuthController;
	private MockedConstruction<CollectionController> mockedCollectionController;
	private MockedConstruction<BackNavigationController> mockedBackController;
	private MockedConstruction<DeckBuilderController> mockedDeckController;
	private MockedConstruction<ShopController> mockedShopController;
	private MockedConstruction<MatchController> mockedMatchController;

	private MessageDispatcher messageDispatcher;

	@BeforeEach
	void setUp() throws Exception {
		Field instanceField = MessageDispatcher.class.getDeclaredField("instance");
		instanceField.setAccessible(true);
		instanceField.set(null, null);

		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
		lenient().when(mockServer.getMongoDBManager()).thenReturn(mockDbManager);

		mockedAuthController = mockConstruction(AuthenticationController.class);
		mockedCollectionController = mockConstruction(CollectionController.class);
		mockedBackController = mockConstruction(BackNavigationController.class);
		mockedDeckController = mockConstruction(DeckBuilderController.class);
		mockedShopController = mockConstruction(ShopController.class);
		mockedMatchController = mockConstruction(MatchController.class);

		messageDispatcher = MessageDispatcher.getInstance();
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);
	}

	@AfterEach
	void tearDown() {
		mockedServer.close();
		mockedAuthController.close();
		mockedCollectionController.close();
		mockedBackController.close();
		mockedDeckController.close();
		mockedShopController.close();
		mockedMatchController.close();
	}

	@Test
	@DisplayName("Rifiuta messaggio con MessageType null")
	void testDispatchInvalidMessage() {
		Message badMsg = mock(Message.class);
		messageDispatcher.dispatch(mockClientHandler, badMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.ERROR_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta REGISTER_REQUEST per utente non NOT_AUTHENTICATED")
	void testDispatchInvalidRegisterRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_COLLECTION);

		Message registerMsg = new Message(MessageType.REGISTER_REQUEST, null);
		messageDispatcher.dispatch(mockClientHandler, registerMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST per utente non NOT_AUTHENTICATED")
	void testDispatchInvalidLoginRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.MAIN_MENU);

		AuthenticationRequest credentials = new AuthenticationRequest("nickname", "password");
		Message loginMsg = new Message(MessageType.LOGIN_REQUEST, credentials);
		messageDispatcher.dispatch(mockClientHandler, loginMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per utente non MAIN_MENU")
	void testDispatchInvalidCollectionRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message collectionMsg = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());
		messageDispatcher.dispatch(mockClientHandler, collectionMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per utente non IN_COLLECTION")
	void testDispatchInvalidCraftRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message craftMsg = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(2));
		messageDispatcher.dispatch(mockClientHandler, craftMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per utente non IN_COLLECTION")
	void testDispatchInvalidDisenchantRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message disenchantMsg = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(2));
		messageDispatcher.dispatch(mockClientHandler, disenchantMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per utente non MAIN_MENU")
	void testDispatchInvalidShopRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message shopMsg = new Message(MessageType.SHOP_REQUEST, new ShopRequest());
		messageDispatcher.dispatch(mockClientHandler, shopMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per utente non IN_SHOP")
	void testDispatchInvalidBuyRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message buyMsg = new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET));
		messageDispatcher.dispatch(mockClientHandler, buyMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per utente non MAIN_MENU")
	void testDispatchInvalidDeckBuilderRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message deckBuilderMsg = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());
		messageDispatcher.dispatch(mockClientHandler, deckBuilderMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per utente non IN_DECKBUILDER")
	void testDispatchInvalidModifyDeckRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message modifyDeckMsg = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mock(Deck.class)));
		messageDispatcher.dispatch(mockClientHandler, modifyDeckMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per utente non IN_DECKBUILDER")
	void testDispatchInvalidBattleDeckRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message modifyDeckMsg = new Message(MessageType.BATTLEDECK_REQUEST, mock(BattleDeckRequest.class));
		messageDispatcher.dispatch(mockClientHandler, modifyDeckMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.BATTLEDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per utente in stato non valido")
	void testDispatchInvalidBackNavigationRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		Message backMsg = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		messageDispatcher.dispatch(mockClientHandler, backMsg);

		ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, times(1)).sendMessage(messageCaptor.capture());

		Message response = messageCaptor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Inoltra REGISTER_REQUEST ad AuthenticationController")
	void testDispatchValidRegisterRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		AuthenticationRequest data = new AuthenticationRequest("NewUser", "Pass123");
		Message validRegisterMsg = new Message(MessageType.REGISTER_REQUEST, data);

		messageDispatcher.dispatch(mockClientHandler, validRegisterMsg);

		AuthenticationController authController = mockedAuthController.constructed().get(0);
		verify(authController).handleRegister(mockClientHandler, validRegisterMsg);
	}

	@Test
	@DisplayName("Inoltra LOGIN_REQUEST ad AuthenticationController")
	void testDispatchValidLoginRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);

		AuthenticationRequest data = new AuthenticationRequest("ValidUser", "Pass123");
		Message validLoginMsg = new Message(MessageType.LOGIN_REQUEST, data);

		messageDispatcher.dispatch(mockClientHandler, validLoginMsg);

		AuthenticationController authController = mockedAuthController.constructed().get(0);
		verify(authController).handleLogin(mockClientHandler, validLoginMsg);
	}

	@Test
	@DisplayName("Inoltra COLLECTION_REQUEST a CollectionController")
	void testDispatchValidCollectionRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.MAIN_MENU);

		Message validCollectionMsg = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());

		messageDispatcher.dispatch(mockClientHandler, validCollectionMsg);

		CollectionController collectionController = mockedCollectionController.constructed().get(0);
		verify(collectionController).handleCollectionRequest(mockClientHandler, validCollectionMsg);
	}

	@Test
	@DisplayName("Inoltra CRAFT_REQUEST a CollectionController")
	void testDispatchValidCraftRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_COLLECTION);

		Message validCraftMsg = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));

		messageDispatcher.dispatch(mockClientHandler, validCraftMsg);

		CollectionController collectionController = mockedCollectionController.constructed().get(0);
		verify(collectionController).handleCraftRequest(mockClientHandler, validCraftMsg);
	}

	@Test
	@DisplayName("Inoltra DISENCHANT_REQUEST a CollectionController")
	void testDispatchValidDisenchantRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_COLLECTION);

		Message validDisenchantMsg = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));

		messageDispatcher.dispatch(mockClientHandler, validDisenchantMsg);

		CollectionController collectionController = mockedCollectionController.constructed().get(0);
		verify(collectionController).handleDisenchantRequest(mockClientHandler, validDisenchantMsg);
	}

	@Test
	@DisplayName("Inoltra SHOP_REQUEST a ShopController")
	void testDispatchValidShopRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.MAIN_MENU);

		Message validShopMsg = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		messageDispatcher.dispatch(mockClientHandler, validShopMsg);

		ShopController shopController = mockedShopController.constructed().get(0);
		verify(shopController).handleShopRequest(mockClientHandler, validShopMsg);
	}

	@Test
	@DisplayName("Inoltra BUY_REQUEST a ShopController")
	void testDispatchValidBuyRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_SHOP);

		Message validBuyMsg = new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET));

		messageDispatcher.dispatch(mockClientHandler, validBuyMsg);

		ShopController shopController = mockedShopController.constructed().get(0);
		verify(shopController).handleBuyRequest(mockClientHandler, validBuyMsg);
	}

	@Test
	@DisplayName("Inoltra DECKBUILDER_REQUEST a DeckBuilderController")
	void testDispatchValidDeckBuilderRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.MAIN_MENU);

		Message validDeckBuilderMsg = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		messageDispatcher.dispatch(mockClientHandler, validDeckBuilderMsg);

		DeckBuilderController deckController = mockedDeckController.constructed().get(0);
		verify(deckController).handleDeckBuilderRequest(mockClientHandler, validDeckBuilderMsg);
	}

	@Test
	@DisplayName("Inoltra MODIFYDECK_REQUEST a DeckBuilderController")
	void testDispatchValidModifyDeckRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_DECKBUILDER);

		Message validModifyDeckMsg = new Message(MessageType.MODIFYDECK_REQUEST,
				new ModifyDeckRequest(mock(Deck.class)));

		messageDispatcher.dispatch(mockClientHandler, validModifyDeckMsg);

		DeckBuilderController deckController = mockedDeckController.constructed().get(0);
		verify(deckController).handleModifyDeckRequest(mockClientHandler, validModifyDeckMsg);
	}

	@Test
	@DisplayName("Inoltra BATTLEDECK_REQUEST a DeckBuilderController")
	void testDispatchValidBattleDeckRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_DECKBUILDER);

		Message validBattleDeckMsg = new Message(MessageType.BATTLEDECK_REQUEST,
				new BattleDeckRequest(HeroName.BRAKKAR));

		messageDispatcher.dispatch(mockClientHandler, validBattleDeckMsg);

		DeckBuilderController deckController = mockedDeckController.constructed().get(0);
		verify(deckController).handleBattleDeckRequest(mockClientHandler, validBattleDeckMsg);
	}

	@Test
	@DisplayName("Inoltra BACKNAVIGATION_REQUEST a BackNavigationController")
	void testDispatchValidBackNavigationRequest() {
		when(mockGameState.getState()).thenReturn(ClientState.IN_COLLECTION);

		Message validBackMsg = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());

		messageDispatcher.dispatch(mockClientHandler, validBackMsg);

		BackNavigationController backController = mockedBackController.constructed().get(0);
		verify(backController).handleBackNavigationRequest(mockClientHandler, validBackMsg);
	}

}