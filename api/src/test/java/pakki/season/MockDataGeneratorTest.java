package pakki.season;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MockDataGeneratorTest {

    @Test
    void sameSeedGivesTheSameSeason() {
        assertThat(MockDataGenerator.generate(10, Level.FEW)).isEqualTo(MockDataGenerator.generate(10, Level.FEW));
    }

    @Test
    void differentSeedGivesDifferentLots() {
        assertThat(MockDataGenerator.generate(10, Level.FEW).lots())
                .isNotEqualTo(MockDataGenerator.generate(11, Level.FEW).lots());
    }

    @Test
    void levelsDifferOnlyInMachines() {
        MockData few = MockDataGenerator.generate(10, Level.FEW);
        MockData tight = MockDataGenerator.generate(10, Level.TIGHT);
        MockData enough = MockDataGenerator.generate(10, Level.ENOUGH);

        assertThat(few.lots()).isEqualTo(tight.lots()).isEqualTo(enough.lots());
        assertThat(few.buyers()).isEqualTo(tight.buyers()).isEqualTo(enough.buyers());
        assertThat(few.balers()).hasSize(2);
        assertThat(few.trucks()).isEqualTo(4);
        assertThat(tight.balers()).hasSize(3);
        assertThat(tight.trucks()).isEqualTo(5);
        assertThat(enough.balers()).hasSize(4);
        assertThat(enough.trucks()).isEqualTo(7);
    }

    @Test
    void everyLotStaysInsideTheRules() {
        for (long seed = 1; seed <= 10; seed++) {
            MockData data = MockDataGenerator.generate(seed, Level.FEW);

            assertThat(data.villages()).hasSize(6).allSatisfy(village -> {
                assertThat(village.x()).isBetween(5.0, 40.0);
                assertThat(village.y()).isBetween(5.0, 40.0);
            });
            assertThat(data.lots()).hasSize(44).allSatisfy(lot -> {
                assertThat(lot.x()).isBetween(0.0, 45.0);
                assertThat(lot.y()).isBetween(0.0, 45.0);
                assertThat(lot.tonnes()).isBetween(18, 45);
                assertThat(lot.readyDay()).isBetween(0, 9);
                assertThat(lot.sowByDay()).isBetween(lot.readyDay() + 4, Math.min(lot.readyDay() + 8, 15));
            });
            assertThat(data.lots()).extracting(Lot::callRank)
                    .containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 44).boxed().toList());
        }
    }
}
