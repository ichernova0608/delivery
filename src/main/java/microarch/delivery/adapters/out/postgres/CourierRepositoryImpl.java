package microarch.delivery.adapters.out.postgres;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CourierRepositoryImpl implements CourierRepository {
    private final CourierJpaRepository jpaRepository;

    public CourierRepositoryImpl(CourierJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void add(Courier courier) {
        jpaRepository.save(courier);
    }

    @Override
    public void update(Courier courier) {
        jpaRepository.save(courier);
    }

    @Override
    public Optional<Courier> findById(UUID courierId) {
        return jpaRepository.findById(courierId);
    }

    @Override
    public List<Courier> findAll() {
        return jpaRepository.findAll();
    }
}
