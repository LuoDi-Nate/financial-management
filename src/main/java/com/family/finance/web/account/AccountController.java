package com.family.finance.web.account;

import com.family.finance.auth.MemberPrincipal;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountTemplate;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.account.InsuranceSubType;
import com.family.finance.domain.insurance.InsurancePolicy;
import com.family.finance.repository.InsurancePolicyMapper;
import com.family.finance.repository.MemberMapper;
import com.family.finance.service.AccountDetailService;
import com.family.finance.service.AccountService;
import com.family.finance.service.AccountTemplateService;
import com.family.finance.service.NavService;
import com.family.finance.service.ProductCategoryService;
import com.family.finance.service.export.LedgerExporter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    /** v1.20 · 账户所属分组(展示用) */
    private final com.family.finance.service.group.AccountGroupService accountGroupService;
    private final AccountTemplateService accountTemplateService;
    /** 仅活跃:新建账户向导的主理人下拉 —— 新账户不该挂到已归档的人身上 */
    private final MemberMapper memberMapper;
    /** v1.15 FR-382 · 编辑表单候选(活跃 ∪ 当前主理人) */
    private final com.family.finance.service.member.MemberDirectory memberDirectory;
    private final NavService navService;
    private final ProductCategoryService productCategoryService;
    private final LedgerExporter ledgerExporter;
    private final AccountDetailService accountDetailService;
    private final com.family.finance.service.ledger.PrincipalAdjustmentService principalService;   // v1.30 FR-973
    private final com.family.finance.repository.BrokerLinkMapper brokerLinkMapper; // v0.15.x 券商托管徽章
    private final com.family.finance.service.broker.ibkr.IbkrFlexClient ibkrClient;     // v1.26 · IBKR 口令到期标记
    private final InsurancePolicyMapper insurancePolicyMapper; // v0.17 保单登记旁表
    private final com.family.finance.repository.FuturesRollMapper futuresRollMapper;
    private final com.family.finance.service.fixedflow.FixedFlowService fixedFlowService;   // v1.32 FR-1133

    @GetMapping
    public String index(@AuthenticationPrincipal MemberPrincipal me,
                        @RequestParam(value = "archived", defaultValue = "false") boolean includeArchived,
                        @RequestParam(value = "type", required = false) String typeFilter,
                        @RequestParam(value = "mark", required = false) String mark,
                        Model model) {
        addModel(me, model, includeArchived, false);
        // v1.27 FR-804 · 从体检「标成不参与配置分析 →」来(同类有好几个账户时):告诉用户下一步点哪
        model.addAttribute("markAnalysisHint", "analysis".equals(mark));
        // v1.20 · 「这个账户属于哪个分组」—— 从账户看分组的那一侧。
        //   第一版只做了分组管理页,账户这边一个字都没提,用户只有恰好翻到管理页才知道有这能力。
        model.addAttribute("accountGroupName", accountGroupService.occupiedBy(me.getFamilyId(), null));
        // 用户视角的"按类型筛选"(CASH / STOCK / WEALTH / PROPERTY / LOAN / OTHER / ALL)
        com.family.finance.domain.account.AccountType normalized = null;
        if (typeFilter != null && !typeFilter.isBlank() && !"ALL".equalsIgnoreCase(typeFilter)) {
            try { normalized = com.family.finance.domain.account.AccountType.valueOf(typeFilter.toUpperCase()); }
            catch (IllegalArgumentException ignored) {}
        }
        @SuppressWarnings("unchecked")
        java.util.List<com.family.finance.service.AccountRow> rows =
                (java.util.List<com.family.finance.service.AccountRow>) model.getAttribute("rows");
        if (normalized != null && rows != null) {
            final var typed = normalized;
            var filtered = rows.stream().filter(r -> r.account().getType() == typed).toList();
            model.addAttribute("rows", filtered);
            model.addAttribute("ownerGroups", groupByOwner(filtered));
        }
        model.addAttribute("typeFilter", normalized == null ? "ALL" : normalized.name());
        return "accounts/index";
    }

    /** v1.34 · 账户簿「调整顺序」:按成员分组,组内拖拽(js/sort-board.js);每次放下就保存 */
    @GetMapping("/order")
    public String orderPage(@AuthenticationPrincipal MemberPrincipal me, Model model) {
        model.addAttribute("me", me);
        model.addAttribute("nav", navService.load(me));
        var rows = accountService.listRows(me.getFamilyId(), false);
        var ownerGroups = rows.stream().collect(java.util.stream.Collectors.groupingBy(
                r -> r.ownerName() == null ? "共同" : r.ownerName(), java.util.LinkedHashMap::new, java.util.stream.Collectors.toList()));
        model.addAttribute("ownerGroups", ownerGroups);
        var ownerColorMap = new java.util.LinkedHashMap<String, Integer>();
        int colorIdx = 0;
        for (String key : ownerGroups.keySet()) ownerColorMap.put(key, colorIdx++);
        model.addAttribute("ownerColorMap", ownerColorMap);
        model.addAttribute("total", rows.size());
        return "accounts/order";
    }

    @PostMapping(value = "/order/save", produces = "application/json")
    @org.springframework.web.bind.annotation.ResponseBody
    public java.util.Map<String, Object> saveOrder(@AuthenticationPrincipal MemberPrincipal me,
                                                   @RequestParam(name = "ids", required = false) java.util.List<Long> ids) {
        try {
            accountService.saveOrder(me.getFamilyId(), ids);
            return java.util.Map.of("ok", true, "message", "已保存顺序 —— 账户簿、填报页、仪表盘都按这个顺序列");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return java.util.Map.of("ok", false, "message", e.getMessage());
        }
    }

    @GetMapping("/new")
    public String newWizard(@AuthenticationPrincipal MemberPrincipal me, Model model) {
        addModel(me, model, false, true);
        return "accounts/index";
    }

    @GetMapping("/{id}/edit")
    public String editPage(@AuthenticationPrincipal MemberPrincipal me,
                           @PathVariable("id") long accountId,
                           Model model) {
        Account account = accountService.require(me.getFamilyId(), accountId);
        addEditModel(me, model, account);
        model.addAttribute("insurancePolicy",
                insurancePolicyMapper.findByAccount(me.getFamilyId(), accountId).orElse(null));
        return "accounts/edit";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal MemberPrincipal me,
                         @ModelAttribute AccountForm form,
                         org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        Account toCreate = form.toAccount();
        // v1.5.2 · 建户向导没有「平台」输入框:用户未填时,从所选模板带出平台默认值 → 打标默认即与真实账户一致(item6)
        if (toCreate.getPlatformTag() == null && toCreate.getTemplateId() != null) {
            accountTemplateService.find(toCreate.getTemplateId())
                    .map(AccountTemplate::getPlatform)
                    .filter(p -> p != null && !p.isBlank())
                    .ifPresent(toCreate::setPlatformTag);
        }
        Account created;
        try {
            created = accountService.create(me, toCreate);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("accountFormError", e.getMessage());
            redirect.addFlashAttribute("form", form);
            return "redirect:/accounts/new";
        }
        // v0.17 · 保险账户落保单登记旁表(仅 INSURANCE)
        if (created.getType() == AccountType.INSURANCE) {
            InsurancePolicy policy = form.toPolicy(created.getId());
            if (policy.hasAnyField()) {
                insurancePolicyMapper.upsertOwned(me.getFamilyId(), policy);
            }
        }
        return "redirect:/accounts";
    }

    @PostMapping("/{id}/edit")
    public String edit(@AuthenticationPrincipal MemberPrincipal me,
                       @PathVariable("id") long accountId,
                       @ModelAttribute AccountForm form,
                       org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        try {
            accountService.update(me, accountId, form.toAccount(), form.isConfirmFuturesConversion());
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("accountFormError", e.getMessage());
            return "redirect:/accounts/" + accountId + "/edit";
        }
        // v0.17 · 保单旁表:保险账户 upsert;若改成非保险则清理旁表(校验归属由 update 完成)
        Account acc = accountService.require(me.getFamilyId(), accountId);
        // v1.27 FR-800 · 「不参与配置分析」只在编辑页的表单里带着存在标记时才改 ——
        //   别的入口提交这个地址时手里没有这个勾选项,不能把用户勾过的标记静默清掉。贷款一律 false。
        if (form.isAnalysisExcludedPresent()) {
            boolean want = form.isAnalysisExcluded() && acc.getType() != AccountType.LOAN;
            if (want != acc.isAnalysisExcluded()) {
                accountService.setAnalysisExcluded(me, accountId, want);
            }
        }
        if (acc.getType() == AccountType.INSURANCE) {
            insurancePolicyMapper.upsertOwned(me.getFamilyId(), form.toPolicy(accountId));
        } else {
            insurancePolicyMapper.deleteByAccount(me.getFamilyId(), accountId);
        }
        return "redirect:/accounts";
    }

    @PostMapping("/{id}/archive")
    public String archive(@AuthenticationPrincipal MemberPrincipal me,
                          @PathVariable("id") long accountId,
                          org.springframework.web.servlet.mvc.support.RedirectAttributes ra) {
        int stopped = accountService.archive(me, accountId);
        if (stopped > 0) {
            // v1.32 FR-1134 · 归档时提示一句:用到它的固定收支停了,别以为下个月还会出现
            ra.addFlashAttribute("archiveNote", "已归档 · 用到它的 " + stopped + " 条固定收支已一起停用(在「管理 → 固定收支」里能看到)");
        }
        return "redirect:/accounts";
    }

    @PostMapping("/{id}/restore")
    public String restore(@AuthenticationPrincipal MemberPrincipal me,
                          @PathVariable("id") long accountId) {
        accountService.restore(me, accountId);
        return "redirect:/accounts?archived=true";
    }

    /** v0.2 FR-30 · 账户详情页(账本视角) */
    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal MemberPrincipal me,
                         @PathVariable("id") long accountId,
                         @RequestParam(name = "type", required = false) String filterType,
                         @RequestParam(name = "range", required = false) Integer rangeMonths,
                         @RequestParam(name = "q", required = false) String keyword,
                         Model model) {
        var detail = accountDetailService.detail(me.getFamilyId(), accountId,
                filterType, rangeMonths, keyword);
        model.addAttribute("me", me);
        model.addAttribute("nav", navService.load(me));
        model.addAttribute("detail", detail);
        model.addAttribute("futuresRollSupported", com.family.finance.service.futures.FuturesRollService.supports(detail.account()));
        model.addAttribute("futuresRollStarted", futuresRollMapper.startedAccounts(me.getFamilyId()).contains(accountId));
        model.addAttribute("filterType", filterType == null ? "ALL" : filterType.toUpperCase());
        model.addAttribute("rangeMonths", rangeMonths == null ? 12 : rangeMonths);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        // v0.17 · 保险账户带保单登记(非保险为 null,详情页不渲染保单段)
        model.addAttribute("insurancePolicy",
                insurancePolicyMapper.findByAccount(me.getFamilyId(), accountId).orElse(null));
        // v1.32 FR-1133 / FR-1105 · 贷款 / 保险账户:每期还款 / 交保费那一行,没有就给「设固定还款 / 设成固定交保费」
        model.addAttribute("fixedLines", fixedFlowService.linesForTarget(me.getFamilyId(), accountId));
        // v1.20 · 这个账户属于哪个分组(null = 未分组)· 顺带给出去管理的入口
        model.addAttribute("accountGroupName",
                accountGroupService.occupiedBy(me.getFamilyId(), null).get(accountId));
        // v1.30 FR-973 · 「补录本金」能记在哪几期(还开着、且不是这个账户的第一期);空 = 这一块不出现
        model.addAttribute("principalPeriods", principalService.recordablePeriods(me.getFamilyId(), accountId));
        return "accounts/detail";
    }

    /** v0.2 FR-31 · 单账户账本 CSV 导出 */
    @GetMapping("/{id}/ledger.csv")
    public void exportLedger(@AuthenticationPrincipal MemberPrincipal me,
                             @PathVariable("id") long accountId,
                             HttpServletResponse response) throws java.io.IOException {
        Account account = accountService.require(me.getFamilyId(), accountId);
        response.setContentType("text/csv; charset=UTF-8");
        String safeName = account.getDisplayName().replaceAll("[\\\\/:*?\"<>|]", "_");
        response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(safeName + "-ledger.csv",
                        java.nio.charset.StandardCharsets.UTF_8));
        ledgerExporter.writeAccountLedger(me.getFamilyId(), accountId, response.getOutputStream());
    }

    private void addModel(MemberPrincipal me, Model model, boolean includeArchived, boolean showWizard) {
        model.addAttribute("me", me);
        model.addAttribute("nav", navService.load(me));
        var rows = accountService.listRows(me.getFamilyId(), includeArchived);
        model.addAttribute("rows", rows);
        model.addAttribute("summary", accountService.summarize(me.getFamilyId()));
        model.addAttribute("templates", accountTemplateService.listOrdered());
        model.addAttribute("members", memberMapper.findActiveByFamily(me.getFamilyId()));
        model.addAttribute("types", AccountType.values());
        model.addAttribute("currencies", new String[]{"CNY", "USD", "HKD"});
        // 按 owner 分组 + 颜色(手机版 card 分组 · 与填报页一致)
        var ownerGroups = groupByOwner(rows);
        model.addAttribute("ownerGroups", ownerGroups);
        model.addAttribute("futuresRollStartedIds", new java.util.HashSet<>(futuresRollMapper.startedAccounts(me.getFamilyId())));
        var ownerColorMap = new java.util.LinkedHashMap<String, Integer>();
        int colorIdx = 0;
        for (String key : ownerGroups.keySet()) ownerColorMap.put(key, colorIdx++);
        model.addAttribute("ownerColorMap", ownerColorMap);
        // v0.15.x · 券商托管徽章:账户id → 厂商中文名
        var brokerLinks = new java.util.LinkedHashMap<Long, String>();
        // v1.18 · 同步失败的账户:账户id → 失败说明。
        // 为什么标在列表上:失败以前只在「账户 → 券商」二级页里看得见,而那页没人天天点 ——
        // 生产上富途断了两天没人发现(见 v1.17.3)。列表是每次看账户的必经处,标在这里才拦得住。
        var brokerFailures = new java.util.LinkedHashMap<Long, String>();
        for (var bl : brokerLinkMapper.findByFamily(me.getFamilyId())) {
            brokerLinks.put(bl.getAccountId(), bl.getVendor().getLabel());
            if (bl.isEnabled() && bl.getLastStatus() != null
                    && bl.getLastStatus().startsWith("同步失败")) {
                brokerFailures.put(bl.getAccountId(), bl.getLastStatus());
            }
        }
        // v1.26 · IBKR 报表口令一年一到期:到期前 14 天起,在关联了 IBKR 的账户上标出来(和「同步失败」同一个位置)。
        //   已经失败的不再重复标 —— 那一格已经是红的「同步失败」,原因里写着口令过期。
        var brokerExpiry = new java.util.LinkedHashMap<Long, String>();
        Long ibkrDays = ibkrClient.daysToExpiry(me.getFamilyId(), java.time.LocalDate.now());
        if (ibkrDays != null && ibkrDays <= com.family.finance.service.broker.ibkr.IbkrFlexClient.EXPIRY_WARN_DAYS) {
            for (var bl : brokerLinkMapper.findByFamily(me.getFamilyId())) {
                if (bl.getVendor() == com.family.finance.domain.broker.BrokerVendor.IBKR && bl.isEnabled()
                        && !brokerFailures.containsKey(bl.getAccountId())) {
                    brokerExpiry.put(bl.getAccountId(), ibkrDays <= 0 ? "口令已过期" : "口令 " + ibkrDays + " 天后到期");
                }
            }
        }
        model.addAttribute("brokerLinks", brokerLinks);
        model.addAttribute("brokerFailures", brokerFailures);
        model.addAttribute("brokerExpiry", brokerExpiry);
        if (!model.containsAttribute("form")) model.addAttribute("form", new AccountForm());
        model.addAttribute("allCategories", productCategoryService.listAll());
        model.addAttribute("insuranceSubTypes", InsuranceSubType.values()); // v0.17 保险子类型下拉
        model.addAttribute("includeArchived", includeArchived);
        model.addAttribute("showWizard", showWizard);
    }

    private static java.util.Map<String, java.util.List<com.family.finance.service.AccountRow>> groupByOwner(
            java.util.List<com.family.finance.service.AccountRow> rows) {
        return rows.stream().collect(java.util.stream.Collectors.groupingBy(
                r -> r.ownerName() == null ? "共同" : r.ownerName(),
                java.util.LinkedHashMap::new, java.util.stream.Collectors.toList()));
    }

    private void addEditModel(MemberPrincipal me, Model model, Account account) {
        model.addAttribute("me", me);
        model.addAttribute("nav", navService.load(me));
        model.addAttribute("account", account);
        model.addAttribute("rows", accountService.listRows(me.getFamilyId(), false));
        // v1.15 FR-382 · 编辑表单的候选 = 活跃 ∪ 当前主理人。
        // 纯活跃列表会让「主理人已归档」的账户在下拉里选不中自己 → 保存别的字段时被静默改派成「共同」。
        model.addAttribute("members",
                memberDirectory.selectableWith(me.getFamilyId(), account.getPrimaryOwnerMemberId()));
        model.addAttribute("types", AccountType.values());
        model.addAttribute("currencies", new String[]{"CNY", "USD", "HKD"});
        model.addAttribute("applicableCategories",
                productCategoryService.findApplicableFor(account.getType()));
        model.addAttribute("currentCategory",
                productCategoryService.findByCode(account.getProductCategoryCode()).orElse(null));
        model.addAttribute("insuranceSubTypes", InsuranceSubType.values()); // v0.17 保险子类型下拉
        // v1.1 · 资产透视打标下拉(大类默认派生提示 + 行业清单 + 平台常用建议)
        model.addAttribute("assetClasses", com.family.finance.domain.lens.AssetClass.values());
        model.addAttribute("industryTags", com.family.finance.domain.lens.IndustryTag.values());
        model.addAttribute("assetClassDefault",
                com.family.finance.domain.lens.AssetClass.defaultFor(account.getType(), account.getProductCategoryCode()));
        model.addAttribute("platformSuggestions", PLATFORM_SUGGESTIONS);
        model.addAttribute("purposeTags", com.family.finance.domain.lens.PurposeTag.values());
    }

    /** v1.1 · 平台/机构常用建议(datalist · 自由文本可另填) */
    private static final String[] PLATFORM_SUGGESTIONS = {
            "招商银行", "工商银行", "建设银行", "中国银行", "支付宝 · 蚂蚁财富", "微信 · 理财通",
            "富途证券", "老虎证券", "盈透证券", "华泰证券", "中信证券", "天天基金", "京东金融",
            "中国人寿", "平安保险", "泰康保险", "币安", "欧易", "其他"
    };

    @Data
    public static class AccountForm {
        private Long templateId;
        private String displayName;
        private AccountType type = AccountType.CASH;
        private boolean confirmFuturesConversion;
        private String currency = "CNY";
        private Long primaryOwnerMemberId;
        private Long defaultPaymentSourceAccountId;
        private Integer displayOrder;
        /** v0.2 · 产品类目 code(FR-40d)*/
        private String productCategoryCode;
        /** v0.2 · 风险等级覆盖(NULL = 沿用类目)· FR-40d */
        private Integer riskLevelOverride;
        /** v0.6 · 负债类型(仅 LOAN · 选填)· FR-103 */
        private String loanKind;
        /** v0.6 · 负债年利率 %(仅 LOAN · 选填)· FR-103 */
        private java.math.BigDecimal annualRatePct;
        /** v0.8 · 预期年化收益率 %(选填 · NULL=回落品类 benchmark)· 预实 FR-152 */
        private java.math.BigDecimal expectedReturnPct;

        /** v1.27 · 不参与配置分析(勾选框:不勾时浏览器不发,所以要配一个存在标记) */
        private boolean analysisExcluded;
        private boolean analysisExcludedPresent;

        // ---------- v1.1 · 资产透视维度打标(全选填 · 直落 account 三列)----------
        private String assetClass;
        private String platformTag;
        private String industryTag;
        private String purposeTag;

        // ---------- v0.17 · 保险保单登记(仅 INSURANCE · 全选填 · 落旁表 account_insurance_policy)----------
        private String insuranceKind;
        private String insurer;
        private String policyNo;
        private String policyHolder;
        private String insuredPerson;
        private java.math.BigDecimal coverageAmount;
        private java.math.BigDecimal premiumAmount;
        private String premiumFrequency;
        private Integer premiumTermsTotal;
        private Integer premiumTermsPaid;
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
        private java.time.LocalDate policyEffectiveDate;
        @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
        private java.time.LocalDate policyMaturityDate;

        Account toAccount() {
            return Account.builder()
                    .templateId(templateId)
                    .displayName(displayName)
                    .type(type)
                    .currency(currency)
                    .primaryOwnerMemberId(primaryOwnerMemberId)
                    .defaultPaymentSourceAccountId(defaultPaymentSourceAccountId)
                    .displayOrder(displayOrder)
                    .productCategoryCode(productCategoryCode)
                    .riskLevelOverride(riskLevelOverride)
                    .loanKind(loanKind)
                    .annualRatePct(annualRatePct)
                    .expectedReturnPct(expectedReturnPct)
                    .assetClass(blankToNull(assetClass))
                    .platformTag(blankToNull(platformTag))
                    .industryTag(blankToNull(industryTag))
                    .purposeTag(blankToNull(purposeTag))
                    .build();
        }

        /** v0.17 · 组装保单旁表对象(空串归一为 null,便于 hasAnyField 判空) */
        InsurancePolicy toPolicy(Long accountId) {
            return InsurancePolicy.builder()
                    .accountId(accountId)
                    .insuranceKind(blankToNull(insuranceKind))
                    .insurer(blankToNull(insurer))
                    .policyNo(blankToNull(policyNo))
                    .policyHolder(blankToNull(policyHolder))
                    .insuredPerson(blankToNull(insuredPerson))
                    .coverageAmount(coverageAmount)
                    .premiumAmount(premiumAmount)
                    .premiumFrequency(blankToNull(premiumFrequency))
                    .premiumTermsTotal(premiumTermsTotal)
                    .premiumTermsPaid(premiumTermsPaid)
                    .policyEffectiveDate(policyEffectiveDate)
                    .policyMaturityDate(policyMaturityDate)
                    .build();
        }

        private static String blankToNull(String s) {
            return (s == null || s.isBlank()) ? null : s.trim();
        }
    }
}
