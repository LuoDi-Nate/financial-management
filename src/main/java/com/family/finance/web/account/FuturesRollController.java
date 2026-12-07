package com.family.finance.web.account;

import static com.family.finance.service.futures.FuturesRoll.*;

import com.family.finance.auth.MemberPrincipal;
import com.family.finance.service.NavService;
import com.family.finance.service.futures.FuturesRollMarket;
import com.family.finance.service.futures.FuturesRollService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@RequestMapping("/accounts/{id}/futures-roll")
public class FuturesRollController {
    private final FuturesRollService service;
    private final FuturesRollMarket market;
    private final com.family.finance.service.futures.FuturesEquityService futuresEquity;
    private final NavService nav;

    @GetMapping
    public String page(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
                       @RequestParam(defaultValue = "SETTLEMENT") Mode mode,
                       @RequestParam(defaultValue = "all") String scope,
                       @RequestParam(defaultValue = "overview") String tab,
                       @RequestParam(required = false) String group,
                       @RequestParam(required = false) String contract, Model model) {
        var view = service.view(me.getFamilyId(), id, mode);
        boolean simplifiedSetup = view.account().getType() == com.family.finance.domain.account.AccountType.FUTURES;
        String activeTab = switch (tab) {
            case "open" -> tab;
            case "setup" -> simplifiedSetup || !view.book().started() ? tab : "overview";
            case "records", "settings", "close" -> view.book().started() ? tab : "setup";
            default -> view.book().started() ? "overview" : "setup";
        };
        if ("close".equals(activeTab)) {
            var position = view.groups().stream().filter(g -> g.group().id().equals(group))
                    .flatMap(g -> g.positions().stream()).filter(p -> p.contract().equals(contract)).findFirst();
            if (position.isEmpty()) return "redirect:/accounts/" + id + "/futures-roll";
            model.addAttribute("closePosition", position.get());
            model.addAttribute("closeGroup", group);
        }
        model.addAttribute("me", me);
        model.addAttribute("nav", nav.load(me));
        model.addAttribute("v", view);
        model.addAttribute("path", "/accounts/" + id + "/futures-roll");
        model.addAttribute("products", Product.values());
        model.addAttribute("cycles", Cycle.values());
        model.addAttribute("today", FuturesRollMarket.today());
        model.addAttribute("scope", scope);
        model.addAttribute("tab", activeTab);
        model.addAttribute("simplifiedSetup", simplifiedSetup);
        if ("setup".equals(activeTab) && simplifiedSetup) {
            var offers = service.setupOffers(view);
            Form draft = model.getAttribute("setupDraft") instanceof Form form ? form : null;
            if (draft == null) {
                draft = new Form();
                var existing = view.book().setup();
                var held = view.groups().stream().filter(candidate -> !candidate.positions().isEmpty()).findFirst().orElse(null);
                Product product = existing != null ? existing.product() : held == null ? Product.IC : held.group().product();
                Cycle cycle = existing != null ? existing.cycle() : held == null ? Cycle.MONTH : held.group().cycle();
                draft.product = product;
                draft.cycle = cycle;
                draft.price = existing == null ? offers.stream()
                        .filter(offer -> offer.product() == product && offer.cycle() == cycle)
                        .findFirst().map(FuturesRollService.SetupOffer::settlement).orElse(null) : existing.settlement();
            }
            model.addAttribute("setupDraft", draft);
            model.addAttribute("setupOffers", offers);
        } else if ("open".equals(activeTab) || "setup".equals(activeTab)) {
            Form draft = model.getAttribute("openingDraft") instanceof Form form ? form : new Form();
            if (draft.product == null) draft.product = Product.IC;
            if (draft.kind == null || draft.kind.exits()) draft.kind = Kind.OPEN;
            LocalDate today = FuturesRollMarket.today();
            if (draft.date == null || draft.date.isAfter(today)) draft.date = today;
            model.addAttribute("openingDraft", draft);
            model.addAttribute("openingContracts", market.contracts(draft.product, draft.date));
        }
        model.addAttribute("profit", switch (scope) {
            case "day" -> view.daily();
            case "month" -> view.monthly();
            default -> view.all();
        });
        return "accounts/futures-roll";
    }

    @GetMapping("/contracts")
    @ResponseBody
    public FuturesRollMarket.ContractChoices contracts(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
                                                      @RequestParam Product product,
                                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.requireAccount(me.getFamilyId(), id);
        return market.contracts(product, date);
    }

    @PostMapping("/contracts")
    @ResponseBody
    public FuturesRollMarket.ContractChoices refreshContracts(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
                                                             @RequestParam Product product,
                                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.requireAccount(me.getFamilyId(), id);
        var choices = market.refreshContracts(product, date);
        if (choices.quoteDate() != null) futuresEquity.refresh(me.getFamilyId(), id, me.getMemberId());
        return choices;
    }

