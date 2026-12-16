package microarch.delivery.core.domain.model.kernel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VolumeTest {

    @Test
    void derivedFromValueObject() {
        assertThat(Volume.class.getSuperclass().getSimpleName()).isEqualTo("ValueObject");
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 5, 10 })
    void shouldCreateVolumeWhenValueIsPositive(int value) {
        var result = Volume.create(value);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().getValue()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    void shouldReturnErrorWhenValueIsNotPositive(int value) {
        var result = Volume.create(value);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isNotNull();
    }

    @Test
    void shouldBeEqualWhenValuesMatch() {
        var first = Volume.mustCreate(5);
        var second = Volume.mustCreate(5);

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValuesDiffer() {
        var first = Volume.mustCreate(5);
        var second = Volume.mustCreate(6);

        assertThat(first).isNotEqualTo(second);
    }

    @ParameterizedTest
    @CsvSource({ "15, 5, true", "15, 6, false" })
    void shouldCheckWhetherVolumesFitCapacity(int first, int second, boolean expected) {
        var capacity = Volume.mustCreate(20);

        var result = capacity.canFit(List.of(Volume.mustCreate(first), Volume.mustCreate(second)));

        assertThat(result).isEqualTo(expected);
    }
}
