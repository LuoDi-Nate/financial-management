package com.family.finance.service.export;

import com.family.finance.domain.account.Account;
import com.family.finance.domain.family.Family;
import com.family.finance.domain.flow.CashFlow;
import com.family.finance.domain.fx.FxRate;
import com.family.finance.domain.member.Member;
import com.family.finance.domain.period.Period;
import com.family.finance.domain.snapshot.PeriodSnapshot;
import com.family.finance.domain.transfer.Transfer;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.CashFlowMapper;
import com.family.finance.repository.FamilyMapper;
import com.family.finance.repository.FxMapper;
import com.family.finance.service.member.MemberDirectory;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.SnapshotMapper;
import com.family.finance.repository.TransferMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * PRD FR-16:一键 CSV 导出。
 * 打包 8 张表 + README.txt 为 ZIP;每个 CSV 用 UTF-8 BOM 让 Excel 识别中文。
 */
@Service
@RequiredArgsConstructor
public class CsvExportService {
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FamilyMapper familyMapper;
    /** v1.15 FR-382 · 名字映射走名录(含已归档)—— 归档一个人,不该让历史数据里的他变成无名氏 */
    private final MemberDirectory memberDirectory;
    private final AccountMapper accountMapper;
    private final PeriodMapper periodMapper;
    private final SnapshotMapper snapshotMapper;
    private final CashFlowMapper cashFlowMapper;
    private final TransferMapper transferMapper;
    private final FxMapper fxMapper;
    /** v1.30 · 补录本金 —— 备份要完整:少了它,导出的数据重算出来的收益会对不上 */
    private final com.family.finance.repository.PrincipalAdjustmentMapper principalAdjustmentMapper;
    /** v1.32 · 固定收支的设置 + 每期结果(家庭数据,导出要带上 · PRD v1.32 §8) */
    private final com.family.finance.repository.FixedFlowMapper fixedFlowMapper;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.family.finance.repository.RetirementPlanMapper retirementPlanMapper;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.family.finance.repository.GoalMapper goalMapper;
    @org.springframework.beans.factory.annotation.Autowired
    private com.family.finance.repository.FuturesRollMapper futuresRollMapper;

    public void writeZip(long familyId, OutputStream out) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            Family family = familyMapper.findById(familyId)
                    .orElseThrow(() -> new IllegalArgumentException("家庭不存在: " + familyId));

            writeEntry(zip, "families.csv", writer -> {
                line(writer, "id", "name", "brand_text", "logo_path", "logo_preset", "base_currency", "period_type", "created_at", "updated_at");
                line(writer,
                        s(family.getId()), e(family.getName()), e(family.getBrandText()), e(family.getLogoPath()),
                        e(family.getLogoPreset()),
                        e(family.getBaseCurrency()), s(family.getPeriodType()),
                        ts(family.getCreatedAt()), ts(family.getUpdatedAt()));
            });

            List<Member> members = memberDirectory.listAll(familyId);
            writeEntry(zip, "members.csv", writer -> {
                line(writer, "id", "family_id", "username", "display_name", "role_label",
                        "must_change_pw", "archived_at", "last_login_at", "created_at");
                for (Member m : members) {
                    line(writer,
                            s(m.getId()), s(m.getFamilyId()), e(m.getUsername()), e(m.getDisplayName()),
                            e(m.getRoleLabel()), s(m.isMustChangePw()),
                            ts(m.getArchivedAt()), ts(m.getLastLoginAt()), ts(m.getCreatedAt()));
                }
            });

            List<Account> accounts = accountMapper.findAllByFamily(familyId);
            writeEntry(zip, "accounts.csv", writer -> {
                line(writer, "id", "family_id", "template_id", "display_name", "type", "currency",
                        "primary_owner_member_id", "default_payment_source_account_id",
                        "display_order", "archived_at", "created_at", "loan_manual_repayment");
                for (Account a : accounts) {
                    line(writer,
                            s(a.getId()), s(a.getFamilyId()), s(a.getTemplateId()),
                            e(a.getDisplayName()), s(a.getType()), e(a.getCurrency()),
                            s(a.getPrimaryOwnerMemberId()), s(a.getDefaultPaymentSourceAccountId()),
                            s(a.getDisplayOrder()), ts(a.getArchivedAt()), ts(a.getCreatedAt()), s(a.isLoanManualRepayment()));
                }
            });

