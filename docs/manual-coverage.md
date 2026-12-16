# 新手手册逐页核对 · #45

以 v1.45.10 为旧版基线。按控制器实际返回的页面、导航、管理侧栏、表单和页面内入口核对。72 个非片段模板中 70 个在用，末两项是历史模板。相同页面的参数和操作合并列出。另查了 23 项管理入口、手机抽屉和首页直达链接。

旧手册有 27 个章节，导读仍写 24。旧仓库手册把仪表盘收益限定在已关账月份，速查把逐笔支出写成必扣款，末尾又让人忽略划转。三处都可能导致重复记账或错误对账。新稿从第一张卡、第一次开周期开始，先核实收支和划转，再核对余额。

下表中「手册」指旧站内页，「场景」指 [怎么记](how-to-record.md)，「分析路径」和「月度流程」指旧 [仓库手册](how-to-use.md)。只列名、只有设计文档或按钮提示均不算有完整教程。「缺」表示在用户教程中未找到该任务的操作步骤。按能否找到入口、照做、验证结果和避免误操作来判断易读性。末列链接指向本次重写的手册，各章编号也可用于站内手册的页面锚点。

| 模板 | 入口 | 任务 | 旧教程 | 核对意见 | 对应章节 |
|---|---|---|---|---|---|
| `landing.html` | `/` | 首页 | 站内导读 | 标注 24 章，与目录不符 | [ch1](how-to-use.md#ch1) |
| `auth/login.html` | `/login` | 登录 | FAQ | 缺首次改密与失效排查 | [start](how-to-use.md#start) |
| `profile/password.html` | `/profile/password` | 修改密码 | FAQ | 缺站内改密路径 | [start](how-to-use.md#start) |
| `onboarding/index.html` | `/（未初始化）` | 首次引导 | README | 余额与收入顺序有歧义 | [ch1](how-to-use.md#ch1) |
| `error.html` | `/error` | 异常提示 | 缺 | 补保存失败后先查记录 | [start](how-to-use.md#start) |
| `help/how-to-use.html` | `/help/how-to-use` | 手册 | 站内导读 | 必修选修堆叠、旧版号 | [ch1](how-to-use.md#ch1) |
| `accounts/index.html` | `/accounts、/accounts/new` | 账户簿与添加向导 | 手册 01 | 漏期货、必填项说法旧 | [ch1](how-to-use.md#ch1) |
| `accounts/edit.html` | `/accounts/{id}/edit` | 编辑账户 | 手册 B9 | 只讲排除分析 | [manage](how-to-use.md#manage) |
| `accounts/detail.html` | `/accounts/{id}` | 流水、补本金与 CSV | 场景 4.8 | 缺余额联动和补记后检查 | [ch5](how-to-use.md#ch5) |
| `accounts/groups.html` | `/accounts/groups` | 分组 | 缺 | 补合并查看场景 | [manage](how-to-use.md#manage) |
| `accounts/order.html` | `/accounts/order` | 账户排序 | 缺 | 补按主理人排序与保存 | [manage](how-to-use.md#manage) |
| `accounts/delete.html` | `/accounts/{id}/delete` | 删除预演 | 缺 | 缺历史影响、划转处理与备份 | [trash](how-to-use.md#trash) |
| `admin/trash.html` | `/admin/trash` | 回收站 | 缺 | 缺恢复与清除区别 | [trash](how-to-use.md#trash) |
| `entry/index.html` | `/entry` | 收支、余额、划转和提交 | 手册 02、场景 | 缺已扣支出、补记、固定收支和撤销 | [ch2](how-to-use.md#ch2) |
| `admin/periods.html` | `/admin/periods` | 周期管理 | 手册 03 | 宽限已有，初建和强关风险不明 | [ch3](how-to-use.md#ch3) |
| `admin/fixed-flows.html` | `/admin/fixed-flows` | 固定收支列表 | 手册 01 | 只提贷款，缺到期确认 | [fixed](how-to-use.md#fixed) |
| `admin/fixed-flow-form.html` | `/admin/fixed-flows/new、/admin/fixed-flows/{id}/edit` | 设置固定收支 | 缺 | 补创建、改金额与起始期 | [fixed](how-to-use.md#fixed) |
| `expense/categories.html` | `/expense/categories` | 消费分类 | 手册 B8 | 缺创建路径和历史影响 | [cats](how-to-use.md#cats) |
| `expense/category-delete.html` | `/expense/categories/{id}/delete` | 分类搬家 | 缺 | 补删除前检查 | [cats](how-to-use.md#cats) |
| `expense/import.html` | `/expense/import` | 账单导入 | 手册 A6 | 需强调逐行账户、余额和撤销 | [a6](how-to-use.md#a6) |
| `holdingimport/import.html` | `/entry/import/{accountId}` | 持仓截图 | 手册 A1 | 缺失败与空持仓区别 | [a1](how-to-use.md#a1) |
| `holdingimport/detail.html` | `/entry/import/{importId}/detail` | 导入详情 | 缺 | 补查看结果 | [a1](how-to-use.md#a1) |
| `stock/holdings.html` | `/accounts/{accountId}/holdings` | 持仓列表 | 手册 A4 | 缺成本与收益口径 | [a4](how-to-use.md#a4) |
| `stock/holding-new-auto.html` | `/accounts/{accountId}/holdings/new-auto` | 自动估值 | 手册 A4 | 补市场和代码复核 | [a4](how-to-use.md#a4) |
| `stock/holding-new-manual.html` | `/accounts/{accountId}/holdings/new-manual` | 手填持仓 | 场景 4.9 | 补单价与市值区分 | [a4](how-to-use.md#a4) |
| `stock/holding-new-cash.html` | `/accounts/{accountId}/holdings/new-cash` | 账户内现金 | 手册 A4 | 补多币种和本金变动 | [a4](how-to-use.md#a4) |
| `stock/holding-new-metal.html` | `/accounts/{accountId}/holdings/new-metal` | 贵金属 | 手册 A5 | 需核对单位 | [a5](how-to-use.md#a5) |
| `stock/holding-order.html` | `/accounts/{accountId}/holdings/order` | 持仓排序 | 缺 | 补出现条件 | [a4](how-to-use.md#a4) |
| `stock/fund-new.html` | `/accounts/{accountId}/holdings/new-fund` | 场外基金 | 缺 | 补份额与货基金额 | [fund](how-to-use.md#fund) |
| `stock/fund-convert.html` | `/accounts/{accountId}/holdings/{hid}/to-nav` | 改为按净值估值 | 缺 | 补避免重复建仓 | [fund](how-to-use.md#fund) |
| `accounts/futures-roll.html` | `/accounts/{id}/futures-roll` | 期货与滚贴水 | 缺 | 缺权益、成交、换月和结算核对 | [futures](how-to-use.md#futures) |
| `admin/broker.html` | `/admin/broker` | 券商同步 | 手册 A2、券商向导 | 凭据有专文，补绑定顺序 | [a2](how-to-use.md#a2) |
| `broker/link.html` | `/accounts/{accountId}/broker` | 关联券商 | 手册 A2 | 补同步结果与重复持仓 | [a2](how-to-use.md#a2) |
| `broker/opend-wizard.html` | `/admin/broker/opend` | 富途网关 | 手册 A3、券商向导 | 补自检、手动验证边界 | [a3](how-to-use.md#a3) |
| `help/broker-sync.html` | `/help/broker-sync` | 凭据向导 | 券商向导 | 已有分平台步骤，标明需登录 | [a2](how-to-use.md#a2) |
| `dashboard/index.html` | `/dashboard` | 家庭仪表盘 | 手册 04、月度流程 | 误称收益只看已关账期，漏目标进度与预计月份 | [ch4](how-to-use.md#ch4) |
| `lens/index.html` | `/lens` | 资产透视 | 手册 B3 | 可沿用下钻，补重置 | [b3](how-to-use.md#b3) |
| `lens/tags.html` | `/lens/tags` | 打标与穿透 | 手册 B1、B2 | 补未分类与穿透覆盖 | [b1](how-to-use.md#b1) |
| `reports/index.html` | `/reports` | 报表与观察期 | 分析路径 B 至 F | 缺封板、趋势与观察月区别 | [reports](how-to-use.md#reports) |
| `reports/one-off.html` | `/reports/expense/one-off` | 一次性支出明细 | 手册 B8 | 缺查看路径 | [b8](how-to-use.md#b8) |
| `reports/refinance.html` | `/reports/refinance` | 提前还贷 | 手册 C4 | 需说明输入与假设 | [c4](how-to-use.md#c4) |
| `checkup/family.html` | `/checkup` | 家庭体检 | 手册 C1 | 补无需 AI 的检查路径 | [c1](how-to-use.md#c1) |
| `checkup/account.html` | `/checkup?account={id}` | 单账户体检 | 手册 C1 | 缺从建议回查余额的方法 | [c1](how-to-use.md#c1) |
| `admin/analysis.html` | `/admin/analysis` | 范围与偏好 | 手册 B9 | 补全量和可调整对比 | [b9](how-to-use.md#b9) |
| `admin/analysis-template.html` | `/admin/analysis/template/new、/admin/analysis/template/{id}/edit` | 分析模板 | 手册 B9 | 缺预览与保存 | [b9](how-to-use.md#b9) |
| `goals/index.html` | `/goals` | 目标列表 | 手册 C3 | 漏新增指标、详情与预估 | [c3](how-to-use.md#c3) |
| `goals/new.html` | `/goals/new` | 选择目标类型 | 手册 C3 | 需解释四类选择 | [c3](how-to-use.md#c3) |
| `goals/new-education.html` | `/goals/new/education` | 子女教育 | 仅列名 | 补参数与检查 | [c3](how-to-use.md#c3) |
| `goals/new-emergency.html` | `/goals/new/emergency` | 应急储备 | 仅列名 | 补月数和基数 | [c3](how-to-use.md#c3) |
| `goals/new-custom.html` | `/goals/new/custom` | 自定义目标 | 手册 C3 | 缺期限与指标方向 | [custom](how-to-use.md#custom) |
| `goals/detail.html` | `/goals/{id}` | 目标进度与预估 | 手册 C3 | 缺预计日期、月报与预警 | [custom](how-to-use.md#custom) |
| `goals/edit.html` | `/goals/{id}/edit` | 编辑目标 | 缺 | 补修改和归档 | [custom](how-to-use.md#custom) |
| `goals/retirement.html` | `/goals/retirement/new、/goals/{id}/retirement` | 退休生活账 | 仅列名 | 缺范围、净额、迁移与恢复 | [retire](how-to-use.md#retire) |
| `ask/index.html` | `/ask` | 超级 Agent | 配置指南 | 缺实际提问与来源核对 | [ask](how-to-use.md#ask) |
| `admin/ai-access.html` | `/admin/ai-access` | 模型、Agent、授权 | 模型指南 | 补可选配置、测试保护和隐私 | [ai](how-to-use.md#ai) |
| `admin/index.html` | `/admin` | 管理总览与更新 | README | 缺手机切换和版本检查 | [admin](how-to-use.md#admin) |
| `admin/family.html` | `/admin/family` | 家庭设置 | 缺 | 补名称、标识与偏好 | [family](how-to-use.md#family) |
| `admin/members.html` | `/admin/members` | 成员 | FAQ | 补临时密码、主理人与停用 | [family](how-to-use.md#family) |
| `admin/account-templates.html` | `/admin/account-templates` | 账户模板 | 手册 01 | 未说明只读 | [d2](how-to-use.md#d2) |
| `admin/metrics.html` | `/admin/metrics` | 指标设置 | 手册 D2 | 补隐藏后找回 | [d2](how-to-use.md#d2) |
| `admin/product-categories.html` | `/admin/product-categories` | 产品类目 | 手册 D2 | 纠正可随意改基准的说法 | [d2](how-to-use.md#d2) |
| `admin/cash-flow-categories.html` | `/admin/cash-flow-categories` | 现金流类别 | 缺 | 与自建消费分类混淆 | [cats](how-to-use.md#cats) |
| `admin/calc-tweaks.html` | `/admin/calc-tweaks` | 数值阈值 | 手册 B8 | 旧菜单名，需说明支出开关 | [d2](how-to-use.md#d2) |
| `admin/appearance.html` | `/admin/appearance` | 显示与外观 | 缺 | 补字号、隐私和设备差异 | [admin](how-to-use.md#admin) |
| `admin/notification.html` | `/admin/reminders` | 提醒与支出方式 | 手册 02、短信指南 | 菜单改名，补保存与核验 | [remind](how-to-use.md#remind) |
| `admin/fx.html` | `/admin/fx` | 汇率维护 | 手册 D1 | 补缺汇率与查看币种区别 | [d1](how-to-use.md#d1) |
| `admin/integrations.html` | `/admin/integrations` | 数据源 | 配置指南 | 区分行情、券商和模型 | [sources](how-to-use.md#sources) |
| `admin/backup.html` | `/admin/backup` | 备份与导出 | 手册 D3、FAQ | 区分立即备份、导出和恢复 | [d3](how-to-use.md#d3) |
| `admin/audit.html` | `/admin/audit` | 审计日志 | 手册 D3 | 补按操作查错 | [audit](how-to-use.md#audit) |
| `admin/reconcile.html` | `/admin/reconcile` | 账目对账 | 缺 | 补只读核查步骤 | [audit](how-to-use.md#audit) |
| `home.html` | `无` | 历史首页 | 退役 | HomeController 仅返回 landing、引导或重定向 | 退役 |
| `goals/new-retirement.html` | `无` | 旧退休新建页 | 退役 | 原链接重定向至生活账 | 退役 |

## 页内入口与辅助路由

- 报表的账期弹窗、支出明细和一次性清单分别见 [封板与趋势](how-to-use.md#reports) 和 [支出](how-to-use.md#b8)。仪表盘内嵌的资产透视和独立页共用 [B3](how-to-use.md#b3)。
- [账户详情](how-to-use.md#ch5) 导出单账户 CSV，[备份](how-to-use.md#d3) 导出全家 CSV 包，[退休](how-to-use.md#retire) 导出计划。下载和预览不另计为页面。
- [截图导入](how-to-use.md#a1)、[基金检索](how-to-use.md#fund)、[行情与合约](how-to-use.md#futures)、[问答抽屉和提示词](how-to-use.md#ask) 中的局部刷新、状态轮询和流式回答随所在功能说明。服务健康、清单、机器调用接口和提交动作不列作页面。
- 旧入口 `/my-todos` 前往仅看我的填报，`/admin/accounts` 前往账户簿，`/goals/new/retirement` 前往新退休计划。旧手册的 ch1–ch5、a1–a6、b1–b9、c1–c4、d1–d3 锚点保留。
- 专项资料继续由 [部署](../deploy/README.md)、[FAQ](faq.md)、[数据源](configuration.md)、[短信](aliyun-sms-setup.md)、[模型](llm-api-keys-setup.md)、[券商](broker-sync-guide.md) 维护。核对范围为账房的配置入口和操作，第三方网站、交易或真实模型效果不在演示范围内。
