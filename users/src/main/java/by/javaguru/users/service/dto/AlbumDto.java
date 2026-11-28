package by.javaguru.users.service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
//  This DTO is nearly a copy of a class defined in another microservice.
//  Other options could include:
//  - creating a separate library module and including it in various microservices;
//  - or, as a more advanced approach, adopting an API-First strategy (using OpenAPI, formerly known as Swagger).
//  However, for this project, we will use a near-copy.
public class AlbumDto {

    private String id;
    private String title;

}
