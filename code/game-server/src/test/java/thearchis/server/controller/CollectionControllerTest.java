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

import java.util.HashMap;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
class CollectionControllerTest {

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

	@BeforeEach
	void initStaticMock() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
		mockedMasterSet = mockStatic(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);
	}

	@AfterEach
	void closeStaticMock() {
		mockedServer.close();
		mockedMasterSet.close();
	}

	private void setupAuthenticatedUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per user null")
	void testHandleCollectionRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());

		collectionController.handleCollectionRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per utente non autenticato")
	void testHandleCollectionRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());

		collectionController.handleCollectionRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per payload null")
	void testHandleCollectionRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.COLLECTION_REQUEST, null);

		collectionController.handleCollectionRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta COLLECTION_REQUEST per payload di tipo errato")
	void testHandleCollectionRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.COLLECTION_REQUEST, new BackNavigationRequest());

		collectionController.handleCollectionRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB restituisce DB_ERROR")
	void testHandleCollectionRequestDbError() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());
		collectionController.handleCollectionRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB restituisce BAD_REQUEST")
	void testHandleCollectionRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());
		collectionController.handleCollectionRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Non aggiorna collezione se COLLECTION_OK ha data null")
	void testHandleCollectionRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockCollectionRepository.getUserCollection("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.COLLECTION_OK, null));

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());
		collectionController.handleCollectionRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());
		verify(mockGameState, never()).setState(ClientState.IN_COLLECTION);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Accetta COLLECTION_REQUEST e aggiorna stato client")
	void testHandleCollectionRequestSuccess() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		Collection fakeCollection = new Collection(cards, 0);
		when(mockCollectionRepository.getUserCollection("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.COLLECTION_OK, fakeCollection));

		Message message = new Message(MessageType.COLLECTION_REQUEST, new CollectionRequest());

		collectionController.handleCollectionRequest(mockClientHandler, message);

		verify(mockUser).setCollection(fakeCollection);
		verify(mockGameState).setState(ClientState.IN_COLLECTION);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.COLLECTION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.COLLECTION_OK, result.getStatus());
		assertEquals(fakeCollection, result.getData());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per user null")
	void testHandleCraftRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per utente non autenticato")
	void testHandleCraftRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per payload null")
	void testHandleCraftRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.CRAFT_REQUEST, null);

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per payload di tipo errato")
	void testHandleCraftRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.CRAFT_REQUEST, new BackNavigationRequest());

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per carta non trovata (card null)")
	void testHandleCraftRequestBadCard() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(1)).thenReturn(null);

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta CRAFT_REQUEST per carta vincolata")
	void testHandleCraftRequestConstrainedCard() {
		setupAuthenticatedUser();
		Card constrainedCard = new Spell(1, "constrainedCard", 1, CardRarity.COMMON, HeroName.AETHELGARD,
				CardSet.BASE_SET, "description", true);
		when(mockMasterSet.getCardById(1)).thenReturn(constrainedCard);

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleCraftRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce DB_ERROR")
	void testHandleCraftRequestDbError() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard("AuthenticatedUser", 101, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleCraftRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce BAD_REQUEST")
	void testHandleCraftRequestBadRequest() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard("AuthenticatedUser", 101, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleCraftRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se craftCard restituisce NOT_ENOUGH_DUST")
	void testHandleCraftRequestNotEnoughDust() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard("AuthenticatedUser", 101, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.NOT_ENOUGH_DUST, null));

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleCraftRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.NOT_ENOUGH_DUST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se CRAFT_OK ha data null")
	void testHandleCraftRequestOkNullData() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.craftCard("AuthenticatedUser", 101, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.CRAFT_OK, null));

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleCraftRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.CRAFT_OK, result.getStatus());
	}

	@Test
	@DisplayName("Accetta CRAFT_REQUEST")
	void testHandleCraftRequestSuccess() {
		setupAuthenticatedUser();

		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);

		Map<Integer, Integer> cards = new HashMap<>();
		Collection updatedCollection = new Collection(cards, 200);
		updatedCollection.addCard(101);
		when(mockCollectionRepository.craftCard("AuthenticatedUser", 101, validCard.getCraftCost()))
				.thenReturn(new OperationResult<>(OperationStatus.CRAFT_OK, updatedCollection));

		Message message = new Message(MessageType.CRAFT_REQUEST, new CraftDisenchantRequest(101));

		collectionController.handleCraftRequest(mockClientHandler, message);

		verify(mockUser).setCollection(updatedCollection);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.CRAFT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.CRAFT_OK, result.getStatus());
		assertEquals(updatedCollection, result.getData());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per user null")
	void testHandleDisenchantRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per utente non autenticato")
	void testHandleDisenchantRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per payload null")
	void testHandleDisenchantRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.DISENCHANT_REQUEST, null);

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per payload di tipo errato")
	void testHandleDisenchantRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new BackNavigationRequest());

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per carta non trovata (card null)")
	void testHandleDisenchantRequestBadCard() {
		setupAuthenticatedUser();
		when(mockMasterSet.getCardById(1)).thenReturn(null);

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta DISENCHANT_REQUEST per carta vincolata")
	void testHandleDisenchantRequestConstrainedCard() {
		setupAuthenticatedUser();
		Card constrainedCard = new Spell(1, "constrainedCard", 1, CardRarity.COMMON, HeroName.AETHELGARD,
				CardSet.BASE_SET, "description", true);
		when(mockMasterSet.getCardById(1)).thenReturn(constrainedCard);

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(1));

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce DB_ERROR")
	void testHandleDisenchantRequestDbError() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard("AuthenticatedUser", 101, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleDisenchantRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce BAD_REQUEST")
	void testHandleDisenchantRequestBadRequest() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard("AuthenticatedUser", 101, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleDisenchantRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se disenchantCard restituisce CARD_NOT_OWNED")
	void testHandleDisenchantRequestCardNotOwned() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard("AuthenticatedUser", 101, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.CARD_NOT_OWNED, null));

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleDisenchantRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.CARD_NOT_OWNED, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna collezione se DISENCHANT_OK ha data null")
	void testHandleDisenchantRequestOkNullData() {
		setupAuthenticatedUser();
		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);
		when(mockCollectionRepository.disenchantCard("AuthenticatedUser", 101, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DISENCHANT_OK, null));

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));
		collectionController.handleDisenchantRequest(mockClientHandler, message);

		verify(mockUser, never()).setCollection(any());

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DISENCHANT_OK, result.getStatus());
	}

	@Test
	@DisplayName("Accetta DISENCHANT_REQUEST")
	void testHandleDisenchantRequestSuccess() {
		setupAuthenticatedUser();

		Card validCard = new Spell(101, "Fireball", 3, CardRarity.RARE, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Deal damage", false);
		when(mockMasterSet.getCardById(101)).thenReturn(validCard);

		Map<Integer, Integer> cards = new HashMap<>();
		Collection updatedCollection = new Collection(cards, 300);
		when(mockCollectionRepository.disenchantCard("AuthenticatedUser", 101, validCard.getDisenchantValue()))
				.thenReturn(new OperationResult<>(OperationStatus.DISENCHANT_OK, updatedCollection));

		Message message = new Message(MessageType.DISENCHANT_REQUEST, new CraftDisenchantRequest(101));

		collectionController.handleDisenchantRequest(mockClientHandler, message);

		verify(mockUser).setCollection(updatedCollection);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DISENCHANT_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DISENCHANT_OK, result.getStatus());
		assertEquals(updatedCollection, result.getData());
	}

}