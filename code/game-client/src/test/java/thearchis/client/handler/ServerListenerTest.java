package thearchis.client.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.card.Card;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

@ExtendWith(MockitoExtension.class)
class ServerListenerTest {

	@Mock
	private Client mockClient;
	@Mock
	private GameState mockGameState;

	private ServerListener serverListener;

	@BeforeEach
	void setUp() throws IOException {
		ObjectInputStream emptyIn = createInputStream();
		serverListener = new ServerListener(emptyIn, mockClient);
		lenient().when(mockClient.getGameState()).thenReturn(mockGameState);
		lenient().doAnswer(inv -> {
			serverListener.stopListener();
			return null;
		}).when(mockClient).serverDisconnection();
	}

	private ObjectInputStream createInputStream(Object... objects) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
			for (Object obj : objects) {
				oos.writeObject(obj);
			}
			oos.flush();
		}
		return new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()));
	}

	private Message mockMessage(MessageType type, Object data) {
		Message msg = mock(Message.class, withSettings().serializable());
		lenient().when(msg.getType()).thenReturn(type);
		lenient().when(msg.getData()).thenReturn(data);
		return msg;
	}

	@Test
	@DisplayName("run: processa messaggi validi, notifica gli observer, ignora oggetti sconosciuti e chiama serverDisconnection su EOF")
	void testRun() throws Exception {
		OperationResult<Void> registerResult = new OperationResult<>(OperationStatus.REGISTER_OK, null);
		Message validMsg = new Message(MessageType.REGISTER_RESPONSE, registerResult);
		String unknownObj = "OggettoNonValido";

		ObjectInputStream in = createInputStream(validMsg, unknownObj);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockClient, times(1)).notifyObservers(argThat(res -> res.getStatus() == OperationStatus.REGISTER_OK));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("run: termina il ciclo senza chiamare serverDisconnection se arrestato volontariamente con stopListener")
	void testRunStopped() throws Exception {
		ObjectInputStream in = createInputStream("PrimoOggetto", null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.stopListener();
		serverListener.run();

		verify(mockClient, never()).serverDisconnection();
	}

	@Test
	@DisplayName("run: cattura IOException senza chiamare serverDisconnection se stopListener è stato invocato")
	void testRunStopListener() throws Exception {
		ObjectInputStream in = createInputStream();
		serverListener = new ServerListener(in, mockClient);

		serverListener.stopListener();
		serverListener.run();

		verify(mockClient, never()).serverDisconnection();
	}

	@Test
	@DisplayName("processMessage: ignora Message null, MessageType null, MessageType non gestito e payload non validi")
	void testProcessMessageInvalidMessages() throws Exception {
		Message nullTypeMsg = mockMessage(null, new OperationResult<>(OperationStatus.REGISTER_OK, null));
		Message unhandledTypeMsg = mockMessage(MessageType.values()[MessageType.values().length - 1],
				new OperationResult<>(OperationStatus.REGISTER_OK, null));
		Message nullPayloadMsg = new Message(MessageType.REGISTER_RESPONSE, null);
		Message wrongPayloadTypeMsg = new Message(MessageType.REGISTER_RESPONSE, "PayloadErrato");

		@SuppressWarnings("unchecked")
		OperationResult<Void> nullStatusResult = mock(OperationResult.class, withSettings().serializable());
		Message nullStatusMsg = new Message(MessageType.REGISTER_RESPONSE, nullStatusResult);

		ObjectInputStream in = createInputStream(nullTypeMsg, nullPayloadMsg, wrongPayloadTypeMsg, nullStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockGameState, never()).setUser(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();

		reset(mockClient);
		lenient().when(mockClient.getGameState()).thenReturn(mockGameState);
		Method processMethod = ServerListener.class.getDeclaredMethod("processMessage", Message.class);
		processMethod.setAccessible(true);
		assertDoesNotThrow(() -> processMethod.invoke(serverListener, (Object) null));
		assertDoesNotThrow(() -> processMethod.invoke(serverListener, unhandledTypeMsg));
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, never()).serverDisconnection();
	}

	@Test
	@DisplayName("handleRegisterResponse: notifica gli observer per tutti gli OperationStatus senza disconnessioni premature")
	void testHandleRegisterResponse() throws Exception {
		Message okMsg = new Message(MessageType.REGISTER_RESPONSE,
				new OperationResult<>(OperationStatus.REGISTER_OK, null));
		Message alreadyExistsMsg = new Message(MessageType.REGISTER_RESPONSE,
				new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null));
		Message badReqMsg = new Message(MessageType.REGISTER_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.REGISTER_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.REGISTER_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, alreadyExistsMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleLoginResponse: imposta user e stato MAIN_MENU su LOGIN_OK valido e notifica gli observer per tutti gli status")
	void testHandleLoginResponse() throws Exception {
		User mockuser = mock(User.class, withSettings().serializable());

		Message okMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, mockuser));
		Message invalidCredMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null));
		Message alreadyLoggedMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null));
		Message badReqMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.REGISTER_OK, null));

		ObjectInputStream in = createInputStream(okMsg, invalidCredMsg, alreadyLoggedMsg, badReqMsg, dbErrMsg,
				unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockGameState, times(1)).setUser(any(User.class));
		verify(mockGameState, times(1)).setState(ClientState.MAIN_MENU);
		verify(mockClient, times(6)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleLoginResponse: disconnette il client senza notificare gli observer se LOGIN_OK ha payload user mancante")
	void testHandleLoginResponseInvalidPayload() throws Exception {
		Message invalidPayloadMsg = new Message(MessageType.LOGIN_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(invalidPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockGameState, never()).setUser(any());
		verify(mockGameState, never()).setState(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCollectionResponse: aggiorna collezione e stato IN_COLLECTION su COLLECTION_OK e notifica gli observer")
	void testHandleCollectionResponse() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		Map<Integer, Integer> cards = new HashMap<>();
		Collection collection = new Collection(cards, 100);

		Message okMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.COLLECTION_OK, collection));
		Message badReqMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockuser, times(1)).setCollection(any(Collection.class));
		verify(mockGameState, times(1)).setState(ClientState.IN_COLLECTION);
		verify(mockClient, times(4)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCollectionResponse: disconnette il client senza notificare gli observer se payload non contiene una Collection valida")
	void testHandleCollectionResponseInvalidPayload() throws Exception {
		Message invalidPayloadMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.COLLECTION_OK, null));

		ObjectInputStream in = createInputStream(invalidPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCollectionResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleCollectionResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.COLLECTION_RESPONSE,
				new OperationResult<>(OperationStatus.COLLECTION_OK, new Collection(new HashMap<>(), 50)));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCraftResponse: aggiorna Collection del user su CRAFT_OK e notifica gli observer per tutti gli status")
	void testHandleCraftResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		Collection collection = new Collection(new HashMap<>(), 60);

		Message okMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.CRAFT_OK, collection));
		Message notEnoughDustMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.NOT_ENOUGH_DUST, null));
		Message badReqMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, notEnoughDustMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockuser, times(1)).setCollection(any(Collection.class));
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCraftResponse: disconnette il client senza notificare gli observer se payload non contiene una Collection valida")
	void testHandleCraftResponseInvalidPayload() throws Exception {
		Message invalidPayloadMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.CRAFT_OK, null));

		ObjectInputStream in = createInputStream(invalidPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleCraftResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleCraftResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.CRAFT_RESPONSE,
				new OperationResult<>(OperationStatus.CRAFT_OK, new Collection(new HashMap<>(), 60)));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDisenchantResponse: aggiorna Collection del user su DISENCHANT_OK e notifica gli observer per tutti gli status")
	void testHandleDisenchantResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		Collection collection = new Collection(new HashMap<>(), 120);

		Message okMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.DISENCHANT_OK, collection));
		Message notOwnedMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.CARD_NOT_OWNED, null));
		Message badReqMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, notOwnedMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockuser, times(1)).setCollection(any(Collection.class));
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDisenchantResponse: disconnette il client senza notificare gli observer se payload non contiene una Collection valida")
	void testHandleDisenchantResponseInvalidPayload() throws Exception {
		Message invalidPayloadMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.DISENCHANT_OK, null));

		ObjectInputStream in = createInputStream(invalidPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDisenchantResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleDisenchantResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.DISENCHANT_RESPONSE,
				new OperationResult<>(OperationStatus.DISENCHANT_OK, new Collection(new HashMap<>(), 120)));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleShopResponse: aggiorna coins e stato IN_SHOP su SHOP_OK valido e notifica gli observer")
	void testHandleShopResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		Message okMsg = new Message(MessageType.SHOP_RESPONSE, new OperationResult<>(OperationStatus.SHOP_OK, 150));
		Message badReqMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockuser, times(1)).setCoins(150);
		verify(mockGameState, times(1)).setState(ClientState.IN_SHOP);
		verify(mockClient, times(4)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleShopResponse: disconnette il client senza notificare gli observer se payload coins è null")
	void testHandleShopResponseNullCoins() throws Exception {
		Message nullCoinsMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.SHOP_OK, null));

		ObjectInputStream in = createInputStream(nullCoinsMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleShopResponse: disconnette il client senza notificare gli observer se payload coins è negativo")
	void testHandleShopResponseNegativeCoins() throws Exception {
		Message negativeCoinsMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.SHOP_OK, -1));

		ObjectInputStream in = createInputStream(negativeCoinsMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleShopResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleShopResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validCoinsMsg = new Message(MessageType.SHOP_RESPONSE,
				new OperationResult<>(OperationStatus.SHOP_OK, 150));

		ObjectInputStream in = createInputStream(validCoinsMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBuyResponse: aggiorna coins e Collection su BUY_OK valido e notifica gli observer")
	void testHandleBuyResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		Collection updatedCollection = new Collection(new HashMap<>(), 100);
		Card mockCard = mock(Card.class, withSettings().serializable());
		BuyResponse buyResponse = new BuyResponse(50, updatedCollection, new ArrayList<>(List.of(mockCard)));

		Message okMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.BUY_OK, buyResponse));
		Message notEnoughCoinsMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null));
		Message badReqMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.BUY_RESPONSE, new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, notEnoughCoinsMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockuser, times(1)).setCoins(50);
		verify(mockuser, times(1)).setCollection(any(Collection.class));
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBuyResponse: disconnette il client senza notificare gli observer se payload BuyResponse è null")
	void testHandleBuyResponseNullPayload() throws Exception {
		Message nullPayloadMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.BUY_OK, null));

		ObjectInputStream in = createInputStream(nullPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBuyResponse: disconnette il client senza notificare gli observer se BuyResponse è incompleto (collection null)")
	void testHandleBuyResponseIncompletePayload() throws Exception {
		BuyResponse incompleteBuyResponse = mock(BuyResponse.class, withSettings().serializable());
		lenient().when(incompleteBuyResponse.getCoins()).thenReturn(50);
		lenient().when(incompleteBuyResponse.getCollection()).thenReturn(null);

		Message incompletePayloadMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.BUY_OK, incompleteBuyResponse));

		ObjectInputStream in = createInputStream(incompletePayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBuyResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleBuyResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Collection updatedCollection = new Collection(new HashMap<>(), 100);
		Card mockCard = mock(Card.class, withSettings().serializable());
		BuyResponse validBuyResponse = new BuyResponse(50, updatedCollection, new ArrayList<>(List.of(mockCard)));

		Message validPayloadMsg = new Message(MessageType.BUY_RESPONSE,
				new OperationResult<>(OperationStatus.BUY_OK, validBuyResponse));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDeckBuilderResponse: aggiorna mazzi e stato IN_DECKBUILDER su DECKBUILDER_OK valido e notifica gli observer")
	void testHandleDeckBuilderResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		DeckList deckList = new DeckList(new ArrayList<>());
		DeckBuilderResponse deckBuilderResponse = new DeckBuilderResponse(deckList);

		Message okMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.DECKBUILDER_OK, deckBuilderResponse));
		Message badReqMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockuser, times(1)).setDeckList(any(DeckList.class));
		verify(mockGameState, times(1)).setState(ClientState.IN_DECKBUILDER);
		verify(mockClient, times(4)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDeckBuilderResponse: disconnette il client senza notificare gli observer se payload non contiene una DeckBuilderResponse valida")
	void testHandleDeckBuilderResponseInvalidPayload() throws Exception {
		Message nullPayloadMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));

		DeckBuilderResponse nullDecksResponse = mock(DeckBuilderResponse.class, withSettings().serializable());
		lenient().when(nullDecksResponse.getDeckList()).thenReturn(null);
		Message nullDecksPayloadMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.DECKBUILDER_OK, nullDecksResponse));

		ObjectInputStream in = createInputStream(nullPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockGameState, never()).setState(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();

		reset(mockClient, mockGameState);
		lenient().when(mockClient.getGameState()).thenReturn(mockGameState);

		ObjectInputStream in2 = createInputStream(nullDecksPayloadMsg, null);
		serverListener = new ServerListener(in2, mockClient);
		lenient().doAnswer(inv -> {
			serverListener.stopListener();
			return null;
		}).when(mockClient).serverDisconnection();
		serverListener.run();

		verify(mockGameState, never()).setState(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleDeckBuilderResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleDeckBuilderResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.DECKBUILDER_RESPONSE,
				new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(mock(DeckList.class))));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockGameState, never()).setState(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleModifyDeckResponse: aggiorna mazzi del user su MODIFYDECK_OK valido e notifica gli observer per tutti gli status")
	void testHandleModifyDeckResponseSuccess() throws Exception {
		User mockuser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockuser);

		DeckList updatedDecks = new DeckList(new ArrayList<>());
		DeckBuilderResponse deckBuilderResponse = new DeckBuilderResponse(updatedDecks);

		Message okMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.MODIFYDECK_OK, deckBuilderResponse));
		Message deckNotValidMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.DECK_NOT_VALID, null));
		Message badReqMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, deckNotValidMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockuser, times(1)).setDeckList(any(DeckList.class));
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleModifyDeckResponse: disconnette il client senza notificare gli observer se payload non contiene una DeckBuilderResponse valida")
	void testHandleModifyDeckResponseInvalidPayload() throws Exception {
		Message nullPayloadMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.MODIFYDECK_OK, null));

		DeckBuilderResponse nullDecksResponse = mock(DeckBuilderResponse.class, withSettings().serializable());
		lenient().when(nullDecksResponse.getDeckList()).thenReturn(null);
		Message nullDecksPayloadMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.MODIFYDECK_OK, nullDecksResponse));

		ObjectInputStream in = createInputStream(nullPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();

		reset(mockClient, mockGameState);
		lenient().when(mockClient.getGameState()).thenReturn(mockGameState);

		ObjectInputStream in2 = createInputStream(nullDecksPayloadMsg, null);
		serverListener = new ServerListener(in2, mockClient);
		lenient().doAnswer(inv -> {
			serverListener.stopListener();
			return null;
		}).when(mockClient).serverDisconnection();
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleModifyDeckResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleModifyDeckResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.MODIFYDECK_RESPONSE,
				new OperationResult<>(OperationStatus.MODIFYDECK_OK, new DeckBuilderResponse(mock(DeckList.class))));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBattleDeckResponse: aggiorna DeckList del user su BATTLEDECK_OK valido e notifica gli observer per tutti gli status")
	void testHandleBattleDeckResponseSuccess() throws Exception {
		User mockUser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockUser);

		DeckList updatedDecks = new DeckList(new ArrayList<>());
		DeckBuilderResponse deckBuilderResponse = new DeckBuilderResponse(updatedDecks);

		Message okMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_OK, deckBuilderResponse));
		Message notValidMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_NOT_VALID, null));
		Message badReqMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message dbErrMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.DB_ERROR, null));
		Message unknownStatusMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, notValidMsg, badReqMsg, dbErrMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockUser, times(1)).setDeckList(any(DeckList.class));
		verify(mockClient, times(5)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBattleDeckResponse: ripristina la DeckList su BATTLEDECK_NOT_VALID con fallback valido")
	void testHandleBattleDeckResponseNotValidRollback() throws Exception {
		User mockUser = mock(User.class);
		when(mockGameState.getUser()).thenReturn(mockUser);

		DeckList fallbackDeckList = new DeckList(new ArrayList<>());
		DeckBuilderResponse fallbackResponse = new DeckBuilderResponse(fallbackDeckList);

		Message notValidMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_NOT_VALID, fallbackResponse));

		ObjectInputStream in = createInputStream(notValidMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockUser, times(1)).setDeckList(any(DeckList.class));
		verify(mockClient, times(1)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBattleDeckResponse: disconnette il client senza notificare gli observer se payload non contiene una DeckBuilderResponse valida")
	void testHandleBattleDeckResponseInvalidPayload() throws Exception {
		Message nullPayloadMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_OK, null));

		DeckBuilderResponse nullDecksResponse = mock(DeckBuilderResponse.class, withSettings().serializable());
		lenient().when(nullDecksResponse.getDeckList()).thenReturn(null);
		Message nullDecksPayloadMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_OK, nullDecksResponse));

		ObjectInputStream in = createInputStream(nullPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();

		reset(mockClient, mockGameState);
		lenient().when(mockClient.getGameState()).thenReturn(mockGameState);

		ObjectInputStream in2 = createInputStream(nullDecksPayloadMsg, null);
		serverListener = new ServerListener(in2, mockClient);
		lenient().doAnswer(inv -> {
			serverListener.stopListener();
			return null;
		}).when(mockClient).serverDisconnection();
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBattleDeckResponse: disconnette il client senza notificare gli observer se user locale è null")
	void testHandleBattleDeckResponseNullUser() throws Exception {
		when(mockGameState.getUser()).thenReturn(null);

		Message validPayloadMsg = new Message(MessageType.BATTLEDECK_RESPONSE,
				new OperationResult<>(OperationStatus.BATTLEDECK_OK, new DeckBuilderResponse(mock(DeckList.class))));

		ObjectInputStream in = createInputStream(validPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);
		serverListener.run();

		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBackNavigationResponse: aggiorna stato su BACKNAVIGATION_OK, notifica gli observer e gestisce errori senza clearUser")
	void testHandleBackNavigationResponseSuccess() throws Exception {
		Message okMsg = new Message(MessageType.BACKNAVIGATION_RESPONSE,
				new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.MAIN_MENU));
		Message badReqMsg = new Message(MessageType.BACKNAVIGATION_RESPONSE,
				new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		Message unknownStatusMsg = new Message(MessageType.BACKNAVIGATION_RESPONSE,
				new OperationResult<>(OperationStatus.LOGIN_OK, null));

		ObjectInputStream in = createInputStream(okMsg, badReqMsg, unknownStatusMsg, null);
		serverListener = new ServerListener(in, mockClient);

		assertDoesNotThrow(() -> serverListener.run());
		verify(mockGameState, times(1)).setState(ClientState.MAIN_MENU);
		verify(mockClient, never()).clearUser();
		verify(mockClient, times(3)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBackNavigationResponse: imposta NOT_AUTHENTICATED, invoca clearUser e notifica gli observer su logout")
	void testHandleBackNavigationResponseLogout() throws Exception {
		Message logoutMsg = new Message(MessageType.BACKNAVIGATION_RESPONSE,
				new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.NOT_AUTHENTICATED));

		ObjectInputStream in = createInputStream(logoutMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockGameState, times(1)).setState(ClientState.NOT_AUTHENTICATED);
		verify(mockClient, times(1)).clearUser();
		verify(mockClient, times(1)).notifyObservers(any(OperationResult.class));
		verify(mockClient, times(1)).serverDisconnection();
	}

	@Test
	@DisplayName("handleBackNavigationResponse: disconnette il client senza notificare gli observer se BACKNAVIGATION_OK ha payload null")
	void testHandleBackNavigationResponseInvalidPayload() throws Exception {
		Message invalidPayloadMsg = new Message(MessageType.BACKNAVIGATION_RESPONSE,
				new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, null));

		ObjectInputStream in = createInputStream(invalidPayloadMsg, null);
		serverListener = new ServerListener(in, mockClient);

		serverListener.run();

		verify(mockGameState, never()).setState(any());
		verify(mockClient, never()).notifyObservers(any());
		verify(mockClient, times(1)).serverDisconnection();
	}

}