    @PostMapping
    public String update(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
                         @ModelAttribute Form form, BindingResult errors, RedirectAttributes flash) {
        long family = me.getFamilyId();
        String returnTab = switch (form.action == null ? "" : form.action) {
            case "trade", "plan", "broker", "adopt", "deleteGroup" -> "records";
            case "preferences" -> "settings";
            case "refresh" -> form.revision == 0 ? "overview" : "settings";
            case "setup" -> "setup";
            case "open" -> "open";
            case "close" -> "close";
            default -> "overview";
        };
        try {
            if (errors.hasErrors()) throw new IllegalArgumentException("请检查日期、金额及手数格式");
            String message = "已保存";
            switch (form.action == null ? "" : form.action) {
                case "enable" -> service.enable(family, id);
                case "fund" -> service.fund(family, me.getMemberId(), id, form.revision, form.date,
                        form.amount, form.source, form.existing, form.outgoing);
                case "setup" -> {
                    service.saveSetup(family, id, form.revision, form.product, form.cycle, form.price);
                    returnTab = "overview";
                    message = "滚贴水配置已保存";
                }
                case "open" -> {
                    service.open(family, id, form.revision, form.product, form.cycle, form.trade());
                    returnTab = "overview";
                }
                case "trade" -> service.trade(family, id, form.revision, form.group, form.trade(), form.replaceId);
                case "close" -> {
                    service.closeEarly(family, id, form.revision, form.group, form.trade(Kind.CLOSE));
                    returnTab = "overview";
                    message = "已记录平仓成交";
                }
                case "deleteGroup" -> {
                    service.deleteGroup(family, id, form.revision, form.group, form.confirmDeletion);
                    message = "已删除误录的滚贴水仓位";
                }
                case "plan" -> service.plan(family, id, form.revision, form.group, code(form.contract), code(form.target),
                        form.deadline, form.date, form.lots, form.targetLots, sessions(form.sessions));
                case "broker" -> service.broker(family, id, form.revision, new BrokerDay(form.date, form.amount,
                        form.margin, form.available, form.orderMargin, form.whole, form.missingNetFunding));
                case "adopt" -> {
                    service.adopt(family, me.getMemberId(), id, form.revision, form.date);
                    message = "已根据券商结算单更新账户余额";
                }
                case "preferences" -> service.preferences(family, id, form.revision, form.whole, form.paused, form.amount);
                case "confirmOpeningBalance" -> {
                    service.confirmOpeningBalance(family, me.getMemberId(), id, form.revision, form.amount);
                    message = "已确认原有资金，余额会随合约行情更新";
                }
                case "refresh" -> {
                    service.view(family, id, Mode.SETTLEMENT);
                    int count = market.refresh(form.date, form.deadline);
                    boolean valued = futuresEquity.refresh(family, id, me.getMemberId());
                    message = (count == 0 ? "本次未获取新合约行情" : "已核对 " + count + " 个交易日的合约行情")
                            + (valued ? "，已核对账户估值" : "，保留已记余额");
                }
                default -> throw new IllegalArgumentException("此操作不可用");
            }
            flash.addFlashAttribute("flashOk", message);
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("flashErr", ex.getMessage());
            if ("open".equals(returnTab)) flash.addFlashAttribute("openingDraft", form);
            if ("setup".equals(returnTab)) flash.addFlashAttribute("setupDraft", form);
            if ("close".equals(returnTab)) {
                flash.addAttribute("group", form.group);
                flash.addAttribute("contract", code(form.contract));
            }
        }
        return "redirect:/accounts/" + id + "/futures-roll?tab=" + returnTab;
    }

    private static String code(String value) {
        return value == null ? null : value.strip().toUpperCase(Locale.ROOT);
    }

    private static List<LocalDate> sessions(String dates) {
        if (dates == null || dates.isBlank()) return List.of();
        if (dates.length() > 160) throw new IllegalArgumentException("请填写 6 个交易日");
        try {
            return java.util.Arrays.stream(dates.strip().split("[,，\\s]+"))
                    .map(LocalDate::parse).sorted().toList();
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("请按 YYYY-MM-DD 填写交易日");
        }
    }

    @Data
    public static class Form {
        private String action;
        private long revision;
        private String group;
        private String replaceId;
        private Product product;
        private Cycle cycle;
        private Kind kind;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate date;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate deadline;
        private String contract;
        private String target;
        private String sessions;
        private int lots;
        private int targetLots;
        private BigDecimal amount;
        private BigDecimal price;
        private BigDecimal fee;
        private BigDecimal index;
        private BigDecimal margin;
        private BigDecimal marginRate;
        private BigDecimal orderMargin;
        private BigDecimal available;
        private BigDecimal missingNetFunding;
        private Long source;
        private Long existing;
        private boolean outgoing;
        private boolean whole;
        private boolean paused;
        private boolean confirmDeletion;

        private Trade trade() {
            if (kind == null) throw new IllegalArgumentException("请选择成交类型");
            return trade(kind);
        }

        private Trade trade(Kind tradeKind) {
            BigDecimal reference = margin;
            if (marginRate != null) {
                if (product == null || price == null || marginRate.signum() <= 0
                        || marginRate.compareTo(BigDecimal.valueOf(100)) > 0 || margin != null) {
                    throw new IllegalArgumentException("请填写有效的保证金率");
                }
                reference = price.multiply(BigDecimal.valueOf((long) lots * product.multiplier))
                        .multiply(marginRate.movePointLeft(2)).setScale(2, java.math.RoundingMode.HALF_EVEN);
            }
            return new Trade(UUID.randomUUID().toString(), tradeKind, code(contract), date, lots, price, fee, index, reference);
        }
    }
}
