package com.family.finance.repository;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Mapper
public interface FuturesRollMapper {
    record BookRow(long accountId, long revision, String bookJson) {}
    record MarketRow(LocalDate tradeDate, String marketJson) {}
    record EquityProgress(long accountId, LocalDate anchorDate, BigDecimal anchorNotional, boolean settledAnchor,
                          String coveredTrades, BigDecimal appliedNet, LocalDate valuationDate,
                          String priceMode, boolean paused) {}

    String PROGRESS_COLUMNS = "account_id, anchor_date, anchor_notional, settled_anchor, covered_trades, "
            + "applied_net, valuation_date, price_mode, paused";

    @Select("SELECT " + PROGRESS_COLUMNS
            + " FROM futures_equity_progress WHERE family_id=#{familyId} AND account_id=#{accountId}")
    Optional<EquityProgress> progress(@Param("familyId") long familyId, @Param("accountId") long accountId);

    @Select("SELECT " + PROGRESS_COLUMNS + " FROM futures_equity_progress WHERE family_id=#{familyId} ORDER BY account_id")
    List<EquityProgress> allProgress(@Param("familyId") long familyId);

    @Select("""
            SELECT b.account_id FROM futures_roll_book b
            JOIN account a ON a.id=b.account_id AND a.family_id=b.family_id
            LEFT JOIN futures_equity_progress e ON e.account_id=b.account_id AND e.family_id=b.family_id
            WHERE b.family_id=#{familyId} AND a.type='FUTURES' AND a.archived_at IS NULL
              AND (e.paused=FALSE OR (e.account_id IS NULL AND JSON_LENGTH(b.book_json, '$.groups') > 0
                   AND JSON_EXTRACT(b.book_json, '$.completeCoverage') = TRUE))
            ORDER BY b.account_id
            """)
    List<Long> activeEquityAccounts(@Param("familyId") long familyId);

    @Insert("""
            INSERT INTO futures_equity_progress(account_id, family_id, anchor_date, anchor_notional,
                settled_anchor, covered_trades, applied_net, valuation_date, price_mode, paused)
            SELECT a.id, a.family_id, #{p.anchorDate}, #{p.anchorNotional}, #{p.settledAnchor},
                #{p.coveredTrades}, #{p.appliedNet}, #{p.valuationDate}, #{p.priceMode}, #{p.paused}
            FROM account a WHERE a.family_id=#{familyId} AND a.id=#{p.accountId} AND a.type='FUTURES'
                  AND a.archived_at IS NULL
            ON DUPLICATE KEY UPDATE anchor_date=VALUES(anchor_date), anchor_notional=VALUES(anchor_notional),
                settled_anchor=VALUES(settled_anchor), covered_trades=VALUES(covered_trades),
                applied_net=VALUES(applied_net), valuation_date=VALUES(valuation_date),
                price_mode=VALUES(price_mode), paused=VALUES(paused)
            """)
    int saveProgress(@Param("familyId") long familyId, @Param("p") EquityProgress progress);

    @Update("UPDATE futures_equity_progress SET paused=TRUE WHERE family_id=#{familyId} AND account_id=#{accountId}")
    int pauseProgress(@Param("familyId") long familyId, @Param("accountId") long accountId);

    @Select("SELECT account_id, revision, book_json FROM futures_roll_book WHERE family_id=#{familyId} AND account_id=#{accountId}")
    Optional<BookRow> find(@Param("familyId") long familyId, @Param("accountId") long accountId);

    @Select("SELECT id FROM account WHERE family_id=#{familyId} AND id=#{accountId} AND archived_at IS NULL FOR UPDATE")
    Optional<Long> lockAccount(@Param("familyId") long familyId, @Param("accountId") long accountId);

    @Insert("""
            INSERT INTO futures_roll_book(account_id, family_id, book_json)
            SELECT id, family_id, #{json} FROM account
            WHERE family_id=#{familyId} AND id=#{accountId} AND archived_at IS NULL
            """)
    int insert(@Param("familyId") long familyId, @Param("accountId") long accountId, @Param("json") String json);

    @Update("""
            UPDATE futures_roll_book SET book_json=#{json}, revision=revision+1
            WHERE family_id=#{familyId} AND account_id=#{accountId} AND revision=#{revision}
            """)
    int update(@Param("familyId") long familyId, @Param("accountId") long accountId,
               @Param("revision") long revision, @Param("json") String json);

    @Select("SELECT account_id, revision, book_json FROM futures_roll_book WHERE family_id=#{familyId} ORDER BY account_id")
    List<BookRow> findAll(@Param("familyId") long familyId);

    @Select("SELECT account_id FROM futures_roll_book WHERE family_id=#{familyId}")
    List<Long> enabledAccounts(@Param("familyId") long familyId);

    @Select("""
            SELECT account_id FROM futures_roll_book
            WHERE family_id=#{familyId} AND (JSON_UNQUOTE(JSON_EXTRACT(book_json, '$.start')) <> 'null'
              OR JSON_UNQUOTE(JSON_EXTRACT(book_json, '$.setup.product')) IS NOT NULL)
            """)
    List<Long> startedAccounts(@Param("familyId") long familyId);

    @Select("""
            SELECT trade_date, market_json FROM futures_roll_market_day
            WHERE trade_date BETWEEN #{from} AND #{to} ORDER BY trade_date
            """)
    List<MarketRow> marketRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Insert("""
            INSERT INTO futures_roll_market_day(trade_date, market_json) VALUES(#{date}, #{json}) AS incoming
            ON DUPLICATE KEY UPDATE market_json=incoming.market_json
            """)
    void upsertMarket(@Param("date") LocalDate date, @Param("json") String json);
}
