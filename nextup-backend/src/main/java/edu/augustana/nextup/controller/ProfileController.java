package edu.augustana.nextup.controller;

import edu.augustana.nextup.dto.SportPreferenceDto;
import edu.augustana.nextup.dto.UpdateProfileDto;
import edu.augustana.nextup.model.SportPreference;
import edu.augustana.nextup.model.User;
import edu.augustana.nextup.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;

@RestController
public class ProfileController {
    private final UserRepository userRepository;

    public ProfileController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/api/users/me")
    public User me(Authentication authentication) {
        return findUser((String) authentication.getPrincipal());
    }

    @PutMapping("/api/users/me")
    public User update(@Valid @RequestBody UpdateProfileDto body, Authentication authentication) {
        User user = findUser((String) authentication.getPrincipal());
        user.setDisplayName(body.getDisplayName().trim());
        user.setYear(body.getYear() == null || body.getYear().isBlank() ? null : body.getYear().trim());
        if (body.getSports() != null) {
            user.setSports(body.getSports().stream().map(ProfileController::toPreference)
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        }
        return userRepository.save(user);
    }

    private User findUser(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private static SportPreference toPreference(SportPreferenceDto body) {
        return new SportPreference(body.getSport().trim(), body.getComfortLevel().trim().toLowerCase(), body.isOpenToLearning());
    }
}
