package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;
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
	@Mock
	private MasterSet mockMasterSet;
	@InjectMocks
	private ShopController shopController;

	private MockedStatic<Server> mockedServer;
	private MockedStatic<ShopCatalog> mockedShopCatalog;
	private MockedStatic<MasterSet> mockedMasterSet;

	@BeforeEach
	void initStaticMocks() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);

		mockedShopCatalog = mockStatic(ShopCatalog.class);
		mockedShopCatalog.when(ShopCatalog::getInstance).thenReturn(mockShopCatalog);

		mockedMasterSet = mockStatic(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);
	}

	@AfterEach
	void closeStaticMocks() {
		mockedMasterSet.close();
		mockedShopCatalog.close();
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	private Card mockCard(int id, CardRarity rarity, boolean constrained) {
		Card card = mock(Card.class);
		lenient().when(card.getId()).thenReturn(id);
		lenient().when(card.getRarity()).thenReturn(rarity);
		lenient().when(card.isConstrained()).thenReturn(constrained);
		return card;
	}

	private Pack mockPack(CardSet set, int cost, int cardsPerPack) {
		Pack pack = mock(Pack.class);
		lenient().when(pack.getSet()).thenReturn(set);
		lenient().when(pack.getCost()).thenReturn(cost);
		lenient().when(pack.getCardsPerPack()).thenReturn(cardsPerPack);
		return pack;
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per user null")
	void testHandleShopRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per utente non autenticato")
	void testHandleShopRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per payload null")
	void testHandleShopRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.SHOP_REQUEST, null);

		shopController.handleShopRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per payload di tipo errato")
	void testHandleShopRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.SHOP_REQUEST, new BackNavigationRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleShopRequestDbError() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleShopRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Non aggiorna stato client se SHOP_OK ha data null")
	void testHandleShopRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.SHOP_OK, null));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockGameState, never()).setState(ClientState.IN_SHOP);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Accetta SHOP_REQUEST e aggiorna stato client")
	void testHandleShopRequestSuccess() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.SHOP_OK, 250));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockUser).setCoins(250);
		verify(mockGameState).setState(ClientState.IN_SHOP);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.SHOP_OK, result.getStatus());
		assertEquals(250, result.getData());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per user null")
	void testHandleBuyRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET));

		shopController.handleBuyRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());
		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per utente non autenticato")
	void testHandleBuyRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.BUY_REQUEST, new BuyRequest(CardSet.CLASSIC_SET));

		shopController.handleBuyRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());
		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST per payload null o di tipo errato")
	void testHandleBuyRequestBadPayload() {
		setupAuthenticatedUser();

		for (Object payload : List.of(new BackNavigationRequest())) {
			Message message = new Message(MessageType.BUY_REQUEST, payload);
			shopController.handleBuyRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.BUY_RESPONSE, response.getType());
			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		}

		Message nullMessage = new Message(MessageType.BUY_REQUEST, null);
		shopController.handleBuyRequest(mockClientHandler, nullMessage);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler, org.mockito.Mockito.times(2)).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());
		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BUY_REQUEST se il set richiesto è null")
	void testHandleBuyRequestNullSet() {
		setupAuthenticatedUser();
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(null);

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());
		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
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

			Message message = new Message(MessageType.BUY_REQUEST, mockRequest);
			shopController.handleBuyRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.BUY_RESPONSE, response.getType());
			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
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

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());
		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("generatePack : Lancia IllegalStateException se non ci sono carte sbustabili nel set")
	void testHandleBuyRequestEmptyCardPoolThrows() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card constrainedCard = mockCard(1, CardRarity.COMMON, true);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(constrainedCard));

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		assertThrows(IllegalStateException.class, () -> shopController.handleBuyRequest(mockClientHandler, message));
		verify(mockShopRepository, never()).buyPack(any(), anyInt(), anyList());
	}

	@Test
	@DisplayName("Applica fallback su COMMON se nel set mancano carte RARE e superiori")
	void testHandleBuyRequestFallbackToCommonPool() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card common = mockCard(1, CardRarity.COMMON, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(common));

		Collection updatedCollection = new Collection(new HashMap<>(), 50);

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<Card>> cardsCaptor = ArgumentCaptor.forClass(List.class);

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), cardsCaptor.capture())).thenAnswer(inv -> {
			List<Card> generated = inv.getArgument(2);
			BuyResponse buyResponse = new BuyResponse(150, updatedCollection, generated);
			return new OperationResult<>(OperationStatus.BUY_OK, buyResponse);
		});

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		List<Card> drawnCards = cardsCaptor.getValue();
		assertEquals(5, drawnCards.size());
		assertTrue(drawnCards.stream().allMatch(c -> c.getId() == 1));
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleBuyRequestDbError() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card common = mockCard(1, CardRarity.COMMON, false);
		Card rare = mockCard(2, CardRarity.RARE, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(common, rare));

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), anyList()))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		assertEquals(MessageType.BUY_RESPONSE, captor.getValue().getType());
		assertEquals(OperationStatus.DB_ERROR, ((OperationResult<?>) captor.getValue().getData()).getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleBuyRequestBadRequest() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card common = mockCard(1, CardRarity.COMMON, false);
		Card rare = mockCard(2, CardRarity.RARE, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(common, rare));

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), anyList()))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		assertEquals(MessageType.BUY_RESPONSE, captor.getValue().getType());
		assertEquals(OperationStatus.BAD_REQUEST, ((OperationResult<?>) captor.getValue().getData()).getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se NOT_ENOUGH_COINS")
	void testHandleBuyRequestNotEnoughCoins() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card common = mockCard(1, CardRarity.COMMON, false);
		Card rare = mockCard(2, CardRarity.RARE, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(common, rare));

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), anyList()))
				.thenReturn(new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null));

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		assertEquals(MessageType.BUY_RESPONSE, captor.getValue().getType());
		assertEquals(OperationStatus.NOT_ENOUGH_COINS, ((OperationResult<?>) captor.getValue().getData()).getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BUY_OK ha data null")
	void testHandleBuyRequestOkNullData() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card common = mockCard(1, CardRarity.COMMON, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(common));

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), anyList()))
				.thenReturn(new OperationResult<>(OperationStatus.BUY_OK, null));

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		verify(mockUser, never()).setCoins(anyInt());
		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		assertEquals(MessageType.BUY_RESPONSE, captor.getValue().getType());
		assertEquals(OperationStatus.BUY_OK, ((OperationResult<?>) captor.getValue().getData()).getStatus());
	}

	@Test
	@DisplayName("Accetta BUY_REQUEST, genera il pacchetto corretto ed aggiorna stato client")
	void testHandleBuyRequestSuccessAndPityGuarantee() {
		setupAuthenticatedUser();
		CardSet validSet = mock(CardSet.class);
		BuyRequest mockRequest = mock(BuyRequest.class);
		when(mockRequest.getSet()).thenReturn(validSet);
		when(validSet.validSetToBuy()).thenReturn(true);

		Pack pack = mockPack(validSet, 100, 5);
		when(mockShopCatalog.getPackBySet(validSet)).thenReturn(pack);

		Card constrainedRare = mockCard(99, CardRarity.RARE, true);
		Card common = mockCard(1, CardRarity.COMMON, false);
		Card rare = mockCard(2, CardRarity.RARE, false);
		Card epic = mockCard(3, CardRarity.EPIC, false);
		Card legendary = mockCard(4, CardRarity.LEGENDARY, false);
		when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(constrainedRare, common, rare, epic, legendary));

		Collection updatedCollection = new Collection(new HashMap<>(), 50);

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<Card>> cardsCaptor = ArgumentCaptor.forClass(List.class);

		when(mockShopRepository.buyPack(eq("AuthenticatedUser"), eq(100), cardsCaptor.capture())).thenAnswer(inv -> {
			List<Card> generated = inv.getArgument(2);
			BuyResponse buyResponse = new BuyResponse(150, updatedCollection, generated);
			return new OperationResult<>(OperationStatus.BUY_OK, buyResponse);
		});

		Message message = new Message(MessageType.BUY_REQUEST, mockRequest);

		shopController.handleBuyRequest(mockClientHandler, message);

		List<Card> drawnCards = cardsCaptor.getValue();
		assertNotNull(drawnCards);
		assertEquals(5, drawnCards.size());
		assertFalse(drawnCards.contains(constrainedRare), "Le carte constrained non devono essere sbustate");
		assertTrue(drawnCards.stream().anyMatch(c -> c.getRarity() != CardRarity.COMMON),
				"Ogni pacchetto deve contenere almeno una carta RARE o superiore");

		verify(mockUser).setCoins(150);
		verify(mockUser).setCollection(updatedCollection);

		ArgumentCaptor<Message> msgCaptor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(msgCaptor.capture());

		Message response = msgCaptor.getValue();
		assertEquals(MessageType.BUY_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BUY_OK, result.getStatus());
		BuyResponse payload = (BuyResponse) result.getData();
		assertEquals(150, payload.getCoins());
		assertSame(updatedCollection, payload.getCollection());
		assertEquals(5, payload.getCards().size());
	}

}