package by.javaguru.webclient.demo.service.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class AlbumDto {

	private String userId;
	private UUID id;
	private String title;

}
