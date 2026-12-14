package com.loveapp.couple.couple.presentation;

import com.loveapp.couple.couple.application.CoupleCommandService;
import com.loveapp.couple.couple.application.CoupleQueryService;
import com.loveapp.couple.couple.application.command.UpdateCoupleCommand;
import com.loveapp.couple.couple.application.query.CurrentCoupleView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/couples/current")
public class CoupleController {

    private final CoupleQueryService coupleQueryService;
    private final CoupleCommandService coupleCommandService;

    public CoupleController(CoupleQueryService coupleQueryService,
                            CoupleCommandService coupleCommandService) {
        this.coupleQueryService = coupleQueryService;
        this.coupleCommandService = coupleCommandService;
    }

    public record UpdateCoupleRequest(@Size(max = 50) String name, LocalDate startedOn, Long coverAssetId) {}

    @GetMapping
    public CurrentCoupleView current(@AuthenticationPrincipal Long userId) {
        return coupleQueryService.getCurrentCouple(userId);
    }

    @PatchMapping
    public CurrentCoupleView update(@AuthenticationPrincipal Long userId,
                                    @Valid @RequestBody UpdateCoupleRequest request) {
        coupleCommandService.updateCouple(new UpdateCoupleCommand(userId, request.name(), request.startedOn(), request.coverAssetId()));
        return coupleQueryService.getCurrentCouple(userId);
    }

    public record MyCoverRequest(Long coverAssetId) {}

    /** 나만 보는 커버 (개인 오버라이드) — 상대 화면은 바뀌지 않는다. */
    @org.springframework.web.bind.annotation.PutMapping("/my-cover")
    public CurrentCoupleView setMyCover(@AuthenticationPrincipal Long userId,
                                        @RequestBody MyCoverRequest request) {
        coupleCommandService.setMyCover(userId, request.coverAssetId());
        return coupleQueryService.getCurrentCouple(userId);
    }

    /** 개인 커버 해제 — 공유 커버로 복귀. */
    @org.springframework.web.bind.annotation.DeleteMapping("/my-cover")
    public CurrentCoupleView clearMyCover(@AuthenticationPrincipal Long userId) {
        coupleCommandService.setMyCover(userId, null);
        return coupleQueryService.getCurrentCouple(userId);
    }
}
