package by.javaguru.webclient.demo.service;

import java.util.UUID;

import by.javaguru.webclient.demo.service.dto.AlbumDto;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface AlbumsClientService {

    Flux<AlbumDto> getAlbums(String jwt);

    Mono<AlbumDto> getAlbum(UUID id, String jwt);

    Mono<AlbumDto> createAlbum(Mono<AlbumDto> albumm, String jwt);

    Mono<AlbumDto> updateAlbum(UUID id, Mono<AlbumDto> album, String jwt);

    Mono<Void> deleteAlbum(UUID id, String jwt);

}
