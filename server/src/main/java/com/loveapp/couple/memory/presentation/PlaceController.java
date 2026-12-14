package com.loveapp.couple.memory.presentation;

import com.loveapp.couple.memory.application.port.PlaceSearchPort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

    private final PlaceSearchPort placeSearchPort;

    public PlaceController(PlaceSearchPort placeSearchPort) {
        this.placeSearchPort = placeSearchPort;
    }

    /** 장소 검색 — provider 키가 없으면 enabled=false로 수기 입력을 안내한다. */
    @GetMapping("/search")
    public Map<String, Object> search(@AuthenticationPrincipal Long userId,
                                      @RequestParam("query") String query) {
        List<PlaceSearchPort.PlaceResult> items =
                query == null || query.isBlank() ? List.of() : placeSearchPort.search(query.trim());
        return Map.of("enabled", placeSearchPort.isEnabled(), "items", items);
    }
}
