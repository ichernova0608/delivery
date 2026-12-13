package microarch.delivery.core.domain.model.kernel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
}
