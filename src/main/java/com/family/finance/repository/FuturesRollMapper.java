package com.family.finance.repository;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Mapper
public interface FuturesRollMapper {
    record BookRow(long accountId, long revision, String bookJson) {}
    record MarketRow(LocalDate tradeDate, String marketJson) {}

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
            WHERE family_id=#{familyId} AND JSON_UNQUOTE(JSON_EXTRACT(book_json, '$.start')) <> 'null'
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
