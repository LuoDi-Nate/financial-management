package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static com.family.finance.service.futures.FuturesEquityCalculator.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.period.Period;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.FuturesRollMapper;
import com.family.finance.repository.FuturesRollMapper.EquityProgress;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.MemberMapper;
import com.family.finance.service.EntryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class FuturesEquityService {
    private final AccountMapper accounts;
    private final FuturesRollMapper books;
    private final PeriodMapper periods;
    private final FuturesRollMarket market;
    private final EntryService entry;
    private final ObjectMapper json;
    private final MemberMapper members;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean refresh(long family, long id, Long memberId) {
        Period current = periods.lockBalancePeriod(family).orElse(null);
        if (current == null || books.lockAccount(family, id).isEmpty()) return false;
        var account = accounts.findById(family, id).filter(FuturesEquityService::eligible).orElse(null);
        var progress = books.progress(family, id).orElse(null);
        var row = books.find(family, id).orElse(null);
        if (account == null || progress == null || row == null) return false;
        try {
            return apply(family, current, account, json.readValue(row.bookJson(), Book.class), progress, memberId);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法读取期货账本", ex);
        }
    }

    static boolean eligible(Account account) {
        return account.getType() == AccountType.FUTURES && FuturesRollService.supports(account);
    }

    boolean apply(long family, Period period, Account account, Book book, EquityProgress progress, Long memberId) {
        if (progress.paused()) return false;
        if (!progress.coveredTrades().equals(coveredTrades(book, progress.anchorDate(), progress.settledAnchor()))) {
            books.pauseProgress(family, account.getId());
            return false;
        }
        LocalDate today = FuturesRollMarket.today();
        if (today.isBefore(period.getPeriodStart()) || today.isAfter(period.getPeriodEnd())) return false;
        var history = market.load(progress.anchorDate(), today);
        LocalDate marketDate = history.keySet().stream().max(Comparator.naturalOrder()).orElse(progress.anchorDate());
        LocalDate date = book.groups().stream().flatMap(group -> group.trades().stream()).map(Trade::date)
                .filter(d -> !d.isAfter(today)).max(Comparator.naturalOrder()).filter(d -> d.isAfter(marketDate))
                .orElse(marketDate);
        var current = value(book, progress, history, date).orElse(null);
        if (current == null || olderThanRecorded(progress, current)) return false;

        BigDecimal delta = current.net().subtract(progress.appliedNet());
        if (delta.signum() == 0 && current.date().equals(progress.valuationDate())
                && current.mode().name().equals(progress.priceMode())) return true;
        Long actor = memberId != null ? memberId : account.getPrimaryOwnerMemberId();
        if (actor == null) actor = members.findActiveByFamily(family).stream().findFirst()
                .map(m -> m.getId()).orElse(null);
        if (actor == null && delta.signum() != 0) return false;
        if (delta.signum() != 0) {
            entry.applyFuturesValuation(period, account, actor, delta, "期货估值 · " + current.date());
        }
        books.saveProgress(family, new EquityProgress(account.getId(), progress.anchorDate(), progress.anchorNotional(),
                progress.settledAnchor(), progress.coveredTrades(), current.net(), current.date(),
                current.mode().name(), false));
        return true;
    }

    private static boolean olderThanRecorded(EquityProgress progress, Valuation current) {
        if (progress.valuationDate() == null) return false;
        return current.date().isBefore(progress.valuationDate())
                || current.date().equals(progress.valuationDate())
                && current.mode().compareTo(PriceMode.valueOf(progress.priceMode())) < 0;
    }
}
