package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.shop.BuyRequest;
import thearchis.common.message.request.shop.ShopRequest;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.ShopRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

@ExtendWith(MockitoExtension.class)
class ShopControllerTest {

	@Mock
	private ClientHandler mockClientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private Server mockServer;
	@Mock
	private User mockUser;
	@Mock
	private ShopRepository mockShopRepository;
	@Mock
	private ShopCatalog mockShopCatalog;
	@InjectMocks
	private ShopController shopController;

	private MockedStatic<Server> mockedServer;
	private MockedStatic<ShopCatalog> mockedShopCatalog;

	@BeforeEach
	void initStaticMocks() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);

		mockedShopCatalog = mockStatic(ShopCatalog.class);
		mockedShopCatalog.when(ShopCatalog::getInstance).thenReturn(mockShopCatalog);

		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
	}

	@AfterEach
	void closeStaticMocks() {
		mockedShopCatalog.close();
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	private Pack stubPackForBuy(CardSet set, int cost, List<Card> cards) {
		Pack pack = mock(Pack.class);
		when(pack.getCost()).thenReturn(cost);
		when(pack.getCards()).thenReturn(cards);
		when(mockShopCatalog.getPackBySet(set)).thenReturn(pack);
		return pack;
	}

	private OperationResult<?> captureResponse() {
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		return (OperationResult<?>) captor.getValue().getData();
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per user null")
	void testHandleShopRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).getShopData(any());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per utente non autenticato")
	void testHandleShopRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).getShopData(any());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per payload null o di tipo errato")
	void testHandleShopRequestBadPayload() {
		setupAuthenticatedUser();

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, null));
		shopController.handleShopRequest(mockClientHandler,
				new Message(MessageType.SHOP_REQUEST, new BackNavigationRequest()));

		verify(mockShopRepository, never()).getShopData(any());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleShopRequestDbError() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleShopRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se SHOP_OK ha data null")
	void testHandleShopRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.SHOP_OK, null));

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		assertEquals(OperationStatus.SHOP_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta SHOP_REQUEST e aggiorna stato client")
	void testHandleShopRequestSuccess() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.SHOP_OK, 250));

		shopController.handleShopRequest(mockClientHandler, new Message(MessageType.SHOP_REQUEST, new ShopRequest()));

		verify(mockUser).setCoins(250);
		verify(mockGameState).setState(ClientState.IN_SHOP);

		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.SHOP_OK, result.getStatus());
		assertEquals(250, result.getData());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per user null")
	void testHandleBuyRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		shopController.handleBuyRequest(mockClientHandler,
				new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET)));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per utente non autenticato")
	void testHandleBuyRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		shopController.handleBuyRequest(mockClientHandler,
				new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET)));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per payload null o di tipo errato")
	void testHandleBuyRequestBadPayload() {
		setupAuthenticatedUser();

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, null));
		shopController.handleBuyRequest(mockClientHandler,
				new Message(MessageType.BUY_REQUEST, new BackNavigationRequest()));

		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST se il set richiesto è null")
	void testHandleBuyRequestNullSet() {
		setupAuthenticatedUser();
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(null);

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per tutti i set non acquistabili")
	void testHandleBuyRequestNonPurchasableSets() {
		setupAuthenticatedUser();

		for (CardSet set : CardSet.values()) {
			if (set.validSetToBuy()) {
				continue;
			}

			clearInvocations(mockClientHandler, mockShopRepository);

			BuyRequest mockRequest = mock(BuyRequest.class);
			when(mockRequest.getSet()).thenReturn(set);

			shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

			assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
			verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
		}
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST se ShopCatalog non trova il pacchetto per il set")
	void testHandleBuyRequestPackNotFound() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(null);

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleBuyRequestDbError() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		List<Card> cards = List.of(mock(Card.class));
		Pack pack = stubPackForBuy(validSet, 100, cards);
		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), eq(cards)))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		verify(pack).generatePack();
		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleBuyRequestBadRequest() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		List<Card> cards = List.of(mock(Card.class));
		Pack pack = stubPackForBuy(validSet, 100, cards);
		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), eq(cards)))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		verify(pack).generatePack();
		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se NOT_ENOUGH_COINS")
	void testHandleBuyRequestNotEnoughCoins() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		List<Card> cards = List.of(mock(Card.class));
		Pack pack = stubPackForBuy(validSet, 100, cards);
		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), eq(cards)))
				.thenReturn(new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null));

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		verify(pack).generatePack();
		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());
		assertEquals(OperationStatus.NOT_ENOUGH_COINS, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BUY_OK ha data null")
	void testHandleBuyRequestOkNullData() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		List<Card> cards = List.of(mock(Card.class));
		Pack pack = stubPackForBuy(validSet, 100, cards);
		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), eq(cards)))
				.thenReturn(new OperationResult<>(OperationStatus.BUY_OK, null));

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		verify(pack).generatePack();
		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());
		assertEquals(OperationStatus.BUY_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta BUY_REQUEST, genera il pacchetto ed aggiorna stato client")
	void testHandleBuyRequestSuccess() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		List<Card> drawnCards = List.of(mock(Card.class));
		Pack pack = stubPackForBuy(validSet, 100, drawnCards);

		Collection updatedCollection = new Collection(new HashMap<>(), 50);
		BuyResponse buyResponse = new BuyResponse(150, updatedCollection, drawnCards);
		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), eq(drawnCards)))
				.thenReturn(new OperationResult<>(OperationStatus.BUY_OK, buyResponse));

		shopController.handleBuyRequest(mockClientHandler, new Message(MessageType.BUY_REQUEST, mockRequest));

		verify(pack).generatePack();
		verify(mockUser).setCoins(150);
		verify(mockUser).setCollection(updatedCollection);

		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.BUY_OK, result.getStatus());
		assertSame(buyResponse, result.getData());
	}

}