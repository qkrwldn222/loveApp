package com.loveapp.couple.film.presentation;

import com.loveapp.couple.film.application.FilmCommandService;
import com.loveapp.couple.film.application.FilmQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/couples/current/films")
public class FilmController {

    private final FilmCommandService commandService;
    private final FilmQueryService queryService;

    public FilmController(FilmCommandService commandService, FilmQueryService queryService) {
        this.commandService = commandService;
        this.queryService = queryService;
    }

    public record CreateFilmRequest(@Size(max = 100) String title) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FilmCommandService.CreateFilmResult create(@AuthenticationPrincipal Long userId,
                                                      @Valid @RequestBody(required = false) CreateFilmRequest request) {
        String title = request == null ? null : request.title();
        return commandService.create(new FilmCommandService.CreateFilmCommand(userId, title));
    }

    @GetMapping
    public List<FilmQueryService.FilmListItem> list(@AuthenticationPrincipal Long userId) {
        return queryService.list(userId);
    }

    @GetMapping("/{projectId}")
    public FilmQueryService.FilmDetail detail(@AuthenticationPrincipal Long userId,
                                              @PathVariable long projectId) {
        return queryService.detail(userId, projectId);
    }
}