            if (futuresRollMapper != null) writeEntry(zip, "futures_roll_books.csv", writer -> {
                line(writer, "account_id", "revision", "book_json");
                for (var book : futuresRollMapper.findAll(familyId)) {
                    line(writer, s(book.accountId()), s(book.revision()), e(book.bookJson()));
                }
            });
            if (futuresRollMapper != null) writeEntry(zip, "futures_equity_progress.csv", writer -> {
                line(writer, "account_id", "anchor_date", "anchor_notional", "settled_anchor", "covered_trades",
                        "applied_net", "valuation_date", "price_mode", "paused");
                for (var row : futuresRollMapper.allProgress(familyId)) {
                    line(writer, s(row.accountId()), s(row.anchorDate()), s(row.anchorNotional()), s(row.settledAnchor()),
                            e(row.coveredTrades()), s(row.appliedNet()), s(row.valuationDate()), e(row.priceMode()), s(row.paused()));
                }
            });

            List<Period> periods = periodMapper.findAllByFamily(familyId);
            writeEntry(zip, "periods.csv", writer -> {
                line(writer, "id", "family_id", "period_type", "period_start", "period_end",
                        "status", "closed_at", "created_at");
                for (Period p : periods) {
                    line(writer,
                            s(p.getId()), s(p.getFamilyId()), s(p.getPeriodType()),
                            s(p.getPeriodStart()), s(p.getPeriodEnd()), s(p.getStatus()),
                            ts(p.getClosedAt()), ts(p.getCreatedAt()));
                }
            });

            List<PeriodSnapshot> snapshots = snapshotMapper.findAllByFamily(familyId);
            writeEntry(zip, "snapshots.csv", writer -> {
                line(writer, "id", "period_id", "account_id", "end_balance",
                        "submitted_by", "submitted_at", "note");
                for (PeriodSnapshot ss : snapshots) {
                    line(writer,
                            s(ss.getId()), s(ss.getPeriodId()), s(ss.getAccountId()),
                            s(ss.getEndBalance()), s(ss.getSubmittedBy()),
                            ts(ss.getSubmittedAt()), e(ss.getNote()));
                }
            });

            List<CashFlow> flows = cashFlowMapper.findAllByFamily(familyId);
            writeEntry(zip, "cash_flows.csv", writer -> {
                line(writer, "id", "period_id", "account_id", "kind", "category_code",
                        "amount", "occurred_at", "note", "submitted_by", "submitted_at");
                for (CashFlow cf : flows) {
                    line(writer,
                            s(cf.getId()), s(cf.getPeriodId()), s(cf.getAccountId()),
                            s(cf.getKind()), e(cf.getCategoryCode()), s(cf.getAmount()),
                            s(cf.getOccurredAt()), e(cf.getNote()),
                            s(cf.getSubmittedBy()), ts(cf.getSubmittedAt()));
                }
            });

            List<Transfer> transfers = transferMapper.findAllByFamily(familyId);
            writeEntry(zip, "transfers.csv", writer -> {
                // issue #21 · 补 to_amount(转入方实到,转入账户币种)。原来没有这一列 ——
                //   跨币种划转导出之后,「对方实际到账多少」这个信息就丢了,备份不完整。
                //   加在【最后】而不是插在 amount 旁边:已有列的位置一个都不动,按列号读这份文件的脚本不受影响。
                line(writer, "id", "period_id", "from_account_id", "to_account_id", "amount",
                        "occurred_at", "note", "submitted_by", "submitted_at", "is_draft", "to_amount");
                for (Transfer t : transfers) {
                    line(writer,
                            s(t.getId()), s(t.getPeriodId()), s(t.getFromAccountId()), s(t.getToAccountId()),
                            s(t.getAmount()), s(t.getOccurredAt()), e(t.getNote()),
                            s(t.getSubmittedBy()), ts(t.getSubmittedAt()), s(t.isDraft()), s(t.getToAmount()));
                }
            });

