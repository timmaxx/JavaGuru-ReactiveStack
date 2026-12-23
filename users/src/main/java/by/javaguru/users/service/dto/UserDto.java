package by.javaguru.users.service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
//  TimMax: Считаю, что конструктор без аргументов - зло.
//          В данном случае это было сделано для созданного теста, который сначала делает пустой UserDto,
//          а потом сеттерами инициализирует отдельные поля.
//          Ну плохо-же!!!
@NoArgsConstructor
public class UserDto {

    private UUID id;
    private String firstName;
    private String lastName;
    private String email;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<AlbumDto> albums;

}
