package by.javaguru.webclient.demo.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import by.javaguru.webclient.demo.service.dto.AlbumDto;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AlbumsClientServiceImpl implements AlbumsClientService {

    private final WebClient webClient;

    @Override
    public Flux<AlbumDto> getAlbums(String jwt) {
        return webClient.get()
                //  Здесь и ниже "/albums" - это то, что определено в сервисе photo-albums в классе AlbumsController
                //  в @RequestMapping("/albums").
                //  Т.е. мы крутим ручки контроллера в сервисе photo-albums.
                .uri("/albums")
                .header("Authorization",jwt)
                .retrieve()
                .bodyToFlux(AlbumDto.class);
    }

    @Override
    public Mono<AlbumDto> getAlbum(UUID id, String jwt) {
        return webClient.get()
                .uri("/albums/{id}", id)
                .header("Authorization",jwt)
                .retrieve()
                .bodyToMono(AlbumDto.class);
    }

    @Override
    public Mono<AlbumDto> createAlbum(Mono<AlbumDto> album, String jwt) {
        return webClient.post()
                .uri("/albums")
                .body(album, AlbumDto.class)
                .header("Authorization",jwt)
                .retrieve()
                .bodyToMono(AlbumDto.class);
    }

    @Override
    public Mono<AlbumDto> updateAlbum(UUID id, Mono<AlbumDto> album, String jwt) {
        return album.flatMap(albumDto -> {
            albumDto.setId(id);
            return webClient.put()
                    .uri("/albums/{id}", id)
                    .body(Mono.just(albumDto), AlbumDto.class)
                    .header("Authorization",jwt)
                    .retrieve()
                    .bodyToMono(AlbumDto.class);
        });
    }

    @Override
    public Mono<Void> deleteAlbum(UUID id, String jwt) {
        return webClient.delete()
                .uri("/albums/{id}", id)
                .header("Authorization",jwt)
                .retrieve()
                .bodyToMono(Void.class);
    }

}
