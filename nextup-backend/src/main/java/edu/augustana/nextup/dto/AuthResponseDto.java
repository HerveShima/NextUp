package edu.augustana.nextup.dto;

import edu.augustana.nextup.model.User;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponseDto {
    private String token;
    private User user;
}
