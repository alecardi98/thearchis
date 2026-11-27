package thearchis.common.game.card;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardRarityTest {

	@Test
	@DisplayName("Verifica i costi di craft, valori di disenchant e probabilità di drop per ogni rarità")
	void testRarityValues() {
		assertEquals(40, CardRarity.COMMON.getCraftCost());
		assertEquals(5, CardRarity.COMMON.getDisenchantValue());
		assertEquals(75.0, CardRarity.COMMON.getStandardDropChance(), 1e-6);
		assertEquals(0.0, CardRarity.COMMON.getGuaranteedDropChance(), 1e-6);

		assertEquals(100, CardRarity.RARE.getCraftCost());
		assertEquals(20, CardRarity.RARE.getDisenchantValue());
		assertEquals(20.0, CardRarity.RARE.getStandardDropChance(), 1e-6);
		assertEquals(80.0, CardRarity.RARE.getGuaranteedDropChance(), 1e-6);

		assertEquals(400, CardRarity.EPIC.getCraftCost());
		assertEquals(100, CardRarity.EPIC.getDisenchantValue());
		assertEquals(4.0, CardRarity.EPIC.getStandardDropChance(), 1e-6);
		assertEquals(16.0, CardRarity.EPIC.getGuaranteedDropChance(), 1e-6);

		assertEquals(1600, CardRarity.LEGENDARY.getCraftCost());
		assertEquals(400, CardRarity.LEGENDARY.getDisenchantValue());
		assertEquals(1.0, CardRarity.LEGENDARY.getStandardDropChance(), 1e-6);
		assertEquals(4.0, CardRarity.LEGENDARY.getGuaranteedDropChance(), 1e-6);

		double standardSum = Arrays.stream(CardRarity.values()).mapToDouble(CardRarity::getStandardDropChance).sum();
		double guaranteedSum = Arrays.stream(CardRarity.values()).mapToDouble(CardRarity::getGuaranteedDropChance)
				.sum();

		assertEquals(100.0, standardSum, 1e-6);
		assertEquals(100.0, guaranteedSum, 1e-6);
	}

}