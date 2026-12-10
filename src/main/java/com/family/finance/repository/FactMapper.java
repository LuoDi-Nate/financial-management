package com.family.finance.repository;

import com.family.finance.factview.FactBaseRow;
import com.family.finance.factview.FactFilter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface FactMapper {
    // v0.8 BUG-FIX(v08-CCY-INV-2):baseCurrency 入参,fx_to_base 经本位币三角换算(支持视图币种为第三币种)
    List<FactBaseRow> queryBase(@Param("f") FactFilter filter, @Param("baseCurrency") String baseCurrency);

    record FuturesValuation(long accountId, BigDecimal delta) { }

    @Select("""
            SELECT e.account_id AS accountId, SUM(e.delta) AS delta
              FROM stock_valuation_event e
              JOIN period p ON p.id = e.period_id AND p.family_id = e.family_id
              JOIN period_snapshot s ON s.period_id = p.id AND s.account_id = e.account_id
             WHERE e.family_id = #{familyId} AND p.id = #{periodId}
               AND e.source_tag = 'SYNC_FUTURES' AND s.source_tag = 'SYNC_FUTURES'
             GROUP BY e.account_id
            """)
    List<FuturesValuation> recordedFuturesValuation(@Param("familyId") long familyId, @Param("periodId") long periodId);
}