            List<FxRate> fx = fxMapper.findAllByFamily(familyId);
            writeEntry(zip, "fx_rates.csv", writer -> {
                line(writer, "id", "family_id", "base_currency", "quote_currency",
                        "period_id", "rate", "source", "fetched_at");
                for (FxRate r : fx) {
                    line(writer,
                            s(r.getId()), s(r.getFamilyId()), e(r.getBaseCurrency()), e(r.getQuoteCurrency()),
                            s(r.getPeriodId()), s(r.getRate()), e(r.getSource()), ts(r.getFetchedAt()));
                }
            });

            // v1.30 · 补录本金(含已删除,带 deleted_at)—— 新文件放最后,已有文件一个字节不动
            var principals = principalAdjustmentMapper.findAllByFamily(familyId);
            writeEntry(zip, "principal_adjustments.csv", writer -> {
                line(writer, "id", "period_id", "account_id", "amount", "holding_id", "note",
                        "source_tag", "member_id", "created_at", "deleted_at");
                for (var pa : principals) {
                    line(writer,
                            s(pa.getId()), s(pa.getPeriodId()), s(pa.getAccountId()), s(pa.getAmount()),
                            s(pa.getHoldingId()), e(pa.getNote()), e(pa.getSourceTag()), s(pa.getMemberId()),
                            ts(pa.getCreatedAt()), ts(pa.getDeletedAt()));
                }
            });

            // v1.32 · 固定收支:设置(含停用的)+ 每期结果。钱不在这两张表里(在 cash_flows / transfers / snapshots),
            // 这里只是「哪几笔是固定收支确认来的」
            var fixedFlows = fixedFlowMapper.findAllByFamily(familyId);
            writeEntry(zip, "fixed_flows.csv", writer -> {
                line(writer, "id", "name", "kind", "repay_kind", "amount_mode", "auto_method", "amount", "account_id",
                        "target_account_id", "category_code", "expense_category_id", "cycle", "months", "day_of_month",
                        "owner_member_id", "start_month", "end_month", "note", "disabled_at", "disabled_reason", "created_at");
                for (var f : fixedFlows) {
                    line(writer, s(f.getId()), e(f.getName()), e(f.getKind()), e(f.getRepayKind()), e(f.getAmountMode()),
                            e(f.getAutoMethod()), s(f.getAmount()), s(f.getAccountId()), s(f.getTargetAccountId()),
                            e(f.getCategoryCode()), s(f.getExpenseCategoryId()), e(f.getCycle()), e(f.getMonths()),
                            s(f.getDayOfMonth()), s(f.getOwnerMemberId()), s(f.getStartMonth()), s(f.getEndMonth()),
                            e(f.getNote()), ts(f.getDisabledAt()), e(f.getDisabledReason()), ts(f.getCreatedAt()));
                }
            });
            var occurrences = fixedFlowMapper.findAllOccurrencesByFamily(familyId);
            writeEntry(zip, "fixed_flow_occurrences.csv", writer -> {
                line(writer, "id", "fixed_flow_id", "period_id", "due_date", "status", "amount", "principal", "interest",
                        "cash_flow_id", "interest_cash_flow_id", "transfer_id", "loan_balance_before", "loan_balance_after",
                        "formula", "member_id", "created_at");
                for (var o : occurrences) {
                    line(writer, s(o.getId()), s(o.getFixedFlowId()), s(o.getPeriodId()), s(o.getDueDate()), e(o.getStatus()),
                            s(o.getAmount()), s(o.getPrincipal()), s(o.getInterest()), s(o.getCashFlowId()),
                            s(o.getInterestCashFlowId()), s(o.getTransferId()), s(o.getLoanBalanceBefore()),
                            s(o.getLoanBalanceAfter()), e(o.getFormula()), s(o.getMemberId()), ts(o.getCreatedAt()));
                }
            });

