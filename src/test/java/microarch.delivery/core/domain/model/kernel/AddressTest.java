package microarch.delivery.core.domain.model.kernel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.assertj.core.api.Assertions.assertThat;

class AddressTest {

    @Test
    void shouldCreateAddress() {
        var result = Address.create("Russia", "Moscow", "Tverskaya", "1", "10");

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().getCountry()).isEqualTo("Russia");
        assertThat(result.getValue().getCity()).isEqualTo("Moscow");
        assertThat(result.getValue().getStreet()).isEqualTo("Tverskaya");
        assertThat(result.getValue().getHouse()).isEqualTo("1");
        assertThat(result.getValue().getApartment()).isEqualTo("10");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldRejectMissingCountry(String country) {
        var result = Address.create(country, "Moscow", "Tverskaya", "1", "10");

        assertThat(result.isFailure()).isTrue();
    }

    @Test
    void shouldBeEqualByComponents() {
        var first = Address.create("Russia", "Moscow", "Tverskaya", "1", "10").getValueOrThrow();
        var second = Address.create("Russia", "Moscow", "Tverskaya", "1", "10").getValueOrThrow();

        assertThat(first).isEqualTo(second);
    }
}
