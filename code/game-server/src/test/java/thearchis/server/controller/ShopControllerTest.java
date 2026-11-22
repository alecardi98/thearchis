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

import thearchis.common.game.state.ClientState;
import thearchis.common.game.user.Player;
import thearchis.common.message.BackNavigationRequest;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.OperationResult;
import thearchis.common.message.OperationStatus;
import thearchis.common.message.ShopRequest;
import thearchis.server.db.ShopRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShopControllerTest {

	@Mock
	private ClientHandler mockClientHandler;
	@Mock
	private Server mockServer;
	@Mock
	private Player mockPlayer;
	@Mock
	private ShopRepository mockShopRepository;
	@InjectMocks
	private ShopController shopController;

	private MockedStatic<Server> mockedServer;

	@BeforeEach
	void initStaticMock() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
	}

	@AfterEach
	void closeStaticMock() {
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockClientHandler.getPlayer()).thenReturn(mockPlayer);
		when(mockPlayer.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	@Test
	@DisplayName("Rifiuta SHOP_REQUEST per player null")
	void testHandleShopRequestNullPlayer() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockClientHandler.getPlayer()).thenReturn(null);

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
		when(mockClientHandler.getPlayer()).thenReturn(mockPlayer);
		when(mockPlayer.getNickname()).thenReturn("NotAuthenticatedUser");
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

		Message message = new Message(MessageType.SHOP_REQUEST, new BackNavigationRequest(ClientState.MAIN_MENU));

		shopController.handleShopRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client a IN_SHOP ne coins se DB_ERROR")
	void testHandleShopRequestDbError() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockPlayer, never()).setCoins(anyInt());
		verify(mockClientHandler, never()).setClientState(ClientState.IN_SHOP);
		verify(mockClientHandler).sendMessage(any(Message.class));
	}

	@Test
	@DisplayName("Accetta SHOP_REQUEST, aggiorna coins del Player e stato client a IN_SHOP")
	void testHandleShopRequestSuccess() {
		setupAuthenticatedUser();
		when(mockShopRepository.getShopData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.SHOP_OK, 250));

		Message message = new Message(MessageType.SHOP_REQUEST, new ShopRequest());

		shopController.handleShopRequest(mockClientHandler, message);

		verify(mockPlayer).setCoins(250);
		verify(mockClientHandler).setClientState(ClientState.IN_SHOP);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.SHOP_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.SHOP_OK, result.getStatus());
		assertEquals(250, result.getData());
	}

}