package thearchis.server.controller;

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
import thearchis.common.game.card.Spell;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.request.collection.CraftDisenchantRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.CollectionRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollectionControllerTest {

	private static final String AUTH_USER = "AuthenticatedUser";
	private static final int VALID_CARD_ID = 101;

	@Mock
	private ClientHandler mockClientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private Server mockServer;
	@Mock
	private User mockUser;
	@Mock
	private CollectionRepository mockCollectionRepository;
	@Mock
	private MasterSet mockMasterSet;
	@InjectMocks
	private CollectionController collectionController;

	private MockedStatic<Server> mockedServer;
	private MockedStatic<MasterSet> mockedMasterSet;

	private Card validCard;

	@BeforeEach
	void setUp() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
		mockedMasterSet = mockStatic(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);

		validCard = new Spell(VALID_CARD_ID, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
	}

	@AfterEach
	void tearDown() {
		mockedServer.close();
		mockedMasterSet.close();
	}

	private void setupAuthenticatedUser() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn(AUTH_USER);
		when(mockServer.isUserAuthenticated(AUTH_USER)).thenReturn(true);
	}

	private void assertResponse(MessageType expectedType, OperationStatus expectedStatus, Object expectedData) {
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(expectedType, response.getType());

		OperationResult<?> result = assertInstanceOf(OperationResult.class, response.getData());
		assertEquals(expectedStatus, result.getStatus());
		if (expectedData != null) {
			assertEquals(expectedData, result.getData());
		}
	}

	// --- handleCollectionRequest ---

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per user null")
	void testHandleCollectionRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per utente non autenticato")
	void testHandleCollectionRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per payload null")
	void testHandleCollectionRequestNullPayload() {
		setupAuthenticatedUser();

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, null));

		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per payload di tipo errato")
	void testHandleCollectionRequestBadPayload() {
		setupAuthenticatedUser();

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new BackNavigationRequest()));

		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB restituisce DB_ERROR")
	void testHandleCollectionRequestDbError() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection(AUTH_USER))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.DB_ERROR, null);
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB restituisce BAD_REQUEST")
	void testHandleCollectionRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection(AUTH_USER))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.BAD_REQUEST, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se COLLECTION_OK ha data null")
	void testHandleCollectionRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection(AUTH_USER))
				.thenReturn(new OperationResult<>(OperationStatus.COLLECTION_OK, null));

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.COLLECTION_OK, null);
	}

	@Test
	@DisplayName("Accetta COLLECTION_REQUEST e aggiorna stato client")
	void testHandleCollectionRequestSuccess() {
		setupAuthenticatedUser();
		Collection fakeCollection = new Collection(0);
		when(mockCollectionRepository.getUserCollection(AUTH_USER))
				.thenReturn(new OperationResult<>(OperationStatus.COLLECTION_OK, fakeCollection));

		collectionController.handleCollectionRequest(mockClientHandler,
				new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest()));

		verify(mockUser).setCollection(fakeCollection);
		verify(mockGameState).setState(ClientState.IN_COLLECTION);
		assertResponse(MessageType.COLLECTION_RESPONSE, OperationStatus.COLLECTION_OK, fakeCollection);
	}

	// --- handleCraftRequest ---

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per user null")
	void testHandleCraftRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per utente non autenticato")
	void testHandleCraftRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per payload null")
	void testHandleCraftRequestNullPayload() {
		setupAuthenticatedUser();

		collectionController.handleCraftRequest(mockClientHandler, new Message(MessageType.CRAFT_REQUEST, null));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per payload di tipo errato")
	void testHandleCraftRequestBadPayload() {
		setupAuthenticatedUser();

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new BackNavigationRequest()));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per carta non trovata (card null)")
	void testHandleCraftRequestBadCard() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(1)).thenReturn(null);

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per carta vincolata")
	void testHandleCraftRequestConstrainedCard() {
		setupAuthenticatedUser();
		Card constrainedCard = new Spell(1, "constrainedCard", 1, CardRarity.COMMON, HeroName.AETHELGARD,
				CardSet.BASE_SET, "description", true);
		when(mockMasterSet.getCardById(1)).thenReturn(constrainedCard);

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce DB_ERROR")
	void testHandleCraftRequestDbError() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard(AUTH_USER, VALID_CARD_ID, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.DB_ERROR, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce BAD_REQUEST")
	void testHandleCraftRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard(AUTH_USER, VALID_CARD_ID, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.BAD_REQUEST, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce NOT_ENOUGH_DUST")
	void testHandleCraftRequestNotEnoughDust() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard(AUTH_USER, VALID_CARD_ID, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.NOT_ENOUGH_DUST, null));

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.NOT_ENOUGH_DUST, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se CRAFT_OK ha data null")
	void testHandleCraftRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard(AUTH_USER, VALID_CARD_ID, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.CRAFT_OK, null));

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.CRAFT_OK, null);
	}

	@Test
	@DisplayName("Accetta CRAFT_REQUEST")
	void testHandleCraftRequestSuccess() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);

		Collection updatedCollection = new Collection(0);
		updatedCollection.addCard(VALID_CARD_ID);
		when(mockCollectionRepository.craftCard(AUTH_USER, VALID_CARD_ID, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.CRAFT_OK, updatedCollection));

		collectionController.handleCraftRequest(mockClientHandler,
				new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser).setCollection(updatedCollection);
		assertResponse(MessageType.CRAFT_RESPONSE, OperationStatus.CRAFT_OK, updatedCollection);
	}

	// --- handleDisenchantRequest ---

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per user null")
	void testHandleDisenchantRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per utente non autenticato")
	void testHandleDisenchantRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per payload null")
	void testHandleDisenchantRequestNullPayload() {
		setupAuthenticatedUser();

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, null));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per payload di tipo errato")
	void testHandleDisenchantRequestBadPayload() {
		setupAuthenticatedUser();

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new BackNavigationRequest()));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per carta non trovata (card null)")
	void testHandleDisenchantRequestBadCard() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(1)).thenReturn(null);

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per carta vincolata")
	void testHandleDisenchantRequestConstrainedCard() {
		setupAuthenticatedUser();
		Card constrainedCard = new Spell(1, "constrainedCard", 1, CardRarity.COMMON, HeroName.AETHELGARD,
				CardSet.BASE_SET, "description", true);
		when(mockMasterSet.getCardById(1)).thenReturn(constrainedCard);

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1)));

		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
		verifyNoInteractions(mockCollectionRepository);
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce DB_ERROR")
	void testHandleDisenchantRequestDbError() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard(AUTH_USER, VALID_CARD_ID, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.DB_ERROR, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce BAD_REQUEST")
	void testHandleDisenchantRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard(AUTH_USER, VALID_CARD_ID, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.BAD_REQUEST, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce CARD_NOT_OWNED")
	void testHandleDisenchantRequestCardNotOwned() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard(AUTH_USER, VALID_CARD_ID, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.CARD_NOT_OWNED, null));

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.CARD_NOT_OWNED, null);
	}

	@Test
	@DisplayName("Non aggiorna collezione se DISENCHANT_OK ha data null")
	void testHandleDisenchantRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard(AUTH_USER, VALID_CARD_ID, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DISENCHANT_OK, null));

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser, never()).setCollection(any());
		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.DISENCHANT_OK, null);
	}

	@Test
	@DisplayName("Accetta DISENCHANT_REQUEST")
	void testHandleDisenchantRequestSuccess() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(VALID_CARD_ID)).thenReturn(validCard);

		Collection updatedCollection = new Collection(0);
		when(mockCollectionRepository.disenchantCard(AUTH_USER, VALID_CARD_ID, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DISENCHANT_OK, updatedCollection));

		collectionController.handleDisenchantRequest(mockClientHandler,
				new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(VALID_CARD_ID)));

		verify(mockUser).setCollection(updatedCollection);
		assertResponse(MessageType.DISENCHANT_RESPONSE, OperationStatus.DISENCHANT_OK, updatedCollection);
	}

}