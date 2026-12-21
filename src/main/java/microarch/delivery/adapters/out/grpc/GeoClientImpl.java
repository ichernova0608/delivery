package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.kernel.Address;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.GeoClient;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
public class GeoClientImpl implements GeoClient {
    private static final long REQUEST_TIMEOUT_SECONDS = 3;
    private final ManagedChannel channel;
    private final GeoGrpc.GeoBlockingStub stub;

    public GeoClientImpl(ApplicationProperties properties) {
        var geoService = properties.getGrpc().getGeoService();
        this.channel = ManagedChannelBuilder.forAddress(geoService.getHost(), geoService.getPort()).usePlaintext()
                .build();
        this.stub = GeoGrpc.newBlockingStub(channel);
    }

    @Override
    public Location getLocation(Address address) {
        Objects.requireNonNull(address, "address");

        var request = GeoProto.GetGeolocationRequest.newBuilder().setStreet(address.getStreet()).build();
        var response = stub.withDeadlineAfter(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS).getGeolocation(request);

        return Location.create(response.getLocation().getX(), response.getLocation().getY()).getValueOrThrow();
    }

    @PreDestroy
    public void shutdown() {
        if (!channel.isShutdown())
            channel.shutdown();
    }
}
