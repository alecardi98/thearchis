package thearchis.server.db;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentMapperTest {

	private DocumentMapper documentMapper;

	@BeforeEach
	void setUp() {
		documentMapper = new DocumentMapper();
	}

	@Test
	@DisplayName("parseUserFromDocument: restituisce null se il documento utente è corrotto")
	void testParseUserCorruptedDocument() {
		Document missingNicknameDoc = new Document().append("password", "Pass123")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		Document blankNicknameDoc = new Document().append("nickname", "   ").append("password", "Pass123")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		Document missingCollectionDoc = new Document().append("nickname", "userOne").append("password", "Pass123")
				.append("decks", new ArrayList<>());

		Document missingCardsDoc = new Document().append("nickname", "userOne").append("password", "Pass123")
				.append("collection", new Document().append("dust", 10)).append("decks", new ArrayList<>());

		Document missingDecksDoc = new Document().append("nickname", "userOne").append("password", "Pass123")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()));

		Document wrongTypeDoc = new Document().append("nickname", "userOne").append("password", "Pass123")
				.append("coins", "nonUnNumero")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		assertNull(documentMapper.parseUserFromDocument(missingNicknameDoc));
		assertNull(documentMapper.parseUserFromDocument(blankNicknameDoc));
		assertNull(documentMapper.parseUserFromDocument(missingCollectionDoc));
		assertNull(documentMapper.parseUserFromDocument(missingCardsDoc));
		assertNull(documentMapper.parseUserFromDocument(missingDecksDoc));
		assertNull(documentMapper.parseUserFromDocument(wrongTypeDoc));
	}

	@Test
	@DisplayName("parseUserFromDocument: eseguito con successo con parsing del user")
	void testParseUserSuccess() {
		Document fakeCollection = new Document().append("dust", 50).append("cards", new Document().append("101", 2));
		Document fakeDeckCards = new Document().append("101", 2);
		Document fakeDeck = new Document().append("hero", HeroName.values()[0].name()).append("cards", fakeDeckCards);

		Document fakeUserDoc = new Document().append("nickname", "Existinguser").append("password", "CorrectPass")
				.append("coins", 150).append("wins", 5).append("losses", 2).append("collection", fakeCollection)
				.append("decks", List.of(fakeDeck));

		User user = documentMapper.parseUserFromDocument(fakeUserDoc);

		assertNotNull(user);
		assertEquals("Existinguser", user.getNickname());
		assertEquals(150, user.getCoins());
		assertEquals(5, user.getWins());
		assertEquals(2, user.getLosses());
		assertEquals(50, user.getCollection().getDust());
		assertEquals(2, user.getCollection().getCardQuantity(101));
		assertEquals(HeroName.values().length - 1, user.getDeckList().getDecks().size());
	}

	@Test
	@DisplayName("parseCollectionFromDocument: restituisce null se il campo cards manca o ha tipo errato")
	void testParseCollectionCorruptedDocument() {
		Document missingCardsDoc = new Document().append("dust", 50);
		Document wrongTypeCardsDoc = new Document().append("dust", 50).append("cards", "invalid");
		Document wrongTypeDustDoc = new Document().append("dust", "nonUnNumero").append("cards", new Document());

		assertNull(documentMapper.parseCollectionFromDocument(missingCardsDoc));
		assertNull(documentMapper.parseCollectionFromDocument(wrongTypeCardsDoc));
		assertNull(documentMapper.parseCollectionFromDocument(wrongTypeDustDoc));
	}

	@Test
	@DisplayName("parseCollectionFromDocument: recupera con successo la collezione")
	void testParseCollectionSuccess() {
		Document fakeCardsDoc = new Document().append("101", 2).append("102", 1);
		Document fakeCollectionDoc = new Document().append("dust", 75).append("cards", fakeCardsDoc);

		Collection collection = documentMapper.parseCollectionFromDocument(fakeCollectionDoc);

		assertNotNull(collection);
		assertEquals(75, collection.getDust());
		assertEquals(2, collection.getCardQuantity(101));
		assertEquals(1, collection.getCardQuantity(102));
	}

	@Test
	@DisplayName("parseDecksFromDocumentList: restituisce lista vuota per input null o vuoto")
	void testParseDecksNullOrEmpty() {
		assertTrue(documentMapper.parseDecksFromDocumentList(null).isEmpty());
		assertTrue(documentMapper.parseDecksFromDocumentList(List.of()).isEmpty());
	}

	@Test
	@DisplayName("parseDecksFromDocumentList: ignora documenti null o con hero non valido e parsa i mazzi validi")
	void testParseDecksSkipsInvalidEntriesAndParsesValid() {
		HeroName validHero = HeroName.values()[0];

		Document nullHeroDoc = new Document().append("cards", new Document("101", 1));
		Document blankHeroDoc = new Document().append("hero", "   ").append("cards", new Document("101", 1));
		Document invalidHeroDoc = new Document().append("hero", "HERO_INESISTENTE").append("cards",
				new Document("101", 1));
		Document missingCardsDoc = new Document().append("hero", validHero.name()).append("battleDeck", true);
		Document mixedCardsDoc = new Document().append("hero", validHero.name()).append("battleDeck", false)
				.append("cards", new Document().append("101", 2).append("102", 0).append("103", -1).append("abc", 1)
						.append("104", "nonUnNumero"));

		List<Document> docs = new ArrayList<>();
		docs.add(null);
		docs.add(nullHeroDoc);
		docs.add(blankHeroDoc);
		docs.add(invalidHeroDoc);
		docs.add(missingCardsDoc);
		docs.add(mixedCardsDoc);

		List<Deck> parsed = documentMapper.parseDecksFromDocumentList(docs);

		assertEquals(2, parsed.size());
		assertEquals(validHero, parsed.get(0).getHero());
		assertEquals(validHero, parsed.get(1).getHero());
	}

	@Test
	@DisplayName("toDocumentFromCollection: restituisce null per collection null e serializza dust e cards")
	void testToDocumentFromCollection() {
		assertNull(documentMapper.toDocumentFromCollection(null));

		Collection collection = new Collection(new HashMap<>(), 120);
		collection.addCard(101);
		collection.addCard(101);
		collection.addCard(205);

		Document doc = documentMapper.toDocumentFromCollection(collection);

		assertNotNull(doc);
		assertEquals(120, doc.getInteger("dust"));
		Document cardsDoc = doc.get("cards", Document.class);
		assertNotNull(cardsDoc);
		assertEquals(2, cardsDoc.getInteger("101"));
		assertEquals(1, cardsDoc.getInteger("205"));
	}

	@Test
	@DisplayName("toDocumentFromDeck: restituisce null per deck null e serializza hero, battleDeck e cards")
	void testToDocumentFromDeck() {
		assertNull(documentMapper.toDocumentFromDeck(null));

		Deck deck = new Deck(HeroName.BRAKKAR, new HashMap<>());
		deck.setBattleDeck(true);
		deck.addCard(101);

		Document doc = documentMapper.toDocumentFromDeck(deck);

		assertNotNull(doc);
		assertEquals(HeroName.BRAKKAR.name(), doc.getString("hero"));
		assertEquals(Boolean.TRUE, doc.getBoolean("battleDeck"));
		Document cardsDoc = doc.get("cards", Document.class);
		assertNotNull(cardsDoc);
		assertEquals(1, cardsDoc.getInteger("101"));
	}

}