            writeEntry(zip, "retirement_plans.csv", writer -> {
                line(writer, "goal_id", "family_id", "active", "created_for_plan", "plan_json", "updated_at");
                if (retirementPlanMapper != null) for (var plan : retirementPlanMapper.findAll(familyId))
                    line(writer, s(plan.goalId()), s(plan.familyId()), s(plan.active()), s(plan.createdForPlan()), e(plan.planJson()), ts(plan.updatedAt()));
            });

            writeEntry(zip, "README.txt", writer -> {
                writer.write("家庭账房 v0.1 数据导出\n");
                writer.write("导出时间: " + STAMP.format(LocalDateTime.now()) + "\n");
                writer.write("家庭: " + family.getName() + " (id=" + family.getId() + ")\n\n");
                writer.write("CSV 表格使用 UTF-8 编码,带 BOM,Excel 可直接打开。\n");
                writer.write("文件清单:\n");
                writer.write("  families.csv     家庭基础信息\n");
                writer.write("  members.csv      成员(不含密码哈希)\n");
                writer.write("  accounts.csv     账户(含已归档)\n");
                writer.write("  periods.csv      所有周期\n");
                writer.write("  snapshots.csv    period_snapshot 月末余额\n");
                writer.write("  cash_flows.csv   收入/支出流水\n");
                writer.write("  transfers.csv    跨账户转账(含草稿)\n");
                writer.write("  fx_rates.csv     汇率快照\n");
                writer.write("  principal_adjustments.csv  补录本金(以前就有、某期才补录的钱 · 算本金不算收益)\n");
                writer.write("  fixed_flows.csv            固定收支的设置(含停用的)\n");
                writer.write("  fixed_flow_occurrences.csv 固定收支每期的结果(确认 / 这期没有 / 关联)· 钱在 cash_flows / transfers / snapshots 里\n");
                writer.write("  retirement_plans.csv       退休计划:币种、购买力基准日、全部输入与启用状态\n");
                writer.write("  goal_forecasts.csv         目标时间估算偏好:来源、手填月结余及币种、希望月份(含归档目标)\n");
                // v1.33 PRD §8 · 回收站不进导出包(删掉的账户在各表里本来就没有了),写明
                writer.write("\n删除到「回收站」的账户不在这份导出里;要导出它,先在 管理 → 回收站 里恢复。\n");
            });
            writeEntry(zip,"goal_forecasts.csv",writer->{
                line(writer,"goal_id","family_id","name","source","manual_amount","manual_currency","wish_month","wish_override","archived_at");
                if(goalMapper!=null)for(var g:goalMapper.findAllByFamily(familyId))line(writer,s(g.getId()),s(g.getFamilyId()),e(g.getName()),
                        e(g.getForecastSource()),s(g.getForecastManualAmount()),e(g.getForecastManualCurrency()),e(g.getForecastWishMonth()),
                        s(g.getForecastWishOverride()),ts(g.getArchivedAt()));
            });
        }
    }

    @FunctionalInterface
    private interface Block {
        void write(Writer writer) throws IOException;
    }

    private void writeEntry(ZipOutputStream zip, String name, Block block) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(UTF8_BOM);
        Writer writer = new OutputStreamWriter(zip, StandardCharsets.UTF_8);
        block.write(writer);
        writer.flush();
        zip.closeEntry();
    }

    private static void line(Writer writer, Object... cells) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(cells[i] == null ? "" : cells[i]);
        }
        sb.append("\r\n");
        writer.write(sb.toString());
    }

    /** 包含逗号/引号/换行的字段加引号转义,纯文本字段直出。 */
    private static String e(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (s.indexOf(',') < 0 && s.indexOf('"') < 0 && s.indexOf('\n') < 0 && s.indexOf('\r') < 0) {
            return s;
        }
        return '"' + s.replace("\"", "\"\"") + '"';
    }

    /** 数值/枚举/日期等无逗号风险字段的简单 toString。 */
    private static String s(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String ts(LocalDateTime t) {
        return t == null ? "" : STAMP.format(t);
    }
}
