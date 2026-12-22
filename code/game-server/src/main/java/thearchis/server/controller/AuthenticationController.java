package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.AuthenticationRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.User;
import thearchis.server.db.AuthenticationRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class AuthenticationController {

	private static final Logger logger = LogManager
			.getLogger("[" + AuthenticationController.class.getSimpleName() + "]");

	private AuthenticationRepository authenticationRepository;

	public AuthenticationController(AuthenticationRepository authenticationRepository) {
		this.authenticationRepository = authenticationRepository;
	}

	public void handleRegister(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleRegister : Ricevuta " + msg.getType() + ".", clientId);

		if (!(msg.getData() instanceof AuthenticationRequest)) {
			logger.warn("Client #{} : handleRegister : " + msg.getType() + " rifiutata (payload non di tipo "
					+ AuthenticationRequest.class.getSimpleName() + ").", clientId);
			OperationResult<Void> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.REGISTER_RESPONSE, result));
			return;
		}

		AuthenticationRequest userData = (AuthenticationRequest) msg.getData();
		String nickname = userData.getNickname();
		String password = userData.getPassword();

		if (nickname == null || nickname.isBlank() || password == null || password.isBlank()) {
			logger.warn("Client #{} : handleRegister : " + msg.getType() + " rifiutata (credenziali null o vuote).",
					clientId);
			OperationResult<Void> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.REGISTER_RESPONSE, result));
			return;
		}

		OperationResult<Void> result = authenticationRepository.registerUser(nickname, password);
		clientHandler.sendMessage(new Message(MessageType.REGISTER_RESPONSE, result));

		OperationStatus status = result.getStatus();
		logger.info("Client #{} : handleRegister : Esito " + msg.getType() + " inviato (status {}).", clientId, status);
	}

	public void handleLogin(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleLogin : Ricevuta " + msg.getType() + ".", clientId);

		if (!(msg.getData() instanceof AuthenticationRequest)) {
			logger.warn("Client #{} : handleLogin : " + msg.getType() + " rifiutata (payload non di tipo "
					+ AuthenticationRequest.class.getSimpleName() + ").", clientId);
			OperationResult<User> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.LOGIN_RESPONSE, result));
			return;
		}

		AuthenticationRequest userData = (AuthenticationRequest) msg.getData();
		String nickname = userData.getNickname();
		String password = userData.getPassword();

		if (nickname == null || nickname.isBlank() || password == null || password.isBlank()) {
			logger.warn("Client #{} : handleLogin : " + msg.getType() + " rifiutata (credenziali null o vuote).",
					clientId);
			OperationResult<User> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.LOGIN_RESPONSE, result));
			return;
		}

		Server server = Server.getInstance();
		if (server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleLogin : Utente {} già autenticato.", clientId, nickname);
			OperationResult<User> result = new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null);
			clientHandler.sendMessage(new Message(MessageType.LOGIN_RESPONSE, result));
			return;
		}

		OperationResult<User> result = authenticationRepository.loginUser(nickname, password);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.LOGIN_OK) {
			User user = result.getData();
			clientHandler.getGameState().setUser(user);
			clientHandler.getGameState().setState(ClientState.MAIN_MENU);
			server.registerLoggedUser(nickname, clientId);
		}

		clientHandler.sendMessage(new Message(MessageType.LOGIN_RESPONSE, result));
		logger.info("Client #{} : handleLogin : Esito " + msg.getType() + " inviato (status {}).", clientId, status);
	}
	
}
