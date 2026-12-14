package com.loveapp.couple.memory.presentation;

import com.loveapp.couple.memory.application.ExpenseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/couples/current/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    public record AddRequest(@NotBlank @Size(max = 100) String title,
                             @Min(1) @Max(100_000_000) long amount,
                             LocalDate spentOn,
                             @Pattern(regexp = "ME|PARTNER") String payerRole,
                             Long memoryId) {}

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal Long userId, @Valid @RequestBody AddRequest req) {
        expenseService.add(new ExpenseService.AddExpenseCommand(
                userId, req.title(), req.amount(), req.spentOn(),
                req.payerRole() == null ? "ME" : req.payerRole(), req.memoryId()));
    }

    @DeleteMapping("/{expenseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Long userId, @PathVariable long expenseId) {
        expenseService.remove(userId, expenseId);
    }

    @GetMapping
    public ExpenseService.MonthSummary month(@AuthenticationPrincipal Long userId,
                                             @RequestParam String month) {
        return expenseService.month(userId, month);
    }
}
