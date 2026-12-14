package com.loveapp.couple.memory.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.memory.domain.DateExpense;
import com.loveapp.couple.memory.domain.DateExpenseRepository;
import com.loveapp.couple.memory.application.query.ExpenseRow;
import com.loveapp.couple.memory.infrastructure.mybatis.MemoryQueryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 데이트 가계부 — 커플 공동 장부.
 * 지출은 두 사람이 함께 보는 명시적 공유 입력이라 서로의 항목이 모두 보인다.
 * 정산 문구는 "누가 얼마 더 냈나"의 절반 차액만 제안한다 (강요 아님, 참고용).
 */
@Service
public class ExpenseService {

    private final DateExpenseRepository expenseRepository;
    private final MemoryQueryMapper memoryQueryMapper;
    private final CoupleAccessPort coupleAccessPort;

    public ExpenseService(DateExpenseRepository expenseRepository,
                          MemoryQueryMapper memoryQueryMapper,
                          CoupleAccessPort coupleAccessPort) {
        this.expenseRepository = expenseRepository;
        this.memoryQueryMapper = memoryQueryMapper;
        this.coupleAccessPort = coupleAccessPort;
    }

    public record AddExpenseCommand(long requesterId, String title, long amount,
                                    LocalDate spentOn, String payerRole, Long memoryId) {}

    public record ExpenseItem(long expenseId, String title, long amount,
                              LocalDate spentOn, boolean paidByMe) {}

    public record MonthSummary(String month, long total, long myPaid, long partnerPaid,
                               String settlement, List<ExpenseItem> items) {}

    @Transactional
    public void add(AddExpenseCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "지출 내용을 입력해주세요");
        }
        if (cmd.amount() <= 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "금액을 확인해주세요");
        }
        long payerId = "PARTNER".equals(cmd.payerRole())
                ? coupleAccessPort.findPartnerId(coupleId, cmd.requesterId())
                        .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no partner"))
                : cmd.requesterId();
        expenseRepository.save(new DateExpense(coupleId, cmd.memoryId(),
                cmd.spentOn() == null ? LocalDate.now() : cmd.spentOn(),
                cmd.title().trim(), cmd.amount(), payerId, cmd.requesterId()));
    }

    @Transactional
    public void remove(long requesterId, long expenseId) {
        long coupleId = requireCoupleId(requesterId);
        DateExpense expense = expenseRepository.findByIdAndCoupleId(expenseId, coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "지출을 찾을 수 없어요"));
        expenseRepository.delete(expense);
    }

    @Transactional(readOnly = true)
    public MonthSummary month(long requesterId, String yearMonth) {
        long coupleId = requireCoupleId(requesterId);
        YearMonth ym = YearMonth.parse(yearMonth);
        List<ExpenseRow> rows = memoryQueryMapper.findExpensesInMonth(
                coupleId, ym.atDay(1), ym.atEndOfMonth());

        long myPaid = rows.stream().filter(e -> e.getPayerUserId() == requesterId)
                .mapToLong(ExpenseRow::getAmount).sum();
        long total = rows.stream().mapToLong(ExpenseRow::getAmount).sum();
        long partnerPaid = total - myPaid;

        String settlement;
        long diff = Math.abs(myPaid - partnerPaid) / 2;
        if (total == 0) settlement = null;
        else if (diff == 0) settlement = "정확히 반반이에요 👍";
        else if (myPaid > partnerPaid) settlement = String.format("반반이라면 내가 %,d원을 받으면 돼요", diff);
        else settlement = String.format("반반이라면 내가 %,d원을 보태면 돼요", diff);

        List<ExpenseItem> items = rows.stream()
                .map(e -> new ExpenseItem(e.getExpenseId(), e.getTitle(), e.getAmount(),
                        e.getSpentOn(), e.getPayerUserId() == requesterId))
                .toList();
        return new MonthSummary(yearMonth, total, myPaid, partnerPaid, settlement, items);
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
