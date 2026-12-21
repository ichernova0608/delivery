package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.kernel.Address;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoClientImplTest {
    @Test
    void shouldExpireWhenGeoReceivesTheRequestButDoesNotRespond() throws Exception {
        var received = new AtomicBoolean();
        var server = ServerBuilder.forPort(0).addService(new GeoGrpc.GeoImplBase() {
            @Override
            public void getGeolocation(GeoProto.GetGeolocationRequest request,
                    StreamObserver<GeoProto.GetGeolocationReply> responseObserver) {
                received.set(true);
                // Leave the RPC open to simulate an unresponsive Geo service.
            }
        }).build().start();
        var properties = new ApplicationProperties();
        properties.getGrpc().getGeoService().setHost("localhost");
        properties.getGrpc().getGeoService().setPort(server.getPort());
        var client = new GeoClientImpl(properties);
        try {
            var address = Address.create("Россия", "Москва", "Айтишная", "1", "2").getValueOrThrow();
            var error = assertTimeoutPreemptively(Duration.ofSeconds(10),
                    () -> assertThrows(StatusRuntimeException.class, () -> client.getLocation(address)));
            assertTrue(received.get());
            assertEquals(Status.Code.DEADLINE_EXCEEDED, error.getStatus().getCode());
        } finally {
            client.shutdown();
            server.shutdownNow();
        }
    }
}
