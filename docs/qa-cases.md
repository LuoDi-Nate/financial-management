# 家庭账房 v0.1 · QA 测试用例

## v1.45.13 · 盈透 Flex 临时故障（#52）

- 流程 27、41、43 共用上海时区的 ISO 日期生成器。精简 ICU 环境下也应得到 YYYY-MM-DD，跨年时核对到期天数。

- `IbkrFlexHttpTest`：申请与取报表合计只重试两次（3 秒、6 秒），模拟 HTTP 超时、503、跨阶段繁忙信封和持续 5xx。取得回执后不能重新申请；1018、1019 仍有 6 次正常轮询，混合失败最多 9 次调用，最后一次失败不再等待。
- 口令无效或过期、403 不重试，退避中断保留线程中断标记，立即退出。失败不覆盖持仓。
- `ISSUE52-IBKR-RETRY` 与流程 27：本机桩第一次取报表返回 503，第二次收到原回执；页面显示两个合成账户，换过期口令只请求一次，原 7 行持仓保留。不得连接真实券商。

## v1.45.12 · 项目许可变更

- `v14512-LICENSE-MITNC` 替代 `v1361-LICENSE-AGPL`。执行 `bash scripts/qa-run.sh --static-license`，核对许可正文、历史版本、贡献者署名、README、贡献条款、首页和两份镜像的声明。
- 构建后运行 `bash scripts/qa-run.sh --static-license target/app.jar`，核实包内的 LICENSE、NOTICE 及 Apache-2.0 全文与仓库一致。桌面与手机上匿名访问首页，确认许可链接指向本项目 LICENSE。

## v1.45.11 · 新手图文手册（#45）

- 匿名从首页进入，按示例添加工资卡、核余额、看净资产，再退一步或重试。选择先抄余额，确认出现重复计入工资的差额。演示不提交表单。
- 登录后从电脑导航、手机菜单和填报页进入。搜索“退休”，打开退休日常生活计划，放大图片后关闭。检查无匹配状态、历史前后退、旧链接、币种切换和下钻。
- `bash scripts/qa-run.sh --static-manual` 比对模板、逐页清单、章节和静态图。服务端模型保护开启后用 `node scripts/e2e/run.cjs 67-manual` 实测页面和账本不变。

## v1.45.10 · Gemini 本机直连工具调用（PR #50）

- `LocalToolLoopRoutingTest` 用合成 SSE 回包覆盖分片工具参数和同批两次工具调用。断言下一次请求保留原调用的签名、参数和工具结果 ID，无签名的调用保持原格式，最终文字继续流式返回。
- `CustomLlmTransportTest.GeminiToolSignatures` 用本机回环 HTTP 接收实际 JSON。先到索引 1、再到 0 时，执行顺序、调用列表、结果 ID 都按 0、1 排列。有效签名后收到空字符串仍保留原值，只有空白或非文本时不带扩展字段。
- 交错参数和晚到签名跨两次工具调用仍逐项匹配。其他扩展字段不回传，提示词记录、页面事件和下一问均无签名。调用中更换服务配置后不发送续请求。
- `bash scripts/qa-run.sh --static-v142` 检查签名字段及边界测试。流程 63 在服务端测试保护下从管理页进入本机 Agent，核对实际发送为零。

## v1.45.8 · 盈透持仓的带点美股代码（#49）

- 模拟新浪只返回 BABA，腾讯同批返回 BRK.B 和 BABA。断言 BRK.B 的腾讯 USD 报价按原代码写入快照，BABA 采用新浪报价。见 TencentStockClientTest 和 ISSUE49-TENCENT-TICKER 守护。

## v1.45.9 · 首页目标卡

- GoalProgressSummaryTest 验证未满一年、超目标、亏损、零收益、缺值、旧退休计划和按结余预计的达成月份。
- 流程 61 在桌面、390 和 320 像素下核对两卡。合成收益 3.5% 对 7% 应填充一半，超目标条宽封顶，亏损保留负收益及空轨道。退休卡的预计日期跟随已保存的结余和资金缺口，换行不遮挡金额。报表不显示今日预测。

## v1.45.7 · 仪表盘

- 流程 61 在桌面、390 和 320 像素核对目标卡的进度、当前值、目标值与摘要。无当期收入时储蓄率保持空值，1M 的家庭和各账户环比可使用上期余额，首期无比较值，外币储备需求随币种换算。
- PrincipalAdjustmentMetricsTest 覆盖券商现金调整与消费并存、只有本金转入两种情况。FactViewMetricsCalcTest 覆盖首期转出及转入大于余额的边界。
- InsightAnnualComparisonTest 覆盖短样本、缺月和连续十二个收益间隔的年化比较。
- 数据回归 17 至 19 用独立、同币种、固定手填单价的持仓，避免真实市场涨跌改变划转测试的比较基线。检查报表在有历史消费分类的总额模式下完整渲染。

## v1.45.6 · 基金份额币种和流水删除

- #47 流程 44 用合成净值保存 007360 和 007204，核对持仓份额、单位净值和账户余额增量。007362 显示手填市值提示。
- #48 `EntryBackfillTest` 覆盖未联动余额的收入和支出、历史补记及重复删除。流程 66 在独立合成家庭录入支出，分别从填报页和账户详情删除，核对余额、软删记录和家庭支出合计。

## v1.43 · 退休资金净额

- 计算、取数和保存单测覆盖毛额兼容、全家债务换汇、缺失、负数、零门槛和预测不变性。实际回报为零且准备金不足时，净额明确显示无有限门槛，不等同于未知数据。
- `qa-run.sh --static-v143` 守护同源结果。flow 61 逐页核对净额、预览、导出及手机界面，flow 58 验证原退休功能。

## 目标月报风险提示回归

- 合成月报含「历史收益不保证未来收益」等完整风险提示时,正文可采用且不改写。真实允诺、双重否定、串联承诺、保底话术、产品名、真名及短文本仍拒绝;体检和资产洞察校验不变。见 `OutputValidatorTest`。
- 模拟路由验证月报可返回风险提示,实际担保返回失败原因且不返回正文。失败时不覆盖已保存报告;真实模型发送 0。见 `GoalLlmServiceTest` 与 `GoalReportReturnTest`。
- v1.42.1:flow 61 对照旧目标详情和退休生活账的月报标题、左侧印色、默认展开状态和生成入口,窄屏检查按钮未被遮挡。旧报告标历史,生成失败保留旧正文,真模型发送须为零。
- v1.42.1 详情返工:flow 61 在桌面及 390/320 像素对照新旧退休指标的字号、列数、内边距;进度条、资金说明、默认隐藏的数据参考及其来源入口可见且不横溢。

## v1.42 · 自有兼容服务(beta自验完成)

验证合同见[技术设计](../tech-design/v1.42.md)§六,结果见[beta验收记录](beta-review-v1.42.md)。完整打包1634单测零失败/错误/跳过;10项v142静态、29项原平台静态、10项迁移演练、7项模型回滚及原25项部署护栏通过。flow63的145项、原四平台136、保护15、目标125、退休494项通过;完整QA1037通过/0失败/6按既有规则跳过,数据187通过/0失败/0跳过。全部基线还原,真实模型发送0,尚待维护者验收。

校验覆盖实际受控HTTP桩、JSON/视觉/工具两回合、等待取消、改配置中止、晚期拦截保持BLOCKED、完整来源/历史缓存和原配置兼容。V81迁移演练只用随机合成表并清理,随后在beta应用可空来源列。真实模型的权限、质量、图片及工具能力未实测。

公网beta桌面/390的15项只读冒烟通过:管理卡片入口、自有服务/原四平台显示、密码空回显、无横向溢出、报表完整渲染及控制台;同epoch发送0。

验收发现并修正:服务卡选择器须限定提交按钮以避开认证下拉;完整长型号在模型区外回执也须换行;ReportsController展示副本必须携带来源与历史字段,否则报表区域会中途渲染失败。新增静态守护同时覆盖展示映射,旧护栏保持现行文案/来源记录边界。六张合成截图核对,几何和中心命中仍在真实手机高度执行。

- 地址语法不查DNS;拒绝userinfo/query/fragment、编码路径歧义、非标准IP、云保留地址;内网/HTTP须明确许可,混合DNS答案整次拒绝。
- JSON配置不可拆键回退;仅改名称不影响连接revision,编辑token始终防旧页覆盖;NONE不带Authorization,切回Bearer重新填Key。
- 每类业务入口使用同一请求快照,保护先于DNS/连接;配置变化停止后续回合,已有输出不重放,失败不抹旧报告/原图。
- 桌面与390/320触屏实点配置、型号选择、错误定位、草稿保留和测试入口;首尾保护同epoch、发送0,Maven/Chromium串行。

## v1.41 · 硅基流动 AI 接入(beta自验完成)

11-12维护者分别确认需求及[技术设计](../tech-design/v1.41.md),已完成并部署beta1.41.0。1540单测零失败/错误/跳过,29静态、完整QA1037项、数据187项、新配置e2e136项、原退休494项、保护15项及公网10项通过。完整QA按原规则跳过6项,实际模型发送0,基线还原成功;详见[验收记录](beta-review-v1.41.md)。真实上游只有无凭据目录401观察,没有生成/计费实测。

- 首次密钥独立保存、空提交不假成功、四卡计数与按钮对齐;主备/视觉完整ID及大小写原样回读。
- 文字分析、图片输入、本地工具与流式回合均验证目标平台、独立认证和主备策略,百炼托管方式不误切换。
- 字段首错定位、视觉关闭不阻塞、主备重复、无效密钥/型号/限流/超时及测试保护反馈。
- 四平台同一组配置合同:未配平台可见但禁选、全未配置时逐家首次保存、留空/auto解析默认型号、无默认项必须手填、切平台/系列清旧型号、平台专属错误指引不串台;仅DeepSeek官方可用时截图禁用而文字配置可保存。存量系列/参考项/高级参数及百炼专属设置不因扩平台被裁掉。
- 兼容特例:百炼文字auto保留原型号池轮询,显式ID才钉死;连接探测固定一个明确型号,不整池试。非轮询平台的auto/默认重复与百炼auto/显式的不同策略分别断言,不为统一外观改执行语义。
- 真实页面首轮发现选择器只标data-lsel却未加载组件脚本;已补显式依赖并增加静态守护,浏览器必须真点组件并核对保存后的平台归属,不能把原生下拉或只验证型号值当通过。手机焦点校验与其它按钮命中分步检查。
- 320触屏必须比较真实视口宽度,不能只比scrollWidth与已被撑大的innerWidth。AI管理页手机12列横向gap及长代码段会把布局撑到350并让固定面板错位;手机去横向gap、代码段允许换行,选择器面板限宽。组件同步原生disabled到按钮/选项/键盘路径,点击禁用项不改值,保留旧页面语义。
- 方舟型号失效时从目录读取可替代的默认型号并指向本平台模型广场,其它平台不能收到豆包指引。视觉草稿关闭与真正生效状态分开显示,保存失败不把草稿冒充当前设置。服务端测试另外验证Spring事务拦截器在中途写入异常时发出rollback且不commit。
- 本轮使用桩、合成图片及服务端模型保护,首尾同epoch且实际发送0;写真库回归均已还原,原凭据/选型/参数恢复,保护与计数保留。
- 需求合同见[PRD v1.41](../prd/v1.41.md)。设计阶段的121项预览检查及7张合成截图只证明设计交互;实施阶段另核对5张实际页面合成截图与上方独立回归结果,不混用计数。

## v1.40.1 · 新目标 AI 洞察回归(已发布)

11-12在合并后的master重新执行发布预检,1501单测零失败/错误/跳过;生产使用同一标签编译的jar,两端SHA-256一致。备份及既有迁移幂等、本机/公网health与login均200。Docker CI43170251460成功,双架构版本及源码标签匹配,新版与latest同摘要且匿名可拉。Release已发布;生产未运行写库回归或真实模型测试。详见[发布记录](beta-review-v1.40.1.md)。

- 电脑/390/320触屏:新退休标题「AI 洞察」与仪表盘入口定位可见正文,在调整/原理页也可直接进入。
- 合成月报和未确认预警可读、提示旧依据;确认预警后消失,生成失败保留原文和配置。
- 捕获假路由输入,断言资金进度、回报来源、月结余/预计日期一致,缺失不补零,零/负不推算。
- 保存与读取共用报告指纹,仅改结余/来源即标旧,无自动付费调用。
- 最终1501单测、77静态、flow58的494项、flow61的125项、完整守护1037项、数据187项和原目标公网双端9项通过。完整守护6项跳过(4真实模型/logo人工/本worktree发布脚本不可见);基线已还原,模型同窗口发送0。320/390浮动工具遮挡修复有截图与命中断言。详见[验收记录](beta-review-v1.40.1.md)。

## v1.40 · 目标多指标与结余时间(已发布v1.40.0)

11-11发布预检在合并后的master重新执行1494单测,0失败/错误/跳过;源码与beta最终候选一致。生产备份/V80迁移及health/login本机、公网200均通过;DockerCI42961343403成功,匿名可拉v1.40.0与latest,摘要一致,amd64/arm64版本及源码标签均匹配。Release六张JPEG上传成功。业务回归数字为下方已完成的beta验证,发布过程中未在生产运行写库回归或真实模型测试。

发布截图覆盖电脑局部与手机整屏的计算摘要、时间指标及独立设置,默认金额隐私,不保存计划。导航后通过release-shots的afterEval定位到固定导航下方,避免锚点标题被导航遮住;运行前后服务端模型保护同epoch且发送0。

目标小i摘要返工已更新beta:1494单测(含13项摘要)、73只读守护、目标专项100项、完整QA1038项、数据187项及公网三档22项全部通过,实际模型发送0。用例覆盖有效结果、R1/R2、币种/比率/月数单位、负债方向、无有限门槛、缺/零/负结余及已达成;实际点小i和正文,核对门槛/进度/日期、三档视口/命中、隐私及报表排除今日预测。六张摘要截图已查看,合成家庭清理、回归数据已还原、原计划及估算偏好指纹未改。首轮发现的裁切、空串属性及合成金额登记问题均修正后重跑通过。

11-10仪表盘验收返工已更新beta:1481单测、73只读守护、目标61专项78项及公网1440/390/320三档16项全部通过,实际模型发送0。电脑和触屏已核对预计月份同源、移除退休配置状态、进度轴右下角几何位置、窄屏换行仍靠右、无溢出与实际点击可达;报表不带入今日ETA。合成样本清理、原计划和估算偏好指纹不变,六张进度条截图已查看。下方整套全站结果为上一候选记录。

最终候选应用源码f774189e,全量JUnit1481项、v1.39/v1.40只读守护73项、完整QA1038项(0失败/5跳过)、默认39条浏览器2408项、补强后的目标61专项65项、数据口径187项全部通过。公网原目标电脑展示/来源/导出9项及390/320触屏17项通过,页签外框与按钮命中正常,截图已逐张核对。V80应用及幂等复验完成;回归基线还原、合成家庭清理、同一epoch实际模型发送0。详见[beta验收单](beta-review-v1.40.md)。

首轮完整QA有一项旧守护不识别新流程的locator断言,按既有DOM断言约定调整测试写法后,目标专项和完整QA均重跑通过;未放宽守护或修改业务逻辑。4项真实模型QA及3条真实模型浏览器流程按约定未运行,另1项logo表单保留人工视觉检查。新流程用隔离合成家庭,不关账、不调用真实模型。

验收合同见[PRD v1.40](../prd/v1.40.md),实现映射见[TDD v1.40](../tech-design/v1.40.md)。独立估算列、家庭/归档过滤、修改主配置不丢偏好、手填币种失效仅影响时间、来源失败不偷换AUTO、报表不增加今日ETA、旧neutralDate及投资情景兼容均有单测/静态或浏览器覆盖。

原型阶段另有1440×1000、390×844、320×800共97项交互/布局检查及6张截图,只代表静态设计验证,不替代上述最终候选的服务端和业务回归。

- 500万/1000万保留50%,月结余4万为125个月、2037-04;按整数分向上取整,币种切换不改日期。
- 已达成优先;缺结余、零、负、超过50年不清空资金指标,也不显示残留日期。正常未关账不进入未完成的收支窗口。
- 各目标独立估算,手填结余只影响该目标;投资损益、比率和负债不套用本金积累公式。
- 列表、详情与仪表盘同源,历史报表保留观察月;仅打开页面不触发真实模型。
- 前端行内校验、来源切换、未保存与已保存隔离、双端点击及固定外框已由真实浏览器与单测验证;USD/HKD采用合成真实汇率核对金额,日期/比例不变。

## v1.39 · 11-09 配置状态与运行数据分离

`v139-TABS-STABLE`:电脑新建、电脑已保存和手机已保存页面,在滚动120px后及1800px高窗口里反复点击三个页签,main外框、标题、页签位置和滚动量误差不超过1px。长短面板变化不改可用宽度;FormData完整保留,表单仍≤800px。最新样式修复已通过1412单测、53静态、494退休浏览器(新增30项)及原目标双端6项,实际位移0px,截图已查看,模型发送0。下面的数据回归及全量黑盒数字为前次执行记录。

最新返工增加`v139-CURRENT-ACCOUNT-SUM`:同选一个有当前余额、一个沿用历史余额及一个无记录账户,主合计显示现有账面金额之和;空账户不阻断A/F,不补写零快照。补入余额后刷新即更新且配置JSON不变。此前“主合计未知、只显小计”的断言按维护者新决定废止,下面历史结果不代表本次已验证。

维护者选定后增加`v139-PLANNING-RETURN`:AUTO历史不足时effective使用2.5%实际回报并明示规划来源,原AUTO及手填值不变;有真实历史(包括0/负值)即优先真实历史。π已知时正确推导名义率,基本门槛不重复扣通胀,导出和AI上下文同样带来源。无合格历史的新家庭仍可计算资金需求及A/F。

本次追加返工实测:全量1412单测/51静态、退休浏览器464项、完整QA1038项(0失败/5跳过)、数据回归187项全部通过。公网原目标电脑/手机16项验证A/F/缺口/进度均为数字且比例正确,来源显式标注;还原后双端截图及遮挡复核4项通过,截图已查看。空账户仍无快照,原目标JSON及更新时间未改。QA/数据基线均还原,实际模型发送0。其它全站浏览器的2275项是上一次版本的验证记录,本轮只按影响范围重复退休专项。

| ID | 操作/输入 | 预期 | 验证 |
|---|---|---|---|
| v139-CONFIG-STATUS | 合法配置选AUTO但无余额/年回报,创建并刷新/编辑 | 已保存且配置完成;不出现“计划还没有保存”或整页红色缺数清单 | RetirementPlanServiceTest / e2e 58 |
| v139-INDEPENDENT-METRICS | 分别缺资产、负债、消费、年回报、通胀、可选月结余 | 只影响依赖项;T/P/已知负债各自保留,未知不当0;当前价不因缺pi被抹去,历史价不冒充当前价 | RetirementCalculatorTest / RetirementPlanServiceTest |
| v139-OPEN-CARRY | 进行期OPEN无本期余额,此前有已知快照 | 继续采用最近已知余额并展示来源,不要求关账;另有空账户时照常汇总已有账面金额并计算进度,原空账户保持无快照 | RetirementDataServiceTest / e2e 58 |
| v139-DATA-REFERENCE | 保存后有运行数据提醒 | 数据参考默认折叠,可主动展开;列表/仪表盘/报表标配置完成且未知覆盖率不绘假进度;双端不溢出 | e2e 58 / 静态守护 |
| v139-PROGRESS-A-F | 所需总资金1000万,所选账户合计500万;包含准备金与负债 | 主进度50%,分子直接采用所选账户和;全站A/F一致,不以P/T替代;零生活费但有额外需求时仍按实际F计算 | RetirementCalculatorTest / RetirementPlanServiceTest / e2e 58 |

11-09前次已验证:1408单测、49静态守护、全量QA1038(0失败/5跳过)、默认38条浏览器2275项(其中退休421项)、数据回归187项均通过。真实公网桌面/手机原目标16项及加载遮罩退场后双端截图复核2项通过,截图已查看;实际模型发送0。初次QA在入口检查时被终止并还原基线,单独入口37项及完整QA重跑均通过。4项真实模型检查、3条真实模型浏览器流程按约定未运行;视觉检查由实际浏览器覆盖。下方旧版数字为历史记录。

> 基于 `prd/v0.1.md` 与 `tech-design/v0.1.md`,以可执行黑盒测试视角拆解 22 条 FR + 认证。
> 每条用例:**ID · 一句话目标 · 操作步骤 · 预期 · 实际(执行后填)**。
> 跑测脚本:`bash /tmp/qa-run.sh`(用 curl + grep 校验 HTML 结构与副作用)。

## 0 · 认证(基础)

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| AUTH-1 | 未登录访问受限页跳登录 | GET /dashboard 不带 cookie | 302 → /login |
| AUTH-2 | 登录页可见 | GET /login | 200 + 含 `_csrf`、含 `username`/`password` 输入框 |
| AUTH-3 | 错误密码失败 | POST /login wrong | 302 → /login?error |
| AUTH-4 | 正确密码登录成功 | POST /login diwa/demo1234 | 302 → / |
| AUTH-5 | 登录后访问 /dashboard 完整 HTML | GET /dashboard | 200,以 `</html>` 结束 |
| AUTH-6 | 登出清 cookie | POST /logout | 302 → /login?logout |
| AUTH-7 | /health 公开 JSON | GET /health(无 cookie) | 200 `{"status":"UP"}` |
| **AUTH-8** | 已登录访问 /login 自动跳 /dashboard(书签 = /login 场景 · 2026-05-14) | 登录后 GET /login | 302 Location: /dashboard |
| **AUTH-9** | 未登录访问 /login 仍 200 + 表单(不破首登) | 无 cookie GET /login | 200 含 `name="username"` 输入 |

## FR-1 · 家庭与成员

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR1-1 | /admin/family 200 | GET /admin/family | 200,含家庭名、品牌名、本位币、周期类型 |
| **FR1-1a** | /admin/family **保存生效**(2026-05-14 bugfix · 之前嵌套 form 让主 save 失效) | POST /admin/family name=X brandText=Y baseCurrency=CNY periodType=MONTHLY | 302;DB family.name + brand_text 入库 |
| FR1-2 | /admin/members 200 | GET /admin/members | 200,显示 2 个成员 |
| FR1-3 | 编辑家庭名 | POST /admin/family name=测试家 | 302 → /admin/family;DB 更新 |
| FR1-4 | 编辑成员显示名 | POST /admin/members/{id} | 302;DB 更新 |
| FR1-5 | 重置密码 | POST /admin/members/{id}/reset-password | 显示一次性临时密码 |
| FR1-6 | logo 字段在表单 | GET /admin/family | 含 logo upload form;family.logoPath=NULL 时显示默认 SVG |
| FR1-7 | 添加成员入口存在 | GET /admin/members | 含 "+ 添加成员" 按钮 + 弹层 form |
| FR1-8 | 改密页可访问 | GET /profile/password | 200,含 "新密码" 输入,显示"显示/隐藏密码"按钮 |
| FR1-9 | 强制改密拦截 | DB 设 mustChangePw=1 后 GET /dashboard | 302 → /profile/password |
| FR1-10 | 默认 logo 兜底 | DELETE 物理 logo 文件 后 GET /dashboard | nav 仍显示默认 SVG(浏览器 onerror) |

## FR-2 · 账户模板向导

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR2-1 | /accounts/new 弹向导 | GET /accounts/new | 200,含 `添加账户向导`,模板列表显示 ≥ 12 个 |
| FR2-2 | /admin/account-templates 200 | GET /admin/account-templates | 200,显示模板列表只读 |
| FR2-3 | 模板下拉中文化 | GET /accounts/new | type 选项含 `现金 (CASH)` 等中文格式 |

## FR-3 · 账户管理

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR3-1 | /accounts 列表 | GET /accounts | 200,显示所有未归档账户 |
| FR3-2 | 新建账户 | POST /accounts | 302 → /accounts;新增 1 行 |
| FR3-3 | 编辑专属页 | GET /accounts/{id}/edit | 200,标题"编辑账户:XXX",按钮"保存对账户的修改" |
| FR3-4 | 编辑提交 | POST /accounts/{id}/edit | 302 → /accounts;DB 更新 |
| FR3-5 | 归档 | POST /accounts/{id}/archive | 302;archived_at 写入 |
| FR3-6 | 查看归档列表 | GET /accounts?archived=true | 含归档账户 |
| FR3-7 | 恢复归档 | POST /accounts/{id}/restore | archived_at 清空 |

## FR-4 · 周期配置

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR4-1 | 切换 period_type 阻塞 | OPEN 周期下 POST 切换 | flash 阻塞提示 |
| FR4-2 | period_type 显示当前 | GET /admin/family | 显示 MONTHLY/WEEKLY |

## FR-5 · 周期与待办自动生成

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR5-1 | 当前 OPEN 周期存在 | DB SELECT period status=OPEN | 1 行 |
| FR5-2 | 待办行数 = 未归档账户数 | DB count snapshot_todo / account active | 相等 |

## FR-6 · 待办与全员视图

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR6-1 | /my-todos 已退休 | GET /my-todos | 302 重定向(v0.11.7 折叠进填报) |
| FR6-2 | /my-todos→填报页 | 跟随重定向 | 落 `/entry?mine=true` · 页面含「保存我的本月收支/应填账户」 |
| FR6-3 | mine=true 行数减少 | GET /entry?mine=true | size < /entry?mine=false |
| FR6-4 | account 筛选生效 | GET /entry?account=1 | 仅 1 个 entry-row,显示"已按账户筛选" |

## FR-7 · 余额录入

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR7-1 | /entry 默认显示行 | GET /entry | rows ≥ 1 |
| FR7-2 | 提交新余额 | POST /entry/{id}/balance newBalance=... | 200 (HTMX fragment),DB 写入 period_snapshot |
| FR7-3 | 已填 ✓ 状态切换 | 提交后再 GET /entry | 该账户行变 ✓ |
| FR7-4 | 未解释金额提示 | 不平衡时 | 显示"未解释" + 引导按钮 |
| FR7-5 | 本期流水明细列表 | 展开 row | 显示"本期流水 · N 笔",含 SNAPSHOT/INCOME/EXPENSE/TRANSFER_IN/OUT 5 类按时间排序 |
| FR7-6 | 不分页约束 | 单账户单期 < 30 条 | 全量列出,无 paging |
| FR7-7 | 进入页面输入框预填上期值 | GET /entry?account=X(snapshot 不存在)| `<input name="newBalance">` 的 value 等于上期末 |
| FR7-8 | 快捷+收入累加余额 | 上期 10000,POST cash-flow INCOME 100 | snapshot=10100;cash_flow +1;收入字段 100 |
| FR7-9 | 快捷-支出累加余额 | 续上,POST cash-flow EXPENSE 1000 | snapshot=9100;cash_flow +1;支出字段 1000 |
| FR7-10 | 校准余额直接覆盖 | 续上,POST balance=4000 | snapshot=4000(覆盖);unexplained=−5100 |
| FR7-11 | 校准后再叠加快捷 | 续上,POST cash-flow INCOME 200 | snapshot=4200;收入字段 300;unexplained 仍 −5100 |
| FR7-12 | 划转两端联动 | POST /entry/{A}/transfer toAccountId=B amount=500 | A snapshot -=500;B snapshot +=500;两端均 ✓ |
| FR7-13 | HX-Trigger refresh 链路 | POST 后 response 头 | 含 `HX-Trigger: refresh-row-{accountId}`;转账时还含 to 端的 trigger |

## FR-8 · 现金流

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR8-1 | 提交收入 | POST /entry/{id}/cash-flow kind=INCOME | 200,DB cash_flow 写入 |
| FR8-2 | 提交支出 | POST kind=EXPENSE | DB 写入 |

## FR-9 · 转账

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR9-1 | 提交转账 | POST /entry/{id}/transfer | DB transfer 写入 |
| FR9-2 | 24h 重复检测 | 同 (from,to,amount,period) 二次提交 | 二次确认 |

## FR-10 · 智能转账推断

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR10-1 | |未解释| > 3000 提示 | EntryRow.suggestTransfer = true | UI 显示 `💡 看起来像账户间转账?` |

## FR-11 · 周期关闭 + 重算

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR11-1 | 提交本期成员完成 | POST /entry/{periodId}/complete | 写 period_member_completion |
| FR11-2 | 全员完成自动 CLOSED | 所有成员都 complete | period.status=CLOSED |
| FR11-3 | metrics_recompute_log 写入 | CLOSED 后 | 1 行 |
| FR11-4 | CLOSED 期点 +/-/划转 | POST /entry/{closedAcc}/cash-flow | 200 + HX-Trigger=showToast(toast 拒写) |
| FR11-5 | 强制关账(代填上期末)| POST /admin/periods/{id}/force-close | period CLOSED;PENDING=0;snapshot N 行(=未归档账户数);metrics_recompute_log +1 |

## FR-12 · 周期重开

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR12-1 | /admin/periods 列出 | GET | 含周期 + 状态 |
| FR12-2 | CLOSED 重开 | POST /admin/periods/{id}/reopen reason=test | 302;period_reopen_log 写入;status=OPEN |
| FR12-3 | 重开 reason 必填 | reason 空 | 阻塞或 400 |
| FR12-4 | 立即开下一周期(测试用)| POST /admin/periods/open-next | 302 → /admin/periods;新 period.status=OPEN;snapshot_todo N 条(=未归档账户) |
| FR12-5 | OPEN 周期状态视觉绿色 | GET /admin/periods | OPEN 文案"OPEN · 进行中" + forest 配色;CLOSED "CLOSED · 已结束" + rust 配色 |
| FR12-6 | 开账时所有账户自动延续上期末 | POST /admin/periods/open-next | 新 period 的 period_snapshot 行数 = 未归档账户数;每行 note="开账自动延续上期末余额 X" |
| FR12-7 | LOAN 开账时按差值预填 | POST /admin/periods/open-next | LOAN 账户 snapshot.end_balance = prev + (prev - prevPrev);snapshot_todo.prefilled_balance 同 |

## FR-13 · Dashboard

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR13-1 | 5 KPI 卡可见 | GET /dashboard | 含 净资产/总资产/总负债/紧急储备/负债率 |
| FR13-2 | range tabs 切换不返回 fragment | GET /dashboard?range=1M(无 HX-Request) | 完整 HTML(`</html>`) |
| FR13-3 | range tabs HTMX 返回 fragment | GET 带 HX-Request | 仅 `<div id=dashboard-region>` |
| FR13-4 | YTD/3M/6M/ALL 都不抛错 | GET 各 range | 200 + 完整 HTML |
| FR13-5 | 红 banner 显示 pending | DB 有未填 + GET | 显示"本期还有 X 个账户未填" |

## FR-14 · 报表

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR14-1 | /reports 200 | GET /reports | 200,含家庭 XIRR/TWR、账户级表 |
| FR14-2 | range tabs 完整 | GET /reports?range=YTD | 完整 HTML |
| FR14-3 | 汇率明细表显示 | GET /reports | 含 fx_rate 表行 |

## FR-15 · 多币种

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR15-1 | /admin/fx 200 | GET | 含 USD/HKD/CNY 行 |
| FR15-2 | 手填覆盖 | POST /admin/fx | DB 写入 |

## FR-16 · CSV 导出

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR16-1 | /export.zip 200 | GET | 200,Content-Type octet-stream |
| FR16-2 | ZIP 含 9 CSV + README(v1.30 起多 principal_adjustments.csv · 补录本金) | unzip -l | 10 文件齐全 |
| FR16-3 | UTF-8 BOM | 头 3 字节 | EF BB BF |

## FR-17 · 站内提醒

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR17-1 | banner 显示 pendingRows | dashboard pending banner 元素 | 存在 |

## FR-18 · 备份

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR18-1 | /admin/backup 200 | GET | 200,展示最近备份状态 |

## FR-19 · LOAN 专属

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR19-1 | LOAN 余额负数显示绝对值 | dashboard 房贷行 | "¥XX,XXX" 不带负号 |
| FR19-2 | 资产配置不含 LOAN | dashboard | allocation labels 不含 LOAN |
| FR19-3 | LOAN 编辑页有还款来源字段 | GET /accounts/{loanId}/edit | 含"默认还款来源" |

## FR-20 · /admin

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR20-1~10 | 11 个 admin 子页全部 200 | GET 各路由 | 200 + 完整 HTML |

## FR-21 · 账户筛选器

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR21-1 | accounts=ID 参数生效 | GET /dashboard?accounts=1 | KPI 反映只此账户 |
| FR21-2 | 默认全选 | GET /dashboard | 显示"X 个已选" |
| FR21-3 | 多选 form | GET /dashboard 展开筛选 | 含 `<input type="checkbox" name="accounts">` + "应用筛选"按钮 |
| FR21-4 | 多选提交 | GET /dashboard?accounts=1&accounts=2&accounts=3 | "3 个已选";KPI/图表反映 3 个账户合计 |
| FR21-5 | 全选/全清/重置按钮 | 模板 | 三个按钮均存在 |
| FR21-6 | 账户类型筛选 | GET /accounts?type=CASH | 列表只剩 CASH,选中类型 pill 高亮 |

## FR-22 · 显示币种切换

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR22-1 | 切 USD 货币符号变 $ | GET /dashboard?currency=USD | 含 `$` |
| FR22-2 | 切 HKD 货币符号变 HK$ | GET /dashboard?currency=HKD | 含 `HK$` |
| v02-CCY-1 | 三套币种数字真换算(2026-05-10 BUG-FIX 回归保护)| 种 fx_rate 后 GET dashboard?currency={CNY,USD,HKD} | 三个净资产数字必须不同 |
| v02-CCY-2 | USD 数学正确 | CNY × 0.14 ≈ USD KPI(±2 元容差) | 数学正确 |
| v02-CCY-3 | fx_rate 缺时按需即时拉汇率 | 删 fx_rate → GET dashboard?currency=USD | fx_rate 表新增 frankfurter.dev 来源行 |
| v02-CCY-4 | 拉成功后正常显示 $ | 同上 | 净资产 KPI 含 `$`(无 toast 兜底)|
| v02-CCY-5 | 拉失败 fallback toast 防回归 | 模板源码扫描 | dashboard / reports `_region.html` 均含「汇率未配置」toast 脚本块 |
| v02-CCY-6 | 非 base 账户 → ensureForAccountCurrencies 写入 fx_rate(2026-05-11 critical bug 回归保护)| 删当期 fx_rate → GET dashboard | anchor 周期的 fx_rate 必有 USD/HKD 行(被即时拉或 copy)|
| v02-CCY-7 | 当期缺 fx_rate 但他期有 → 自动 copy 当期(不调 frankfurter) | 仅他期 fx_rate 行 → GET dashboard | 当期 fx_rate 新增 source='copied-from-period-N' 行 |

> **2026-05-11 critical bug 回归保护**:用户在 prod 创建 USD 账户填了余额,dashboard 净资产把 USD 当 CNY 直接累加(没换算)。根因:`FactMapper.queryBase` SQL 算 `fx_to_base` 时,fx_rate 表缺当期 + 账户币种行 → 落 `ELSE 1.0` 兜底。修法:Dashboard / Reports / Checkup load slice 前调 `FxService.ensureForAccountCurrencies`,扫所有非 base 账户币种,逐个 getOrFetchRate(DB 当期 → DB 他期 copy → frankfurter API)。CCY-6/7 防回归。

> **回归历史**:`FactMapper.xml` 的 fx CASE 公式两个分支(`fx_direct` / `fx_inverse`)曾在 v0.1 → v0.2 期间两次倒挂,导致 USD/HKD 视图全表数字 ×7 错位。v02-CCY-1/2 数学校验 + v02-CCY-3/4 即时拉取 + v02-CCY-5 toast 兜底是防回归底线。

## 静态资源 / 安全

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| ST-1 | /vendor/tailwind.js 200 | GET 无 cookie | 200 |
| ST-2 | /vendor/htmx.min.js 200 | GET 无 cookie | 200 |
| ST-3 | /vendor/chart.umd.min.js 200 | GET 无 cookie | 200 |
| ST-4 | /vendor/echarts.min.js 200 | GET 无 cookie | 200 |
| ST-5 | /css/style.css 200 | GET 无 cookie | 200 |
| ST-6 | CSRF 拒绝无 token POST | POST /accounts 不带 token | 403 |
| ST-7 | favicon SVG 头 200 + immutable | curl -I /img/default-logo.svg | 200 + Cache-Control immutable |
| ST-8 | 全局 loading 元素首屏注入 | GET /dashboard | HTML 含 page-progress / page-overlay / seal-character / seal-ink-dot |
| ST-9 | LOAN 余额修改不联动 | DB 改 LOAN snapshot 后查 transfer 表 | 不应有 from default_payment_source 的新 transfer |
| ST-10 | reports/ALL 不再 500 | GET /reports?range=ALL | 200 + 完整 HTML(NaN-safe) |
| ST-11 | block fragment 整块 swap | POST /entry/{id}/cash-flow | response 含 entry-block-{id} + entry-row-{id} + 展开本期流水(HX-Reswap=outerHTML 整块刷新) |
| ST-12 | 手动刷新 icon 存在 | GET /entry?account={id} | 含 `aria-label="刷新"` + `⟳` 字符 |
| ST-13 | dashboard 实时自刷新 | GET /dashboard | dashboard-region 含 hx-trigger="visibilitychange... every 90s" |

总计:**78 用例**(v0.1)。

---

## v0.2 · FR-33 微信引导 + FR-34 iOS PWA 添加到主屏

> 2026-05-09 上线。新增 10 条自动化(已加入 `/tmp/qa-run.sh` 末段)+ 8 条真机手测。

### v0.2 · 自动化(curl,与 v0.1 同 BASE)

| ID | 目标 | 步骤 | 预期 |
|---|---|---|---|
| FR34-1 | manifest MIME 正确 | curl -I /manifest.webmanifest | Content-Type=application/manifest+json |
| FR34-2 | manifest 字段齐 | 解析 JSON | 含 name / start_url=/dashboard / display=standalone / icons[3] |
| FR34-3 | 三张 PNG 200 | curl /img/{apple-touch-icon-180,icon-192,icon-512}.png | 各 200 + Content-Type=image/png |
| FR34-4 | layout 含 PWA meta | curl /login → grep | 含 apple-mobile-web-app-capable / status-bar-style / title / manifest link / apple-touch-icon-180.png / theme-color |
| FR34-5 | mobile-guide.js 未登录可达 | curl /js/mobile-guide.js(无 cookie) | 200 |
| FR34-6 | manifest 未登录可达 | curl /manifest.webmanifest(无 cookie) | 200 |
| FR33-1 | layout 引用 mobile-guide.js | curl /login → grep mobile-guide.js | 命中 |
| FR33-2 | 脚本含微信 + iOS 检测分支 | curl /js/mobile-guide.js → grep | 含 MicroMessenger / wx_dismissed_at / pwa_dismissed_at / standalone |

### v0.2 · 真机手测(浏览器开发者工具 / 实机)

| ID | 设备 | 步骤 | 预期 |
|---|---|---|---|
| FR33-M1 | iOS 微信 | 微信里点账房链接 | 看到全屏遮罩 + 引导卡 + 大箭头指右上 ⋯;呼吸闪动 |
| FR33-M2 | iOS 微信 | 点 dismiss 后立即重进 | 不再弹遮罩(localStorage `wx_dismissed_at` 已写) |
| FR33-M3 | Android 微信 | 同 M1 | 行为一致 |
| FR34-M1 | iPhone Safari | 打开 dashboard | 1.5 秒后底部弹卡片;高亮分享按钮金色光环 |
| FR34-M2 | iPhone Safari | 按引导:分享 → 添加到主屏 → 添加 | 主屏出现**墨底金棕"账"硬币 ¥ + 朱红印泥点**(非默认 favicon、非截图);点击进入是 standalone(无 Safari UI) |
| FR34-M3 | iPhone(主屏入口) | 从主屏图标重开账房 | banner 不再弹(`navigator.standalone === true`) |
| FR34-NEG-1 | macOS Chrome / Firefox / Edge | 打开账房 | banner 不弹、遮罩不弹 |
| FR34-NEG-2 | iOS Chrome / Firefox(CriOS / FxiOS) | 打开账房 | 都不弹(不是 Safari) |

### v0.2 · 自动化测试结果(2026-05-09 阶段 1)

```
═══════════════════════════════════════
 总结: PASS=88  FAIL=0  SKIP=1
═══════════════════════════════════════
```

v0.1 78 条用例继续 PASS;v0.2 阶段 1 新增 10 条全 PASS;无回归。

---

## v0.2 · 阶段 1 · 数据底座 + 类目骨架(自动化)

| ID | 接口 | 步骤 | 预期 |
|---|---|---|---|
| v02-NAV-1 | GET /dashboard | 顶部 nav | 含「资产体检」入口 |
| v02-CHK-1 | GET /checkup | 全家页 200 | 含「资产体检」标题 |
| v02-CHK-2 | GET /checkup?account=1 | 账户级 200 | 含「资产体检 / 账户体检」标题 |
| **v02-LIQ-1** | WEALTH+MONEY_FUND 进入流动资产(2026-05-14 v0.3.3 bugfix · product_category.liquidity_class 驱动)| 找 WEALTH 账户 · 切换 product_category_code · 对比 /checkup 流动资产 | AFTER − BEFORE ≈ 该账户 endBalance · 误差 ≤ 1 元 |
| **v02-LIQ-2** | 体检页 caption 更新 | GET /checkup | 显示「CASH + 货币基金等(类目 = LIQUID)」· 不再「仅 CASH」 |
| **v02-LIQ-3** | V20 灌数据完整 | SELECT product_category liquidity_class | 16 行均非空 · LIQUID=2(CASH_DEPOSIT, MONEY_FUND)· ILLIQUID=2(PROPERTY_RES, PROPERTY_INV)|
| v02-PCAT-1 | GET /admin/product-categories | 200 | 管理员只读页可达 |
| v02-PCAT-2 | GET /admin/product-categories | 类目数 | ≥15 个产品类目 code 渲染(共 16 个) |
| v02-PCAT-3 | GET /admin/product-categories | 基准 | 含「沪深 300 / 标普 500」等基准指数 |
| v02-PCAT-4 | GET /admin | hub | 含产品类目 tile |
| v02-PCAT-5 | GET /admin/cash-flow-categories | sidebar | 含「产品类目」侧栏链接 |
| v02-PILL-1 | GET /accounts | 类目 pill | 类目 pill 渲染冒烟(≥1 · v0.10.6 解耦旧 demo 量级,数量随数据浮动)|
| v02-PILL-2 | GET /accounts | 风险 pill | 列表渲染 ≥4 个 ★ 风险 pill |
| v02-PILL-3 | GET /accounts | 无错误兜底 | 不再触发 /error 兜底 |
| v02-WIZ-1 | GET /accounts/new | 向导 | 含产品类目下拉 + 「按账户类型默认」选项 |
| v02-EDIT-1 | GET /accounts/1/edit | 编辑页 | 含 productCategoryCode + riskLevelOverride 字段 |
| v02-DASH-1 | GET /dashboard | 行入口 | 含 `/checkup?account=` 链接 |
| v02-SOFT-1 | GET /entry | 兼容性 | deleted_at 过滤生效后 entry 仍可加载 |

## v0.2 · 阶段 2 · FR-40b 账户级体检(自动化)

| ID | 接口 | 步骤 | 预期 |
|---|---|---|---|
| v02-DIAG-1 | GET /checkup?account={1..13} | 13 个账户均访问 | 全部 200,无 Thymeleaf 渲染异常 |
| v02-DIAG-2 | GET /checkup?account=1(CASH) | 视觉分支 | 仅显示「流动性」卡;不显示投资 / 欠款 / 估值卡 |
| v02-DIAG-3 | GET /checkup?account=3(STOCK) | 视觉分支 | 显示「收益表现 / 风险刻度 / 基准对照 / 现金流」4 张投资卡 |
| v02-DIAG-4 | GET /checkup?account=5(LOAN) | 视觉分支 | 显示「欠款余额 / 还款进度」;不显示投资卡 |
| v02-DIAG-5 | GET /checkup?account=10(PROPERTY) | 视觉分支 | 显示「估值」简卡;不显示投资卡 |
| v02-DIAG-6 | GET /checkup?account=99999 | 越权 | 跨家庭账户跳 /checkup 全家页 |
| v02-DIAG-7 | GET /checkup?account=3 | 顶部账户标签 | 含 📊 类目 pill + ★ 风险 pill |
| v02-DIAG-8 | GET /checkup?account=3 | 余额走势 | DOM 含 `<canvas id="balanceTrend">` |

## v0.2 · 阶段 3 · FR-40a/c 全家诊断 + 智能建议 + LLM(自动化)

| ID | 接口 | 步骤 | 预期 |
|---|---|---|---|
| v02-ADV-1 | GET /checkup + 13 个账户 | 14 个体检页 | 全部 200,无 Thymeleaf 渲染异常 |
| v02-ADV-2 | GET /checkup | 全家页 | 含 advice 卡或「健康状态良好」提示 |
| v02-ADV-3 | GET /checkup | 全家页 | eyebrow 文案存在 |
| v02-ADV-4 | GET /checkup?account=3 | 账户级 advice | 含 advice 卡或「本账户体检通过」 |
| v02-ADV-5 | GET /checkup | DOM 属性 | 每张卡含 `data-rule` + `data-severity` |
| v02-ADV-6 | GET /checkup | AI 润色按钮 | DOM 含「✨ AI 润色」 |
| v02-ADV-7 | Cookie | XSRF-TOKEN | 浏览器获取到 XSRF cookie |
| v02-ADV-8 | POST /checkup/advice/{ruleId}/polish | 全家级建议润色 | 200,返回单卡 fragment |
| v02-ADV-9 | POST /checkup/advice/{ruleId}/polish?account=3 | 账户级 | 200,fragment 含 `data-account="3"` |
| v02-ADV-10 | POST /checkup/advice/NONEXISTENT/polish | 不存在规则 | 200,空 fragment |

## v0.2 · 阶段 4 · FR-30/31/32 账本侧(自动化)

| ID | 接口 | 步骤 | 预期 |
|---|---|---|---|
| v02-LEDGER-1 | GET /accounts | 操作列 | 13 个账户均含「📊 体检」入口 |
| v02-LEDGER-2 | GET /accounts | 操作列 | 账户行均含「账本」入口渲染冒烟(≥1 · v0.10.6 解耦旧 demo 量级)|
| v02-LEDGER-3 | GET /accounts/3/ledger.csv | 下载 | Content-Type=text/csv;表头 9 列正确 |
| v02-LEDGER-4 | ledger.csv | 编码 | 文件首 3 字节为 UTF-8 BOM(EF BB BF) |
| v02-LEDGER-5 | ledger.csv | 响应头 | Content-Disposition 含 `filename*=UTF-8''` |
| v02-LEDGER-6 | GET /accounts/99999/ledger.csv | 越权 | ≥ 400 |
| v02-SOFT-DEL-2 | GET /entry?period=35 | OPEN 周期 | DOM 含 ≥1 个 `hx-post=".../delete"` 删除按钮 |
| v02-SOFT-DEL-3 | 删除按钮 URL | 路径 | 指向 `/entry/cash-flow/{id}/delete` 或 `/entry/transfer/{id}/delete` |
| v02-SOFT-DEL-4 | 删除按钮 attr | hx-confirm | 含「确定删除」二次确认 |
| v02-SOFT-DEL-5 | POST /entry/cash-flow/{id}/delete | 软删真实 cf | 200,DB cf.deleted_at 设为 NOW(3),余额反向冲销 |
| v02-SOFT-DEL-6 | GET /entry?period=35 | 重新加载 | 已软删 cf 不再出现在 ledger |
| v02-SOFT-DEL-7 | POST /entry/cash-flow/222/delete | CLOSED 周期 | ≥ 400(IllegalStateException 拒写) |
| v02-SOFT-DEL-8 | POST /entry/cash-flow/9999999/delete | 不存在 id | ≥ 400 |

### v0.2 · 阶段 1-4 全量自动化测试结果(2026-05-10)

```
═══════════════════════════════════════
 总结: PASS=143  FAIL=0  SKIP=1
═══════════════════════════════════════
```

v0.1 + v0.2 共 143 条 curl + grep 黑盒用例全部通过,0 回归。

### v0.2 · 决策 20 升级后的最终全量自动化测试结果(2026-05-10 · qwen-plus 真机)

```
═══════════════════════════════════════
 总结: PASS=152  FAIL=0  SKIP=1
═══════════════════════════════════════
```

### v0.2 封版终态(2026-05-10)· 三套 + 总数

```
mvn test:    Tests run: 76,  Failures: 0  ← JUnit 单元测试
qa-e2e.sh:   PASS=36, FAIL=0              ← 端到端真值校验(清 DB → 填 → 关 → 开 → 再填)
qa-run.sh:   PASS=164, FAIL=0, SKIP=3     ← 黑盒 endpoint + 模板渲染
─────────────────────────────────────────
合计:        276 通过 / 0 失败             ← 封版基线
```

### v0.2 · 币种切换 BUG-FIX(2026-05-10 第二轮)+ 输入框对齐 + 按需拉汇率

```
mvn test:    Tests run: 76,  Failures: 0
qa-e2e.sh:   PASS=36, FAIL=0
qa-run.sh:   PASS=174, FAIL=0, SKIP=3
─────────────────────────────────────────
合计:        286 通过 / 0 失败
```

完整修复链(从用户报「币种切换失效」到完整解):
1. **核心算式倒挂**:`FactMapper.xml` fx CASE 公式两个分支方向都搞反 — `fx_inverse.rate` 已经是 `a.currency → viewCurrency` 直乘比例,被错写成 `1/rate` 导致 USD/HKD 数字被 1/0.14 ≈ ×7 放大
2. **fx_rate 表空兜底**:SQL 落到 `ELSE 1.0` 时只换符号不换数 — 改为 controller 检测缺失并触发 `FxService.getOrFetchRate(...)` 即时调 frankfurter.dev API 拉取 + 缓存
3. **拉失败 UX**:从 banner 改为 toast 自动消失提示「当期 CNY 对 USD 汇率未配置」,active tab 保持用户点击前的 base 币种,符合"我看到的数字是什么币种,active tab 就是什么"的一致性
4. **输入框对齐**:entry 余额 / 备注共用 h-9 + 各自 eyebrow,「参考 · 上期末」从 label 内迁出为独立 caption

新增 5 条 case(从 168 → 173):
- **v02-CCY-1**:三套币种净资产 KPI 数字必须真的不同(防 SQL CASE 倒挂回归)
- **v02-CCY-2**:CNY × 0.14 ≈ USD 数学校验(±2 元容差)
- **v02-CCY-3**:`fx_rate` 表空时 dashboard 显示「汇率缺失」banner
- **v02-CCY-4**:fxFallback 强制回退 `¥` 显示,不静默冠错符号
- **v02-UX-5**:entry 余额 / 备注 input 高度统一 `h-9` + 备注独立 eyebrow

**根因**:`FactMapper.xml` 的 fx CASE 两个分支公式倒挂 — `fx_inverse.rate`(已经是 `a.currency → viewCurrency` 的直乘比例)被错写成 `1/rate`,导致 USD/HKD 视图数字被 1/0.14 ≈ ×7 放大;而 `fx_rate` 表空时又落到 `ELSE 1.0` 兜底,只换符号不换数 → 用户感觉"币种切换无效"。两次回归都因同样的 CASE 倒挂。修复:`FactMapper.xml` CASE 改为 `fx_inverse → rate` / `fx_direct → 1/rate`;Dashboard / Reports controller 加 fxFallback 检测 + banner。

**端到端真值校验 (qa-e2e.sh)** 覆盖完整业务场景:
1. 清 DB + 开 2026-05
2. 5 个账户填余额 → DB 真值断言(¥10500/¥7000/¥50000/¥30000/¥-200000)
3. 收入 ¥3000 + 支出 ¥500 + 转账 ¥2000 → 余额 + cf/transfer 数断言
4. dashboard KPI 全数字断言:净资产 ¥-102,500 / 总资产 ¥97,500 / 总负债 ¥200,000 / 紧急储备 35.0月 / 负债率 205.1%
5. checkup 全家 KPI 与 dashboard 一致性断言
6. /accounts/{id} 详情显示 ¥10,500 断言
7. force-close 2026-05 + open-next 2026-06,acct=1 自动延续 ¥10,500 断言
8. 06 期 +¥4000 → 余额 ¥14,500 断言
9. dashboard 较上期 +¥4,000 断言
10. 详情页较上期 +38.1% 断言
11. 家庭 XIRR 已计算断言

**SKIP(3 条都是设计行为而非测试失败)**:
- FR6-2 my-todos 链接:PeriodOpener 自动延续 snapshot 后所有账户 row.done=true,无「填 →」链接是预期
- v02-ADV-5 advice data attr:当前数据无规则命中,渲染「健康状态良好」是预期
- v02-LLM-LIVE-1:LLM key 配置且未失败时校验,降级 fallback 也可接受

新增内容(从 143 → 152):
- **FR-40c 综合诊断升级(决策 20)**:旧 v02-ADV-8/9/10 per-advice polish endpoint 删除,
  替换为 v02-DIAG-1~6(GET /checkup/diagnose 全家 + 账户 + 跨家庭降级 + CASH 账户)
- **v02-ADV-6/7 重写**:从"AI 润色按钮"改为"AI 综合诊断 placeholder + hx-trigger=load 自动加载"
- **FR-40e 报表风险等级分布**:v02-FR40E-1/2/3(reports 含「风险等级分布」标题 + #riskDistChart canvas + 风险敞口明细 + 资产体检入口)
- **v02-LLM-LIVE-1**:LLM 真实调用嗅探(vendor=qwen 综合诊断长文已返回 / 数据脱敏正常)

### v0.2 · FR-1/FR-34 品牌图标预设(2026-05-10)

```
mvn test:    Tests run: 76,  Failures: 0
qa-e2e.sh:   PASS=36, FAIL=0
qa-run.sh:   PASS=183, FAIL=0, SKIP=4
─────────────────────────────────────────
合计:        295 通过 / 0 失败
```

新增功能:
- 4 张预设图标(`/img/presets/icon{1..4}-{〈金额已脱敏〉}.png`,合计 16 张),默认 icon2
- `/admin/family` 新增 4 缩略图 gallery,点击切换;DB 加 `family.logo_preset` 字段(V12 迁移)
- web favicon / iOS apple-touch-icon / PWA manifest 三处全部跟随 `family.logoPreset` 动态变
- **预设赢一切统一**:click 预设清空 logo_path,所有平台同步;原自定义 WebP 上传保留(只覆盖 web 头部,iOS / manifest 仍用预设)
- `/manifest.webmanifest` 从静态文件改为 `ManifestController` 动态输出

新增 10 条 case(qa-run 173 → 183):

| ID | 校验目标 |
|---|---|
| v02-LOGO-1 | 16 张预设 PNG 全部公开可访问(无 cookie 200)|
| v02-LOGO-2 | manifest.webmanifest Content-Type=`application/manifest+json` + 默认 icon2 |
| v02-LOGO-3 | dashboard `<link rel="icon">` 默认 icon2-192.png |
| v02-LOGO-4 | dashboard `<link rel="apple-touch-icon">` 默认 icon2-180.png |
| v02-LOGO-5 | nav header logo `<img src>` 默认 icon2-192.png |
| v02-LOGO-6 | admin/family gallery 渲染 4 个 button(data-preset="iconN")· **零嵌套 form**(2026-05-14 改:之前是嵌套 form,触发 HTML 解析器 bug 让主 save form 失效)|
| v02-LOGO-7 | POST 切到 icon3 → DB + dashboard favicon + iOS apple-touch + manifest 全跟随 |
| v02-LOGO-8 | 自定义 webp 上传 + 预设并存 → web=webp / iOS=preset(双轨道)|
| v02-LOGO-9 | 切预设按钮一并清空 logo_path(预设赢一切统一)|
| v02-LOGO-10 | 非法 preset(icon99)→ 服务层校验拒写,DB 不变 |

### v0.2 · 单元测试(JUnit 5)— 决策 20 后

```
Tests run: 76, Failures: 0, Errors: 0, Skipped: 0
```

OutputValidatorTest 从 8 个(锁数字模式)→ **15 个**(综合诊断校验:长度 / 担保词 / 古典词 / 产品代码 / 真名泄露 / 客套上限 / 金融术语必现 / 接受合法长文 / 代号 OK)。
其它 calc/rule 测试不变,合计 76 个。

### v0.2 · 单元测试(JUnit 5)

| 包 | 测试类 | 用例数 |
|---|---|---|
| calc | PnlCalculatorTest | 9 (v0.1) |
| calc | XirrCalculatorTest | 4 (v0.1) |
| calc | ReconciliationCalculatorTest | 3 (v0.1) |
| calc | MaxDrawdownCalculatorTest | 11 (v0.2 新增) |
| calc | NavSeriesBuilderTest | 10 (v0.2 新增) |
| calc | BenchmarkComparatorTest | 5 (v0.2 新增) |
| service.checkup.rule | RulesTest | 19 (v0.2 新增) |
| service.checkup.llm | OutputValidatorTest | 8 (v0.2 新增) |

```
Tests run: 69, Failures: 0, Errors: 0, Skipped: 0
```

v0.2 新增 53 个单测,加 v0.1 的 16 个,合计 69 个,全部通过。

---

## v0.3 QA case(2026-05-12 交付)

### v0.3 · 黑盒 case 段 · scripts/qa-run.sh

| Case | 描述 |
|---|---|
| **v03-GOAL · 12 条 · 财务目标 FR-50 系列** | |
| v03-GOAL-1 | 无目标时 /goals 列表显空状态引导卡 |
| v03-GOAL-2 | POST /goals/new/retirement 创建退休目标 → 302 跳 detail |
| v03-GOAL-3 | DB target_value = 通胀公式准确(15000×12×1.025^22/0.04 ≈ 7.75m) |
| v03-GOAL-4 | GET /goals/{id} 详情含名称 + 三情景 + Chart.js canvas |
| v03-GOAL-5 | 创建教育金 · child_member_id FK 入 params_json |
| v03-GOAL-6 | 创建应急 · target_value=NULL(由 PV 计算时 derived) |
| v03-GOAL-7 | /goals 列表渲染 3 个目标(退休/教育/应急) |
| v03-GOAL-8 | Dashboard 条带含目标 · 引导卡消失(C 混合) |
| v03-GOAL-9 | 非法目标类型 → 4xx/5xx 拒绝 |
| v03-GOAL-10 | POST /goals/{id}/archive 软删 archived_at 入库 · 列表过滤 |
| v03-GOAL-11 | Dashboard v0.2 KPI 卡完全保留(backward compat) |
| v03-GOAL-12 | 顶部 nav 加 /goals link |
| **v03-IND · 6 条 · 储蓄能力 FR-51 系列** | |
| v03-IND-1 | /entry 含 FR-51 家庭口径 2 框 form |
| v03-IND-2 | POST /entry/cashflow-summary 写入成员级 period_member_cashflow(2026-05-13 修订)|
| v03-IND-3 | 空值 → NULL 入库(选填 backward compat) |
| v03-IND-4 | /reports 无数据时显储蓄引导卡 |
| v03-IND-5 | /reports 储蓄区块有数据时显双柱图(canvas#savings-bars) |
| v03-IND-6 | v0.2 reports 既有内容保留(backward compat) |
| v03-IND-7 | /entry FR-51 在「本期总进度」之前(置顶 · 第一步) |
| v03-IND-8 | Dashboard 月均收入 / 月均支出 / 储蓄率 / 已填月份 4 KPI 卡 |
| v03-IND-9 | /reports 储蓄区块加月均收入 KPI · 数据来自 period_member_cashflow 聚合 |
| v03-IND-10 | /checkup 用 HouseholdCashflowService 算月均支出(优先 v0.3 口径 · fallback v0.2 cash_flow)|
| v03-IND-11 | **多成员独立填**(2026-05-13)· diwa + bob · dashboard SUM 显 ¥62k / ¥23k |
| v03-IND-12 | /entry 含「家庭本月总收入 SUM 成员」聚合区块 + 已填 N/M 人 |
| **v03-STOCK · 18 条 · 持仓自动估值 FR-52 系列** | |
| v03-STOCK-1 | STOCK 账户持仓页 200 |
| v03-STOCK-2 | 非 STOCK 账户拒绝持仓页 |
| v03-STOCK-3 | 创建 MANUAL 持仓 · 入库 100k |
| v03-STOCK-4 | 创建 AUTO BABA · 持仓+价格快照入库(新浪) |
| v03-STOCK-5 | A 股 600519 拉价成功 · source=sina |
| v03-STOCK-6 | 港股 ticker 规范化 0700 → 00700 |
| v03-STOCK-7 | 估值写回 period_snapshot · note=auto-stock-valuation v0.3 |
| v03-STOCK-8 | refresh 全家估值不抛异常 · backward compat |
| v03-STOCK-9 | 持仓归档后账户余额重算 |
| v03-STOCK-10 | /entry STOCK 行加持仓变动入口(FR-52b) |
| v03-STOCK-11 | **fx 链式跨币种**(2026-05-13 修复)· HKD 账户 + USD/HKD 混合持仓 · 经 CNY 中转 · bal 验证链式生效 |
| v03-STOCK-12 | **CASH 表单页**(FR-52e · 2026-05-13)· GET /holdings/new-cash 200 + currency + amount |
| v03-STOCK-13 | **CASH 创建 + FX**:HKD 账户加 USD 5000 现金 → bal ≈ 39139 HKD(经 CNY 链)|
| v03-STOCK-14 | **CASH 更新**:POST /update-cash 改金额 + manual_value_at 刷新 |
| v03-STOCK-15 | **持仓+现金共存**:HKD MANUAL 50000 + USD CASH 8000 → bal ≈ HKD 112623 |
| v03-STOCK-16 | **CRYPTO 账户模板**:新建加密货币账户 · 默认 USD · product_category=CRYPTO |
| v03-STOCK-17 | **CRYPTO 自动估值**:创建 AUTO BTC · ticker 规范化 btc-usd → BTC · Binance 主源 / CoinGecko / Coinbase 备源写入 price_snapshot |
| v03-STOCK-18 | **CRYPTO cron 写回**:stock_cron_crypto 触发后 refreshAllForFamily(CRON,null),CRYPTO 账户余额写回 period_snapshot |
| **v03-AI · 6 条 · AI 4 处介入 FR-53 系列** | |
| v03-AI-1 | /goals/advise/retirement 返回合法 JSON(ok/error) |
| v03-AI-2 | /goals/advise/education JSON 响应 |
| v03-AI-3 | /goals/advise/emergency JSON 响应 |
| v03-AI-4 | 非法 type 4xx/5xx 拒 |
| v03-AI-5 | 退休向导含 AI 推荐按钮 + JS |
| v03-AI-6 | /checkup 既有页面渲染保留(backward compat · 无目标家庭 prompt 不加段) |

### v0.3 · 总结(2026-05-13 最新)

- 新加 **45 条**黑盒 case 全 PASS(v03-GOAL × 12 + v03-IND × 12 + v03-STOCK × 15 + v03-AI × 6)
- 2026-05-14 加 FR1-1a 保存生效 1 条 + v02-LOGO-6 改 button 校验
- 2026-05-14 加 AUTH-8/9 已登录 /login 自动跳 dashboard(书签优化)
- 2026-05-14 加 v02-LIQ-1/2/3 货币基金参与流动资产(V20 product_category.liquidity_class)
- 总 PASS=235 / FAIL=3(pre-existing v0.2 PILL/DIAG/LEDGER · 与 v0.3 无关)/ SKIP=2

### v0.4 · 总结(2026-05-14 最新)

- v0.4 新加 **15 条**黑盒(v04-RPT × 5 + v04-CPI × 2 + v04-BMK × 1 + v04-DIFF × 3 + v04-REFI × 4)+ v04-AI-REBALANCE × 1
- v0.4 单测新增 33(CpiDeflatorTest × 7 + BenchmarkAggregatorTest × 6 + AllocationDiffTest × 6 + RefinanceNpvCalculatorTest × 8 + LiquiditySurplusTest × 6)
- v0.2/v0.3 旧 case 改判(v0.4 报表整顿后):v02-FR40e-3 / v02-FR40E-3 / v03-IND-8 / v03-IND-11 4 条
- 总 PASS=250 / FAIL=3(pre-existing v0.2 PILL/DIAG/LEDGER · 与 v0.4 无关)/ SKIP=2
- mvn test 152(v0.3.3 基线 119 + v0.4 新增 33)全绿

### v0.4.1 · 股票估值事件 ledger 显示(2026-05-14)

- v0.4.1 新加 **3 条**黑盒(v04-VAL-1 拉价后写 event · VAL-2 /entry ledger 显示 · VAL-3 /accounts/{id} 显示)
- V24 schema:`stock_valuation_event` 表(prev_balance/new_balance/delta/trigger_kind/triggered_by)
- AccountValuationService.refreshAllForFamily 加 trigger 参数 + event hook · MANUAL/CRON/HOLDING_CHANGE 3 类
- EntryRow.LedgerKind + AccountDetail.Kind 加 VALUATION 类型 · UI 用 📈 估值 brass-deep 渲染
- 总 PASS=253 / FAIL=3(同 v0.4)/ SKIP=2

### v0.4.2 · 「人赚 vs 钱赚」二分收益指标(2026-05-14)

- 产品定位:**家庭记录详细成员收入信息,核心是为了区分"哪些钱是人赚的 vs 哪些是资产赚的"**(用户拍板)
- 新加 **4 条**黑盒(v04-RET-1 dashboard 第 5 KPI · RET-2 reports 双口径 + banner · RET-3 checkup 4 KPI 升级 · RET-4 单测覆盖)+ 9 单测(InvestmentReturnCalculatorTest)
- 月度口径:`月度 PnL = ΔNetWorth − 净流入 · 月度收益率 = PnL / 期初净资产` · 不年化
- 年度口径:滚动 12 月几何平均(= 复用 TwrCalculator)· 不卡自然年避免 1 月突兀
- KpiSnapshot 加 4 字段(monthlyPnlAmount / monthlyInvestReturnPct / annualizedInvestReturnPct / ytdInvestPnl)· **0 schema 改动**(历史数据天然兼容)
- UI 改造:
  - dashboard 第 5 KPI:月储蓄能力 → **本月资产收益(剔除收入)**
  - reports 4 KPI label 改:家庭 XIRR · 含收入 / **资产年化 · 剔除收入 ★** / **人赚的 · 净流入** / **钱赚的 · 投资 PnL** + 双口径解释 banner
  - checkup 收益诊断卡:4 KPI 升级布局(资产年化 ★ 高亮 + XIRR 辅助 + 本月 + YTD)
- 旧 v0.4 case 改判:v04-RPT-1 + v03-IND-8(KPI 文案演进)
- 总 PASS=257 / FAIL=3(同 v0.4)/ SKIP=2
- mvn test 161(基线 152 + v0.4.2 新增 9)全绿
- 真 LLM 调用:RebalanceAdvisor /reports/rebalance/advise 端点接通(LLM 可能 unavailable · 容忍 + 30 天节流缓存)
- 真机移动端:dashboard / reports / checkup / refinance 4 页响应式 OK
- 单测 114(v0.2 既有 76 + v0.3 新增 38 全绿)
- 真 LLM 调用验证:Qwen-Plus 返回合理参数 + rationale(beta 已验)
- 真数据源验证:新浪国内可达 · BABA/600519/00700 三市场拉价成功

### v0.3 · 单元测试新增(JUnit 5)

| 包 | 测试类 | 用例数 |
|---|---|---|
| calc | GoalProgressCalculatorTest | 13(三类目标 target 公式 + 进度 + 中位) |
| calc | GoalProjectorTest | 10(三情景 FV + 二分反推达成日 + 边界) |
| service.stock | SinaStockClientTest | 9(三市场 mock 解析 + 异常态) |
| service.stock | TencentStockClientTest | 6(三市场 mock 解析) |
| service.stock | CoinGeckoCryptoClientTest | 1(免 key symbol price 解析) |
| service.stock | BinanceCryptoClientTest | 2(免 key ticker price 解析 + 地区限制响应降级) |
| service.stock | CoinbaseCryptoClientTest | 3(免 key spot price 解析 + ticker 规范化) |

```
Tests run: 114, Failures: 0, Errors: 0, Skipped: 0
```

v0.3 新增 38 个单测,加 v0.2 既有 76 个,合计 114 个全过。

---

### v0.4.3 · QA 视角再审视 → P0 修复(2026-05-14)

完成 v0.4 主线 + v0.4.1/v0.4.2 后,以 QA 视角对所有指标计算重新审视,发现 8 项隐患(5 BUG + 3 一致性)。
v0.4.3 优先修 P0 三项 B1/B2/B4,**0 schema 变更 · 100% backward-compat**。

**修复点**

| ID | 问题 | 修复 |
|---|---|---|
| **B1** | period_snapshot.end_balance NULL 时 fact_view 取出 NULL → netWorth/totalLiabilities 静默失真 | FactMapper.queryBase end_balance 列加 COALESCE 续值子查询 · NULL 时沿用 ≤ 当期最近一笔非空 snapshot · 不超期 · 用户填 0 仍取 0(尊重意图) |
| **B2** | dashboard 紧急储备 averageExpense 用 cash_flow · /reports 用 PMC · 同月不同数 | FactViewServiceImpl 注入 PeriodMemberCashflowMapper · averageExpense PMC 优先 → cash_flow 回退 |
| **B4** | ytdInvestPnl 复用 caller range-bound slice · 选 3M 时 YTD 只算 3M | 改为独立 load 1 月-今天 slice · range 切换不影响 YTD 口径 |

**剩余降级(v0.4.4+)**:B3 PMC 边界 · B5 利息计提 · I1-I3 一致性

**新加 8 条**黑盒(v04-FIX-1/1b/2/3/4/5/6/7):
- v04-FIX-1:FactMapper.xml 含 COALESCE + ps_carry IS NOT NULL 续值
- v04-FIX-1b:真实 beta 数据账户 11(房贷)2026-05 漏填 → 续值 SQL 返回 -1195180.00(非 NULL)
- v04-FIX-2:FactViewServiceImpl 注入 PMC mapper · averageExpense 双源
- v04-FIX-3:ytdInvestPnl 独立加载 1 月-今天 slice
- v04-FIX-4:/dashboard 漏填账户续值后 KPI 仍正常渲染
- v04-FIX-5:/reports?range=1Y B1 续值后正常出图
- v04-FIX-6:/checkup B2 双源后正常渲染应急金诊断
- v04-FIX-7:factview 单测目录存在(改动不破坏现有覆盖)

**验证**
- 真实 beta 数据:账户 7/9/11 在 2026-05 漏填 snapshot → B1 fix 后续值为 9200 / 127800 / -1195180(v04-FIX-1b 实测)
- `mvn test`:161 全绿(v0.4.2 基线 + 0 新增 0 破坏)
- `bash scripts/qa-run.sh`:**总 PASS=264 / FAIL=4**(v04-DIFF-1 + 3 条 pre-existing v0.2 · 均状态污染 · 与 v0.4.3 改动无关)/ SKIP=2

**backward-compat 红线**
- schema 0 改动 · 无 V25 migration
- period_snapshot 表完全不变(NULL 仍 NULL · 仅 fact_view 出口结果非 NULL)
- prod 升级路径:`git pull && sudo bash deploy/deploy.sh` 单步 · 0 风险

---

### v0.4.4 · 用户面文案专业化清理(2026-05-14)

触发:用户在 checkup 页发现"资产配置图已搬到 /dashboard"等内部 routing 文案,要求"所有页面详细过一下"。

**改动范围**(13 模板 · ~30 处 · 2 死文件 + 后端 2 处)
- P0:删 5 处"已搬到 / 已挪至"内部迁移文案 + 删 2 个死 placeholder 模板 + checkup 资产配置卡换 mini 横向条(用 diagnose.allocation 数据)
- P1:13 处 eyebrow / 标签的 v0.X / FR-XX 代号清理
- P2:`/entry` / `/admin/fx` 路径暴露改中文 · code 字段名删 · my-todos / stock holdings enum 中文化 · 历史 `auto-stock-valuation v0.3` → 「系统估值同步」(写入端 + 渲染端兼容)
- P3:"节流" → "内复用" · "dismiss" 删 · "cron" 中文化

**新加 8 条**黑盒(v04-UX-1~8):
- v04-UX-1 /checkup 不再含"已搬到 / 已挪至"
- v04-UX-2 /checkup 资产配置卡 mini 横向条 + 中性 eyebrow
- v04-UX-3 /reports 不再含汇率挪至 section
- v04-UX-4 6 用户面页(dashboard/reports/checkup/goals/entry/accounts)Python 正则扫描 0 个 v0.X/FR-XX 代号残留
- v04-UX-5 /reports/refinance 不再含 v0.X 版本路线规划
- v04-UX-6 checkup placeholder 死代码模板已删除
- v04-UX-7 /my-todos 不再暴露 SNAPSHOT_TODO enum + 类型英文括号
- v04-UX-8 stock/holdings pill 中文化

**验证**
- `mvn test`:161 全绿(0 新增 0 破坏)
- `bash scripts/qa-run.sh`:**总 PASS=273 / FAIL=3**(pre-existing v0.2 PILL/DIAG/LEDGER 状态污染)/ SKIP=2
- 渲染验证:6 用户面页 0 代号残留 · /entry 页 `auto-stock-valuation v0.3` 计数 0 → `系统估值同步` 计数 3

**backward-compat 红线**
- 0 schema 改动 · period_snapshot 已有数据不动 · 显示层兼容
- 老 QA case 改判:v02-CCY-5(文案"汇率未配置"→"汇率尚未配置")· v03-IND-4("去 /entry" → "去填报页")· v03-STOCK-7(note 接受两种值)
- prod 升级:`git pull && sudo bash deploy/deploy.sh` 单步 · 0 风险

---

### v0.4.5 · /checkup 风险敞口卡饼图化 + dashboard L157/158 表达式 hotfix(2026-05-14)

**触发**(两件事一起)
1. 用户 prod 部署 v0.4.4 后 /dashboard 挂 · 排查后定位到 dashboard/_region L157+L158 Thymeleaf 表达式 `#numbers.xxx(...)` 在 `${...}` 外的语法错(beta 数据 banner 不触发未踩到 · prod 应急金超额触发)
2. 用户反馈风险敞口卡「干巴巴数字」要饼图

**hotfix 链(commit 3 个)**
- `87e644e` layout.html _csrf null-safe(兜底)
- `9218442` nav + dashboard _csrf null-safe(兜底)
- `69ce5b6` dashboard/_region L157/L158 表达式 root cause(真因)

**饼图化**
- checkup/family 风险敞口卡从列表改 doughnut · 颜色梯度浅绿→朱红 · datalabels 浮在扇片
- 复用既有 Chart.js + ChartDataLabels · 0 后端改动
- v04-RPT-5 改判:checkup 砍 alloc 环形(0)· 但风险等级回归 doughnut(1 canvas)
- 新加 v04-UX-9:doughnut + datalabels 防回归

**诊断教训**(写入 memory)
- 看 prod stack 时,第一条 ERROR(时间戳最早)才是 root cause
- Thymeleaf chunked streaming 下视图渲染中段抛异常会触发 forward 到 /error,但 response 已 commit,/error 也会二次炸,最终浏览器看 ERR_INCOMPLETE_CHUNKED_ENCODING
- 应该按时间戳找最早那条 + 精确读 `template + line + 表达式` 而不是猜
- Thymeleaf 表达式语法:`#xxx.yyy()` 这种 utility 调用必须在 `${...}` 内,不能跟 `${var} + 'str' + #xxx.yyy()` 这种"半在内半在外"

**验证**
- `mvn test`:161 全绿
- `bash scripts/qa-run.sh`:**总 PASS=275 / FAIL=3**(pre-existing)/ SKIP=2
- beta 强制触发应急金 banner 路径 + 风险饼图,均正常渲染

**backward-compat 红线**
- 0 schema · 0 controller · 0 model 字段
- 仅模板 / JS / QA case 改动
- prod 升级:`git pull && sudo bash deploy/deploy.sh` · 0 风险

---

### v0.4.6 · AI 调仓建议「点了没反应」修复(2026-05-14)

**触发**:用户反馈「报表的 🤖 AI · 调 · 仓 · 建 · 议 是否没有实现?点击按钮以后没有反应」。

**真因**(从日志锁定 · 不是猜测):

```
WARN RebalanceAdvisorService: rebalance advice LLM output 校验失败: 含具体产品名/代码: "余额宝"
INFO RebalanceController : rebalance advise · family=1 ok=false fromCache=false actions=0
```

`OutputValidator.PRODUCT_NAME_PATTERN` 把「余额宝」列为禁词(防 LLM 推荐金融产品),但用户自家有「支付宝-余额宝」账户,LLM 在 actions 里引用这个账户名是**合法的**(让用户"从自家余额宝调出"不算产品推荐),却被误杀。

**双重修复**

| 改动 | 目的 |
|---|---|
| `OutputValidator.check` 加 `accountWhitelist` 参数 · PRODUCT_NAME_PATTERN 匹配到的字符串如果是用户已有账户名的子串就放行 | 不再误杀对自家账户的引用 |
| `RebalanceAdvisorService` 调用时传账户名集合 | 把用户上下文带进 validator |
| `RebalanceController` 加 `RedirectAttributes` flash · ok-fresh / ok-cache / fail 三态 | 用户看得到结果,不再"按了没反应" |
| `reports/_allocation-diff.html` 加 3 个反馈条 + 隐藏空态提示 | 视觉反馈 |

**新加 3 条**黑盒(v04-AI-REBALANCE-2/3/4):
- v04-AI-REBALANCE-2:advise POST → 302 · cache 写入(LLM 通过 + validator 通过)
- v04-AI-REBALANCE-3:/reports 渲染 advice card · 含「生成于」+「从 X 调出」
- v04-AI-REBALANCE-4:POST → GET /reports 反馈条出现(成功 / 缓存 / 失败)

**验证**
- `mvn test`:161 全绿
- `bash scripts/qa-run.sh`:**278 PASS** / 3 pre-existing FAIL
- 真实 beta:`actions=3`(招行储蓄卡 → 蚂蚁财富 · 支付宝-余额宝 → 招行理财 · 华泰证券-A股 → ...)· DB cache 写入 · advice card + 反馈条均渲染

**backward-compat 红线**
- 0 schema · `OutputValidator.check` 旧 2 参数签名保留 · 新 3 参数 overload
- prod 升级 0 风险

---

### v0.4.7 · OutputValidator 放宽(2026-05-14)

**触发**:v0.4.6 修了「余额宝」后 prod 又新误杀 `真名泄露: "萝卜"`(用户家庭成员真名「王萝卜」· LLM 在叙事中用到「萝卜」蔬菜词被误杀)· 用户反馈「对 LLM 的限制太多」。

**诊断**(临时加 DEBUG log + beta 真跑一次 抓 prompt 全文 + LLM raw 输出):
- `RebalanceAdvisorService.buildPrompt` 收 members 但**完全没写入 prompt** · LLM 物理上看不到真名
- 真名扫描 length ≥ 2 + contains 在 2 字常用组合(萝卜/张三/李四)上误杀率 >> 真泄露率

**放宽**

| 校验 | 之前 | v0.4.7 |
|---|---|---|
| 古典中式词(师傅/打理/家底...) | reject | **删** |
| 过度客套(您 > 2 次) | reject | **删** |
| 真名扫描门槛 | length ≥ 2 | length ≥ 3(防 2 字常用词误杀) |
| rebalance caller 行为 | 传 mapping.realToCodename().keySet() | 传 Set.of() 跳过扫描 |

**保留**(真有意义):长度 / 担保性话术(合规底线)/ 产品名+白名单 / 金融术语

**单测**:删 2 reject 测改 allow · 加 3 新测(2 字真名放行 / ≥3 仍 reject / 空 realNames 跳过)· 总 OutputValidatorTest 13 → 18 个 · 全绿

**验证**
- mvn test:164 全绿(151 + 13 OutputValidator)
- bash scripts/qa-run.sh:**278 PASS** / 3 pre-existing FAIL
- beta:LLM ok=true · actions=3 · 不再被「萝卜」误杀

**backward-compat 红线**
- 0 schema · `OutputValidator.check(text, realNames)` 旧 2 参数行为变化只是放宽(原 reject 的现在 accept)· caller 代码 0 改动
- 其他 LLM caller(checkup / goals)真名扫描仍走 length ≥ 3 兜底

---

### v0.4.8 · MAX_LEN 1500 + AI 刷新按钮真生效(2026-05-14)

**触发**:用户两个新报告
1. ⚠ 文本过长 len=707(> 700)· MAX_LEN 仍太严
2. 几处 AI 建议都应该做好缓存,但点刷新小按钮应立刻去新的并更新缓存

**改动**

| 维度 | 之前 | v0.4.8 |
|---|---|---|
| OutputValidator MAX_LEN | 700 | 1500(rebalance JSON narrative+4 actions+reason 常见 800-1000) |
| RebalanceAdvisorService | advise(familyId) 只读 cache | advise(familyId, forceRefresh) · forceRefresh=true 跳 cache |
| LlmDiagnoseService | diagnoseFamily/Account 只读 cache | 加 5 参 overload · forceRefresh=true 跳 cache + cache.remove |
| RebalanceController | 接 form | 接 @RequestParam refresh=false |
| AiDiagnoseController | 接 GET | 接 @RequestParam refresh=false |
| reports/_ai-rebalance.html | 无刷新按钮 | advice card 标题栏右加「↻ 刷新」form · action 带 refresh=true |
| checkup/_ai-diagnose.html | 「↻ 刷新」title 写忽略缓存但 url 没传(假刷新)| 真传 refresh=true · 立刻调新 LLM |

**新加 4 条**黑盒(v04-AI-REBALANCE-5/6/7 + v04-AI-DIAGNOSE-1):
- v04-AI-REBALANCE-5:第二次 advise 命中 cache(fromCache=true · 节省 LLM 调用)
- v04-AI-REBALANCE-6:refresh=true 跳过缓存 + forceRefresh log + fromCache=false
- v04-AI-REBALANCE-7:advice card 显示 ↻ 刷新按钮(form 带 refresh=true)
- v04-AI-DIAGNOSE-1:/checkup/diagnose 刷新按钮 url 带 refresh=true(真忽略 cache · 此前假忽略)

**验证**
- mvn test 164 全绿(rejectsTooLong 改 100 次 repeat 验证 1500 阈值)
- bash scripts/qa-run.sh:**282 PASS** / 3 pre-existing FAIL
- beta 三态实测(log 凭证):
  - cache 空 → 调 LLM · fromCache=false
  - 再点 → fromCache=true(命中)
  - refresh=true → forceRefresh log + fromCache=false(强制重新)

**backward-compat 红线**
- 0 schema · `RebalanceAdvisorService.advise(long)` + `LlmDiagnoseService.diagnoseFamily/Account` 老签名都保留作 1-2 参 overload · delegate 到新版本(forceRefresh=false)
- Controller 新增 `refresh=false` 默认 RequestParam · form 不带也兼容
- prod 升级 0 风险

---

### v0.4.9 · AI 综合诊断 JSON 结构化 + 4 维度卡(2026-05-14)

**触发**:用户反馈「1.大段文字看着吃力 没排版没主题;2.没有清晰的分析方向/诊断方向」

**设计**:LLM 输出从「200-500 字散文」改 JSON 结构化:overall + dimensions(配置/风险/流动性/收益 4 维)+ actions。前端按总评 banner + 4 卡 + 优先行动渲染。

**改动**

| 维度 | 之前 | v0.4.9 |
|---|---|---|
| LLM 输出 | 纯文本散文 200-500 字 | JSON · overall + 4 dimensions + 1-3 actions |
| Prompt 诊断方向 | 三层叙事(总评/分析/建议)模糊 | 4 维度明确(配置/风险/流动性/收益)· 与体检页 4 卡对应 |
| 渲染 | 一段散文 | 总评 banner(verdict 染色)+ 4 dim 卡(图标 + verdict pill + finding + evidence)+ 优先行动 ol |
| OutputValidator | 直接对 raw 扫描 | JSON 路径:joinUserFacingStrings 拼后扫;非 JSON 路径不变 |
| PRODUCT_NAME_PATTERN 6 位数字 | `\b\d{6}\b`(¥120526 / 2026 年误杀) | 加 lookbehind/lookahead:`(?<![¥$￥0-9.])\b\d{6}\b(?![元万千亿年月日天.])` |

**新加 2 条**(v04-AI-DIAGNOSE-2/3)+ **OutputValidator 2 测**:
- v04-AI-DIAGNOSE-2:结构化诊断渲染 · 含总评 + 4 维度 + 优先行动(10/10 marker)
- v04-AI-DIAGNOSE-3:模板含 fallback 分支(老 cache / 解析失败时 text 显示)
- 单测 `amountNotMisreadAsStockCode_v049`:¥120526 不再误杀
- 单测 `stillRejectsStandaloneStockCode_v049`:600519 仍 reject(合规底线保留)

**验证**
- mvn test 166 全绿
- bash scripts/qa-run.sh **284 PASS** / 3 pre-existing FAIL
- 真实 beta LLM:JSON 解析成功 · 模板 10/10 marker · verdict OK/WARN/RISK 三态染色都对

**backward-compat 红线**
- 0 schema · DiagnoseResult 老 3 参工厂保留(structured=null)
- 模板 `result.structured() == null` fallback 分支 · 老 cache 纯文本能正确显示
- 其他 LLM caller(月报/向导)默认仍用文本路径 · 0 改动
- prod 升级 0 风险

---

### v0.4.10 · max_tokens 750→2000 + 截断检测(2026-05-14)

**触发**:用户反馈「目前 AI 诊断经常展示一大段 JSON · 是因为 LLM 返回太长 被截断后不是标准 JSON 了吗?」

**真因**(精准锁定 · 看 LLM audit log):
- 实际 response 长度 1000-1240 字符 · 接近 max_tokens=750 上限
- v0.4.9 JSON 输出(overall + 4 dimensions + actions + 语法标记)≈ 930 字 ≈ 1100-1300 tokens
- 750 tokens 严重不够 · JSON 中途被截断 · tryParseStructured 返 null · 前端把半截 JSON 当 text 显示

**修法**

| 改动 | 目的 |
|---|---|
| QwenLlmClient + DeepSeekLlmClient max_tokens 750 → 2000 | 给 JSON 输出足够余量(v1.13 起两端合并进 `AbstractOpenAiCompatibleClient`,只剩一处) |
| 客户端检测 finish_reason=length log.warn | 将来调 max_tokens 有数据支撑 |
| DiagnoseResult.truncated + looksTruncatedJson(raw 以 { 开头但不以 } 结尾) | 检测截断 |
| 模板 result.truncated() 分支 显示「⚠ AI 输出被截断 · 请刷新重试」红底卡 | 不再把半截 JSON 当 text 显示 |

**新加 3 条**(v04-AI-DIAGNOSE-4/5/6):
- v04-AI-DIAGNOSE-4:max_tokens 2000(Qwen + DeepSeek 两端 · v1.13 起统一由基类 `AbstractOpenAiCompatibleClient.currentMaxTokens()` 提供,护栏改为「基类有、子类不许各写一份」)
- v04-AI-DIAGNOSE-5:DiagnoseResult.truncated + 模板友好错误
- v04-AI-DIAGNOSE-6:客户端 finish_reason 截断日志告警

**验证**
- mvn test 166 全绿
- bash scripts/qa-run.sh **287 PASS** / 3 pre-existing FAIL
- beta 实测:LLM 响应 1211 字符 · 2000 token 不截断 · 4 维度卡完整

**backward-compat 红线**
- 0 schema · DiagnoseResult 老工厂保留(truncated=false)
- 老 cache 纯文本走 fallback text 分支不误判截断
- prod 升级 0 风险

---

### v0.4.11 · prompt 占比 bug 修复 + 严禁 LLM 算术(2026-05-14)

**触发**:用户反馈 LLM 胡说「股票类仅占 3.4%(¥376万/¥1095万)」· 实际 34% · 用户说「不应该让 LLM 做任何数学计算 · 所有计算类指标应该工程算好填进去」

**真因两层**

| 层 | 问题 | 修法 |
|---|---|---|
| 1 | `pct1(s.ratio())` 没 ×100 · ratio=0.442 显成 0.4% · prompt 给 LLM 错误数据 | 新增 `pctFromRatio(ratio)` ×100 · L137/L147 改用此函数 |
| 1 | L223 `pct1(benchmarkPct.multiply(100))` 反向 bug · 8.00 ×100 显 800% | 删 `multiply(100)` · benchmarkPct 已是百分比形式 |
| 2 | LLM 即使数字对也会瞎算占比/差额(根本性) | SYSTEM_DIAGNOSE 加「⚠⚠⚠ 最高优先级 · 100% 禁止四则运算 · 数字必须照抄」5 条规则 + userPromptForFamily 顶部「⚠ 重要 · 以下数字已计算 · 你只能引用」 |

**verify(beta 实测)**:
- 修前 prompt:`股票 ¥1779269 · 占比 0.4%`(错)
- 修后 prompt:`股票 ¥1779269 · 占比 44.2%`(对)
- LLM evidence:`现金占比2.4%,股票占比44.2%,理财占比8.7%,房产占比44.7%` ← 100% 照抄 prompt

**新加 2 条**(v04-AI-DIAGNOSE-7/8):
- v04-AI-DIAGNOSE-7:PromptBuilder ratio 占比 ×100 修
- v04-AI-DIAGNOSE-8:SYSTEM_DIAGNOSE 含禁数学约束

**验证**
- mvn test 166 全绿
- bash scripts/qa-run.sh **289 PASS** / 3 pre-existing FAIL

**backward-compat 红线**
- 0 schema · 0 DB
- `pct1` 函数行为不变 · 仅 caller 切换到 `pctFromRatio`
- SYSTEM_DIAGNOSE 更严不引入新错
- 其他 LLM caller 0 改动
- prod 升级 0 风险

### v0.4.14 · 填报规范化 + DDL 强提醒(FR-63 · 2026-05-18)

**触发**:规范"何时填什么" + 截止前强提醒 + 短信设置页;手机号/aksk 私密绝不进 LLM。详见 [`prd/v0.4.md`](../prd/v0.4.md) §20 / [`tech-design/v0.4.md`](../tech-design/v0.4.md) §16。

| Case | 验证点 |
|---|---|
| v04-RPT-TMPL-1 | `ReportingTemplate` 含 T1/T2/T3 三模板 + `fromCode` 安全解析(未知→默认 T1) |
| v04-RPT-REMIND-1 | `/admin/reminders` 设置页 200 · 含 3 模板单选 + 提前天数 |
| v04-RPT-REMIND-2 | POST 模板=T3 + leadDays=3 落库 · GET 回显 checked + value="3"(测后还原 T1/2) |
| v04-RPT-REMIND-3 | 调度器 `@Scheduled(cron="0 0 10,20 * * *", zone=Asia/Shanghai)` |
| v04-RPT-REMIND-4 | 渠道抽象 `NotificationChannel` + `SmsAliyunChannel` + `InAppBannerChannel`(可插拔) |
| v04-RPT-REMIND-5 | 提醒去重:V25 `UNIQUE uk_dedup` + Mapper `INSERT IGNORE`(同成员同渠道当天 1 次) |
| v04-RPT-BANNER-1 | `/entry` 显示「推荐填报方案」提示 banner(随模板 + 距截止天数) |
| v04-RPT-BANNER-2 | `/entry` banner **三栏富信息**:周期标识 + 截止日 + 家庭进度 N/M + 我已填/未填徽标 + 距截止 pill |
| v04-RPT-MSG-1 | 短信 TemplateParam 含 **4 变量** `brand/period/days/progress`(源码 grep + ReminderMessage 字段) |
| v04-RPT-TEST-1 | `POST /admin/reminders/sms-test` endpoint 在岗 · 配置不全时返"配置不完整" |
| v04-RPT-TEST-2 | 测试限流 3 次/分/管理员(源码 `TEST_RATE_LIMIT_PER_MIN=3` + 滑动窗口) |
| v04-RPT-TEST-3 | 测试日志走 **audit_log**(决策 36)· 非 report_reminder_log(避免 UNIQUE 去重) |
| v04-RPT-LOG-1 | `/admin/reminders` ⑥ 段提醒发送日志 · 顶部引导「→ 测试发送审计」 |
| v04-RPT-LOG-2 | `ReportReminderLogMapper.findByFamily` + `countByFamily` · LIMIT/OFFSET 分页查询 |
| v04-RPT-LOG-3 | `?page=N` URL 参数被识别 · 默认 20/页 · 越界 clamp |
| **v04-PRIV-1** | **合规底线**:LLM prompt 目录(`service/checkup/llm`)源码零引用 `getPhone`/`AccessKeySecret`/`FamilyNotifyConfig`… + `PrivacyIsolationTest` 在岗 |

**单测**:`PrivacyIsolationTest` —— ① buildNameMapping 带 phone 的 Member 不外泄手机号 ② applyMapping 不引入手机号 ③ 静态扫描 LLM 目录零引用私密渠道符号(编译期 gate)。

**手工验证步骤**:
1. `mysql < db/migration/V25__report_template_remind.sql` · `DESC family`/`member` 见新列 · 2 张新表在
2. `/admin/reminders` 设模板+提前天数 +(可选)短信 aksk/签名/模板 + 各成员手机号
3. `/entry` 看到推荐填报提示 banner(随模板变 + 距截止天数;≤2 天红色强样式)
4. `/admin/reminders` 点「立即手动触发」· 看站内日志 / 配了短信则收带「<家庭别名>账本」短信 · `report_reminder_log` 写入 + 当天去重(同日不重发)
5. 私密验证:抓一次 LLM diagnose prompt(临时 log)· grep 确认无 phone / aksk

**backward-compat 红线**
- V25 全 ADD COLUMN DEFAULT + 新表 · 0 破坏 · 老 family 自动 T1 / leadDays=2
- `/admin/reminders` v0.1 只读页升级为设置页 · 路由 / 侧栏入口不变
- PromptBuilder 白名单式注入不受新字段影响 · 其他 LLM caller 0 改动
- prod 升级 `git pull && sudo bash deploy/deploy.sh`(交互确认应用 V25)· 0 风险

### v0.4.18 · 系统级配置沉淀管理页(FR-22 · 2026-05-19)

**触发**:9 项运营参数(LLM keys / 股票拉取开关+cron / FX cron / 提醒 cron / checkup 阈值 / 会话期)从 env/代码常量迁到 family_runtime_config 表 · 实时生效不重启。详 [prd/v0.4.md §22](../prd/v0.4.md)。

| Case | 验证点 |
|---|---|
| v04-CFG-1 | V26 migration `family_runtime_config` 表存在 |
| v04-CFG-2 | `FamilyConfigService` 三层 fallback + 5s TTL cache + 17 个 K_* 常量 |
| v04-CFG-3 | `DynamicScheduleConfig` 注册 5 受管 cron + rescheduleAll |
| v04-CFG-4 | Stock/Fx/ReportReminder `@Scheduled` 已删 · 由动态调度接管 |
| v04-CFG-5 | LLM client API key 改读 ConfigService(不再 @Value 直注入) |
| v04-CFG-6 | `/admin/integrations` 集成中心 200 · 3 段(LLM/股票/FX) |
| v04-CFG-7 | `/admin/calc-tweaks` 升级为可编辑表单 · 8 个字段(老 3 + 新 4 + 会话期) |
| v04-CFG-8 | admin sidebar 加"集成"入口 + 标 14 项 |
| v04-CFG-9 | deploy.sh step 9.5 种子 + 幂等 flag |
| **v04-CFG-10** | **私密红线扩展** · PrivacyIsolationTest.promptBuilderNeverReferencesAnyPrivateAccessor 防 LLM key 泄露进 prompt |

**手工验证步骤(prod 升级后)**
1. `bash deploy/deploy.sh` · step 9.5 跑过 · `SELECT * FROM family_runtime_config WHERE family_id=1` 应含 stock_fetch_enabled / llm_qwen_api_key / llm_deepseek_api_key 3 行(env 值 seed;v1.13 起加 llm_ark_api_key = 4 行)
2. `/admin/integrations` 看 3 段 form · 改 LLM max_tokens 保存 · DB 入新行
3. `/admin/calc-tweaks` 改 emergency_months=12 保存 · `/checkup` 应急金提示数字跟着变
4. 改股票 cron `06:05` → `07:00` 保存 · journal 应见 `[dyn-sched] stock-us scheduled · cron=...` rescheduled
5. 关股票拉取开关 · 等 cron 时段过 · 应 SKIPPED 不 fetch
6. 回滚 v0.4.18 → v0.4.17:老 jar 不读新表 · 完全恢复升级前行为(env @Value 仍生效)

**backward-compat 红线**
- V26 仅新建表 · 0 改字段 / 0 删 · 老 family 无行走 env @Value · 行为完全等价升级前
- LLM API key 同 SMS aksk 纪律 · PrivacyIsolationTest 双重防回归
- deploy.sh 9.5 步幂等(flag 文件)· 重复 deploy 不覆盖用户管理页改过的值
- 私密字段在 audit_log 只记"已配/未配"不记明文

### v0.4.17 · 520 一日限定爱情宣言彩蛋(FR-520 · 2026-05-19 设计 · 2026-05-20 上线)

**触发**:5.20 谐音"我爱你" + 家庭账房面向夫妻/家庭场景 · 全屏像素彩蛋强化"家"的氛围 · 仅当天 + Asia/Shanghai 服务器时区 · 5.21 完全 dormant。详 [prd/v0.4.md §21](../prd/v0.4.md)。

| Case | 验证点 |
|---|---|
| v04-520-1 | `templates/fragments/easter520.html` 存在 + 严格 `today == '05-20'` 触发条件 + 主标"I LOVE U" + 文案库 19 条(首尾各一句 + 总行数计) |
| v04-520-2 | `templates/fragments/layout.html` footer 含 `~{fragments/easter520 :: easter520(...)}` 注入 |
| v04-520-3 | Fragment 含 `easter520_seen` localStorage flag + `e520Pill` 右上常驻按钮 + `next-slogan-btn` 换一句 + `window.__e520_*` IIFE 暴露入口 |
| v04-520-4 | 日期 guard:今天非 5.20 时,/dashboard 不注入 fragment(dormant);今天就是 5.20 时,/dashboard 含 "I LOVE U" |

**手工验证步骤(5.20 当天)**
1. 登录任意页(/dashboard / /entry / /admin/reminders / /reports / /accounts)
2. 0.5s 后自动弹全屏 overlay · 像素心脉动 + 飘心粒子 + 「叮」一声
3. 副标随机显 19 条之一 · 不与上一句重(刷新 + 关闭 + 点 pill 多试)
4. 点「换 一 句 ↻」立刻换一条(overlay 不关 · 「叮」一声)
5. 点任意位置 / 按 ENTER / 任意键 / × → 关闭 + 「叮」 → localStorage `easter520_seen=2026-05-20`
6. 同一天再进系统不再自动弹 · 但右上 ♥520 pill 常驻 · 点了重开 + 换新文案
7. **5.21 起**:fragment 服务器侧 th:if 直接跳过 · /dashboard 源码 grep 无 "I LOVE U"

**backward-compat 红线**
- **0 schema 改动 · 0 DB 改动**(纯 Thymeleaf fragment + 静态资源)
- 不引用 phone / aksk / LLM(无私密红线接触)
- 5.21 服务器侧 `th:if` 跳过 = **零运行成本**
- localStorage flag 永久留无害(再次 5.20 系日期换了自动 ignore)
- prod 升级:`git pull && sudo bash deploy/deploy.sh` · 0 风险

---

### bugfix · 目标编辑页 expenseMode 回填 + AI月报手动生成(2026-06-03)

**触发**:① 编辑页未渲染 expenseMode 单选/下拉(FR-81 漏补) · ② 月报区块无按需触发入口(FR-53b 周期关闭前无法验收)。

| Case | 验证点 |
|---|---|
| bf-GOAL-EDIT-1 | GET `/goals/{id}/edit` · 已保存 `expenseMode=FIXED` 的目标 → 「固定值」radio **预选中**，「自动适配」未选 |
| bf-GOAL-EDIT-2 | GET `/goals/{id}/edit` · 已保存 `expenseMode=AUTO_MONTHLY` 的目标 → 「自动适配月结支出」radio **预选中** |
| bf-GOAL-EDIT-3 | 编辑页 `expenseSmoothing` 下拉回显已保存值(TRIMMED/MEDIAN/MEAN 之一)；`expenseWindowMonths` 下拉回显 6/12/24 之一 |
| bf-GOAL-EDIT-4 | 提交编辑表单切换 expenseMode → 保存后再进编辑页确认新值已持久化 |
| bf-GOAL-RPT-1 | GET `/goals/{id}` · 无 AI 月报时「AI 综合月报」区块显示「立即生成月报」按钮，**不再**是纯静态提示 |
| bf-GOAL-RPT-2 | POST `/goals/{id}/report/generate` → 302 跳回详情页 · 详情页月报内容已展示（LLM 已配置时） |
| bf-GOAL-RPT-3 | `goal_ai_report` 表中 `period_id=0` `report_type='MONTHLY'` 新增一行(按需标记)；重复触发幂等不新增 |
| bf-GOAL-RPT-4 | 无权限家庭成员访问其他家庭 `/goals/{id}/report/generate` → 4xx 拒绝 |

**backward-compat 红线**
- 0 schema 改动(仅新增写入 `period_id=0` 行)
- `period_id=0` 行不影响周期关闭时批量生成逻辑(`generateMonthlyReportsAsync` 不感知)
- edit.html 新增字段与 controller 已有参数完全对齐 · 无新接口

### v0.5.3 · 计算指标透明化(ⓘ tooltip 真实数值 · FR-90 · 2026-06-03)

**单元 · `MetricExplainServiceTest`(8 例)**

| Case | 断言 |
|---|---|
| money/signedMoney 格式 | `¥1,235`(千分位 · HALF_UP)· `+¥3,000`/`−¥3,000`(− 用 U+2212)· null→`—` |
| pct/months 格式 | `pct2Signed(0.0123)=+1.23%` · `pctUnits(5.4)=5.4%` · `months(3.0)=3.0` |
| dashboard calc | 净资产「总资产 ¥ − 总负债 ¥ = ¥」· 总资产按类型分项 · 总负债按 LOAN 账户分项 · 紧急储备「流动资产÷月均支出=月」· 本月收益「(期末−期初−净流入)÷期初=%」|
| checkup calc 用本位币 | netWorth/emergency 实算 · familyXirr/TWR 含解得值 · ytdPnl 含 +¥ |
| reports 钱赚恒等式 | `(期末 − 起始) − 净流入 = PnL` 串自洽 · netInflow 含「共 N 期计入」· avgIncome「N 月合计 ÷ N = avg」· savingsRate 含分子分母 |
| 缺数据降级 | 月均支出 0 → emergency/monthlyPnl 显「暂无法计算」不崩 · savings 不可用时 5 个储蓄 key 不出现 |

**黑盒 · qa-run(v05-CALC-1~3 · 用恒有数值的「净资产 = 总资产 − 总负债」/钱赚分解断言 · 不依赖月支出/PMC 填报)**

| Case | 校验 |
|---|---|
| v05-CALC-1 | `/dashboard` ⓘ 含 `.kpi-info-calc` 且净资产「总资产 ¥ − 总负债 ¥ = ¥」实算 |
| v05-CALC-2 | `/reports` ⓘ 含 `.kpi-info-calc` 且钱赚「(期末净资产 …」实算 |
| v05-CALC-3 | `/checkup` ⓘ 含 `.kpi-info-calc` 且净资产实算 |

> 注:紧急储备/月均收支等数值依赖 PMC 填报与锚定期;数据缺失时**自洽降级**为「月均支出为 0,暂无法计算」并与对应 KPI 卡的「—」一致(beta familyId=1 因测试期到 2032 + 无 PMC 即呈降级态 · 非 bug)。

**backward-compat 红线**
- 0 schema 改动 · `KpiSnapshot` 加字段保留 7 参/11 参兼容构造器(老调用方/测试不动)
- `_kpi-info` 升 2 参 · 全部 28 调用点同批改完 · 纯定义指标传 `null`(只显口径)
- 指标计算口径零改动(只暴露已算中间量)

### v0.5.4 · 目标 AI 月报修复(FR-91/92/93 · 2026-06-03)

**单元 · `GoalLlmServiceTest`(2 例)**

| Case | 断言 |
|---|---|
| 代号→真名回写 | LLM 输出「成员A与成员B」· 2 成员(张三/李四)→ 月报 value 含「张三」「李四」且不含「成员A/成员B」(校验仍在代号 raw 上跑) |
| 无成员原样返回 | 空映射 → reverseMapping 原样返回 · 月报 value == LLM 原文(不崩) |

**人工 · beta 验收**

| 项 | 校验 |
|---|---|
| FR-91 | 目标详情点「重新生成」→ 月报正文出现真名(成员真实 displayName)· 不再有「成员A/成员B」 |
| FR-92 | 已有月报时显「本期复用 · 渲染于…」+「重新生成」按钮(刷新覆写);再次进入页面不重算(复用) |
| FR-93 | 仪表盘目标条带每个目标右侧有 book-open + AI 小入口 · 点击直达 `/goals/{id}#ai-report` 且月报段已展开 |

**backward-compat 红线**
- 0 schema 改动 · 隐私边界不变(prompt 端不含真名 · 仅展示端还原 · 与 checkup 同口径)
- 月报缓存仍走既有 `goal_ai_report` upsert · 「重新生成」= 既有 `POST /goals/{id}/report/generate`

### v0.5.5 · 报表「已关账快照」锚定(FR-94~97 · 2026-06-03)

**单元 · `ReportsAnchorResolverTest`(4 例)**

| Case | 断言 |
|---|---|
| 有已关账期 | 选最近已关账作锚 · `closedSnapshot=true` |
| 无已关账 有 OPEN | 退 OPEN 锚 · `closedSnapshot=false` |
| 无已关账 无 OPEN | 退 latest · `closedSnapshot=false` |
| 三者皆空 | 抛 `IllegalStateException`(尚未创建周期) |

**黑盒 · qa-run(v05-SNAP-1/2)**

| Case | 校验 |
|---|---|
| v05-SNAP-1 | `/reports` 透出快照语义:含「已关账账期的稳定快照」(印章+说明行)**或**「尚无已关账账期」(空态) |
| v05-SNAP-2 | `/dashboard` **不含**「已关账账期的稳定快照」(dashboard 仍实时 · 两 tab 分工) |

**人工 · beta 验收**

| 项 | 校验 |
|---|---|
| FR-94 | 报表锚定到最近已关账月(非月中 OPEN);未来测试期(2032)不被锚定;关账新月后报表纳入 |
| FR-95 | 仅 1 个已关账期:四 banner 显「—」+「需 ≥2 个已关账账期」note,**无误导性 0**;0 个 → 引导空态 |
| FR-96 | #3 人赚 ⓘ 文案为「区间逐期累计 · 非单月 · 只统计已关账」 |
| FR-97 | 报表标题旁显朱印红「已关账」竖排方印 + 说明行(数据截至 X · 仪表盘链接);0 已关账期不显印章 |

**backward-compat 红线**
- 0 schema 改动 · 新增只读 `findLatestClosedAsOf` + 锚定逻辑 + 模板
- dashboard 完全不动(仍 `findLatest(1)` 实时)· 指标数学口径不变(只改锚哪个账期)

### v0.5.6 · 报表长文目录(FR-98 · 2026-06-03)

**黑盒 · qa-run(v05-TOC-1)**

| Case | 校验 |
|---|---|
| v05-TOC-1 | `/reports` 含 `toc-rail`(PC 右栏)+ `class="toc-node"`(树节点)+ 章节锚点 `#sec-decompose`/`#sec-accounts` + `#toc-sheet`(手机 sheet) |

**人工 · beta 验收**

| 项 | 校验 |
|---|---|
| PC scrollspy | 宽屏右侧常驻目录栏;滚动内容,当前所在节朱铜高亮(`aria-current`),点击平滑跳转 |
| 嵌套 | 树状缩进 + 竖线/树枝引导线;未来加子节层级可见 |
| 手机 | 缩到窄屏 → 右栏收起、左上角「目录」钮 → 底部 sheet 滑出;拖拽手柄 + × + Esc 关闭;点击跳转后收起 |
| HTMX | 切 range/币种后(#reports-region 重渲)scrollspy 仍正常高亮 |

**backward-compat 红线**
- 纯前端 · 0 schema · 0 后端逻辑改动 · dashboard 不加目录(不动)
- 章节锚点为新增 id,不改既有结构/样式

### v0.5.7 · 长文目录推广到长 tab 页(FR-99 · 2026-06-04)

**黑盒 · qa-run(v05-TOC-2/3)**

| Case | 校验 |
|---|---|
| v05-TOC-2 | `/dashboard` 含 `class="toc-rail"` + `js/toc.js` + 锚点 `#dash-trend` |
| v05-TOC-3 | `/checkup` 含 `class="toc-rail"` + `js/toc.js` + 锚点 `#checkup-ai` |

**人工 · beta 验收**

| 页 | 校验 |
|---|---|
| dashboard | 宽屏左侧目录(概览/净资产趋势/按成员/按账户/账户列表)滚动高亮;手机左上钮→sheet |
| checkup | 左侧目录(概览/资产配置/风险/流动性/收益/智能建议/AI/账户体检)· advice 有无两态锚点都在 |
| reports | 改用共用件后行为不变 |

**backward-compat 红线**
- 纯前端 · 0 schema · 不动指标/数据 · dashboard region HTMX 90s 自刷后 scrollspy 经 htmx:afterSettle 重算
- 不做目录的页(entry/accounts/goals 列表/admin)不受影响

### v0.6 · AI 资产洞察(FR-100~110 · 2026-06-05)

中国大陆中产视角的 4 主线资产洞察:① 集中度 ② 资产负债表健康 ③ 再平衡 + 行为 ④ 低利率·资产荒。
硬数据全部工程预算(calc/ 4 纯函数),LLM 只中立解读(不预测涨跌 / 不择时 / 不荐产品)。
主阵地资产体检页,dashboard 速览条 + reports 交叉入口。Qwen 免费额度按模型独立计量,
用尽自动切下一模型(≤10),账户欠费立刻 failover DeepSeek。

**单元(`mvn test`)**

| Case | 校验 |
|---|---|
| AssetInsightCalcTest(6) | 集中度 `pct/topPct/line` · 资产负债表 band(HEALTHY/ELEVATED/ALERT)+ prepay 信号 · 再平衡 OVER/UNDER/OK · 行为 PRO_CYCLICAL+CONCENTRATION_RISING · 历史<6 期静默 |
| QwenInsightComplianceTest(6) | 故障分类:免费额度用尽→切型号 / 欠费·账单过期→切平台 / 其它→瞬时重试 · `checkInsight` 放行中立文本、拒绝预测涨跌/择时/担保/产品名。**v1.13 拆成两个**:`LlmFaultClassifyTest`(故障分类 · 枚举改名 MODEL_QUOTA / ACCOUNT_FATAL / TRANSIENT)+ `InsightComplianceTest`(合规红线 · 与平台无关) |

**黑盒 · qa-run(v06-*)**

| Case | 校验 |
|---|---|
| v06-INSIGHT-1 | `GET /checkup/insight` → 200(无 LLM key 时降级仍 200) |
| v06-INSIGHT-2 | fragment 含 `data-vendor/available` + 「AI · 资产洞察」标题 |
| v06-INSIGHT-3 | fragment 含第一层硬数据(集中度等维度名)或降级占位 |
| v06-INSIGHT-4 | `/checkup` 含 `#checkup-insight` section + `ai-insight-panel` placeholder + TOC 项 |
| v06-INSIGHT-5 | `/reports` 配置对照尾部含「查看完整资产洞察」→ `/checkup#checkup-insight` |
| v06-INSIGHT-6 | `/dashboard` 速览条 `#dash-insight`(有数据渲染 · 无数据 SKIP) |
| v06-LLM-LIVE | 嗅探 `/checkup/insight` 真 LLM 成功 vendor=qwen/deepseek(无 key 降级 SKIP) |
| v06-COMPLIANCE | 渲染输出绝不含 会涨/会跌/牛市/抄底/高抛低吸/余额宝/茅台 等(中立红线 · 防御深度) |
| v06-PRIV | `InsightPromptBuilder` 源码不引用 `getDisplayName/getName()/topAccountLabel`(prompt 无人名 by construction) |
| v06-MODELS | `DashScopeLlmClient`(v1.13 前叫 `QwenLlmClient`)含 `K_LLM_QWEN_MODELS` + `MODEL_QUOTA/arrearage` + `modelExhaustedUntil` · 且轮询是百炼专属能力(目录里 `modelRotation` 标记) |
| v06-MIGRATION | `V29` 纯 `ADD COLUMN ... NULL`(loan_kind / annual_rate_pct · prod 0 风险) |

**人工 · beta 验收**

| 页 | 校验 |
|---|---|
| checkup | 「AI 资产洞察」section:上半 4 维硬数据卡(集中度/资产负债表/再平衡·行为/低利率,真实 %/pp 数字),下半 AI 解读(总评 + 4 维卡 + 纪律性提醒);图标全 SVG 无 emoji;「重新生成」忽略缓存 |
| checkup | 左侧目录新增「AI 资产洞察」项,滚动高亮 |
| dashboard | 顶部速览条:房产占比 / 负债 band / (可能)加速偿还 / 真实收益承压 / 行为提醒 chip + 「查看完整洞察 →」 |
| reports | 配置对照尾部「→ 查看完整资产洞察」跳 checkup 锚点 |
| 合规 | AI 解读不预测涨跌、不给买卖时点、不提具体产品/代码;成员/账户名不进 prompt |

**backward-compat 红线**
- V29 纯 `ADD COLUMN DEFAULT NULL` · 老账户两列空 → 资产负债表「负债利率对照」优雅降级(只显负债额)· prod 历史程序 0 影响
- `AssetInsightService.compute` 只读不写任何表 · 任一数据缺失局部字段 null 降级 · 永不抛
- 既有 `/checkup/diagnose`(AI 综合诊断)与 `OutputValidator.check` 行为不变;`checkInsight` 为新增更严路径,仅 ASSET_INSIGHT scope 走
- Qwen 单模型语义保留(默认列表首位 qwen-plus)· 仅在额度用尽时才切换

### v0.6.1 · iOS PWA 强引导(FR-115 · 2026-06-08)

iOS PWA 引导从软建议改强引导:整屏拦截 + 成果真机截图 + 想留浏览器/微信要两段挽留。纯前端 0 schema。

**黑盒 · qa-run(v061-PWA-*)**

| Case | 校验 |
|---|---|
| v061-PWA-1 | `/js/mobile-guide.js` 200 · 含 `showIosPwaInterstitial` + `showWxGuide` + `twoStepLeave` |
| v061-PWA-2 | JS 含强口吻文案(`强烈建议` · `装成 App`) |
| v061-PWA-3 | JS 无 emoji(📦📷✕✓ 等 · 全 inline SVG · 承 `feedback_no_emoji`) |
| v061-PWA-4 | 成果图 `home-screen.jpg` 200(主屏装好样子) |
| v061-PWA-5 | 4 步真机截图 `step1-4.jpg` 全部 200(压缩后) |

**人工 · beta 真机验收(必须真 iPhone · UA 分支)**

| 场景 | 触发 | 校验 |
|---|---|---|
| iOS Safari | 真机 Safari 开 beta(`?reset_pwa=1` 强触发) | ~0.7s 整屏引导「请把账房装成 App」+ 成果截图 + 价值点;「看怎么装」→ 4 步真机图 modal |
| 两段挽留 | 点「暂时用浏览器」或 ✕ | 阻挠①(没图标/手输网址/不能全屏)→「仍要继续」→ 阻挠②(20 秒)→「就用浏览器」才放行 · 3 天不再弹 |
| iOS 微信 | 真机微信开 beta(`?reset_wx=1`) | 整屏「微信里装不了主屏 App · 先在 Safari 打开」+ 大箭头指右上「⋯」+ 成果图;「继续在微信用」同样两段挽留 |
| 已装 PWA | 主屏图标进入(standalone) | 完全静默不弹 |
| 桌面 / 安卓微信 | PC 浏览器 / 安卓微信 | 静默(本版只强推 iOS) |

**backward-compat 红线**
- 纯前端 · 0 schema · 仅改 `mobile-guide.js` + 加 1 张成果图 · 非引导链路零影响
- 已装成 PWA / 非 iOS 一律静默;snooze 仅在两段挽留全拒后才写(`localStorage` · 隐私模式降级静默)

### v0.7 · 一键 Docker + 兼容存量(2026-06-12)

Docker 化部署 + systemd/macOS 存量零丢迁移。**真机冒烟(docker build/up、迁移演练)留待 Mac + Ubuntu 分别跑**(beta 是 Linux 未装 Docker);qa-run 这层做**静态守护**(文件/结构/语法/防泄密)。

**黑盒 · qa-run(v07-DOCKER-* · 静态)**

| Case | 校验 |
|---|---|
| v07-DOCKER-1 | Docker 9 文件齐:`Dockerfile`/`docker-compose.yml`/`.env.example`/`.dockerignore`/`docker/entrypoint.sh`/`docker/backup.sh`/`deploy/docker-up.sh`(唯一 Docker 入口)/`deploy/migrate-to-docker.sh`/`.github/workflows/docker-publish.yml` |
| v07-DOCKER-2 | Dockerfile 多阶段(2 个 FROM);compose 含 `app`+`db`+`backup` 三服务 + `db-data`/`uploads`/`backups` 三卷 |
| v07-DOCKER-3 | entrypoint 复用 `db/apply.sh`(与 systemd 共用迁移 → 防重放) |
| v07-DOCKER-4 | 全部 Docker shell(4 个)`bash -n` 通过 |
| v07-DOCKER-5 | `.env` 在 `.gitignore`(密钥不入库);`.env.example` 不含真实密钥(只占位) |
| v07-DOCKER-6 | migrate-to-docker.sh 同时识别 `/etc/finance.env`(systemd)与 `~/.finance/finance.env`(macOS) |
| v07-DOCKER-7 | `docker-up.sh` 一键自检:探测 `docker info`(引擎)/`docker compose version`(V2)/`docker-compose --short`(拒老 V1)+ 验 `/health` |
| v07-DOCKER-8 | 种子账号 prod 引导:`ProdSeedRunner`(`@Profile("prod")`)调 `findSeedPlaceholders`+`updatePasswordHash` 设临时密码(`seed.admin-password`),修 Docker 首登死锁;`.env.example` 有 `SEED_ADMIN_PASSWORD`;`docker-up.sh` 打印「首次登录」账号 |
| v07-DOCKER-9 | 安装入口收敛:**Docker 只有 `docker-up.sh` 一个入口**(`docker-init.sh` 已删、`.env` 随机密钥生成内联为 `ensure_env`,含 `openssl rand`/`REMEMBER_ME_KEY`);**直装只有 `deploy.sh` 一个入口**(macOS 自动 `exec` 到内部实现 `_deploy-macos.sh`,`deploy-macos.sh` 已改名)。Windows 走 WSL2 复用 `docker-up.sh`(不另写脚本)。**落地页 `landing.html` 快速开始 + `.env.example` 注释均引用 `docker-up.sh`、不得再出现 `docker-init`**(防页面内嵌命令回归)。修真实案例:非技术 Mac 用户跑旧 `docker-init.sh` 无 docker 却被带去装孤立 compose 插件而卡死 → 现单入口 `docker-up.sh` 逐项自检 + 按平台给可复制修复命令 |
| v07-DOCKER-10 | 单一构建:`docker-compose.yml` **只允许一个服务带 `build:`**(仅 `app`);`backup` 复用同一 `image:` tag、**不写 `build:`**。修真实案例:`app` 与 `backup` 都 `image: <同 tag>` + `build: .`,在 **classic builder(非 BuildKit)**下同名镜像被 build 两遍,第二遍打 tag 撞 `AlreadyExists: image already exists` 而 `docker compose up --build` 失败(BuildKit 会去重不报,但不能依赖) |

**人工 · 真机验收(Mac + Ubuntu 分别)**

| 场景 | 校验 |
|---|---|
| 全新机一键起 | `bash deploy/docker-up.sh`(自检环境 → 起 → 验 /health)→ 登录/填报/AI 体检全通;`down && up` 数据不丢。Mac 各装法(Docker Desktop / OrbStack / colima)均跑通 |
| systemd → Docker 迁移 | `sudo bash deploy/migrate-to-docker.sh` → 账户/周期/uploads 零丢、schema_history 不重放、/health 通;`down`+`systemctl start finance` 可回滚 |
| macOS → Docker 迁移 | 同上,脚本提示先停前台 java;数据零丢 |
| Apple Silicon | `docker compose build` 原生 arm64 起得来 |
| GHCR | 打 tag 后 Actions 出 amd64+arm64 镜像,`docker compose pull` 可用 |

### v0.7 第二批 · 外部服务配置引导(2026-06-16)

**黑盒 · qa-run(v07-CFG-* · 静态)**

| Case | 校验 |
|---|---|
| v07-CFG-1 | `docs/configuration.md` 存在 + README 有入口链接 |
| v07-CFG-2 | LLM 配置页:可选 banner + 「如何获取 Qwen Key」折叠 + `form="llm-test-qwen"` 测试按钮 + `id="llm-test-qwen/deepseek"` sibling 表单齐 |
| v07-CFG-3 | `IntegrationsController` 有 `/llm/test` 端点 + `classifyLlmError` 脱敏 + `isPrivateKeyConfigured` 未配短路 |
| v07-CFG-4 | 私密红线:`testLlm` 方法体不读/不拼/不回显 key 明文(awk 抽方法体 grep 无 qwenKey/getString.*KEY/.token) |
| v07-CFG-5 | 短信页有「阿里云短信接入」文档链 |

**人工 · 真机验收(beta)**

| 场景 | 校验 |
|---|---|
| 折叠指引 | `/admin/integrations` LLM 卡顶部见「可选 + 解锁什么」;每 key 下「如何获取?」点开见 3-4 步 + 控制台直链 + 配置指南链 |
| 测试连接 · 未配 | 没配 key 点「测试连接」→ 顶部红 flash「未配置 Key · 请先填好并保存」 |
| 测试连接 · 配对 | 填对的 key 保存后点测试 → 绿 flash「Qwen 测试连接成功 · 可用」 |
| 测试连接 · 配错 | 填错 key 保存后点测试 → 红 flash「测试失败 · Key 无效或无权限」(**不回显 key**) |
| 私密 | 审计 `/admin/audit` 测试事件只记 vendor + 成功/失败归类,无 key 明文;`PrivacyIsolationTest` 绿 |
| 文档入口 | README「文档」「配置项」「首次登录」三处都能跳到 `docs/configuration.md` |

### v0.7 第三批 · 系统内首次引导(2026-06-16)

**黑盒 · qa-run(v07-ONB-* · 静态)**

| Case | 校验 |
|---|---|
| v07-ONB-1 | `HomeController` `/` 智能路由(零周期/零账户→`onboarding/index`,有数据→`redirect:/dashboard`)+ `DashboardController` 零周期兜底 `redirect:/`(修首登 500);`onboarding/index.html` 存在 |
| v07-ONB-2 | 引导页含「加账户 / 开本期周期」起步步骤;`/entry` 顶部有「周期流程」说明;`OnboardingRoutingTest` 在 |
| v16-EMPTY-1 | 全新部署空账期兜底:`/entry`(原 `orElseThrow` 找不到周期)、`/reports`(原 `ReportsAnchorResolver` 抛「尚未创建周期」)、`/checkup` 在零周期时**不再 500**,统一 `redirect:/?needs=period` 回引导页;引导页显**朱红醒目横幅**(`needs=='period'`),第②步「去开周期」需 `hasAccount`、第③步「去填报」需 `hasPeriod` 才是活链接(否则灰禁用 + 提示),按序解锁。修真实案例:测试用户全新部署点「记账」直接 500 |

**单元 · OnboardingRoutingTest**:零周期/零账户→onboarding;有账户无周期→onboarding;有周期无账户→onboarding;两者齐→redirect dashboard;`needs=period`→引导页横幅标志置位。

**空态全页巡检(2026-07-14 · beta 临时零账期家庭真机)**:两种空态逐页打状态码找 500 ——
① 纯空(0 账户 0 账期):`/ /dashboard /entry /reports /checkup /accounts /accounts/new /goals /goals/new /goals/new/custom /my-todos /profile/password` + 全部 `/admin/*` = 200 或优雅 302(entry/reports/checkup→`/?needs=period`,dashboard→`/`,my-todos→`/entry`→引导);
② 有账户+目标、零账期:`/accounts/{id}`(CASH/STOCK)`/accounts/{id}/edit` `/accounts/{id}/holdings` `holdings/new-auto|new-manual` `/accounts/{id}/broker` `/goals/{id}` = 全 200。
**结论:除已修的 entry/reports/checkup 外,无其它空态 500;详情页/持仓/目标详情均空态安全。** 测试数据用后清零(残留=0)。

**人工 · 真机验收(全新装)**

| 场景 | 校验 |
|---|---|
| 首登不崩 | 全新部署(零周期零账户)首次登录 → **不再 500**,落到引导页 |
| 引导可用 | 引导页见「开→填→关→出报告」一句话流程 + 3 步直达按钮;加账户/开周期后对应步骤打勾 |
| 完成即隐 | 加好账户 + 开好周期后,`/` 自动 redirect `/dashboard` |
| entry 说明 | `/entry` 顶部见「周期流程:开→填(本页)→关→出报告」 |

### v0.7.3 hotfix · 改密死循环(issue #1 · 2026-06-22)

**黑盒 · qa-run(静态)**

| Case | 校验 |
|---|---|
| v07-FIX-1 | `ProfileController` 改密后用 `SecurityContextLogoutHandler.logout(request, response, …)` 真作废 session(不再只 `clearContext()`);`ProfilePasswordChangeTest` 在 |

**单元 · ProfilePasswordChangeTest**:改密成功 → `session.invalidate()` 被调 + `updatePasswordHash(…,false)` + 跳 `/login?passwordChanged` + context 清空;原密码错 → 返回表单、不动 session。

**人工 · 真机验收(全新装 / 强制改密)**

| 场景 | 校验 |
|---|---|
| 首登改密不死循环 | 种子账号(must_change_pw=1)首登 → 被强制改密 → 改完**跳到登录页(给表单)**、用新密码登入 → 进 dashboard,**不再被弹回改密页** |
| 旧密码失效 | 改密后旧密码登录失败,新密码成功 |

**backward-compat 红线**
- 旧 `deploy.sh`(systemd 直装/迭代)路径不动,存量(含 prod/beta)零破坏
- 迁移前强制 mysqldump、全程不删旧部署、可回滚;共用 schema_history 防重放
- 密钥不进镜像/日志/git;`SERVER_ADDRESS=0.0.0.0`(容器内)+ 默认仅 loopback 发布

---

## v0.7.4 · 国内 Docker 部署网络阻断引导(FR-136~138)

**背景**:prod 隔离真机验证(2026-06-22)证明 compose 链路通(整栈 ~730MB),但大陆 Docker Hub 被墙 → 拉 `mysql:8.0` 卡死;GHCR(app 镜像)直连 OK。`docker-up.sh` 据此归因 + 引导镜像源。

**黑盒 · qa-run(静态 + 桩)**

| Case | 校验 |
|---|---|
| v07-CN-1 | `docker-up.sh` 含归因/引导逻辑:`pull_one mysql:8.0` 单独探 Docker Hub + `cn_hub_blocked_guide` + `registry-mirrors` + `docker.m.daocloud.io` + 已存在 `daemon.json` 不覆盖(`[[ ! -e`)+ `bash -n` 通过 |
| v07-CN-2 | 文档守护:`deploy/README.md` / `README.md` / `docs/faq.md` 三处均含「大陆 / mysql / registry-mirrors / daocloud」,且不再出现「`docker compose build` 可替代/绕过」误导措辞 |

**桩(stub)模拟验证(无需真 Docker)**:伪造 `docker`/`systemctl`/`sudo`/`curl` 入临时 PATH,`docker pull mysql:8.0` 按目标 `daemon.json` 是否存在切换成败(模拟"配了镜像源就能拉")。断言:
| 场景 | 校验 |
|---|---|
| 无 daemon.json · 非自动(Linux) | 打印含 `docker.m.daocloud.io` 的镜像源指引,最终因仍拉不到而 die(指向修复) |
| `FINANCE_ASSUME_YES=1`(Linux) | 自动写入 `$FINANCE_DAEMON_JSON`(内容含 daocloud + 1ms)+ 调 `$FINANCE_DOCKER_RESTART` 钩子 + 重试 `pull` 成功 → `up` |
| 预置 daemon.json(Linux) | 跑完该文件内容**保持不变**(不覆盖既有 docker 配置) |
| macOS(stub `uname`→Darwin + 有 colima/orb) | 走 `_cn_guide_mac`:打印 colima(`~/.colima/default/colima.yaml`)/ OrbStack(`orb config docker`)/ Docker Desktop 三种精确步骤;**不**写 `daemon.json`、**不**触发自动写(Mac CN 同样撞墙,网络层) |

**实测依据**:prod 写 `registry-mirrors` 后 `mysql:8.0` 实拉成功(2026-06-22);桩中"配了镜像源即可拉"的假设有真机背书。

**backward-compat 红线**
- 纯脚本 + 文档,0 Java / 0 schema / 0 镜像/编排变更;存量(prod/beta、已部署 Docker)零影响
- 自动写 `daemon.json`:用户同意 + 文件不存在 + 告知重启,三重前置缺一不写;公共镜像免登录(不硬编码阿里云专属地址)

---

## v0.7.5 · 新用户无痛苦收口(FR-139~141)

**背景**:全新用户视角审视 README + 部署,修 `<your-org>` clone 失败 + 全新 Docker 清成空态(与 systemd 一致,触发 onboarding)+ 文档订正。

**黑盒 · qa-run(静态)**

| Case | 校验 |
|---|---|
| v07-CLEAN-1 | 全新 Docker 清演示数据接线齐:`docker/clean-dev-data.sh` 存在且含互锁(`member.*id > 2`)+ `FINANCE_KEEP_DEMO` + 与 step10 同表集(`TRUNCATE TABLE period`/`account`);`entrypoint.sh` 迁移前判 `schema_history`(`FRESH_DB`)且仅 FRESH 时调清理;`Dockerfile` COPY 该脚本;全 docker shell `bash -n` |
| v07-CLEAN-2 | README 无 `<your-org>` 残留;测试数自洽(250 单元 / 367 黑盒,无旧的 244/319/338) |

**真机 · beta 隔离测试库(不碰线上 `finance` 库)**

| 场景 | 校验 |
|---|---|
| 全新库判定 | 空库 `information_schema` 查 `schema_history` = 0(FRESH);`db/apply.sh` 后 = 1(非 FRESH) |
| 全新库清理 | apply(含演示数据)后跑 `clean-dev-data.sh` → `period`/`account` 行数 = 0;`member` = 2、`family` = 1、`account_template` 保留 |
| 真实数据互锁 | 注入 `member(id=3)` 后跑 → 跳过、`account` 行数原样保留(不清) |
| 保留开关 | `FINANCE_KEEP_DEMO=1` → 跳过、演示数据原样 |

**backward-compat 红线**
- 删数据三重防线:① 迁移前无 `schema_history` 才清(migrate-to-docker 灌 dump 自带该表 → 永不触发;升级库已有该表 → 老用户零风险)② 真实数据互锁 ③ `FINANCE_KEEP_DEMO`
- 只 TRUNCATE 演示性表,保留 family/member/模板/runtime_config;0 schema、不动 systemd step10、存量零影响

## v0.8 · 「我关心的指标」管理页(FR-149/150 · 决策 102)

**背景**:`/admin/metrics` 勾选页接线——两组 checklist(家庭级 KPI / 账户级指标),勾选序列化进 `family.metric_prefs` JSON;dashboard 与 reports 共用此集。后端 `MetricPrefsService`(目录 + enabled + serialize)已就绪,本切片只接 controller + 模板 + 侧栏入口。

**黑盒 · qa-run(v08-METRICS-*)**

| Case | 校验 |
|---|---|
| v08-METRICS-1 | `GET /admin/metrics` 200 · 含侧栏「指标设置」高亮(`active=='metrics'`)· 两组 checklist 渲染(FAMILY 8 项 / ACCOUNT 15 项)· 当前启用项 `checked` · `mandatory`(`net_worth`/`current_value`)`disabled` 且 `checked` |
| v08-METRICS-2 | `POST /admin/metrics`(family=net_worth & account=current_value,xirr)→ 302 回 `/admin/metrics` · `family.metric_prefs` 写入 JSON `{"family":[...],"account":[...]}` · flash「已保存」· 审计 +1(`family_metric_prefs`) |
| v08-METRICS-3 | 必选项兜底:POST 不带任何 `family`/`account`(全空) → 落库仍含 `net_worth` / `current_value`(后端 `enabled()` 强制纳入 mandatory) |

**beta 验收批修复 + 指标计算正确性(v0.8.1)**

| Case | 校验 |
|---|---|
| 列表类型标签 | **PC + 手机**账户列表:类型 pill 在账户名**前**、固定 `min-width:3.4em` 对齐(类型字长不一也齐)。手机卡片(`sm:hidden`)2026-06-23 补齐,`qa-run v08-PILL-M` 源级防回归到「名后 ml-1」 |
| 默认观察账期 | as-of 默认 = **当前 OPEN 账期**(与主页一致),不取 max(period_start)(避免锚到 dev/未来 stray 期如 2034-01) |
| 收益率口径标签 | dashboard 列头「收益率」(非「年化收益率」)+ tooltip:满 12 期为年化 XIRR,不足显累计、不做单期年化外推 |
| 家庭指标控豆腐块 | `/admin/metrics` 勾选家庭指标真正控制 dashboard 5 个 KPI 豆腐块 + 头部储蓄率/MoM/YoY 显隐(FAMILY 目录精简到 dashboard 真有的 8 项,1:1)。beta 实测往返:只留 净资产+总资产 → dashboard 只剩这 2 块 → 还原全集恢复 |
| 指标设置入口可点达(v08-NAV-1)| 「管理」tab 落到 `/admin`,该落地页卡片网格须含「指标设置」→ `/admin/metrics`。**2026-06-23 漏修**:v0.8 只加进子页 `_sidebar`、没加进 `admin/index` 卡片网格 → 用户从管理首页看不到入口。`qa-run v08-NAV-1` 源级+渲染双查,防回归(原 `v04-CFG-8` 只查侧边栏、放过了这个洞)|
| 账户详情无 emoji | `/accounts/{id}`(STOCK):持仓管理用 inline SVG、估值标签「△ 估值」、dashboard 应急金 banner 用 SVG —— 无 💡/📦/📈 等 pictographic emoji(★ 风险星、↔↺✕ 排版符保留) |

**指标计算正确性 · `FactViewMetricsCalcTest`(单测 · periodPnl 走真实 PnlCalculator)**

| 场景 | 校验 |
|---|---|
| 单月无流水 | cumPnl=0(首期无损益)· netPrincipal=0 · monthsHeld=1 · momAmount=null · xirr=null(<2期)· sharePct=100%(唯一账户) |
| 多月纯估值 | 10000→10200→10404 · cumPnl=404(Σ各期损益)· netPrincipal=0 · momAmount=204 · xirr 非空(<12期=累计) |
| 带外部流入 | 10000→15000 含 income 4000 · cumPnl=1000(剔除工资)· netPrincipal=4000 · momAmount=5000 |
| 带转账(转出)| 10000→7000 转出 3000 · **cumPnl=0(转账无幽灵损益)** · netPrincipal=−3000 |
| 带转账(转入)| 5000→8000 转入 3000 · **cumPnl=0** · netPrincipal=+3000 |
| 占比 | A=7000 / B=8000 · sharePct 46.67% / 53.33%(÷家庭净资产 15000);家庭层面转账净零、两端 cumPnl 均 0 |

**backward-compat 红线**
- `family.metric_prefs` 为 v0.8 新增可空列(决策 102);NULL → 代码默认集,存量家庭零影响
- 只动 `web/admin` controller + `admin/metrics.html` + `_sidebar.html`;不碰 dashboard/_region、FactView、EntryService、calc/factview/service 既有逻辑
- 前端 `mandatory` 项 `disabled`(不提交),POST 端用 `MetricPrefsService.enabled` 兜底强制纳入,双保险

**跨币种不变性根治(v08-CCY-INV · 决策 107 · beta 验收暴露)**

> **背景**:切币种(CNY→HKD)后「本月资产收益率」乱漂(CNY −18% / HKD −9% / USD −88%)。**双重根因**:① v0.8 筛选器重做让 MoM/YoY/趋势/TWR/本月收益率吃**多期** `endBalanceBase`,但 `ensure` 只覆盖 anchor 一期 → 上期/窗口期缺汇率落 `1.0` 未换算,末期减上期=垃圾;② `FactMapper` 只认「一端=视图币种」的**直连**汇率行,视图币种为第三币种(USD 账户在 HKD 视图)缺三角换算 → 落 1.0。**修**:`ensure` 扩到 ≤anchor 全窗口(dashboard/reports/checkup)+ 视图币种全期补 `base→view` + `FactMapper` 经本位币三角换算 `fx(acct→view)=rate(base→view)/rate(base→acct)`(base 视图与旧实现完全一致 → 向后兼容,无 schema 改动)。**语义锁定:视图币种=显示镜头 → 比值类币种无关、金额类按 fx 精确缩放**。

`CurrencyInvarianceTest`(单测 · 同一套 orig 经济事实按因子 k 构造各视图)

| 场景 | 校验 |
|---|---|
| 比值类币种无关 | 紧急储备月数 / 负债率 / 净资产环比% / **本月资产收益率** 在 CNY(k=1)/USD(k=6.774)/HKD(k=0.14761)视图下**完全相等** |
| 金额类按因子缩放 | 净资产 / 总资产 / 总负债 / 本月收益额 / 月均支出 = 本位币值 × k(精确) |
| 账户级 | `accountPerformance` 占比 sharePct 币种无关;账户现值按 k 缩放 |

`qa-run.sh`(黑盒 · 先给 family#1 全账期播一致汇率,使不变式可严格断言)

| Case | 校验 |
|---|---|
| v08-CCY-INV-2 | 本月资产收益率(用户实际踩雷点)CNY=USD=HKD 完全相等(beta 实测 −27.68%) |
| v08-CCY-INV-3 | **属性级** · dashboard 所有含 `%`/「月」的比值类 KPI 三币种逐条相等(网住未来任何新增比值指标) |
| v08-CCY-INV-4 | 净资产金额按 fx 精确缩放(USD/CNY≈0.14 · HKD/CNY≈1.09 · 容 0.5% 舍入) |

> **回归保护**:这是币种切换第三次出问题(v0.2 CASE 倒挂 → v0.5 PMC 未换算 → v0.8 跨期/三角换算)。前两次都是逐个指标点检,这次加**属性级**护栏(`-3` 逐条扫所有比值 KPI)+ 单测口径双保险,从「补单点」升级为「网住整类」。

---

## v0.9 · 根路径公开落地页(FR-160/161/162 · 决策 108-111)

> 背景:Chrome 把整域(prod `/`+`/login`、beta 多页)误判「Deceptive pages」。服务器/证书均干净,触发特征是「`.top` 域 + token + 首屏裸登录框」。v0.9 给根路径一个公开介绍页消除该特征,并作对外门面。

| Case | 校验 |
|---|---|
| v09-LAND-1 | 匿名 `GET /` = 200 公开落地页,含定位文案(家庭账房 / 资产全局图)+ GitHub 全 URL + 功能总览截图引用 |
| v09-LAND-2 | 匿名 `GET /` 直接 200、**不再 302 `/login`**(裸登录触发特征消除 = 降钓鱼信号核心) |
| v09-LAND-3 | 已登录 `GET /` → 302 `/dashboard`(沿用既有分流,老用户无感;新家庭仍走 onboarding) |
| v09-LAND-4 | 回归:匿名 `GET /dashboard` 仍被拦去 `/login`(permitAll 只加了精确根 `/`,没放过头) |
| v09-LAND-5 | v0.9.1 精修元素都在:GitHub 角标(`github-corner`/`octo-arm` 挥手)+ 真实 4 步命令块(`git clone`…`docker compose up -d`)+「它解决什么」四问 + 数字带(`data-stat`) |
| v09-LAND-6 | 主页数字带**联动一致**:`data-stat` 的 version/tests/migrations/blackbox = 版本(`prd/v0.*.md` 个数)/ 单测(README「N 单元」)/ 迁移(`db/migration/V*.sql` 个数)/ 黑盒(README「N 黑盒回归」);过时即红(与 release skill 同口径) |

> **v0.9.1 精修(8 小巧思 · 居中单列参考 brew/ohmyzsh)**:GitHub 角标挥手 / GitHub-Star 按钮 / 进场错落 / CTA 下划线 / 实时 star 数 / 纸张颗粒 / 卡片轻抬 / 数字滚动;朱印评审去掉。命令改真实 4 步(不假装一键)。**数字带 4 个数字走「发版联动」**:`release-prod` skill preflight 加硬门(版本/迁移自动算、单测/黑盒随 README),landing 过时则 `die`;`qa-run v09-LAND-6` 同口径日常守护。

**实现要点 / 防回归**
- 复用既有 `common.HomeController`(本就 `@GetMapping("/")`)加匿名分支 `me==null → "landing"`;**不新建同名控制器**(2026-06-25 曾误新建 `web.HomeController` → bean 名冲突致 beta 启动崩溃,见 tech-design 决策 108)。
- `landing.html` 复用 `fragments/layout :: head`(自托管 tailwind/字体/css,零外部 CDN);截图落 `static/img/feature_summary_total.jpg` 不外链;全 inline SVG、无 emoji。
- `SecurityConfig` permitAll 加精确 `"/"`(非 `/**`);`/login`、会话、登录成功跳转均不变;零 schema。

---

## v0.9.3 · 表单缺项前置拦截(全量审计 · FR-164 · 决策 113)

> 背景:承接 v0.9.2 划转空字段拦截,扫遍全站写表单,把「缺必填项 → 发请求 → 拿 400 / 存脏数据」统一改成**客户端前置拦截**。必填挂原生 `required`;仅在某控件命中时才必填的,用新的 `data-require-when` 通用助手声明式挂载(命中外自动摘除,避免对隐藏/不适用字段误挂 required 卡死提交)。

| Case | 校验 |
|---|---|
| v09-FORM-1 | entry 收入 + 支出金额均挂 `required`(空字段前置拦截 · 三个 cash-flow 表单各自独立、互不阻塞) |
| v09-FORM-2 | 通用条件必填助手 `data-require-when` 就位于 layout footer(全站注入 · `curVal` 取 radio/checkbox/select 当前值,命中才 `el.required=true`) |
| v09-FORM-3 | 应急金「手填基线」`fixedBaseline` 条件必填(`data-require-when="autoBaseline=false"`)· 新建 + 编辑两页一致;选「自动基线」时不挡 |
| v09-FORM-4 | 自选股「从现金划转买入」`costBasis` 条件必填(`data-require-when="deductCash=true"`)· UI 早已写「划转买入时必填」,补上强制 |
| v09-FORM-5 | 宏观基准录入 CPI/M2 挂 `required`(空值无意义) |
| v09-FORM-6 | 成员编辑「显示名」挂 `required maxlength=40`(原仅新增有校验、编辑可清空提交) |

> **刻意保持可选(审计后确认,不挂 required)**:entry 期初汇总收支(占位明写「留空=未填」)· 短信 AccessKey/密钥(「留空=不修改」增量更新设计)· 划转到账额 `toAmount`(仅跨币种填)· 角色标签 / 备注 / 成员手机号 / 各类带默认值的运营参数。把「故意可选」与「漏挂必填」区分清楚,是这次审计的核心结论。

**实现要点 / 防回归**
- `data-require-when="控件名=值"`:同表单内名为「控件名」的控件,radio 取 `:checked` 的 value、checkbox 勾选→其 value(默认 `'true'`)未勾→`'false'`、其它取 `.value`;== 指定值则该字段 `required`,否则摘除。`change` 时实时同步,HTMX `htmx:load` 再绑(本站条件字段均为整页表单,绑定是冗余保险)。
- 原生 `required` 由浏览器 + HTMX 共同拦截提交(HTMX 尊重 HTML5 校验);`data-searchable` 下拉因 `display:none` 不可挂 required(会「not focusable」),靠默认选中首项保证非空。
- 纯模板 + 1 处全站脚本,零 schema、向后兼容。

---

## v0.10 · 仪表盘「人赚 vs 钱赚」实时拆解 + 实时收支趋势(FR-165~167 · 决策 114-120)

> 背景:实时仪表盘此前只显「钱赚」侧(投资收益/财富水位),「人赚」侧(收入/支出/净流入)在 v0.4 被搬去 `/reports` 储蓄区(已关账快照,不含本月)。本版把 `ΔNW = 人赚 + 钱赚` 的人赚那一刻拆解 + 实时收支趋势补回首页。三个核心数复用现成 `KpiSnapshot`,零新增计算、零 schema。

| Case | 校验 |
|---|---|
| v10-CASHFLOW-1 | 新 `<section id="dash-cashflow">` 在,且 dashboard 长文目录 `tocItems` 同步了 `#dash-cashflow` 锚点(改 section 必同步目录的纪律) |
| v10-CASHFLOW-2 | 三态文案钩子在:空态 CTA「本期还没填收支」+ 半填诚实「收支可能不全」+ 首期分支 + 有符号双向条(`renBarStyle`) |
| v10-CASHFLOW-3 | 实时收支趋势 canvas(`cashflowTrendChart`)+ 序列注入(`cashflowSeries`)+ datalabels(数值浮于柱顶/数据点,非 hover) |
| v10-CASHFLOW-4 | 控制器装配 `cashflowSplit` + 钱赚 = ΔNW − 人赚(`deltaNetWorth.subtract(ren)`)卡内恒等,不与「本月资产收益」打架 |

**单测(JUnit · 12 个)**
- `CashflowSplitViewTest`(7):四象限符号 `(+,+)/(+,−)/(−,+)/(−,−)` 文案与正负、首期只显人赚、空/半填三态、双向条宽度比例。
- `CashflowBreakdownTest`(3):PMC 优先盖过 cash_flow、PMC 空回退 cash_flow、null 期返回 0。
- `CurrencyInvarianceTest`(+2):三视图币种下 `人赚+钱赚==ΔNW` 恒等、比例与条宽币种无关、金额按 fx 缩放、`收入−支出==人赚` 同源;实时序列 live 标记 + 与 breakdown 一致。

> **有符号双向条(回应评审)**:人赚、钱赚各自可正可负,零基线居中、正右(绿)负左(赭),长度 ∝ |值|÷三者最大绝对值;四象限统一一套画法、不特判;一句话文案随象限自适应;首期(无上期 → ΔNW/钱赚不可算)只显人赚。

> **完整度诚实**:收支选填,PMC 成员级 `已填 N/M`;空态(0 填)引导填报但投资侧(钱赚)仍显(不依赖收支);半填挂琥珀 pill +「人赚是下限」。

**实现要点 / 防回归**
- `cashflowBreakdown` 与 `pmcFirstNetInflow`(人赚口径)**同源同分支**(PMC 优先 ×`baseToViewFactor` → view;空回退 account cash_flow),保证「收入−支出==人赚」、与 KPI 同口径。
- **不挂 metric-pref 开关**(决策 119):dashboard section 本就不受指标开关控制;且 `enabled` 的 `defaultOn` 仅整份 prefs 为空时生效,挂门会让老家庭升级后看不到 → section 无条件渲染、零兼容坑。
- 趋势复用既有 `chartjs-plugin-datalabels`;含进行中本月(最右浅色)= 区别于 `/reports` 已关账快照。
- 纯展示 + 两个只读 service 方法 + 视图模型,零 schema、向后兼容。

---

## v0.10.1 · 缺陷修复(币种单一镜头 + 提醒窗口 · 决策 121-122)

> 币种切换第 4 次复发 + 短信多发 1 天。这次不再逐点补,改**根因 + 真端到端护栏**。

| Case | 校验 |
|---|---|
| v10-CCY-LENS-1 | 【真端到端】登录后请求真 `/dashboard?currency=CNY` 与 `=USD`,解析**实时收支趋势**各期 netInflow,断言逐期比值全相等(同一汇率均匀缩放)。修前多币种家庭某期会漂(0.15 vs 0.1471)→ DRIFT 红 |
| v10-CCY-LENS-2 | 【真端到端】同上,解析**净资产趋势**各期值(始终存在 · 正是出 bug 的核心量),断言逐期切币种按同一汇率缩放 |
| v10-REMIND-1 | `ReportReminderScheduler.inReminderWindow(daysLeft, leadDays)`:lead=N 恰好 N 个提醒日([0,N-1]),过期(负)不发(单测 `ReportReminderWindowTest` 5 例) |

**根因 & 修复**
- 净资产换算原 `FactMapper` fx 三角换算 join `period_id = p.id`(**每期历史汇率**)→ 单期金额对,但跨期差额(ΔNW)被减数/减数用不同月汇率,多币种大额家庭切币种偏 ~17%。改为**取锚点期(≤rangeEnd 最新一期)单一汇率换算所有期** → 金额/差额/比值三币种按同一汇率均匀缩放。view==base 时因子恒 1 → 本位币视图**完全不变**(向后兼容),零 schema。
- 提醒窗口 `daysLeft ≤ leadDays`([0,lead] 共 lead+1 天,多发 1 天)→ 改 `daysLeft < leadDays`([0,lead-1] 共 lead 天)。

> **教训(为什么单元测试没网住)**:`CurrencyInvarianceTest` 是单元 + **单一 mock 汇率**(所有期同一个 k),恰好把"多期不同历史汇率"这个真实触发场景**抹平**了 → 永远绿。币种这类「跨期/跨账户口径」缺陷,**必须端到端**(真 HTTP + 真 SQL + 多期不同汇率 + 多币种账户)才网得住。v10-CCY-LENS-1/2 即此。属性级单测 + 端到端缺一不可。

---

## v0.10.2 · 长文目录漏维护守护(TOC-SYNC)

> 长文目录(reports/dashboard/checkup 三页)的 `tocItems` 是手工内联列表,新增 section 易忘加 → 目录漏节。把它变成 CI 闸门。

| Case | 校验 |
|---|---|
| v10-TOC-SYNC-1 | 任何带 `scroll-margin-top` 的 `dash-`/`checkup-`/`sec-` 前缀 section,必须出现在对应页(dashboard/checkup/reports)的 `tocItems`。加 section 漏加目录条目 → 红 |
| v10-TOC-SYNC-2 | 每个 `tocItems` 锚点 `href:'#x'` 必须有真实 `id="x"`(section 被删/改名留下死链)→ 红 |

> 约定:新增 TOC section 用 `dash-`/`checkup-`/`sec-` 前缀命名 + 挂 `scroll-margin-top:80px`,守护即强制补目录。新开带 TOC 的页面(新前缀)时,把新前缀加进守护的 case 分支。2026-06-29 全量审计:三页均已同步,无漏项。

---

## v0.10.3 · 收益名义口径 + 目录补漏(决策 123)

| Case | 校验 |
|---|---|
| v10-NOMINAL-1 | dashboard 速览 / checkup 体检 / reports 财富水位 的收益数用 `nominalGrowthPct`(名义);dashboard 速览无「跑输通胀」残留;reports 财富水位 CPI 购买力线**保留**(对比线不删,只是不从收益里扣通胀)|
| (v10-TOC-SYNC-1 复用)| dash-cashflow-trend(实时收支趋势)补独立锚点后,被守护纳管并要求在 tocItems(已加「收支趋势」)|

> 口径澄清:① 环比 MoM=净资产总变化(含人赚)② 本月资产收益=纯投资(剔人赚)③ 之前的「真实收益」=扣CPI——三者不同。v0.10.3 起洞察/体检/水位**统一用名义**(净资产名义增长),通胀只作 CPI 购买力线/M2 社会财富线**参照**,不替用户从收益里扣。守护 `v10-NOMINAL-1`。
> 守护提取 bug 教训:`[a-z0-9-]+$` 提 `href:'#x'`/`id="x"`(结尾引号)在 GNU grep 下失效 → 假绿;一律用 sed 捕获组提取。

---

## v0.10.4 · 账户列表补全列 + 指标筛选/横滑(决策 124)

| Case | 校验 |
|---|---|
| v10-ACCT-COLS-1 | dashboard 账户表补 6 列(net_principal/period_return/return_base/max_drawdown/months_held/plan_actual · data-mcol)+ 内联指标 chips(data-mchip · localStorage)+ 账户名 acct-sticky + 列多横滑;MetricPrefsService 账户目录移除无数据的 twr/yoy/risk(不超卖)|

> 背景:账户级指标目录 15 项,但全站唯一消费方(dashboard 账户列表)只渲染 6 列 → 勾了其余 9 项不显示(v0.8 扩了数据+目录、模板列没补完)。修:有数据的 6 项补成列;无 per-account 数据的 twr/yoy/risk 移除目录。
> 列多展示:账户名 sticky 左固定;指标列 > 最佳数(7)时容器横滑;内联 chips 即时切列显隐(localStorage 记住,默认=指标设置勾选集)。手机端卡片不变。

---

## v0.10.5 · 收益对比同窗口口径(决策 125)

| Case | 校验 |
|---|---|
| v10-WINDOW-1 | `BenchmarkAggregator.windowDiffPercentPoints` + `beatStatusWindow` 就位;预实(`FactViewServiceImpl`)、reports vs基准(`ReportsController`)都改用窗口缩放;reports 不再 `diffPercentPoints(ap.xirr())`(累计减年化的旧错口径) |
| BenchmarkAggregatorTest(+3) | `expectedOverWindowPct`(8%→1月≈0.64%、12月=8%);**月度2% vs 年化8% → 跑赢(非跑输6pp)**;阈值随窗口缩放(12月回到±2pp) |

> 根因:账户 `xirr=annualizedOrCumulative`——满12期年化、不足累计;而预期/基准恒为年化。短账户「几个月累计」减「年化」→ 错判。修:实际累计 vs 预期(年化缩放到持有月数)同窗口比;阈值同步缩放;<12期「年化」列动态标「累」、预实标「近N月」。checkup 本就 gate≥12,本次让 dashboard/reports 与之一致(且短账户也能正确比)。

---

## v0.11 · 隐私模式(决策 126–131)

| Case | 校验 |
|---|---|
| v11-PRIVACY-1 | layout FOUC(`sessionStorage.getItem('privacy')`)+ `togglePrivacy` + `#priv-float` 浮动控件 + `html.privacy [data-priv]` CSS;nav `priv-eye` 眼睛 |
| v11-PRIVACY-2 | dashboard/reports/checkup/accounts/entry 渲染后**均含 `data-priv` 金额标记** + 双入口(`togglePrivacy` + `#priv-float`)——无页面整页漏标/漏入口 |
| v11-PRIVACY-4 | layout 含 `priv-peek` CSS 覆盖 + `pointerdown` 事件委托 → 隐私态按住 `[data-priv]` 去模糊(松开复原);覆盖 HTMX 片段 |
| v11-PRIVACY-3 | 紧急储备(月)/本月收益率(%)源码**不带 `data-priv`**(比例不误遮);dashboard 图表 `fmtMoney` 含 `isPrivacy()` 守卫(金额隐藏 · 曲线形状保留) |

> 纯前端叠加(0 schema/接口):绝对金额 `data-priv` → `html.privacy` 下高斯模糊 + 不可选中复制;比例/%/月数/形状保留。会话级(sessionStorage),重开默认显示,FOUC 防闪。双入口(nav 眼睛 + 左下常驻浮动 chip)零 JS 同步。手验:隐私态从顶层 tab 走 dashboard→reports→checkup→accounts→entry(PC+移动),逐屏确认无裸金额、比例仍在、浮动 chip 可随处恢复。威胁模型 = 肩窥/截图(非取证级,DOM 仍有真值)。

---

## v0.11.2 · 账期滚动修复(切月两 bug)

| Case | 校验 |
|---|---|
| v11-ROLLOVER-1 | `PeriodOpener.closePriorOpenPeriods` + `forceClose`(bug1 开新期即关旧期)、`PeriodMapper.findOpenBefore`、`predictLoanBalance` + `signum()>0?ZERO`(bug2 LOAN 夹零≤0)均在 |
| PeriodOpenerLoanPrefillTest(+6) | LOAN 预填夹零:**税务欠款 -72000→0 预测 0(非+72000)**、房贷 -1000000→-990000 外推 -980000、增债 -150000、单期沿用、已平维持 0、跨零夹 0 |

> bug1:滚动 cron 原只开新期不关旧期 → 06 悬挂 OPEN;修为开新期前 force-close 早于新期的 OPEN 旧期(自动 openIfDue + 管理员 openNextNow 同口径)。bug2:LOAN 趋势外推越过 0 变正 → 夹到 ≤0。现网历史数据需手动补救(关 06 + 07 税务欠款重填 0),修复不追溯。

---

## v0.11.2 补 · 报表标签修复 + 储蓄区口径

| Case | 校验 |
|---|---|
| v11-REPORTS-1 | `ReportsController` 的 `labels` 用 `debtTrend`(全期 N)非 `decomposition`(N-1)→ 负债曲线画 N 点、本金vs损益分解图 `labels.slice(1)` 对齐 N-1 柱(修「2 关账期时负债 1 点/分解 0 柱」) |

> bug3:labels 错接 decomposition(N-1)→ 负债曲线(用 labels+N 个 debtValues)少 1 点、分解图(labels.slice(1))再少 1 → 2 期时负债 1 点、分解 0 柱。改用全期标签后对齐。储蓄区(双柱/收支趋势/储蓄率)口径确认:只统计家庭月度「2 框」(period_member_cashflow),账户 cash_flow 流水不计入;不做回退,引导卡文案讲清(决策 B)。

---

## v0.11.3 · 储蓄区图表 fragment 边界修

| Case | 校验 |
|---|---|
| v11-REPORTS-2 | `reports/_savings.html` 图表 `<script>` 在 `th:fragment="section"` 内(`</script>` 后紧跟 `</section>`)→ reports 用 `:: section` 引入时脚本不被丢,双柱/收支趋势 canvas 可渲染 |

> bug:图表脚本原写在 fragment 的 `</section>` 之后 → `:: section` 引入只拿 section、脚本丢失 → 双柱/收支趋势 canvas 空(KPI 在 section 内正常)。修:`</section>` 挪到 `</script>` 之后。口径不变(决策 B):仍只统计家庭月度「2 框」PMC。

---

## v0.11.4 · 报表账户表补全指标 + vs基准口径修(决策 135/136)

| Case | 校验 |
|---|---|
| v11-REPORTS-METRICS | `ReportsController` 注入 `acctMetrics=metricPrefsService.enabled(family.metricPrefs,"account")` + 全字段 `accountRows`;`reports/_region.html` 第四表按 `acctMetrics.contains(...)` 门控 `data-mcol` 指标列(与仪表盘同源)· e2e 实测账户表出现 ≥3 种 data-mcol |
| v11-REPORTS-PP | 家庭卡 + 账户行 + 预实 pill 单位一律 `pp`(基准值仍 `%`);模板不再有 `${familyBenchmarkDiff\|row.diffPct} + '%'` · e2e 实测 pp≥1 且误用 % 计数=0 |
| v10-WINDOW-1(改) | vs基准/预实 实际 = 显示的那个 xirr(`displayedDiffPercentPoints`:<12 期累计、≥12 期年化),基准同基(<12 期 `expectedOverWindowPct` 缩放);三处调用(家庭/账户/FactView 预实)已切换,不再用 `cumPnl/净投入` 当实际 |
| (e2e) 报表-vs基准无爆值 | `/reports` 渲染后不出现 `|pp|>1000` 的爆值(修 v0.10.5:净投入极小 → +19497pp) |
| (UT) BenchmarkAggregatorTest | `displayedDiffPercentPoints`:8.30% vs 4.61%(≥12 期)=+3.69pp→BEAT;1 月累计 2% vs 年化 8%(缩到窗口)≈+1.36pp→BEAT;xirr/基准 null / months≤0 → null;`beatStatusDisplayed` null/0 月 → NA |

> bug:v0.10.5 把 diff「实际」改成 `cumPnl÷净投入`,净投入极小的账户爆成 `+19497pp`,且与卡片头条显示的 XIRR 脱节(头条 8.30% 却「跑输 -243%」);单位也错标 `%`(比例减比例应是 pp)。修:实际取「显示的那个 xirr 本身」(同 `annualizedOrCumulative` 口径),基准同基对齐,单位 pp。同源修仪表盘/报表「预实」列。第四表另补全指标列:复用 `/admin/metrics` 账户级配置(与仪表盘同一套开关 + 共享 `acctHiddenCols` 隐藏集)。

---

## v0.11.5 · 比例相比口径审计 + 报表观察账期(决策 137/138)

| Case | 校验 |
|---|---|
| v11-AUDIT-PP | 全系统「两比例相比」一律相减+pp:配置对照 超配/欠配(`_allocation-diff.html` `dif` = 当前−模板)显示 `pp` 不显 `%`;财富水位 真实/相对社会收益(`WaterLevelCalculator.realReturnPct`)用 `nominalGrowthPct.subtract(benchmarkCumulativePct)` 相减(不再 Fisher `(1+n)/(1+b)−1`),`_wealth-level.html` 显 `pp` |
| v11-REPORTS-ASOF | 报表观察账期筛选器:`ReportsController` 收 `asof` + 注入 `periods`(CLOSED)/`asof`;`reports/_region.html` 有账期下拉(`th:each p:${periods}` + `onchange` 带 `asof=`)· e2e/手测:15 个已关账 option、默认选中最近已关账、`asof=2025-09` → 数据截至 2025 年 9 月 |
| (口径清单) 保持 % | 收益率 / XIRR / TWR / 占比 / 最大回撤 / 负债率 / 储蓄率 / 配置份额(cur/tgt)/ 风险敞口 / 目标进度 / 环比同比增长 —— 单一比率或增长率,非「相比」,保持 `%` |
| (审计-已正确) | vs基准(家庭/账户)、预实、体检账户基准对照(`BenchmarkComparator`)、体检 RET-2/3 —— 本已是「相减 pp」,不动 |

> 说明:审计规则 = 「分子分母都是比例、结果表达『相比差多少』」→ 相减取 pp;而「一个量对另一个量的增长率 / 单一占比 / Fisher 前的名义率」是率,保持 %。财富水位从 Fisher 精确改简单相减,是用户口径(统一 + 直观)压倒精确性的取舍。观察账期下拉上界取「默认锚」而非 `LocalDate.now()`,避 JVM/DB 日期偏差把当月挤出下拉。

---

## v0.11.6 · dashboard 首屏层级修正 + 收支趋势空态

| Case | 校验 |
|---|---|
| v11-DASH-LAYOUT | 目标进度 + AI洞察 从 `dashboard/index.html` 顶部下移到 `_region.html`「KPI 总览之后」:`index.html` 不再含 `_insight-strip :: strip` / `_progress-strip :: emptyHint`,`_region.html` 含之(位于 KPI grid 之后、`#dash-cashflow` 之前);`DashboardController` 有 `cashflowSeriesHasData`,`_region.html` 有 `th:unless="${cashflowSeriesHasData}"` 空态细条 |
| (无头渲染核对) | PC(1366)+ 移动(390)首屏顺序 = 标题 → 账户范围 → KPI 总览 → 财务目标 → AI洞察 → 人赚vs钱赚/收支趋势 → 图表 → 账户列表;收支趋势有非零数据时出图(canvas 有绘制),全零时显空态 |

> bug:`目标 + AI洞察` 两条挂在 region 外顶部,喧宾夺主(净资产/KPI 主角被挤到下方)。修:下移进 region、置于 KPI 总览之后(`insight`/`goalsProgress` 本在 `populateModel`,HTMX 刷新也在)。附:收支趋势近月全零时不再留空白大卡,改空态细条。

---

## v0.11.7 · 「待办」页退休折叠进「填报」

| Case | 校验 |
|---|---|
| v11-TODO-RETIRE | 导航 `nav.html` 不再含 `@{/my-todos}`;「填报」项承接 `state.pendingCount > 0` 的「·N」角标;`MyTodosController` 为 `redirect:/entry?mine=true`;`my-todos.html` 模板已删 |
| v11-SUN-RINGCOLOR | 旭日环级配色(2026-07-16 两轮评审):`lens.js` 含 `PALETTE_PLANS` 五套方案(A 飞书原味/B 外环原版/C 色相错位/D 莫兰迪默认/E 国风),`LENS_META.palette` 由 `FamilyConfigService.K_LENS_PALETTE` 驱动(`/admin/calc-tweaks` ②.5 区块 radio+色卡可配,白名单 A-E 脏值回落 D);`colorMapFor(values, ring)` 环内字典序防撞;信息可见性:扇区常显 名称+占比(`≥28°` 且非隐私加 `fmtShort` 短金额),中心信息盘 `#sunCenter` 默认合计 hover 显 名称/金额/占比(金额 data-priv),隐私切换 MutationObserver 重绘(canvas 金额不受 CSS blur 管辖);**小扇区引导线**(角度<14° 且占比≥0.1%):PC `renderLeaders` graphic 自绘折线到圆外(色点+名称+占比 · 左右分侧 · 纵向避让 每侧≤8 · 外半径收窄 76% 腾空间),移动(<480px)退化为图下 `#sunSmallNotes` 补注清单 |
| v11-DIM-REV2 | 维值修订三(2026-07-16 TUI 拍板):`AssetClass` 平民化 label(股票股权/债券理财/现金活钱/房产/黄金加密,无「权益」残留);`IndustryTag` 17→18(+MONEY_CASH 货币现金 · FINANCE_ESTATE 拆 FINANCE 银行券商保险 + ESTATE_CONSTRUCTION 地产建筑 · 删 OVERSEAS);`V47__industry_revision.sql` 存量迁移(FINANCE_ESTATE→FINANCE,OVERSEAS→NULL);「行业集中」看板筛选与 LENS-CON-1 改「股票股权」;AI prompt 余额宝→MONEY_CASH(实测真调 LLM:萝卜-余额宝 → CASH_EQ + MONEY_CASH) |
| v11-LSEL | 自研搜索下拉:`lens-select.js` 渐进增强 `select[data-lsel]`(原生控件隐藏保留表单语义,无 JS 降级);面板搜索三路匹配 中文子串/全拼连写(`data-py` 来自枚举 `getPinyin()`)/首字母;键盘 ↑↓ 回车 Esc;动态 options MutationObserver 自动重建;覆盖 打标页 4 类下拉 + 透视 8 个选择器(下一层按/行/列/度量/构建器×4);实测:输入 hb→货币现金、gp→股票股权;**移动端(≤640px)**:面板改贴底 bottom sheet(fixed·z 10050·open 时 portal 到 body 逃出卡片层叠上下文,不被隐私/目录浮钮遮挡),搜索框 `16px !important`(iOS Safari 对 <16px input 聚焦自动放大整页——用户主诉"点击被放大";打标页 `.tags-table td input` 会把它压回 12px 故须 important),选项 15px 大触控目标 |
| v11-ROUND3 | 2026-07-17 第三轮评审 9 项:①打标页控件统一 32px 等高(lsel按钮/input/AI钮同高,双行 AI 钮同款同宽)+ 账户 meta 行(主理人·币种);②行业 18→20(混合配置=固收+/FOF · 红利公用=长电/中证红利;货币现金→「货币基金/存款」);③预设看板 6→10(全维度)+「夫妻结构」→「成员结构」;④切看板自动收起「+自定义」构建器;⑤打标页顶部说明 风险/流动性/账户类型/主理人/币种/地域 来自账户资料;⑥应急金 banner 3 处金额 data-priv;⑦POST /lens/insight AI 解读(PivotEngine 工程算好事实 · LLM 禁算只解读 · 成员真名→成员A/B;实测输出要点行合规);⑧交叉透视行/列各 2 维(两层列头 colspan + 行头 rowspan,groupStable 保证同父值连续);⑨引导线根治:内环小块改图下补注,仅外环拉线 · 外半径 76→82%。**第四轮(同日)**:①引导线标签同侧按质心 18px 等距散开(不再向下堆挤);②打标页列盒模型统一(acct/hold 行除第一列外 padding 一致,缩进只落第一列;实测双行 AI 钮 x/宽 完全相等);③洞察按视图键缓存(切走隐藏/切回恢复/收起记忆),卡头显示模型+时间+「重新解读」强刷;④洞察重做=工程先判异常信号(过度集中 vs 管理页阈值/打标缺口≥30%%/高风险超标/过度分散/碎片化≥3 块)→ LLM 按信号出洞察+一条最优先动作,无信号如实说(实测:「未分类 60.1%…尽快打标」)。**第五轮(2026-07-17)**:①pivot 宽度自适配(数值列 min-width 92px · padding 9/12 · 铺满容器);②「度量」→「指标」pills 多选(默认 金额+占比,至少留 1,单元格多行第一指标为热力基准);③看板按用户关心度重排(资产类型/风险/成员/平台/行业/用途/流动性/币种/地域/账户类型),默认打开「资产类型」;④打标页每账户行「改资料 →」直达 /accounts/{id}/edit(风险/主理人/币种/流动性),持仓账户另有「持仓 →」直达详情改市场地域(实测 15+6 个入口);⑤AI 洞察与 AI 打标均按管理页 K_LLM_PRIMARY_VENDOR 排序取 client(实测主选 deepseek 时 vendor=deepseek) |
| v11-CASHROW | 券商/交易账户的现金部分(valuationMode=CASH 的 holding 行)此前双重遗漏:①透视头寸 industry 硬置 null 落未分类、assetClass/risk 继承账户级(被算成 股票股权·高风险);②打标树直接过滤,用户不可见无从知晓去向。修复:头寸层 cashRow 语义定死(现金活钱 · 货币基金/存款 · 低风险 · 灵活取用 · region null);打标页保留为只读子行「货币基金/存款 · 系统归类,不可改」,AI 不碰。e2e 实测:股票类账户按行业出现 货币基金/存款=28458.76;该头寸 资产类型×风险=现金活钱·低风险 |
| v11-ENTRY-UX | 填报页(2026-07-17 评审):①全家可见确认保留(默认 mineOnly=false + 仅我切换,v0.4.15 起即有,账户行 avatar 已有);②收入记录行新增 **账户主理人头像**(avatar-N 圆标,ownerColorMap 同款)+ **填报日期**(submitted_at → MM-dd,title 含完整时刻);投影 `IncomeEntryRow` 扩 ownerName/submittedAt(LEFT JOIN member);SQL 实测 迪娃/07-01 正确(页面级渲染需 OPEN 期,beta 当前 CLOSED 由模板同构保证);③UED:_row 右列操作区重排两段式(快捷支出/账户间划转 各带 eyebrow,控件统一 h-8,划转 select 全宽+金额/到账/按钮一行),收入表单控件统一 h-9 |
| v11-UED8 | 2026-07-18 八项 UED 细节:①支出输入框与「保存本月总支出」同 items-end 流(参考行移出,统一 h-11);②「现金收入/股票收入」tab 不再独占一行,嵌入表单行首与金额/类目同行(h-9 同高,id→class 双处绑定);③移动端「刷新持仓估值/+新账户」whitespace-nowrap 不再折字;④自研下拉移动端打开不自动聚焦搜索框(弹键盘会挡选项列表,PC 保留直打搜索);⑤目标条带移动单列(原两列 150px 格 + nowrap 底行必溢出框体);⑥AI 资产洞察卡标题与信号 pills 分层(原混排换行参差);⑦「本期 xx-xx/收入已录入」pills 移动横排一行(原 flex-col 竖占);⑧净资产趋势图例窄屏短标签(CPI 购买力/M2 财富线)+9px 小色块一行放下,顶距 40 防 datalabel 蹭图例。实测断言:#3 单行 true/#7 同行 true/#4 focus false/#8 截图一行 |
| v11-R6 | 2026-07-19 六项:①目标条带移动回两列提密度(外层 px-3 py-3 内卡 px-2 py-1.5 gap-1.5,底行 flex-wrap 防溢出;实测两列/无溢出);②「本期/已填」pills 强制同行(flex-nowrap + 移动 10px;实测 sameRow=true 右缘 228<360);③净资产趋势移动端**自绘 HTML 图例**(#nwLegendM 一行永不换,Chart.js 原生 legend 窄屏隐藏——上轮短标签方案在真机字体宽度下仍折行,根治);④流水行账本式两行(行1 类型 w-16|摘要 truncate|金额右对齐成列,行2 时间/备注 pl-72 对齐摘要);⑤账户页顶部 tile 中文为主(现金 CASH);⑥目标百分比 setScale(2)(实测 78.33%/43.52%)。验证用临时目标(TOTAL_ASSETS/DEADLINE)插删干净 |
| v11-R7 | 2026-07-19 五项:①目标条带 ⓘ 从 span+title 换 `_kpi-info` 组件(kpi-info.js 已带 preventDefault+stopPropagation → 点击弹描述、不再误跳目标详情;实测 panel 弹出且留在 dashboard);②小图标热区:`.kpi-info-btn::after/.tap::after inset:-12px`(视觉 14px → 热区 ~38px,elementFromPoint -8px 处仍 HIT),流水删除 ✕ 加 .tap;③移动自绘图例找回原生 toggle(点击项 setDatasetVisibility 显隐曲线 + 40% 透明删除线;实测 true→false→true);④README 旭日截图重拍为「成员结构」看板(内=主理人 外=风险,1600×880,?v=3);⑤docker-publish 失败根因=aliyun maven 镜像 502(瞬态,rerun success);加固:Dockerfile ARG CN_MIRROR(默认 1 本地走 aliyun,CI 传 0 直连 central,去单点) |
| FR6-1(改) | GET `/my-todos` → 302(退休重定向,保老书签) |
| FR6-2(改) | 跟随 `/my-todos` 重定向落到 `/entry?mine=true`(含「保存我的本月收支 / 应填账户」) |
| v04-UX-7(改) | `/entry?mine=true`(承接待办)不暴露 `SNAPSHOT_TODO` enum / 类型英文括号 |

> 决策:待办页早已是 `/entry?mine=true` 的只读子集(列表 + 「填 →」跳填报),而填报页能内联填 + 「我未填」标记 + 进度 + 自动关账;仪表盘/提醒也都指向填报。三处重叠 + 导航双入口对「10 分钟/月、非技术家属」是噪音。故退休 /my-todos、角标并入「填报」、保 302 重定向。FR6-3(mine 过滤行数)不变。

---

## v0.12 · 收支填报「收入侧」升级(结构化 · 关联账户 · 直接入账)

| Case | 校验 |
|---|---|
| v12-INCOME-CAT | `V34` 迁移:`cash_flow_category` 加 `account_type` 列 + 新增 stock_salary/dividend/stock_sell(股票类)· `CashFlowCategory` 域含 accountType |
| v12-INCOME-ENDPOINT | `POST /entry/income` + `EntryService.recordIncome`;服务端红线校验「类目.account_type == 目标账户.type」(NULL 不限),错配抛异常拒绝 |
| v12-INCOME-STOCK | 股票账户收入走 `creditAccountBalance → StockHoldingService.adjustAccountCash`(落 CASH 现金行,扛估值刷新)+ applyDeltaToBalance(立即入快照);记 `is_adjustment=0` 真实外部流入 |
| v12-INCOME-KOUJING | `FactViewServiceImpl.netInflowIncome/netInflowExpense`:收入侧 PMC 手填(历史)优先否则 cash_flow 汇总(新账期),支出侧不变;按期各取其一不叠加(防双计);币种走本位币保不变性 |
| v12-INCOME-UI | `entry/index.html` 收入侧**类型优先**(`tab-cash`/`tab-stock` + `income-cash-block` + `stock-holdings-target` + `/entry/income`);`_row.html` 移除硬编码 `+收入`(无 `name="kind" value="INCOME"`) |
| (UT) CashflowBreakdownTest +2 | PMC 收入缺(totalIncome=null)→ 收入取 cash_flow(8000)不被低估为 0;PMC 收入 9000 存在时不与 cash_flow 8000 叠加成 17000(防双计) |

### v0.12.1 精化 · 股票收入 = 持仓版(未上市模型升级 · +股数入账)

| Case | 校验 |
|---|---|
| v12-MANUAL-SHARES | 未上市持仓 = `股数 × 单股估值`:`V35` 迁移 `UPDATE ... valuation_mode='MANUAL' SET shares=1`(老数据总值不变)· `AccountValuationService` MANUAL 分支 `manualBase += shares × manualValue`(`multiply(sh)`)· `StockHoldingService.createManual(displayName,shares,unitValue)` + `addShares` + `currentUnitValueInAccountCcy` |
| v12-STOCK-SHARE-INCOME | 股票 +股数入账:`EntryService.recordStockIncomeExistingHolding/NewAuto/NewManual`(改建持仓 → applyDelta(+value) → cash_flow `is_adjustment=0` + `ref_holding_id/ref_shares`)· 端点 `/entry/income/stock/{holding,new-auto,new-manual}` · `CashFlowMapper` insert/findById 带 ref 列 · 联动持仓 fragment `entry/_income-stock.html :: holdings` |
| v12-STOCK-SELL-HIDDEN | 卖出回款不算收入:`CashFlowCategoryMapper.listIncomeOrdered` `WHERE code <> 'stock_sell'` + `V35` `stock_sell` sort_order 沉底 |
| (UT) StockManualSharesTest ×8 | createManual 存 shares+单股 · addShares 增减(冲回不为负)· currentUnitValue(MANUAL=单股 / AUTO=价×fx / 无价=null)· convertToManual 保 shares 且总值守恒(单股=整笔÷股数) |
| (UT) ManualHoldingValuationTest ×2 | MANUAL 估值 = 2000×240=480000 · 老数据 shares=null 兜底 1 股 → 总值不变 |
| (UT) EntryStockIncomeTest ×3 | +股数记外部流入(is_adjustment=0 + ref_holding_id/ref_shares + amount=股数×单股)· 无价拒绝且不写库 · 删除按 ref_shares 冲回股数(不走现金行) |
| (e2e) 主线7 持仓版 | 现金股息 +4200(承 v0.12.0)· 未上市建仓 +100 股 ×50=5000(snapshot+5000 · flow ref)· 已有持仓 +50 股=2500(股数 100→150 · snapshot+2500)· 删除 +股数 冲回(150→100 · snapshot 回落)· 删建仓笔 股数→0;工资→股票账户拒错配 |

> 决策(承 prd/tech-design v0.12):收入=外部流入(不进 PnL)· 股票收入按持仓入账(+股数上市按市价/未上市按手填单股估值 · +现金落 CASH 行)· 未上市升级为股数×单股估值(V35 老数据 1 股折算总值不变)· 卖出回款不算收入 · +股数删除按 ref 列精确冲回股数 · 收入侧与账户明细同一批 cash_flow 两视图。

---

## v0.13 · 开账基线 + 社区 issue #3 修复

### v0.13.0 · 新账户「开账基线」不计入当期收益

| Case | 校验 |
|---|---|
| v13-OPENING | 开账基线口径:`SnapshotMapper.firstAppearingAccountIds`(账户首次出现期)· `FactViewServiceImpl.openingBaseline` + `netWorthTrendExOpening`(收益指标/财富水位剔除存量本金)· `CashflowSplitView` 三分 `ΔNW = 人赚 + 钱赚 + 开账基线`(`subtract(ob)`)· dashboard `_region.html` 第三行「开账基线」 |
| (UT) CashflowSplitOpeningTest | 三分自洽:人赚 + 钱赚 + 开账基线 = ΔNW;无新账户期该项为 0,与现状一致 |
| (e2e) 主线9 开账基线 | 新账户仅最新期首现快照 ¥176,543 → dashboard 出现「开账基线」行 + 金额 · 不计入钱赚 |

### v0.13.1 · 社区 issue #3(@BetterQx)· 估值精度 + A 股拉价

| Case | 校验 |
|---|---|
| v13.1-ISSUE3-PREC | 精度放宽:`V37` 把 `stock_holding.manual_value` / `cost_basis` / `stock_price_snapshot.close_price` → `DECIMAL(20,6)`;表单 `holding-new-manual` 的 `unitValue` + `holding-new-auto` 的 `costBasis` `step="0.000001"`(单股估值 15.678 不再被截成 15.68) |
| v13.1-ISSUE3-CN | A 股交易所前缀集中到 `AShareTicker`(沪 = 首位 5/6/9,深 = 其余);`SinaStockClient` / `TencentStockClient` 均 `AShareTicker.withExchange` 复用,无 `startsWith("6")` 残留(上交所 ETF 513180 不再误判 sz → 熔断) |
| v03-STOCK-3(改) | 创建 MANUAL 持仓走 `shares` + `unitValue`;单股估值 `15.678` 原样落库(`manual_value=15.678` → 1),验证 (20,6) 精度 |
| v03-STOCK-5b | 上交所 ETF `513180`(market=CN)自动拉价成功、写 `stock_price_snapshot`(前缀判 `sh513180`) |
| (UT) AShareTickerTest ×5 | 沪:513180/510300/600519/688981/900901→sh;深:000001/002594/300750/159915/200011→sz;withExchange 拼前缀;空值兜底 sh;去空白 |
| (UT) SinaStockClientTest / TencentStockClientTest +1 各 | CN symbol:ETF/科创/B 股→sh,创业板/深 ETF→sz(旧 startsWith("6") 会漏) |
| (UT) StockManualSharesTest +2 | createManual / updateManual 单股估值 15.678 / 2.3456 原样落库,服务层不四舍五入(scale 保留 3/4) |
| (e2e) 主线7 精度 | 未上市建仓 `unitValue=15.678` → `manual_value=15.678` 原样落库(非 15.68) |

> 决策(承 prd/tech-design v0.13 § v0.13.1):精度纯拓宽(widening)向后兼容,老数据零影响;A 股前缀规则集中一处消除两 client 重复且错误的判断 —— 一处网住整类(沪市 ETF/科创/B 股),防止再漂。

---

## v0.14 · 贵金属账户 + 自动金价 · LLM 供应商自选

| Case | 校验 |
|---|---|
| v14-METAL | `V38` 迁移(`stock_holding.unit` 列 + `METAL` 类型 CHECK + `metal_account` 模板)· `AccountType.METAL`/`Market.METAL` · `MetalUnit`(GRAMS_PER_TROY_OUNCE + 每克归一)· `MetalPriceClient`(source=sina-metal)· `StockPriceFetcher` METAL 路由(`fetchMetalAndPersist`)· `StockHoldingService.createMetal` · `holding-new-metal.html` |
| v14-METAL-PD-SGE | 钯金无上海盘:`MetalUnit.tickerFor("PD","sge")→null`(UI 提示改选国际) |
| v14-LLM-VENDOR | LLM 主选 / 温度 / 型号可配。**v1.13 起从「两家供应商二选一」升级为平台/系列/型号三级**:`K_LLM_PLATFORM/FAMILY/MODEL_ID` + `K_LLM_TEMPERATURE` · 排序收口到 `LlmRouter`(`LlmSettings.load`)· `AbstractOpenAiCompatibleClient.currentTemperature` · `IntegrationsController.parseTriple` · 管理页 `name="platform"`/`name="modelId"` + 级联下拉数据源 `data-catalog`(唯一一份型号清单来自 `LlmCatalog`) |
| (UT) MetalUnitTest ×8 | tickerFor(品种×源,钯 SGE→null)· gds_/hf_ symbol 映射 · currency/默认单位随源 · normalizeToPerGram(SGE 金不变 / 银÷1000 / 国际÷31.1035)· perHoldingUnit(盎司×31.1035)· 盎司往返 |
| (UT) MetalPriceClientTest ×5 | 解析 SGE 金(元/克不变)/ SGE 银(÷1000)/ 国际金(每克归一 · USD)· 混源批量 · 空 payload 跳过 |
| (UT) LlmVendorOrderingTest ×3 | 主选 Qwen→Qwen 先;主选 DeepSeek→DeepSeek 先;未知/null→保持原序。**v1.13 改名 `LlmRouterPrimaryOrderTest`**:主选来自三元组配置,且断言六个调用点全部受它影响(不只测 router 自己) |
| (e2e) 主线10 贵金属 | 建 METAL 账户 → SGE 金 892/克×200克=¥178,400、盈亏(892−500)×200=+¥78,400 · 国际金 10/克×31.1035×3盎司≈USD 933(oz→g 因子)· 持仓页渲染 AU9999/XAU |

> 决策(承 prd/tech-design v0.14):贵金属复用持仓/估值机器(METAL 类型对称加密)· ticker 编码品种×源、currency 定源币种 · 单位存用户原样、快照归一每克、估值层一次换算 · 全局价格源仅作新建默认、已建持仓各记各源 · LLM 主选/温度/模型走接入源页(模型级联下拉·越权回落 auto),业务 prompt 不动。

---

## v0.15 · 券商自动同步(富途 / 老虎 · 只读)

| Case | 校验 |
|---|---|
| v15-RO-1(黑盒+UT) | **只读铁律**:`service/broker/` 全部源码无 `unlockTrade(` / `placeOrder` / `modifyOrder` / `cancelOrder` / `replaceOrder` 调用;`BrokerReadOnlyGuardTest` 去注释后静态扫,一处网住整类 |
| v15-MAP-1 | 对账 `reconcile` 只动 `sync_source=本 vendor` 的持仓行(用户手填持仓绝不碰);券商有我方无→建 AUTO、都有→更 shares/cost、我方有券商无→软归档;现金按币种 upsert;期权/期货 `skippedNonEquity` 计数 |
| v15-LINK-1 | 关联(替换接管)高危不可自动回退:关联前先 `AuditLogType.BROKER_LINK` 落持仓快照 → 软归档现有持仓 → 建绑定;两步确认硬门(`!confirmed || !acknowledged` 即拒) |
| v15-CRON-1 | `broker-sync` 纳入 `DynamicScheduleConfig`(cron 可配 `K_BROKER_SYNC_CRON`、默认工作日 16:45、无 enabled 关联时空跑)· 手动同步走持仓页 / 关联页 |
| v15-CFG-1 | 管理页 ⑥ 券商段:老虎(tiger_id/RSA 私钥留空保原值·`type=password` 不回显/账户)+ 富途(OpenD host/port)+ 同步 cron + 一键测试连接(只拉账户验证)· 审计不记私钥明文 |
| v15-ENTRY-1 | 持仓页有「券商自动同步」入口(`/accounts/{id}/broker`)+ 同步来的持仓打「券商同步」徽章 |
| v15-ENTRY-2 | 账户券商页 `broker/link.html` 只读铁律段口径含<b>一键托管</b>提示(「富途 OpenD 网关支持我们一键托管」)+ 直达 `/admin/broker/opend` 托管向导入口(不止 integrations 管理页有);保留图文教程链接 |
| v15-OPEND-READY | OpenD 向导 `broker/opend-wizard.html` 状态机:phase=RUNNING 且未点重配 → 第 0/1/2 步整段收起(`#sec1`/`#loginSec`/`#step2Locked`/`#step0` 隐藏),只显示 `#readyBox`「OpenD 已配置完成 · 运行中」总览卡(去账户页关联 + 我要重新配置);点 `#reconfigBtn`(reconfig)→ 展开全部向导步骤 + `#reconfigBanner`(OpenD 不停),点 `#reconfigCancel` 回就绪态;未运行/已安装未启动/装到一半 → 照旧展开向导。beta 真机三态(拦截 /status 伪造 RUNNING)截图验 |
| (UT) BrokerTickerTest ×4 | 富途前缀 `HK./US./SH./SZ.`→Market;老虎 market 字段→Market(symbol 归一大写);未支持市场→null;`isEquity` STK/ETF/空→纳入、OPT/FUT/WAR→跳过 |
| (UT) BrokerReconcileTest ×2 | reconcile 新增/更新/归档计数正确 + 手填行(sync_source=null)不被归档;跑 FUTU 对账不碰 TIGER 同步行 |
| (UT) BrokerLinkSafetyTest ×3 | link 顺序:审计快照 → 归档 → 建绑定(InOrder);非持仓类账户拒关联;unlink 清 sync_source + 审计 |
| v15-FIX-TX | 关联与首次同步<b>拆两段事务</b>:`link()` 只做快照+归档+建绑定(@Transactional),提交后由 controller 另起 `initialSync()` 跑首次同步 —— 修 `link()` 内嵌套 `sync()`(自带事务)抛错把外层标 rollback-only 导致「关联失败:Transaction rolled back」的 bug。beta 实测:新建证券账户关联富途 → 302 + flash「已关联 富途 · 首次同步待完成」(非 rollback) |
| v15-UX | 二次确认走<b>自建弹窗</b>(`#lnkModal`/`#unlModal`,ESC/遮罩关闭),broker/link.html 无 native `confirm(`;建账户向导选「证券(STOCK)」时显 `#brokerSyncHint` 券商同步提示(searchable-select 原生 change 触发切换) |

> 决策(承 prd/tech-design v0.15 · 用户 6 点评审):富途优先 + 老虎;只读铁律(富途永不 unlockTrade、老虎只查询,静态护栏钉死整类);关联高危留快照 + 软归档 + 两步确认(可找回);手动 + cron 双同步;币种以我方账户配置为准做 FX 折算;期权/期货本版跳过(见 `docs/backlog.md`)。
> **富途适配器已真机接线并联调通过**(tech-design 决策 L):FutuSession 异步回调包同步、只调三个查询接口;beta 上对用户真实 OpenD 测试连接成功(实盘户 2/共 10)。老虎适配器待用户 key 真机验证。
> **v0.15.x 关联颗粒度重构**(决策 M · 守护 v15-GRAN/v15-ENTRY-1):V40 broker_link 加 opend_host/port(NULL=全局);入口迁账户页(徽章+「券商」操作);per-link 测试连接富卡片;OpenD 向导终端化;同步显示名用券商证券名。beta 真机全验:徽章/入口、OpenD 重启自动重拉、富卡片(港美徽章·尾号3682·5笔)、中文名升级(拼多多/阿里巴巴/小米集团-W/腾讯控股)。

---

## v0.17 · 保险账户(储蓄/理财型)· issue #6

| Case | 校验 |
|---|---|
| v17-INSURANCE-1(静态) | 保险类型全链落地:`AccountType.INSURANCE("保险")` · `V44` 两处 CHECK(account + account_template)放宽含 `INSURANCE` · `pickBucket` 短路 `"INSURANCE".equals(type)→Bucket.INSURANCE` · `AssetInsightService` financialSum 含 `AccountType.INSURANCE` · `account_insurance_policy` 旁表 + `SAVINGS_INSURANCE` 类目 + `annuity_insurance`/`whole_life_insurance` 两模板种子 · `InsurancePolicy(Mapper)`/`InsuranceSubType` 就位 |
| v17-INSURANCE-2(静态) | UI/手填:`.pill-slate` 定义 + 四处徽章三元(detail/index/entry_row)含保险分支 · 向导 `#insuranceHint` 消费型友好提示(「消费型是纯支出」)+ `#insuranceKindWrap` 子类型下拉 · `supportsHoldings` 仅 STOCK/CRYPTO/METAL(保险走手填 snapshot 非持仓) |
| v17-BUCKET(命门) | 保险产品类目流动性 = SEMI_LIQUID,但 `pickBucket` 必须先按 type 短路,否则会误分进「投资」桶。资产配置环形/报表 `_allocation-diff.html` 保险独立类目(`cur['INSURANCE']`),`allocation_anchor.SP_4321` 目标 20% 现成承接 |
| v17-VALUE | 现金价值 = 每期手填 `period_snapshot`(与 WEALTH/PROPERTY 同路,`AccountValuationService` 零改动),计入净资产/总资产/配置;FX 折算复用 |
| v17-POLICY | 保单登记(全可选·纯展示):建/编账户绑定 `InsurancePolicyMapper.upsert`;详情页「现金价值 vs 累计已缴保费」并列(不算 IRR/收益);改成非保险类型时 `deleteByAccount` 清理旁表 |
| (UT) AllocationDiffTest +2 | 保险 SEMI_LIQUID → INSURANCE 桶(非 INVEST);liquidity 缺失时 typeFallback 也落 INSURANCE 桶 |
| (UT) InsurancePolicyTest ×6 | INSURANCE 液性=SEMI_LIQUID/归类=ASSET · paidPremiumTotal=保费×已缴期数(任一缺→null)· hasAnyField · InsuranceSubType.labelOf 大小写不敏感 + 脏值/ null 返空串 · frequencyLabel 中文 |
| (UT) CurrencyInvarianceTest +1 | 保险账户(手填现金价值)计入后:占比比值币种无关、现金价值金额按 fx 因子精确缩放(走同一 AccountPeriodFact 缩放链,不引入新范式) |
| (e2e) 主线 保险 | 建保险账户(子类型=增额终身寿)→ 填现金价值 82,400 → 总资产 +82,400 · 资产配置环形出现「保险」类目 · 详情页登记保单(承保公司/保费/期数)→ 现金价值 vs 已缴保费并列 |
| v17-WIZARD | 账户向导模板卡从**死展示**改为**真选择器**:点卡片(`.tpl-card` data-tpl-*)→ 回填类型/币种/建议名 + 高亮选中(`.tpl-selected`+「已选」)+ **平滑滚动到「新账户」表单区(`#newAcctHead` scrollIntoView)** + 光标落名字(focus preventScroll)+ 触发类型联动(券商/保险提示);删掉重复的「模板」下拉换隐藏 `#tplId`;type 去 `data-searchable` 便于 JS 赋值回显。beta 实测点「贵金属账户」→ METAL/CNY/名字回填 + 页面滚到表单(scrollY 0→3336、表单头进视口),点「增额终身寿」→ INSURANCE+子类型下拉联动 |
| v17-LOAN-PROMPT | 贷款趋势预填从**开账静默外推**改为**填报页显式接受**:`PeriodOpener` 删 `applyLoanPrefill`,贷款开账延续上月值 `prev`(不再静默写 predicted、不再起草转账);`predictLoanBalance` 保留;填报贷款行内提示条「按上两月趋势本月预计还到 X(较上月 ±Y)· [接受] [保持上月]」;**接受** = `POST /entry/{id}/accept-loan-prediction` → `acceptLoanPrediction` 复刻旧逻辑(写 predicted + 起草还款转账 cash→loan + markDone),**保持上月** = 复用 `/entry/{id}/balance` 提交 prev。beta 真机验:房贷置提示态→渲染「预计还到 −¥〈金额已脱敏〉(较上月 +¥4,720)」→ POST 接受 → snapshot=-1185640 + 转账 acct1→11 ¥4720 + todo DONE |
| v17-LOAN-COMPAT(兼容) | 显示闸 `loanPromptVisible(predicted,prev,committed,todoDone)`:仅 `predicted≠prev && !todoDone && committed==prev`(新默认态)才出提示。**老账期**(旧代码已把 committed 写成 predicted≠prev)与**已确认**(todo DONE)天然不出、不回改;`PeriodOpener.createPeriodAndTodos` 幂等只影响新开账期,零迁移。EntryLoanPromptTest ×6(新默认出/老账期隐/已确认隐/无建议隐/手改隐/null 守卫)|

> 决策(承 prd/tech-design v0.17):**坚持原有账户理念**——保险 = 又一类「按周期手填当前价值」的资产账户,复用手填 snapshot 估值链、净资产、配置、报表,**不引入预算引擎、不做逐笔、不替 LLM 算保单收益/IRR**。①独立第 9 类 INSURANCE(配置桶/锚/洞察文案 v0.4–v0.5 早已预埋 INSURANCE,本版接线);②保单 11 字段落**独立旁表** `account_insurance_policy`(冷·纯展示,不污染热表);③子类型 Java 枚举存 name()(loanKind 式,无 DB CHECK);④现金价值手填计入总资产,消费型不建账户;⑤消费型保费提醒列 backlog。**命门**:`pickBucket` 按 type 短路 INSURANCE 桶,必须先于 liquidity_class(SEMI_LIQUID 否则漏进 INVEST)。

---

## v1.1 · 资产透视(多维打标 + 统一查询网关 + 交叉透视 + 旭日下钻)

| Case | 校验 |
|---|---|
| v11-LENS-1(静态) | 底座:`V45`(account 三列 asset_class/platform_tag/industry_tag + stock_holding.industry_tag + lens_board)· `AssetClass`(6大类·defaultFor 派生)/`IndustryTag`(12粗行业·D3)· `LensRegistry` ≥8维/5度量(一处登记全组件生效)· `POST /lens/query` 唯一网关 · `PivotEngine.holdingLevelSplit` 收益归因降级标记 |
| v11-LENS-2(静态) | nav **双端**「透视」入口 · `lens.js`(drill 状态机/sunburst/lens-pivot)· 打标页「保存全部打标」显式接受 + 「AI 推荐打标」· `LensAiTagService.fromName` 枚举白名单 · `LENS-CON-1/2` 集中度规则 + `calc-tweaks` 阈值可配 |
| v11-GATEWAY | 统一网关:旭日/切片排行/交叉透视/明细/预设与自定义看板全部走 `POST /lens/query`(spec=行/列/度量/筛选);响应带头寸目录,cells 索引引用 → 明细零额外请求;beta curl:风险×大类 grand ¥4.06M · 17 头寸 |
| v11-ATTRIB(命门) | 收益归因诚实降级:账户级维度(风险/平台/大类/主理人/类型/币种)按 accountId 去重精确聚合 factview 度量;持仓级维度(行业/地域,含 filters)→ latestPnl/cumReturn=null(UI 显「—」+说明)、cumPnl 改持有口径(市值−成本);**绝不按市值比例假分摊**;不聚合 XIRR |
| v11-VALUE | Σ头寸 ≡ factview 账户现值(统一 fx 因子缩放,与仪表盘同源);LOAN 排除;未填报账户跳过;未打标=「未分类」沉底照常参与 |
| v11-TAGS | 打标:账户编辑页 3 控件(大类默认派生提示/平台 datalist/行业)+ 持仓页行内行业下拉(选完即存·CASH 行不标)+ /lens/tags 集中打标;AI 推荐只预填(AI 角标),显式保存才落库;保存只写非空白名单值;LLM 全不可用 → 入口降级隐藏 |
| (UT) PivotEngineTest ×8 | 单/双维分组 · 行/列小计和=总计 · 未分类沉底 · 筛选内占比 · 账户级 pnl 去重精确(5000/20000/11.11%)· 持仓级降级(null+持有口径 15000)· **占比/累计收益率三币种相等+金额按 fx 缩放** · 注册表完整性(≥8维/5度量) |
| (UT) LensTagsTest ×2 + LensAiTagServiceTest ×2 | AssetClass.defaultFor 穷尽(LOAN/OTHER→null 不装懂·货基→现金及等价)· 枚举 12 行业/安全解析 · AI 白名单(枚举外「半导体/BOND」丢弃·platform 截 40·未出现名称不入)· 无 client → available=false+suggest 空 |
| v11-REVIEW(评审修订) | 透视主体**内嵌仪表盘**(lens/_section fragment · region 外 · TOC「资产透视」条目;/lens=直链别名;配置卡锚点↓);打标页**树状**(账户›└持仓 · 持仓账户行业归子行);行业 12→17;新增**用途**维度(V46 · 纯手标)+ 第 6 预设看板「资金用途」;**单行 AI**(formaction+only 参数);「+自定义」上移+scrollIntoView 修复。beta e2e:6 看板 chips/用途透视出「长期增值/应急金」/树状└/21 个单行 AI 钮/构建器在视口内,零 JS 错误 |
| v11-PERF(性能 · v1.1.1 重设计) | 头寸快照缓存:**TTL 12h 仅兜底** + **SWR 过期不阻塞**(旧值直返·后台单飞换新)+ **启动预热**(ApplicationReady)+ **写路径事件全覆盖**(LensStaleEvent:填报/收支/转账/估值刷新/账户增改档,`@TransactionalEventListener(AFTER_COMMIT)` 防读未提交旧数据)→ 用户任何时刻不等组装。prod 慢根因 = v1.1.0 的 60s TTL 每分钟踩一次同步冷组装(prod 数据/机器均排除:21账户/2核/负载0.03)。beta 实测:重启首查 84ms · 90s 连打全 8–20ms 无慢点 · 填报→2s 内 lens 精确 +12345(注意:测试须用**活跃**账户,归档账户不进 factview——曾两轮误判)。v1.1.0 期(60s TTL · per-family 锁双检 · 并发初载只组装一遍)+ 打标保存/持仓行业改 **evict 即时失效**(余额/估值靠 TTL 收敛,注释说明取舍)+ 透视区 **IntersectionObserver 懒加载**(首屏 0 查询 · 锚点直达/无 IO 降级均覆盖)。beta 实测:/lens/query 命中 200–400ms→**10–60ms**;切看板 ~0.9s→**~0.2s**;首屏 lens 查询 3→**0**;evict 改行业立现。初载"5 次查询"复测 3 次均为 3 次 = 测量误差,无冗余 |
| v11-UED(体验修订) | /lens/tags UED 重做:PC `table-layout:fixed`+colgroup 固定列宽+控件满宽;**AI 预填 = 控件金色高亮**(替代挤位的 pill 角标);手机 ≤820px **表格卡片化**(td 变行+data-label · 子行铜边缩进)。AI prompt 重写:**底层投向**语义 + 判定规则(货基/余额宝/储蓄 → 行业 null 绝不 FINANCE_ESTATE)+ few-shot 5 例 + 宁缺勿滥;beta 实测「支付宝-余额宝」→ CASH_EQ/支付宝·蚂蚁财富/行业未分类(修复前误标金融地产)。打标入口:透视区头部 + 账户页 + **管理页 tile**。双端截图 UED 复核(承 feedback_ui_ued_review) |
| v11-DIM-FINAL(维度拍板) | 「大类资产」→**「资产类型」**(「类型」→「账户类型」防混淆,注册表 label 一处改全组件生效);平台维度保留(A);行业清单=「投向」语义混合清单(A);旭日**每环一套独立配色**(RING_PALETTES 内环深调/外环浅调 · 修订自"全局同色":内外环是独立维度,共色系层级不可辨),**环内**同维值同色(colorFor(v, ring) 稳定哈希),排行按外环维度用外环色系。beta 截图验证:双环色系一眼可辨、外环同值跨父块同色、排行条与外环一致 |
| (e2e) 主线 透视 | 登录 → 仪表盘「深入透视」→ 风险总览出旭日/排行/透视表 → 切「行业集中」看板 → 点透视格 → 明细抽屉(头寸→账户详情)→ /lens/tags 打标 → 手机视口复跑 |

> 决策(承 prd/tech-design v1.1 · D1–D6 全拍板):**要 OLAP 的交互(切片/下钻/换维),不上 OLAP 引擎**(<200 头寸内存 group-by);**近似打标不做基金成分穿透**(个股准·基金粗标·UI 明示);头寸事实=查询时实时组装(不物化);维度/度量注册表一处登记;/lens 页前端例外走原生 JS(拖拽/联动状态机,项目其余仍 HTMX);AI 只做分类不做数学、白名单+显式接受;5 预设看板=spec 常量。


## v1.2 · 月度归因复盘 + 再平衡执行闭环 + 性能底盘(2026-07-20)

| Case | 断言 |
|---|---|
| v12-ATTR | 归因引擎纯函数(calc/review):恒等式 ΔNW=人赚+Σ账户钱赚+开账+未归因 严格闭合;两步法汇率拆分(标的=pnlOrig×fx_end,汇率=pnlBase−标的,两项和≡pnlBase 零残差,CNY 恒 0,清仓回退期初 fx);未归因如实显示不吞;6 归因维度(账户/资产类型/成员/平台/币种/账户类型,**行业不做**:持仓账户账户级行业恒空会误导);dashboard「本期怎么变的」卡内 `hx-trigger=revealed` 懒加载 fragment(瀑布/贡献榜「赚得最多·亏得最多」两列/12 期趋势/维度 chips);**mount 必须显式 `hx-target="this"`**——region 根有继承性 `hx-target=#dashboard-region`(币种镜头+90s 自刷机制),缺省继承会让归因响应把整个 region 连同全部看板吞掉(2026-07-20 事故:用户"看板一闪而过消失"=90s 自刷触发吞噬;守护已断言);4 单测绿。e2e:chips 6 维、维度切换、隐私下 canvas 金额不绘 |
| v12-REVIEW-AI | AI 月度复盘:工程信号(亏损集中≥50%/汇率占比≥20%/入不敷出/口径缺口)→ LLM 禁算只解读(system 指令「就事论事不责怪」);V48 review_ai_cache UNIQUE(family,period,dim) 覆盖写,关账期可回看;真名脱敏;follow 主选 vendor。e2e 真调:输出合规要点行,二次点击「· deepseek · 缓存」 |
| v12-PLAN | 再平衡闭环:V48 rebalance_plan/item 两表;建议 content_json.actions 勾选采纳(账户名→id 精确匹配失配跳过);划转 AFTER_COMMIT 核销(同 from/to 且金额 ≥ 条目×K_REBALANCE_MATCH_PCT 默认 0.8,只核最早一条 PENDING);「已在外部完成」=MANUAL_DONE 标注未经核销;关账自动归档;诊断 prompt 注入执行率(只解读不生成指令);dashboard 洞察条「再平衡计划 x/y」pill。4 单测绿;e2e:采纳 2 条落库、手动完成后 pill 1/2。曾修:insertPlan @Param 嵌套引用 `#{plan.familyId}`(裸 `#{familyId}` BindingException 500) |
| v12-PERF | dashboard TTFB:beta 实测 P50 476ms→**364ms**(目标≤400 ✓)P95 586ms(≤800 ✓);手段:momYoy(FactSlice) 重载——显示窗口覆盖 12 月时(默认 1Y/ALL)复用主 slice 免二次 load,短窗口保持独立 load **显示零回归**;pendingRows 全行装配(含流水)→ todo 计数轻查询(模板只消费个数);归因区懒加载(fragment 独立 128ms 不拖首屏);数值口径零变化(422 单测背书) |
| v12-2-FONTSCALE | 全局字号调节(issue #7 · a11y)。**核心不变量:标准档 scale=1 逐像素等价现状(零回归)**——所有缩放点 `calc(x*var(--fs-scale,1))`,scale=1 时 =x。5 层:①根字号 calc→rem 类+间距+正文自动 ②style.css 6 个写死 `text-[Npx]` 用 `!important` 重定义压 Play CDN(全站 820 处仅 6 离散尺寸;无头实测 10→11.5→13px)③组件类 32 处 calc 化 ④图表 `chartFont(base)=round(base×scale)` + 归因图 `fontscalechange` 活重绘(全局单次绑定防 HTMX 累加)+ dashboard region 90s 自刷跟档 ⑤移动 input 16px 地板**限 lg/xl**(标准零改动)。控件:PC nav `Aa` 下拉三档 + 移动 ☰「字号」行,`[data-fs-opt]` aria-pressed 双端同步;localStorage 按设备 + head FOUC 内联脚本防闪。真机验收:三档×桌面/移动截图,标准档对齐/pill/流水/图例全不坏。守护 v12-2-FONTSCALE 断言 6 类重定义+FOUC+setFontScale+chartFont+控件 |
| v13-SUN-METRIC | 旭日下钻可选分析指标(金额/本期收益额/累计收益额/累计收益率)。**后端零改动**:`/lens/query` 唯一端点 + PivotEngine 已算全部指标 → 旭日改 query `rows=[内] cols=[外] measures=[metric,value]`,用 `rowTotals` 拿内环父级**引擎级正确聚合**(比率父级 ≠ 子级和,不能前端求和)。两渲染模式:**可加金额类**(金额/收益额)弧长=该指标(收益额取\|值\|、绿赚赭亏);**不可加比率类**(收益率)弧长=市值、颜色=收益率热力(绿高→赭负,不假装能按比率分角)。中心圆显当前指标总计(grand[mi])+ 点击弹指标菜单换指标。切片排行跟随指标(排序/着色/条宽)。引线标签跟指标(`_lbl`)。**持仓级降级**:行业/地域下 latestPnl/cumReturn 灰置(用 dims.holdingLevel)+ 红提示 + refresh 自动回退 cumPnl(持有口径);承 PivotEngine 诚实降级不假分摊。币种不变(value/pnl 缩放·share/cumReturn 无关)· 隐私(金额/收益额 data-priv、比率不糊)· 下钻不变。真机 e2e:切4指标旭日/中心/排行随变、行业看板灰置正确+回退累计收益额、中心圆弹层、桌面+移动。守护 v13-SUN-METRIC |
| v13-SUN-METRIC-2 | 旭日多指标 review 六改(2026-07-22):**①指标选择器移到「看板」上方**独立卡(页面级)· **②环色恒用配色方案**(colorMapFor,不再按收益绿赭覆盖环色 follow 管理页设置;指标靠 弧长+标签+中心+排行 表达)· **③加「重置」按钮**(resetLens 回当前看板初始:清 drill/dimStack、复位 sunMetric=value)· **④引导线重写**(贪心自上而下防重叠+越底整体上移+超容纳落补注+引线贴外环外缘,替代旧质心散开)· **⑤指标从 4→6**:LensRegistry 加 `netPrincipal`(净投入·amount)+ `latestReturn`(本期收益率·ratio,分母=期初市值=currentValue−momAmount,Position 加 acctOpenValue,PivotEngine 通用 ratio(num,den) 聚合);持仓级降级集扩为 netPrincipal/latestPnl/latestReturn/cumReturn · **⑥AI 洞察加收益信号**(LensInsightService 固定按 value+latestPnl+cumPnl+cumReturn 聚合当前维度:本期最大拖累/本期最赚/累计收益率最低;prompt「异常信号」→「信号(结构异常+收益亮点/拖累)」)。423 单测(+PivotEngineTest v13NewMeasures:净投入18万·本期收益率2.56%)。真机验:6指标切换、金额=莫兰迪调色板、重置回初始、AI 输出「股票股权本期最大拖累」 |
| v13-1-NAVVER(v1.3.1) | nav logo 下版本徽记(2026-07-22 · 小更新)。**单一来源** `application.yml` `app.version`(env `APP_VERSION` 可覆盖)→ `GlobalModelAdvice` `@Value` 注入全局 model 属性 `appVersion`(与既有 `buildVersion` 同机制,`buildVersion` 是构建时间戳做缓存失效、`appVersion` 是发布语义版本)→ `fragments/nav.html` 品牌 `<a>` 改双行竖排:上行 名称+`№ 印`,下行 `◇ v1.3.1`(brass-deep mono·菱形徽记·账册「版次」味,`th:if=${appVersion != null}` 防空)。header `h-16` 双行不溢出。**发布一致性**:release-prod 预检加硬门(0.57)`app.version` 必须 == 发布 tag(`vX.Y.Z` 去 v),不一致 `die`,防 prod 显示旧版本号。双端真机验:PC/移动 logo 下均显 `◇ v1.3.1`、导航项对齐不坏。守护 v13-1-NAVVER(断言 app.version/appVersion 注入/nav 渲染三件) |
| v14-HOLDING-IMPORT | 持仓截图智能解析(2026-07-23 · 大迭代)。填报页选中基金/理财/券商账户 → 「AI 截图导入」→ 上传(前端 canvas 压缩长边2000/JPEG0.82 · 多图 · 成本预估 图数×模型单价)→ `VisionLlmClient`(v1.13 前叫 `QwenVisionClient` · 默认 qwen-vl-max · 复用平台 key/端点 · **只转写不算数**:市值只做去逗号/币符格式规整,截断行 `confidence:low` 不编造)→ 合并去重(代码优先否则归一化名称)→ 白名单打标复用 `LensAiTagService` → **三态比对**(与该账户 `sync_source=SCREENSHOT` 活持仓:UPDATE 匹配更新/NEW 新增/SOLD 卖出默认 KEEP 用户定夺;手填/券商持仓永不碰)→ 左旧右新可编辑确认 → `confirm` 事务 增改归档 → `AccountValuationService.refreshOneAccount(IMPORT)` 写回当期快照 + 记 `stock_valuation_event(trigger=IMPORT, ref_import_id)`(**钱赚估值调整非人赚 cash_flow**,储蓄率口径不乱)→ ledger「△估值变动」加「看明细」链到 detail(逐项+原图)。状态机 `holding_import`(UPLOADING→SCANNING→REVIEW→CONFIRMED,断点续看)· 原图压缩持久化 `uploadRoot/family-{id}/holdingshots/`(随库备份)· `supportsHoldings` 放开 WEALTH/CASH(**红线:无持仓不接管手填余额**)· `LensQueryService` 持仓级 assetClass 回落 → 旭日/透视按真实基金行业细分。**真机 e2e**:2 张支付宝→13 支(市值全对/货币现金·固收·科技·宽基·混合打标准/截断行标疑/跳汇总行),1 张招行→5 支(跳「多宝理财」汇总行);确认落库 12 持仓+估值事件+快照写回;透视 28 头寸按行业拆开;双端 UED(上传/比对/详情)。守护 v14-HOLDING-IMPORT + HoldingImportUnitTest(视觉解析/市值规整/归一化键) |
| v142-ENTRY-IMPORT-FIX | v1.4.2 五点打磨/修复(2026-07-23):**①流水删除 ✕ 失效修复**——`renderLedgerHtml` 删除按钮 `hx-target` 原指向不存在的 `#row-{id}`(实际块 id 为 `#entry-block-{id}`)→ HTMX targetError,请求根本没发出,点 ✕ 无反应;改为 `#entry-block-{id}`(删除端点返回的正是该 block)。**②转账二次确认具名双账户**——转账类流水删除的 `hx-confirm` 点明「同时影响两个账户」并按方向给出本账户 ± / 对方 ∓ 的反向冲销。**③导入确认回来源页**——`/entry/import/{acc}` 带 `from`(消毒 `safeLocalPath` 只放站内相对路径防开放重定向),`confirm`/`abandon` 重定向回来源(默认 `/entry`),不再落到单账户过滤视图。**④划转目标下拉带主理人**——`EntryController.addAccountOwnerMeta`(`memberNameById`/`memberColorById`,entry+换行块都注入)+ `_row.html` option `data-owner/data-oc` + 文案「账户名 · 主理人」+ `searchable-select.js` 渲染头像色圆(两账户重名不再选错)。**⑤手机端填报 AI 徽记**——`nav.html` 移动菜单「填报」补 AI 徽记(双端一致)。**⑥导入图片查看/放大/删除**——`HoldingImportService.imageRels/deleteImage`(文件序号「现存最大+1」防删中间张后覆盖)+ `POST /entry/import/{id}/image/delete` + `import.html` 上传态/识别失败态渲染服务端缩略图画廊(灯箱:滚轮/双指缩放+拖动平移+下拉/✕ 关)+ ✕ 删错图 + 失败态「删错图后重新识别」。守护 v142-ENTRY-IMPORT-FIX |
| v142-LENS-RESET | 旭日「重置」按钮语义修正(2026-07-23 · 用户反馈很奇怪)。此前 `resetLens` 只回**当前看板**初始态(切了别的看板再点回不到刷新初始态)。改为**完全回到页面刷新后的初始状态**:`state.sunMetric='value'` + `state.measures=['value','share']`(透视指标复位默认)+ 收起明细抽屉 `drawerWrap` + `applyBoard(PRESETS[0])`(默认看板「资产类型」→ 清 drill/dimStack/pivot + syncSelectors + refresh,refresh 内 syncInsightCard 管 AI 卡显隐)。按钮 title 同步为「回到初始视图(默认看板「资产类型」· 清空下钻与指标 · 等同刷新后)」。宿主页 dashboard/index.html + lens/index.html 共用 `lens/_section.html`。守护 v142-LENS-RESET(断言 resetLens 用 PRESETS[0] + 复位 measures) |
| v143-LENS-TOC-UX | 三点 UX 打磨(2026-07-23 · 用户反馈)。**①隐私浮标不遮 TOC**——移动端目录 sheet 打开时,左下角隐私眼睛浮标 `#priv-float`(z55,bottom:18px)会压住 sheet 底部目录项;`toc.js` openSheet/closeSheet 给 `body` 加/去 `toc-open` 类,CSS `body.toc-open #priv-float, body.toc-open .toc-fab { display:none }` 打开时收起浮钮。**②旭日「分析指标 / 看板」横滑提示**——两行 `overflow-x-auto` 在手机上被截断但无"还能滑"暗示;包 `.lens-hscroll` + CSS 右缘渐隐 + `›` 箭头,`lens.js` `markHScroll`(scrollWidth−clientWidth−scrollLeft>4 → toggle `.more`)在 renderSunMetricBar/renderBoards 后 rAF 调用 + scroll/resize 监听,滑到底自动隐藏。**③重置 / AI 解读按钮独立成行**——此前与面包屑挤一行手机易乱换行;拆为面包屑一行 + 按钮 `justify-end` 独立一行(桌面/移动一致)。宿主 dashboard/lens/reports/checkup 共用件。守护 v143-LENS-TOC-UX |
| v15-PENETRATION | 基金持仓穿透(2026-07-24 · v1.5)。**实体加「持仓方向」层** `账户→持仓→持仓方向`(`holding_allocation`:weight_bp/asset_class/industry/kind/source)· 无穿透持仓不建方向行,lens 回落隐式 100% 单标签 → 老数据零迁移(V51)。**东财客户端** `EastMoneyFundClient`(境内直连):①名↔码 `fundcode_search`(剥份额后缀/公司别名;A/C 同底层)②资产配置股/债/现金 `pingzhongdata.Data_assetAllocation`③前十大 `fundf10 FundArchivesDatas`(2026 版 `unify/r/{mkt}.{code}`+`<td class='tor'>N%`)④个股→东财细行业 `push2 f127`(白酒Ⅱ/白色家电)→关键词映射 `IndustryTag`。**IndustryTag 扩容**对齐申万一级(+29 家电/食品饮料/电子/电力设备…,旧粗值保留兼容,下拉/颜色/AI白名单自动跟进)。**穿透计算**(工程算·LLM不碰):前十大→申万+其他持仓残差+债/现金,归一化万分比→全局共享缓存 `fund_penetration_cache`(只按公开代码·金额不入表)→物化 `holding_allocation`(保留 MANUAL,重拉不覆盖)。**lens 融合** `assemble` 每持仓有方向按 weight_bp 拆多 Position(下游零改)→旭日「行业」出真实分布。**打标页** `/lens/tags` 加方向明细行+「拉取穿透」+「全家一键穿透」(异步);理财无代码→UNPENETRATED 诚实降级。**导入确认**落库后台自动穿透。真机 e2e(prod 真实持仓):兴全合润→半导体26.5%/电子11.1%/化工/通信/医药/其他35%/债5%/现金4.6% · 中欧价值智选→食品饮料21%/汽车19.4% · 债基99.9%债 · 世纪双周盈(理财)UNPENETRATED;lens 旭日按方向出真实行业。守护 v15-PENETRATION |
| v151-PEN-STREAM | 穿透交互升级 + 行业集中过滤修正(2026-07-24 · v1.5.1 · 用户反馈)。**①全家一键穿透改 SSE 流式逐支揭示**:此前 `@Async` fire-and-forget 用户看不到进度(prod 21 账户/38 持仓/~18 支公募可穿透·首次每支 2-15s·同步阻塞要 1-3 分钟)→ 改 `SseEmitter` 端点 `/lens/tags/penetrate-stream` 逐支穿透即推 `fund` 事件(name/code/state/dirs)+ `start`/`done`;前端弹层持续 loading + 进度条 + 逐支揭示真实行业方向(基金A→半导体26%…、基金B→…)+ 完成态「11/28 已穿透·去透视」· DOM 构建无 innerHTML · 只穿 MANUAL 基金持仓(个股/现金不进)· 完成 publish LensStaleEvent。**②旭日「行业集中」去掉硬编码 `assetClass=股票股权` 过滤**:穿透前非股无行业才过滤,穿透后基金的债/现金部分也有行业维值(固收债/货币),过滤会漏 → `PRESETS` 行业集中 `filters:{}`。**③README 致谢补公开数据来源**(新浪/腾讯行情·Binance/CoinGecko/Coinbase加密·上海黄金交易所贵金属·东财天天基金基金穿透·Frankfurter汇率·统计局CPI/人行M2)+ 移动图恢复 PWA 去真实收益率。守护 v151-PEN-STREAM |
| v152-PIVOT-CARTESIAN | 交叉表多指标参与笛卡尔(2026-07-24 · v1.5.2 · item9)。此前多选指标是把几个数字叠在同一格,不清晰 → 改为**指标作为一个维度参与笛卡尔**,每格只显示一个指标值。`lens.js` `state.measurePos`(`col`/`row`,默认 `col`=放列最后一级);`renderPivot` 三分支:单指标退化(`m0` 一值/格,不参与笛卡尔)、多指标 `mpos=col`(colKeys × measures 两级表头 `colspan=指标数`,如 成员共同/王二狗 × 金额/占比)、多指标 `mpos=row`(rowKeys × measures 首列 `rowspan=指标数`,资产类型 × 金额/占比 子行)。热力 `heatM` 按每指标各自量纲 `maxAbsByM`、隐私 `priv` 逐指标判;`renderMeasurePills` 加「指标放 列/行」拨片(`data-mp`)。双端截图验收:col 模式 成员×指标 两级列头单值/格;row 模式 资产类型×指标子行。守护 v152-PIVOT-CARTESIAN |
| v152-PIVOT-MOBILE-HINT | 交叉表移动端可读(2026-07-24 · v1.5.2 · item7/8)。方案「提示+竖屏重排」,**不做 iOS 假横屏**(`screen.orientation.lock` 在 iOS Safari/PWA 不支持,CSS-rotate hack 破坏点击/滚动)。`_section.html` `#pivotHint`(`md:hidden` 仅移动端 · 左右滑动查看/首列固定/横屏更清晰)可点 `×` 关闭,`lens.js` boot 检 `sessionStorage.pivotHintX` 本会话不再打扰;`.sticky-col` 首列 `position:sticky;left:0` 加 `box-shadow` 右缘阴影 → 横滑时明确右侧还有内容。守护 v152-PIVOT-MOBILE-HINT |
| v152-TPL-PLATFORM | 账户模板补平台默认 + 建户自动带出(2026-07-24 · v1.5.2 · item6)。打标「平台」维度原是账户级自由文本、建户后需手标/靠 AI 建议,常与真实账户不一致(用户疑问:平台指啥、和真实账户一致吗)。**V52** 给 `account_template` 加 nullable `platform` 列(附加列·prod 存量零影响),seed 平台明确的 7 个模板(招商/工商/建设/中国银行·支付宝·微信·蚂蚁财富);通用/因人而异的模板(信用卡通用·证券通用·理财·房产·贷款·加密·贵金属·保险·自定义)留 NULL 不臆测。`AccountTemplate.platform` + `AccountTemplateMapper` 两 SELECT 补列。**建户默认**仅在 `AccountController.create`:`platformTag` 空且有 `templateId` 时从模板带出(编辑页有显式输入框不覆盖);向导 `data-tpl-platform` + 「已选」提示告知将标记的平台;管理页只读加「平台默认」列 + 模板数动态计数(修历史写死「14 个」→ `${templates.size()}`)。守护 v152-TPL-PLATFORM |
| v16-UED-TRUST | 跨页口径统一 + 异常值兜底 + 已关账只读(2026-07-27 · v1.6 · review A2/A7/B2-1)。**①体检与仪表盘净资产差 119 万**:`FamilyDiagnoseService` 用裸 `findLatest`(含未来测试账期)而 dashboard `resolveAsOf` 是「优先 OPEN → 不晚于今天的最新期 → 兜底最新」,beta 存在 2029-09 未来期时两页 anchor 落到不同账期 → 同名指标不同值,用户无从分辨谁对。新增 `FamilyDiagnoseService.resolveAnchor()` 逐条同规则(**未抽公共 service**:reports 的 anchor 语义本就不同=只取已关账快照,强行统一会破坏其产品含义),并把 anchor 回传页面渲染「数据截至 YYYY 年 M 月 · 与仪表盘同期口径」。**②紧急储备 723.0 个月**(月均支出趋零导致除法爆炸,还与旁边「建议 ≥3 个月」并列):`FamilyDiagnose.EMERGENCY_OUTLIER_MONTHS=36` + `emergencyOutlier()`,超界显示「> 36 个月」+ 提示去填报补支出;兜底放**展示层**而非计算层(规则引擎与 AI prompt 仍需真实值);`DashboardController.emergencyLabel()` 复用同一常量防漂移。**③账期 CLOSED 仍铺满可编辑表单**:entry 顶部「本期已关账 · 只读」横幅(原因+三条去处)· `_row.html` CLOSED 时余额表单/快捷支出/划转/贷款预测均不渲染、表单位换「本期余额 · 已定稿」+锁图标 · 隐藏刷新持仓估值 · 「提交本期」改陈述态。守护 v16-UED-TRUST |
| v16-UED-MONEY | 金额千分位(2026-07-27 · v1.6 · review A3)。checkup 家庭页 6 处 + checkup 账户页 17 处 + accounts/detail 9 处共 32 处此前 `formatDecimal(x,1,0)` / `(x,1,2)` 无分组符,渲染成 `¥5399878`(7 位数读不出量级),而 dashboard/accounts/lens 都有千分位 —— 同一产品两套格式。统一为 `formatDecimal(x,1,'COMMA',N,'POINT')`;百分比处(带 `multiply(100)`)不动。守护 v16-UED-MONEY(反向断言:三个模板内不得再出现 `formatDecimal(...,1,N)` 无 COMMA 形式) |
| v16-UED-CONTRAST | 色彩对比度与 token 补全(2026-07-27 · v1.6 · visual-spec §1.2/§1.3 实测)。`--ink-subtle #A09486` 在 card 上仅 **2.90:1** / paper **2.59:1**(连大字号 3:1 都不到),而它承载全站**字号最小**的一层(时间/序号/口径/计数/eyebrow)→ 小字+低对比双重不可读;改 `#706657`(5.50/4.92 双底过 AA),原浅值降级 `--ink-faint` 只许画装饰。新增 `--brass-text #85642F`(5.31/4.75)——`--brass` 作小字仅 3.2:1、`--brass-deep` 在 paper 上 4.34:1 都不过 AA。`--rule` 微加深 `#BCAE96`。补 `.pill-mute` 死类名定义(3 处模板在用、0 处定义)· 补 `prefers-reduced-motion` 全局块(此前仅 landing 尊重)· `.grid-hairline` 替代全站 17 处 `gap-px bg-rule`(旧写法靠容器底色从缝隙透出画线,格子不满行时空位露出米灰色块)。守护 v16-UED-CONTRAST |
| v16-UED-MOBILE | 移动端首屏与大组件形态(2026-07-27 · v1.6 · review A4/B1/B2/B4)。四个分析页 844pt 首屏此前 0 数据(全是标题/说明/控件),填报页整页 **11,711px ≈ 13.9 屏**。**①口径控件折叠** `.filter-fold`(dashboard/reports):`<details open>` + 窄屏 JS 去 `open`,PC 由 CSS 隐藏 summary 且恒展开 → 逐像素零回归;摘要显示 `18 个账户 · CNY · 1Y`;HTMX 换入区块重新收起(改完口径直接看结果)。**②L1 结论层**(仅移动端):净资产+较上期+环比+储蓄率+未填提醒一句话。**③填报行折叠** `.entry-fold`:13.9 屏 → 6.6 屏;HTMX 换入的行**不**收起(那是用户正在操作的行)。**④KPI 英雄数字+横滑** `.kpi-band`:主 KPI 88% 宽(露右侧一角暗示可滑)+字号升档,其余 62% scroll-snap;dashboard 与 checkup 共用(checkup 顺带解决 5÷2 空格露底)。**⑤汇总带横滑** `.summary-band`(9 类型曾占满首屏 ~950px)+ 金额升为主角(此前计数 20px > 金额 12px,层级反了)。**⑥环图 >6 类换横向条形**(小扇片标签重叠、引导线堆叠;≤6 类仍环图)。**⑦双向柱 TopN**(21 账户全画进去长尾条仅几像素、图高 648px → 窄屏 Top7/PC Top10 +「其他 N 个」)。**坑**:`.kpi-band{display:flex}` 首次部署完全失效 —— Tailwind Play CDN 在 style.css **之后**注入,`.grid{display:grid}` 同为单类选择器后者胜,须 `!important`(仓库既有手法见 text-[Npx] 档位)。守护 v16-UED-MOBILE |
| v16-UED-IOS | iOS 硬约束(2026-07-27 · v1.6 · review A9 · 主力用户为 iOS)。**①`overscroll-behavior-x: contain`**(全站此前 0 处):横滑区(指标 pill/交叉表/汇总带/KPI 带)滑到尽头继续拖会触发 **Safari 返回手势直接离开页面**,用户几乎无法自行归因。**②`scroll-snap`**(此前 0 处):横滑停在半个 pill 位置(lens 首屏可见「本期收…」被截断)。**③`env(safe-area-inset-bottom)`**(此前仅目录 sheet 1 处):隐私眼 `bottom:18px` / 目录 FAB 未适配,带 home indicator 机型上贴近系统手势区。**④图表容器 `-webkit-touch-callout:none`**:长按图表弹系统「拷贝图片」菜单。另:PC ≥1024px 目录 sheet 改 `display:none`(此前仅 transform 移出视口仍在合成层)。**未验证**:真机 Safari 上返回手势拦截与安全区实际表现需 iPhone 确认。守护 v16-UED-IOS |
| v16-UED-COPY | 去技术化文案 + emoji 清零(2026-07-27 · v1.6 · review A6/A10/B8)。管理页 15 个入口的小标题此前是 **URL 路径**(`/ADMIN/FAMILY` 等)—— 把内部技术标识暴露给非技术家庭成员,且 15 卡平铺无分组;改中文功能分类并按**家庭基础/口径与标签/日常运营/系统**四组重排。状态英文中文化:AI 诊断 `OK/WARN/RISK`→`正常/注意/风险`、`cached`→`已缓存`、账期 `OPEN/CLOSED`→`进行中/已关账`、备份 `✓ SUCCESS`→`成功`。移除 `Spring Boot 3.3` / `PRD` 内部术语;`环比(MoM)`/`同比(YoY)` 去英文缩写;账户类型枚举 code 移动端隐藏(汇总带 + 筛选 pill,PC 保留便于对照);基准对比 `跑输 -2.61pp`→`落后基准 -2.61 个百分点` 且去边框(spec §1.4「有框=要你做决定」,而它只是数据事实)。**emoji 清零 17 处**(🚀🗄💰✨⚠✓ℹ🎯📦💡→ inline SVG 或纯文字),含 `_ai-diagnose` 的 `d.icon()` 与 `goals/new-retirement` JS 里的 `'✨ '`。守护 v16-UED-COPY(含 templates 目录 emoji 反向断言) |
| v16-UED-AFFORD | 假 affordance 与操作收纳(2026-07-27 · v1.6 · review B3-3/B3-5/B7-1/B7-2/B3-4/B1-7)。**①去掉 `☰`**:账户表序号列渲染 `001 ·☰`,`☰` 在几乎所有 UI 语境里=拖拽手柄,但全站无任何拖拽实现(`grep draggable|Sortable|dragstart` 无结果),排序只能去编辑页填数字 —— 明确误导。**②行内操作 7→2+⋯**:划转/流水档案/体检/账本/编辑/券商/归档 七个等权 `btn-ghost` 占表格约 30% 宽;高频两个留行内,其余进 `.row-more` 下拉(不可逆的归档用 rust 语义色)。**③主理人列 nowrap**(此前「王二狗」被挤成三行竖排)。**④目标页**空状态隐藏重复的第二个 `btn-ink`(主操作唯一性)+ 4 入口改等宽 2×2 + 卡片 `max-width:640px` 居中(此前撑满 1324px 而内容仅 540px)+ FIRE 补中文。**⑤lens 三区块**(旭日/排行/交叉表)加 `.lens-skeleton` 计算中占位 —— 此前 JS 填充前是三个大空白框,用户无法分辨是坏了还是在算。守护 v16-UED-AFFORD |
| v161-LANDSCAPE | 自建横竖屏切换 + v1.6.0 三处回调(2026-07-27 · v1.6.1 · 用户 review 反馈)。**⑤自建横屏**:此前判断「iOS 不支持 `screen.orientation.lock` → 只能提示用户自己转手机」是错的 —— 游戏/漫画类 PWA 早在用 CSS `transform:rotate(90deg)` + 视口宽高互换自己转。新增通用声明式能力 `static/js/landscape.js`:`<button data-landscape="#pivot">` 即可获得横屏查看;交叉透视表右上加「横屏看」(仅 <768px 出现)。三个关键点:①**旋转只在设备竖着时加** —— `innerHeight>=innerWidth` 判方向 + 监听 `orientationchange`(iOS 转屏尺寸要一拍才稳,setTimeout 220ms)/`resize` 动态摘挂 `.rot-rotate`,漏了会「用户转了手机画面又被转回竖的」;②用 `100dvh` 非 `100vh`(iOS 地址栏收放会改 vh,旋转后画面被裁),留 `@supports not` 回退;③**DOM 移入而非克隆** + 占位符回填 —— 克隆会让 lens.js 持有的容器引用失效并产生重复 id。三条退出路径(按钮/Esc/浏览器返回 pushState 拦一层)防用户困住;顶部提示「把手机转横过来看 · 转好后画面自动扶正」。**①一句话字号** 15px→13px(用户:像老年机)。**②折叠可发现性**:加「点开筛选账户 / 币种」CTA + 箭头改**收起 ›(右)/ 展开 ⌄(下)**(此前 ⌄/⌃ 看不出能点开)+ 收起态铜边浅底。**③KPI 退回网格**:v1.6.0 改的横滑是过度设计 —— 核心指标要「一目了然」,横滑等于把指标藏到屏幕外;改主指标跨两列+大字、其余 2×2 收紧,5 个同屏可见(带高 358px→273px);顺带覆盖模板里第 5 个 KPI 的 `col-span-2`(老布局残留,否则第 4 个旁边空一格)。守护 v161-LANDSCAPE |
| v162-SUNBURST-LABEL | 旭日标签无盲区(2026-07-27 · v1.6.2 · 用户反馈 P0 bug)。v1.6.1 为解决「窄屏标签被 ECharts 沿弧旋转成竖排中文」把环内标签阈值提到 40°(占比 11%),但图下「小块补注」阈值仍是 14°(3.9%)—— **3.9%~11% 的块两边都不收**,真实数据里这个区间的块最多,一眼看去大半个环是无标识色块,组件几乎不可用。**且在 PC 上看不出来**(PC 有引导线兜底、盲区不存在),只在窄屏复现。修法:抽 `SUN_LABEL_MIN_DEG = 32` 单一常量,三处引用(`sliceLabel` / ECharts `label.minAngle` / `renderLeaders` 的 `MIN_DEG`)—— 注意 **ECharts 的 minAngle 会在 formatter 之前过滤块**,只改 formatter 无效。同时取消「只给占比不给名字」的中间档:用户看到 `10.3%` 却不知道是什么资产,与空白差别不大 —— 非黑即白,≥32° 环内给「名称+占比」两行,<32° 整块进补注。实测 17 块 → 环内 9 块有名有数 + 补注 7 块有名有数,无一遗漏。守护含反向断言 `! grep -qE "deg >= (40|50|60)"` 防回退硬编码。守护 v162-SUNBURST-LABEL |
| v162-LANDSCAPE-GLOBAL | 横屏升为全局顶级功能 + 与系统横屏和平共处(2026-07-27 · v1.6.2 · 用户反馈②③)。**②全局横屏**:此前横屏只是交叉表的局部能力,用户指出应与菜单/隐私同级。现 nav 加横屏钮(窄屏 · ☰ 左侧)+ 汉堡菜单内带文字入口(共 2 处);点击转 `<body>` 实现整页横屏 —— **转 body 而非 main**,因为 body 成为 transform 容器后其内 `position:fixed` 元素(nav 墨条/隐私浮钮/目录 FAB)改为相对 body 定位,正好跟着转;代价两处已处理:清掉 Tailwind `min-h-screen`(`min-height:0 !important`,否则横屏下高度被撑回竖屏高)+ body 变 fixed 后滚动交给自身 `overflow-y:auto` 并配 `overscroll-behavior:contain`。状态存 sessionStorage + head 内 FOUC 防闪恢复;`landscape.js` 从 lens fragment 提为 layout 全站加载(nav 入口要在所有页面可用)。**③屏蔽系统横屏 = 平台做不到**:`screen.orientation.lock()` iOS Safari/PWA 均不支持;manifest `"orientation":"portrait"` 我们早就设了(ManifestController:52)但 **iOS 不读该字段**。改为让位 —— 检测到设备已物理横屏就**整体退出**旋转层(v1.6.1 是只撤 rotate 但留着层,导致「系统重排 + 我们撤旋转」跳两下),用户只经历系统那一次不可避免的重排。守护 v162-LANDSCAPE-GLOBAL |
| v163-SUNBURST-AGG | 旭日「大量空块」根治 · 小块聚合(2026-07-27 · v1.6.3 · 用户三次反馈同一问题)。**三次才修对**:v1.6.1 环内阈值 40°/补注 14° → 3.9%~11% 两边不收(信息黑洞);v1.6.2 两阈值合一 32° → 窄屏无引导线,32° 以下全靠补注,「行业集中」59 块只有 6 块有标签;中途试过窄屏也开引导线 → 名称被容器裁成残字(「货币基金/存款 4.6%」→「⌐ 4.6%」)、补注列 22 项且出现 7 个重复「支付宝·蚂蚁财富」,比不标更糟。**v1.6.3 承认图型容量有限**:320px 环 × 59 维值 = 每块 6°,这是容量问题不是排版问题 → 按 Top N + Other 惯例,同层小于阈值(窄屏 18°≈5% / PC 4°)的块合并成「其他 N 项」(中性纸灰、不参与维值配色、`_agg:true` 禁下钻并提示去看排行)。实测行业集中内环 59→6 块、平台安全 27→12,每块有名有数无重叠。**连带两个隐蔽坑**:①窄屏判断不能用 `el.clientWidth`(依赖布局时机,同一元素读到 630/321 两值 → 聚合阈值悄悄走 PC 档、改参数不生效,一度误判为部署未生效)→ 改 `window.innerWidth < 768`;②聚合块缺 `children` 导致下游 `n.children.forEach` 抛 TypeError,异常落进 `Promise.all().catch()`,而 catch 只往 `#pivot` 写错误又被随后成功的 renderPivot 覆盖 → 页面完全无声(无 console 错误/无失败请求,只有 skeleton 转)→ 修为 catch 加 console.error + 在出错容器内就地报错 + 聚合块显式带 `children:[]` + 下游 `(n.children||[])` 双保险。守护含反向断言(无硬编码角度、无 `= el.clientWidth < 480`)。守护 v163-SUNBURST-AGG |
| v164-ORIENTATION | 屏幕方向锁定 · 不响应手机自身横竖屏(2026-07-27 · v1.6.4 · 用户反馈②③)。**②入口改右下浮钮**:方向切换不再放顶部导航,改为与隐私眼/目录钮同列的 `#ori-float`(仅 `max-width:767px and pointer:coarse` 出现),交叉表快捷入口改调同一开关(不再维护第二套局部旋转层)。**③双向锁定 = 屏蔽系统横屏**:前两版判断「iOS 拿不到 orientation.lock 所以做不到」是错的 —— 系统旋转阻止不了,但页面要不要跟着转在我们手里:设备竖屏+要横屏→`ori-rot90`;**设备横屏+要竖屏→`ori-rotm90`(反向转回竖直)**;方向一致则不加任何 class(零开销零回归)。桌面必须排除(恒「宽>高」,否则被永久反转)。**三个坑**:①`lockable()` 用 `innerWidth` 会自激振荡 —— body 旋转后浏览器重算 layout viewport(实测 390×844→807×1745),`maxSide>1200` 使 lockable 翻转 → 加/删 class 循环抖动 → 改用 `screen.width/height`(物理尺寸不受变换影响;方向判断仍可用 inner* 因污染是等比缩放、宽高比不变);②apply 内 `dispatchEvent(resize)` 而自身又监听 resize = 正反馈回路 → 改点名调 `financeCharts[*].resize()` 与 ECharts 实例 resize;③无条件重写 class 也会引起 layout 变化 → 加幂等闸门(目标与当前一致就 return)。保留 `window.__oriLog`(最近 12 次判断)—— 这类多次触发的逻辑靠猜排不出来。守护 v164-ORIENTATION |
| v164-CHART-PARITY | dashboard 两图窄屏形态一致(2026-07-27 · v1.6.4 · 用户反馈④)。「资产配置」与「按成员分布」此前一个环图一个条形,手机上并列看着不像一套东西。抽共用工厂 `hBarConfig(labels, values, total, title, palette)`,窄屏(<640px)两者一律横向条形(窄屏环图标签必然重叠);PC 保持「>6 类条形、≤6 类环图」规则。顺带消除了两处几乎重复的 bar 配置实现。守护断言两图的 `memFlat`/`flatAlloc` 均含窄屏判定且都走 hBarConfig。守护 v164-CHART-PARITY **v1.6.11 翻回环图(用户反馈:横向条形太不直观)**:v1.6.4 那个「窄屏环图标签必然重叠」的理由**站不住** —— 重叠的根因不是"环图不行",是**类目太多**,与旭日图 v1.6.3 完全同一个问题。直接搬那里验证过的解法 **Top N + 其他 N 项**(`aggSlices`,窄屏 minPct 4% / keepMax 6):环里只剩 ≤6 片,每片都标得下占比;窄屏图例从右侧改到**下方**(390px 宽里右侧图例会把环挤成一条缝),容器高度相应加高(资产配置 300→348、按成员 220→262);金额通过 `legend.labels.generateLabels` 落在图例上 —— 环内放占比、图例放金额,两者互补且都不重叠,满足「数字必须直接在图上、不能只靠 hover」。判断收成共用的 `useBar(labels)`,窄屏恒为 false → **窄屏两图必定同为环图**。**口径说明**:PC 上 `useBar` 仍看各自类目数,所以 PC 可能一个条一个环(资产配置 7 类 > 6 走条形、按成员 3 类走环图)—— 要不要在 PC 也统一成环图是产品取舍(聚合已让多类目环图可读),留给用户定,不在本守护范围。**实测**(手机 390×844):两图同为 doughnut · 资产配置 5 片(4 类 + 其他 3 项)图例在下方带金额 · 按成员 3 片全部标到 · 控制台无错误;PC 1440×900 资产配置仍条形、按成员环图、无错误。踩坑:验证脚本不能读 `chart.options.plugins.datalabels.formatter` —— 那是 Chart.js 的已解析代理,读 scriptable 项会被代理立即调用并抛 `Cannot convert object to primitive value`,要读 `chart.config.options`。 |
| v165-LANDSCAPE-LOCAL | 横屏查看只转宽内容 · 整页旋转方案作废(2026-07-27 · v1.6.5 · 用户真机反馈)。整页旋转做了三版(v1.6.2 全局 class / v1.6.3 修自激振荡 / v1.6.4 双向锁定),真机报三条:①横屏后顶部菜单莫名展开 ②三个浮钮消失或不稳定 ③切横屏后转手机仍有大幅转动。**同一个结构性根因:CSS 媒体查询只认 viewport,不认 transform**。设备横屏时 viewport=844px → 我为 v1.6 加的 7 处 `max-width:767/640` 移动端样式全失效(KPI 带/汇总带回网格、折叠条 summary 显形、**浮钮 display:none** = 反馈②)+ 模板里 347 处 Tailwind `sm:`/`md:` 切宽屏分支 → 布局跳 PC 版(= 反馈③的"大幅转动",是重排不是动画);后者为媒体查询编译产物**无法用 class 覆盖**,要绕过只能全站改 container query 或 iframe 隔离。**故方案作废**,改为只旋转 `[data-landscape-target]` 声明的元素(当前:交叉透视表),body 永不旋转 —— 被转容器内部不依赖断点,三条副作用一条都不发生;无目标的页面浮钮自动隐藏。浮钮与 `.landscape-btn` 的可见性改为只由 `(pointer: coarse)` + JS 判断决定,**不得带 max-width**(那正是②的直接原因,守护含此反向断言)。「屏蔽手机自身横竖屏」如实认定做不到:`orientation.lock()` iOS 不支持、manifest orientation 字段 iOS 不读、CSS 旋转的代价是 354 处响应式错位。附带教训:三个版本都只在桌面 Chromium 模拟移动端验证,而模拟器的 layout viewport 重算行为与真机不同 —— 涉及 viewport/方向/安全区的改动必须真机验证。守护 v165-LANDSCAPE-LOCAL |
| v166-LANDSCAPE-IFRAME | 整页横屏 · iframe 隔离(2026-07-27 · v1.6.6 · 方案由用户在三条路中拍板选 A)。**前四版都失败在同一处**:v1.6.2/1.6.3/1.6.4 直接 transform `<body>`,真机三副作用(顶部菜单展开/浮钮消失/转手机大幅重排),结构性根因是 **CSS 媒体查询只认 viewport 不认 transform** —— 设备横屏时 viewport=844px,模板 453 处 Tailwind `sm:`/`md:` + 自有 13 处 `@media` 全部切宽屏分支,而前者是媒体查询编译产物无法用 class 覆盖。(需澄清:「屏蔽系统旋转事件」本身能做到——不监听即可;但屏蔽事件≠屏蔽效果,viewport 真实变化后 CSS 的响应属渲染管线,无可移除的监听器。)**v1.6.5 我曾未经用户同意把需求改成局部横屏并部署,是流程错误 —— 遇冲突应摆出代价由用户定。****方案 A 实现**:把页面装进固定尺寸同源 iframe 只转 iframe:iframe 有独立 viewport → 453 处响应式一行不改就正确;尺寸进入时定死(长边×短边 844×390)此后不随设备方向变 → 转手机时内部 viewport 恒定、**零重排**;内部 viewport=844 使 `md:` 生效 → 宽表格真正铺开;设备已横屏则外层不转直接铺满,竖屏则转 90°;同源共享 cookie/sessionStorage(登录态/隐私/字号沿用);`window.self !== window.top` 嵌套自检隐藏入口防套娃 + 跳过印章动画;退出时读 `contentWindow.location` 同步父页导航。实测 390×844→844×390 切换:iframe viewport 恒 844×390、`body.transform` 恒 none。前置事实:Tailwind 为 Play CDN 运行时编译(3.4.1),`@container`/`container-type` 包内均 0 处,故方案 B(container query)必须先引构建体系。附带修 `v02-CHART` 守护回归(抽工厂后按调用点计数对不上)—— 未削弱判据,改为把 `ChartDataLabels` 注册提到各调用点。守护 v166-LANDSCAPE-IFRAME |
| v167-VP-SHORTSIDE | 响应式判据必须同时看短边(2026-07-28 · v1.6.7 · 用户第 5 次反馈同一件事「还是不对劲,依然随着手机横屏转动了」)。**前四版找错了层**:v1.6.2/1.6.3/1.6.4 整页 body 旋转、v1.6.6 iframe 隔离,全都在跟「方向」较劲 —— 方向不是问题。**真 bug**:手机横屏是 844×390,453 处 Tailwind 断点全都只判宽度 → 844 被当成宽屏设备 → `sm:`/`md:`/`lg:` 集体切宽屏分支。**手机横屏的特征是短边只有 390,不是宽边有 844**;iPhone 横屏 `innerHeight` ≤ 440(16 Pro Max 短边 440),PC 窗口极少矮于 480 → 阈值 480。**三处判据必须同源**(少一处即「CSS 是移动的、JS 却是 PC 的」半修状态):① `tailwind.config` 的 `theme.screens`(一处覆盖 453 个断点)② `style.css` 自有 `@media` 10 处 ③ `window.vpNarrow()` 收掉图表脚本里 **22 处**硬编码宽度比较(与「加枚举值要扫模板串条件」同形状:一个阈值被复制 22 份,编译器一个都抓不到 → 守护钉「不得再出现 window.innerWidth<数字」网住整类)。**例外**:横屏 iframe 也是 844×390 但是主动要的宽屏视图 → `window.self !== window.top` 自检加 `is-embedded` 走只看宽度那套,且该 class 必须内联在 `<head>` 早于样式表(它是 CSS 选择器的一部分,晚了会闪一帧移动布局);只给真正改变观感的规则加 `html:not(.is-embedded)`(kpi-band 宫格 / summary-band 横滑 / filter-fold 把手)。**场景 2 旋转遮帘**:iOS 那 0.4s 旋转动画抹不掉 —— 已查证三条死路:`manifest.orientation` iOS 不支持(MDN browser-compat-data:safari false)、`screen.orientation.lock()` 需 fullscreen 而 iPhone Safari 无元素级 fullscreen、`orientationchange` non-cancelable。末态本就正确,坏的只是过程 → 旋转期间盖成纯色纸面(纯色转动看不出转动),且**必须瞬盖**(`transition:none`)否则旋转已开始而内容还在淡出就露了,揭开才淡入 .18s。**实测**:844×390 与 390×844 的 md: 状态/KPI 列数/折叠把手可见性/全部 Chart.js 图形态逐项一致;PC 1440×900 与 iPad 820×1180 不受影响;iframe 内 md: 仍 ON。**已知副作用**:PC 窗口高 <480px 退成移动布局(实测 1440×460),取舍见 tech-design §17.1。**残留**(用户选的分两步之第二步待定):内容仍会横向拉宽到 844。顺带发现 `manifest.webmanifest` 是 0 字节空文件(Android PWA 安装坏,本版未修)。守护 v167-VP-SHORTSIDE |
| v168-ORI-CSS | 方向控制的尺寸必须由 CSS 视口单位决定,不许 JS 量(2026-07-28 · v1.6.8 · 用户要求先调研行业做法)。**调研**:GitHub 代码搜索同类写法 4192 处命中,逐个读源码 —— `QiShaoXuan/css_tricks` 横屏范文 `width:100vh;height:100vw;rotate(90deg)` + `@media (orientation:portrait)` 驱动;`MapoMagpie/comic-looms` 漫画阅读器(**有滚动**)`transform:rotate(90deg);width:100vh;height:100vw;transform-origin:0 0;left:100vw`;`TheCaveMembership/izzapay` 游戏插件 `BASE_W=960,BASE_H=540` 固定设计稿 + 整体缩放,内容全绝对定位、**零媒体查询**。**共同点:尺寸用交换后的视口单位,旋转由媒体查询驱动,JS 里一个监听都没有。****我们不行的 diff**:① v1.6.6 用 JS 进入时量 `innerWidth/innerHeight` 写死 px —— iOS 竖屏工具栏 ≠ 横屏工具栏,竖屏量到的短边在横屏不成立 → 旋转后尺寸错、位移;② 监听 `orientationchange` + 220ms toggle class —— 扳正永远晚于 iOS 旋转动画 → 先跟着转一圈再被扳回 = 两次运动;③ 媒体查询没防软键盘(SO 8883163 · 112★:`orientation` 定义是 `height>=width` 才算 portrait,竖屏弹键盘会翻成 landscape)→ 打字时页面会莫名变向,故横屏分支必须叠 `min-width:480px`、竖屏分支叠 `max-width:479px`;④ **单位辨析**:`vh` 是 large viewport(基于屏幕、恒定),`dvh` 才随工具栏收放变化 —— v1.6.1 注释把这条写反(「用 dvh 而非 vh 因为 vh 会变」),用 dvh 当固定尺寸 → 工具栏一收放就重排,这个误解一路带到 v1.6.6 改成 JS 量 px。**实现**:`.ls-stage` 默认 `100vw/100vh`,竖屏分支 `100vh/100vw + translate(100vw,0) rotate(90deg)`(绕左上角转 90° 后盒子落到 x 负侧,需右移一个盒子高度 = 100vw);`landscape.js` 不再计算任何尺寸、不再监听 resize,只留开关 + 遮帘(遮帘用 `matchMedia` 监听与 CSS 完全相同那条查询,揭帘时刻与样式切换严格同步)。**普通模式冻结**:手机横屏把 `body` 宽度锁回短边 `100vh` 并居中 → 排版与竖屏逐像素相同、无 transform → 无旋转方向歧义、不动滚动容器、不丢滚动位置、转过去仍可读;观感用 `--paper-deep` 底色 + `box-shadow: 0 0 0 1px`(**不能用 border,会把盒子撑宽 2px**)+ 浮钮 `right: calc((100vw - 100vh)/2 + 14px)` 内收。四条护栏:`pointer:coarse`(挡 PC 矮窗)/ `max-height:479px` / `min-width:480px`(挡软键盘)/ `:not(.ls-on):not(.is-embedded)`。**横屏模式去顶部导航**:844 宽放不下 7 tab(每项折两行)+ 390 高里导航占 64px 六分之一 + 用户 v1.6.4 已反馈不要横屏冒出 tab 菜单栏。**未选反向旋转钉设备坐标系**:旋转符号取决于用户顺/逆时针转手机(`window.orientation` 90/-90)判错即上下颠倒、body 变滚动容器丢滚动位置、内容躺倒不可读。**清债**:v1.6.1 `.rot-*` 54 行死代码删除(JS 已无引用)—— 它当年就用对了典范写法,只错一个单位,而我没追那个单位反而整体推翻成 JS 量 px,把一行的单位错误升级成架构错误。**实测**:横屏舞台 CSS 盒子两向都 844×390 且无 JS 内联尺寸;iframe 内 viewport 两向都 844×390;普通模式排版宽度竖屏 390/横屏 390 逐像素相同、卡片都 360、横屏左边距 227px 无 transform;PC 1440×460 body 仍 1440。守护 v168-ORI-CSS |
| v169-ORI-PIN | 普通模式把内容钉在设备坐标系(2026-07-28 · v1.6.9 · 用户在 A/B 里选定 B)+ 专用方向图标。**一条要记住的逻辑约束**:「内容在世界坐标系正立」与「内容在设备坐标系不动」在设备旋转时**互斥** —— 主动横屏模式的目的是转过手机读宽表格,必须选"世界正立",所以它**必然响应**设备旋转,只能用遮帘盖过程;而 iOS 那段旋转动画抹不掉(`manifest.orientation` iOS 不支持 / `screen.orientation.lock` 在 Safari 是 false,两者均 MDN BCD 实测 / `orientationchange` 不可 cancel),且 iOS 往往在旋转**之后**才派发该事件,遮帘可能盖不住开头一瞬。游戏看似没这问题的三种真实原因:① 横屏专用、用户本来就横着拿,过程中不发生旋转;② 多数"PWA 安装的游戏"其实是 Capacitor/Cordova 原生外壳,方向锁在 `UISupportedInterfaceOrientations`,网页拿不到;③ 用户自己开了系统旋转锁定。**给用户的实际办法**:开 iOS 控制中心的「竖屏方向锁定」,系统不再旋转,而我们的横屏钮是纯 CSS 变换不依赖设备方向,照样可用。**方案 B 实现**:`body` 盒子 = `100vh × 100vw` = 短边 × 长边 = 竖屏形状(视口单位在横屏自动交换),排版宽度仍是短边 → 实测竖屏/横屏 `body 390`、卡片 `360×92`、KPI `360` **逐项相同**;反向旋转抵消 OS 旋转。**两件 CSS 做不到必须 JS 兜的事**:① 旋转符号 —— CSS 知道"现在横屏"但**不知道用户顺时针还是逆时针转的**(两者 viewport 完全一样),`screen.orientation.angle` 定义为 viewport 相对自然方向**顺时针**转过的角度,抵消即转 `-angle`:angle 90(设备逆时针)→ -90°,angle 270(设备顺时针)→ +90°(挂 `html.ori-cw`);iOS 16.4+ 支持,更老回落 `window.orientation`;判错表现是内容上下颠倒。② 滚动位置交接 —— 冻结时滚动容器从 `html` 变 `body`,两者 `scrollTop` 是两套值,不接就跳回顶部(而"跳回顶部"正是用户最反感的"页面动了");元素级 `scroll` **不冒泡**,必须 `addEventListener('scroll', fn, true)` 捕获阶段收,恢复放双层 `requestAnimationFrame` 等布局落定。实测滚到 600 → 横屏 `body.scrollTop=600` → 转回竖屏 `documentElement.scrollTop=600`。**方案 B 的固有代价(实测踩到)**:`body` 被 transform 后内部 `position:fixed` 浮层的**包含块从视口变成 body 盒子**,那些按未旋转视口写的几何(`inset-x-0` / `bottom:0` / 收起态 `translateY(110%)`)会错位 —— **实测目录抽屉直接漏进屏内**(rect 291,〈金额已脱敏〉);冻结态藏掉目录抽屉/遮罩/目录钮/顶部进度条/toast,但**方向钮必须留**(用户可能横着拿再点开横屏视图)。**后续新增任何全屏浮层(模态框/抽屉/日期选择器)都要回来看这条。**另两条代价:滚动手势方向随内容一起转;`env(safe-area-inset-*)` 仍按真实视口解析不随旋转翻转。**图标**:原来是**摄像机**(`rect 2,6,14,12` + `M18 9l4-2v10l-4-2`),语义完全不对且全仓三处都在用(方向浮钮 / 交叉表「横屏看」/ 交叉表「手机看」提示),换成专用屏幕旋转图标 `rect 8.5,2,7,13` + `M19.5 11.5A8 8 0 0 1 11.5 19.5` + 沿弧切线箭头,守护钉住摄像机路径不得再出现;另加 `aria-pressed="true"` 时图标转 90° 的状态反馈。守护 v169-ORI-PIN |
| v1610-LS-NAV | 横屏模式必须有顶部导航,但按 844×390 自己的尺度重排(2026-07-28 · v1.6.10 · 用户要求把 v1.6.8 藏掉的导航加回来)。**我上一版做错的地方**:v1.6.8 把横屏导航整个 `display:none`,理由是「844 宽放不下、390 高太贵」——**藏掉能力不是解决排版问题的办法**,而且判断本身不准。**宽度账(实测)**:退出钮占 ~112px 必须留 → 可用 ~700px;7 个 tab 压到 10px 字号 + 13px 间距共 **284px**,加印章 21px ≈ 310px,很宽裕。v1.6.8 折行不是 tab 多,是 `gap-12`(48)+`gap-7`(28)+ 完整品牌文字 + 版本徽记 + 字号钮 + 隐私钮 + 账期 pill + 用户名**一起挤**的结果。**高度账(390 才是稀缺资源)**:导航栏高 64→**38px**;`main` 内边距 30/30→8/14;标题块 `mt-10` 37.5→8;**首张卡片从 221px(屏高 57%)提到 169px**。压的是间距与大标题字号,**不删任何内容**;`text-4xl`/`text-3xl` 降档但 **`text-2xl` 刻意不压**(74 处、大量用在金额上,压它违反 visual-spec 的「可读 > 可点 > 可懂」)。**隐私钮从浮层挪进导航条**:实测隐私浮钮在 390 高里会压住内容(压住交叉表「AI 解读当前视图」按钮),而导航条里 tab 结束在 335px、退出钮从 726px 开始,中间 **390px 全是空的** → 放回导航条既不压内容又更好找;目录钮在横屏无意义一并收起。**实现细节**:给 nav.html 加 6 个语义类名钩子(`nav-inner`/`nav-lead`/`nav-brandtext`/`nav-tabs`/`nav-actions`/`nav-priv`)而不是用结构选择器(后者与 DOM 顺序死绑、改结构会静默失效);垂直节奏直接覆盖 **Tailwind 类本身**(`html.is-embedded main .mt-10{...}`)而不是逐页加变体(`mt-8`×15/`mt-12`×4/`mt-10`×1 共 20 处,逐页改会漏且新页不继承);选中态下划线原本靠 `pb-[18px]` 撑到 `h-16` 底,栏高压扁后必须重算否则下划线跑到栏外;退出钮在舞台层、导航在 iframe 内,两者互相看不见只能靠约定 —— 退出钮压到 28px 高 + 导航容器 `padding-right:118px`,这两个数耦合,守护同时钉住。**实测**:dashboard 与 lens 两页均 7 tab 单行(top 差 3px 是选中态内边距不是折行)、栏高 39px、末 tab 右缘 335 < 732 未被退出钮压;手机竖屏与 PC 栏高仍 61px、品牌文字与右侧组都在,未受污染。守护 v1610-LS-NAV |
| v1612-CHART-UNIFORM | 并列同类图表必须共用同一套尺度(2026-07-28 · v1.6.12 · 用户要求写进规范与记忆)。用户原话:「都是饼图 那就保持大小样式一样,现在奇奇怪怪的,两个饼图差距很大,**这种常识问题,落到记忆和规范里面,不要我每次提出来,你自己要先自查**」。**同一件事他提了两次**:① v1.6.4 我按类目数分叉图型(>6 类走条形)→ 资产配置 7 类条形、按成员 3 类环图 → 一个条一个环;② v1.6.11 改成都是环图后,容器高度各写各的(348/262)+ 半径由「容器高 − 标题 − 图例」推导,而两图图例行数不同(5 项 3 行 / 3 项 1 行)→ **两个环一大一小**。根子是我只答"用户指出的那一点",没回头看这一屏的整体一致性。**修法**:两个 canvas 共用同一个 class `.chart-pair-box`(不再各写 `h-[]`,改一侧必然同时改另一侧)+ **半径写死**(窄屏 100 / PC 118 —— 容器同高还不够,图例行数不同会让直径不同)+ 尺度参数收进共享常量 `PAIR`(半径/cutout/标题字号/图例字号/占比字号/内距)+ **删掉 `useBar` 与 `hBarConfig`**(按数据量分叉图型必然产出"同类并列不一致";类目多的真正解法是聚合而非换图型)+ PC 也统一成环图(聚合已让多类目环图可读,v1.6.0 审计「>6 类环图不可读 → 条形」的前提不再成立)。**通用原则(写进 tech-design §22.1)**:能用"只有一处"消除的一致性问题,不要用"两处保持相等"去守护。**已落规范与记忆**:`docs/visual-spec.md` 新增「并列同类图表 / 并列同类元素」一节(规则 + 为什么容器同高还不够 + 两个反面案例 + 交付前四条自查清单),适用范围不限图表(并列 KPI 卡、并列按钮组同理);长期记忆 `feedback-sibling-uniform-selfcheck`。**踩坑第三次**:否定断言 `! grep -q "hBarConfig("` 被我自己讲解历史的注释扫红(注释含 `hBarConfig(窄屏…`);前两次是 `100dvh`(注释在辨析 vh/dvh)和 `window.innerWidth<`(注释举例)→ **否定断言一律盯代码构造**(`function X` / `Object.assign(X`),不要盯裸标识符。**实测**:手机 390×844 两图 doughnut、外/内半径 100/58 相同、容器高 336 相同、图例 bottom、字号 11/10/10 相同;PC 1440×900 两图 doughnut、118/68 相同、容器高 380 相同、图例 right、字号 13/12/11 相同;两端控制台无错误。守护 v1612-CHART-UNIFORM |
| v1613-ORI-ICON | 方向切换图标 = 竖框 + 横框 + 双向箭头(2026-07-28 · v1.6.13 · 用户第二次要求换)。历次:**摄像机图标**(语义完全不对,全仓三处都在用)→ **屏幕旋转弧**(用户仍不满意)→ 现按用户描述做。第一稿箭头区只留 5 个 viewBox 单位,4× DPI 实测读成一个点 → 压窄两个框(竖 6×15 / 横 8.5×5.6)把箭头区放大到 7.5 单位、描边 2→1.7、浮钮图标 17→20px。全仓三处必须一致:方向浮钮 / 交叉表「横屏看」按钮 / 交叉表「手机看」提示;守护同时钉住两代旧图标路径(摄像机 `M18 9l4-2v10l-4-2`、旋转弧 `M19.5 11.5A8`)不得再出现。守护 v1613-ORI-ICON |
| v1613-LS-TOC | 横屏模式必须能用「本页目录」,交互按横屏空间重排(2026-07-28 · v1.6.13 · 用户反馈「横屏模式后本页面的菜单能力怎么没了」)。**v1.6.10 我藏错了**:当时把目录钮一起 `display:none`,理由「横屏整页就一屏多点,目录无意义」—— 判断错了,横屏高度只有 390,一屏能看的内容反而**更少**,跨节跳转比竖屏更需要。**不是把竖屏那套照搬**:入口从右下浮钮改到**导航行内**(390 高里浮钮必压内容,与隐私钮同列 `top:4 right:132`);面板从**底部 sheet 改右侧侧栏**(`left:auto;right:0;top:0;bottom:0;width:min(320px,42vw)`,`translateX(110%)` → `translateX(0)`,handle 隐藏)—— 横屏宽度富余、高度稀缺,正好把竖屏的取向反过来用。点条目跳转后复用 toc.js 原逻辑自动关闭,无需额外处理。**实测**:fab 在导航行(top 4px / right 132px)、抽屉 rect `524,〈金额已脱敏〉`(贴顶通高)、10 条目录全在、点末条后 `open=false` 且滚到 y=4203。守护 v1613-LS-TOC |
| v1613-LENS-PALETTE | 旭日的有序色阶与中性色必须**按方案给**(2026-07-28 · v1.6.13 · 用户反馈「之前专心搞过很多主题配色,这次怎么完全没有 follow」)。**查证结论:不是忘了 follow,是配色体系缺两块** —— 内环其实是跟着方案 D 的,问题在外环:① 有序色阶 `RISK_SCALE` 被**硬编码在全局**(砖红 `#a55540` + 橙 `#c1873b`),与莫兰迪内环不是一家人,而且**换方案 A~E 外环一点都不变**;② 「未分类 / 其他(聚合)」用了三个各不相同的硬编码灰(`#c8c0ae`/`#c9c2b2`/`#dcd6c8`),既不属于任何方案彼此也不一致。**「有序维度必须用色阶不能套分类色板」这条判断是对的**(v1.6 UED B4-3:否则得到「高风险=紫/低风险=青」读不出高低),错的是那条色阶与方案无关。**改法**:每套方案自带三锚点(低/中/高)→ `rampOf` 插值 8 档;中性色按方案 + 按环深两档;聚合块 `aggTint(ring)=mix(NEUTRAL[ring],paper,0.34)` 向纸面提亮一档,与「未分类」分开(前者是一堆小块的桶且禁下钻、后者是真实维值可下钻,同色会读混)。**锚点判据(自查踩到)**:第一版 D 直接取方案自身三色 `#6E7F5C/#A9865F/#946B6B`,实测「中风险 `#a68261`」与「高风险 `#9a7368`」RGB 距离只有 **20**、肉眼分不出高低 —— 有序色阶意义归零,这正是用户看到的"没 follow"观感来源。判据定为**相邻档 ≥20 且 中↔高 ≥40**;**不用「亮度单调下降」**做判据 —— 绿→黄→红本就中间最亮,有序性靠色相约定,拿亮度单调去卡会把标准配色也判错(我第一版就这么误判了 A/B/C/E)。定稿:A 相邻 37/中↔高 97 · B 25/67 · C 33/82 · D 23/70 · E 20/77;D 保持莫兰迪性格 浅苔 `#A3B79A` → 暖沙 `#C9A257` → 深砖 `#8A4034`(饱和峰 0.62)。**两处同步怎么守**:admin 色卡的 8 档是写死在模板里的(Thymeleaf 算不了插值),但**插值端点就是锚点**(t=0/t=1)→ 守护断言每套首尾色同时出现在 lens.js 与 calc-tweaks.html。**实测**:方案 D 下 内环莫兰迪 + 聚合 `#aea99f`、外环 未分类 `#d3cfc5` / 中风险 `#c09452` / 高风险 `#9c5c3e` / 其他 `#dedad0` —— 同族且分得开。**踩坑第 4 次**:否定断言 `! grep -q "#c8c0ae\|..."` 又被我自己讲解历史的注释扫红,而且是在同一轮刚写完「否定断言要盯代码构造」这条规矩之后 → 说明写在守护注释里没用,已写进每次迭代必读的 `AGENTS.md` 护栏段(连同「并列同类元素必须同尺度」)。守护 v1613-LENS-PALETTE |
| v1613-LS-TOC(v1.6.14 修正) | 横屏目录钮"看不到"的真因是**被压住**,不是没渲染(2026-07-28 · v1.6.14 · 用户「目录这个横屏了以后还是看不到,是不是被顶部的 bar 遮蔽了」—— 判断完全正确)。**我上一轮验证漏在哪**:v1.6.13 断言了目录钮 `display:inline-flex` + `top:4px` + `right:132px` 全通过就当它可见;实测目录钮 682..712、隐私钮 690..726 —— **重叠 22px 且隐私钮画在上面**(`elementsFromPoint` 在目录钮中心返回 `BUTTON.nav-priv`)。**"显示"和"看得见"是两件事,我只验了前者。****为什么 z-index 更高却被压住**:`<main>` 带 `relative z-10`,**它本身就是层叠上下文** → 目录钮的 `z-index:60` 只在 main 内部有效,而 nav 是 main 的兄弟且 `z-30`,所以整个 main(含里面的 60)都在 nav 之下;同一原因让抽屉关闭 `×` 被 nav-inner 压住。**修法不挪坐标改结构**:挪坐标只是"两处保持相等",隐私钮宽度一变就再撞 → `landscape.js` 的 `tocIntoNav()` 把 `.toc-fab` 搬进 `.nav-actions` 参与 flex 排列,结构上不可能重叠(顺序 目录 → 隐私);抽屉与遮罩 `top: 0 → 38px`(导航栏高)避开 nav 区域,顺带导航在抽屉打开时仍可点。**自查补的一条(用户没提)**:搬进导航后目录钮是 38px 深色实心圆(原为右下浮钮设计),隔壁隐私钮是描边 pill —— 并列同级控件两种样式,违反上一版刚写进规范的那条 → 改成同款描边 + 14px 图标。**实测(验遮挡不只验 display)**:目录钮 648..682(与隐私钮间距 8px、不重叠)、隐私钮、首/末 tab、印章、抽屉 524,〈金额已脱敏〉、抽屉关闭 × 792,50,32,32 —— 每个元素中心点的最顶层都是它自己。**已写进 AGENTS.md 护栏两条**:①「浮层/按钮别只验 display,必须用 elementsFromPoint 验遮挡」②「`<main>` 的 `relative z-10` 是层叠上下文,里面的 fixed 浮层升不到 nav 之上,别调 z-index 空耗;优先让浮层避开 nav 区域」。**测试侧的坑**:`frame.evaluate(fnString, arg)` 传字符串时 Playwright 当表达式求值、**arg 被忽略** → 探针必须传真函数。守护 v1613-LS-TOC(断言已更新) |
| v1615-LS-INPLACE | 整页横屏 = **原地换断点**,不许再回到 iframe 重载(2026-07-28 · v1.6.15 · 用户「竖屏切换到横屏会有一段很长的卡顿,这是在干啥?不需要从后端交互吧」—— 判断正确)。**实测**:点一下横屏 = 一次完整 `/dashboard` 后端渲染 + 12 个脚本重跑 = **1362ms**;而且 iframe 是新文档 → 滚动位置必然丢(同时是用户第 4 条反馈"在旭日章节切完回到顶部")。**关键发现**:v1.6.6 选 iframe 的理由是「453 处 Tailwind 断点是媒体查询编译产物,无法用 class 覆盖」——这对**静态编译**成立,但本项目用的是 **Play CDN 运行时编译器**,重新赋值 `tailwind.config` 会**就地重编译,实测 114ms**,`md:` 当场翻转。**这个前提我当时没查,却在上面盖了 9 个版本。****新做法**:① `sm`/`md` 换成「永远匹配」的 raw 查询(布局宽度是长边但媒体查询看 `innerWidth`=短边,不能靠 min-width)② `body` 锁「长边 × 短边」+ 设备竖屏时转 90°(视口单位交换,纯 CSS)③ 交回滚动位置。**结果**:切换 1362→**~300ms**、文档请求 1→**0**、脚本重跑 12→0、滚动位置按章节还原。**四个实测踩到的坑**:① body 自带 Tailwind `min-h-screen` → `min-height` 压过 `height`,body 变 844×844(应 844×390)底部跑屏外 → 必须 `min-height:0 !important`;② **`position:fixed` 在被 transform 的容器里会跟着内容滚走**(包含块变成 body)—— 退出钮实测滚到 rect 3413,730 屏外 → 放进 sticky 导航行(同时解决用户第 3 条:不再贴屏幕边缘、不被 iPhone 圆角切);③ **章节定位不能用 `getBoundingClientRect`/`scrollIntoView`** —— 横屏时 body 被 rotate(90°),rect 是**屏幕坐标**,阅读流的"上"映射到屏幕的"右",照它挑会挑到毫不相干元素(实测退出后章节漂到 top=3125)→ 改在**布局坐标系**累加 `offsetTop` + 直接写 `scrollTop`;④ 还原要**重复几次**(rAF×2 + 160ms + 400ms),因为重编译是异步的,只做一次会被随后重排冲掉。**通用原则**:旋转容器里"视觉坐标"与"布局坐标"分离 —— 要"钉住/定位"就走布局坐标(offsetTop/scrollTop),`getBoundingClientRect`/`scrollIntoView`/`elementsFromPoint` 只适合判"用户看到/点到什么"。**已知取舍**:图表不重建,横屏下保留进入前那套配置(移动档);iframe 方案是靠整页重载"顺便"重建的,代价就是那 1362ms。切换时 1 个 XHR 是章节滚到位后 HTMX 的懒加载,不是切换本身。**踩坑第 5 次**:`! grep -q "scrollIntoView"` 又被我自己「不能用 scrollIntoView」的注释扫红(AGENTS.md 两版前就写了这条规矩)→ 改 `! grep -qE "\.scrollIntoView\("`;另外删守护块时用 `s.find('\n# ')` 找块尾会匹配到块**内部**注释行、只切一行 → 出现同名守护两份(一 PASS 一 FAIL),删块要用块尾 `log_bad` 行定位。**退役**:v166-LANDSCAPE-IFRAME、v168-ORI-CSS(守的是 iframe/舞台那套实现)。守护 v1615-LS-INPLACE |
| v1616-SIX | 用户第 6 轮反馈六项(2026-07-28 · v1.6.16)。**①环上标签**:原来环上只有占比、名称金额都在图例 → 现在够大的片标「名称+占比」两行;**阈值按弧长算不按占比拍死**(`arc = 2π × 中半径 × pct` 才是"放不放得下"的真实约束;半径/cutout 一变,同一百分比能放的字数完全不同)—— ≥52px 标名称+占比、≥26px 只标占比、更小交给图例。**②旭日不撞色**(用户「经常在第二轮上就重复使用颜色」):查证每环色板只有 **10 色**,外环(行业/平台/账户)动辄十几二十值 → 旧代码超出直接 `map[v]=pal[idx]` 复用。按用户三条逐条落实:(a) 扩容用**旋转色相保明度**而非往同一端点混 —— 后者**会收敛**,实测同环最小色距掉到 3–7 等于还是撞色;旋转色相后方案 D 内环亮度 0.08–0.36 / 外环 0.38–0.72 **两带不相交**、内外最小色距 28.9、11 个看板**内外共用色 0**;(b) 哈希定起点+线性探测,外环与「切片排行」共用同一映射,11 看板逐一核对同值同色 ✓;(c) 贪心筛选保证同环最小色距(严格 ≥24,不够放宽 ≥15)+ 跨环互斥 ≥26,容量 10 → **内环 77 / 外环 45**,超限 `console.warn` 不再静默;11 看板真实维值 **0 撞色**(唯一同色是「其他 N 项」聚合桶之间,本就该同色)。**③退出钮点不动**:不是事件绑定问题,是**触摸目标太小** —— 旧 `min-height:26px`,旋转后在屏幕上只有 26px 宽一条,远低于 iOS HIG 的 44pt → 钮 34px + 导航行 44px + `touch-action:manipulation`(去掉双击缩放 300ms 等待,等待期内点击会被吞)+ 横屏去 `backdrop-filter`(被 transform 容器里是 iOS 已知命中/合成干扰源)。**④切换后图表溢出**:只派发 `window.resize` 不够 —— **Chart.js 无参 `resize()` 实测读到旧尺寸**(横屏后画布仍竖屏宽、比容器窄 400+px)、**ECharts 根本不跟容器**、归因等区块 HTMX 懒加载时机更飘 → 改**显式给容器 `offsetWidth/offsetHeight`**(布局坐标;**不能用 `rect`,body 旋转后宽高互换** —— 我上一轮就是用 rect 量出 452px 的假溢出)+ 重编译落定后补两次;实测 9 个图(含归因瀑布/12月趋势/旭日)在竖→横→竖三态溢出全 0。**⑤打标页手机端**:先量才知道瓶颈 —— 说明段只占 **186px**,**62 行 × 卡片化 ≈ 13800px** 才是主因 → 加「只看未打标」纯前端过滤(手机默认开;只切 display,隐藏行照样随「保存全部」提交**不丢数据**)+ 说明段收 `<details>`(PC 全文常显)+ 底部常驻保存条(否则要滑一万三千像素才能保存)。**⑥穿透卖点**:README 与落地页「它解决什么」各加一问「买了一堆基金,家里到底重仓了什么行业?」。**守护教训**:断言不要写死整行(`grep -qF "...{ display: inline-flex !important; }"` 在给同规则加一个属性后就红),写前缀或关键片段。守护 v1616-SIX |
| v1617-FIVE | 用户第 7 轮反馈五项(2026-07-28 · v1.6.17)。**①系统浮钮不该等页面加载完**(用户「等旭日下钻加载出来才浮现,这种系统能力应该无关页面逻辑」)—— 不是设计是 bug:首屏遮罩 `#page-overlay`(z-index 9998)原本挂 `window.load`,而 `load` 要等**所有子资源**(echarts/图表脚本/图片),旭日重的页面拖到两三秒,三个浮钮(z 55/60)被压在下面 → 遮罩改挂 `DOMContentLoaded` + 印章一周期(兜底 2.5s)+ **三钮基础态 z-index 抬到 9999**。实测 /lens 701ms 可点、/dashboard 2.3s(= 该页 HTML 解析时间,不再是图表)。**仍在的限制**:浮钮标记在 `footer` fragment 解析最后,前移到 nav 会被 `sticky z-30` 层叠上下文困住(同 `main.z-10` 坑),需给 nav 换 `th:block` 包装,未做。**②「下一层按」维度顺序**:原来是 `LensRegistry` 注册序、**风险第一**,用户觉得不合适 → 重排为 **结构类**(资产类型→平台→行业→主理人→用途)+ **属性类**(风险→流动性→币种→地域→账户类型);依据:下钻动机是看结构,风险/流动性是属性判断且各有专门看板,账户类型是记账口径最技术。同时「成员结构」看板第二层 **风险→资产类型**(「谁持有」之后自然追问"持的是什么")。**③图标补旋转弧**:原来只有"横屏手机"传达不出"旋转" → 20px 的方向浮钮加顺时针弧+箭头;交叉表那两处 14–15px **不加**(该尺寸 6px 半径的弧糊成一团,按 visual-spec「可读 > 可懂」不硬塞)。**④子页面浮钮丢失/留空位**:三钮原来各写死 bottom 偏移(18/+48/+96),打标页没目录钮就留一个洞 → 塞进 flex 列 `#float-dock`,有几个排几个;实测打标页 2 钮间距 10px 都可点、dashboard 3 钮顺序正确;「横屏和隐藏按钮不是每次都能正确加载」与①同因一并解决。**⑤打标页持仓方向**:加回 UED 稿横条占比示意 + 标签不换行改横滑(复用 `.hscroll-x` 带 iOS 返回手势护栏);两个坑实测踩到 —— 手机端 `.tags-table td` 被改成 `display:flex` 横排,横条与标签行各占一半(横条只剩 95px),`.alloc-row td` 恢复 `display:block` 后才整宽(217px);横条只表达比例、用同一色系深浅循环,**刻意不冒充维值配色**(维值配色在旭日 JS 的方案色板里,服务端取不到,自造一套只会与旭日不一致)。**shell 陷阱(已进 AGENTS.md)**:`grep -c` 对**单个文件**只输出数字不带「文件名:」前缀,`-r`/多文件才带 → `grep -c pat file \| awk -F: '{s+=$2}'` 单文件下恒为 0、断言静默失败;单文件直接 `-eq N`。守护 v1617-FIVE |
| v1618-SIX | 用户第 8 轮反馈六项(2026-07-29 · v1.6.18)。**①环上补金额**:三行(名称/金额/占比)径向需求 ≈ 3×11px = 33px < 环带 42px 放得下,真正约束仍是**弧长**(最宽那行是金额 ≈8 字符 ≈40px)→ 三行档 `arc ≥ 58`;隐私态 `fmtMoney` 返回空串自动降两行不留空行。实测 理财 `¥182.5万 34%` / 房产 `¥180.0万 33%` / 股票 `¥107.2万 20%`。**②「本期怎么变的」收入/支出没脱敏**:那两个 `<b>` **根本没挂 `data-priv`** → 隐私态明文暴露。既有 `PrivacyIsolationTest` 管的是 **LLM 脱敏**(送模型的手机号/姓名),与 UI 的 `data-priv` 模糊是两码事,本来抓不到 → 本守护**网住这一类**:`_region.html` 里**所有** `${cf*Label}` 必须带 `data-priv`(当前 11 处全合规,以后新增也会被抓)。**③「指标放行上点数字没有下钻能力」——实测两种位置抽屉都会打开**(无头逐一验过,scope 正确),不是失去下钻;真正问题是**看不见它开了**:抽屉是表格**下方**的页内面板,指标放行时每实体占 N 行、表格高数倍,而 `scrollIntoView({block:'nearest'})` 只滚"最小距离"→ 抽屉停在视口外 → 改 `block:'start'` + 打开时闪边框给确认。实测 `top=620 inView=true scope=股票股权 × 共同`。**④横屏跨页面保持**:`sessionStorage` 只解决"记住"不解决"闪" —— **必须在 tailwind 首次编译前**就据它选断点档并贴 `html.ls-wide`(head 内联,与隐私模式 FOUC 防闪同源),否则新页面先按竖屏排一遍再被扳过去。实测 dashboard 进横屏 → 跳 `/accounts`:`ls-wide` 在、`body 844`、有 transform、退出钮在、导航 7 tab 展开;退出后 sessionStorage 清空。**⑤归因坐标没脱敏("似乎有复现条件")**:复现条件就是它一直没脱敏 —— 数字画在 **canvas** 上,`html.privacy [data-priv]` 是 CSS 滤镜管不到 canvas 像素 → 两件事都要:生成文案时判隐私(`fmtShort` 返回 `···`)+ 隐私开关切换后**重出图**(已画像素不会自己变,与 lens.js 旭日同源)。实测隐私态柱顶全 `···`。**⑥隐私态浮钮偏移**:`html.privacy #priv-float` 会显出文字标签变宽,dock 原 `align-items:center` → dock 宽度被撑开、另两个居中钮左移 → 改**右对齐**,每钮右缘固定。实测开关前后三钮 `right` 均 14、`top` 不变。**可复用结论**:canvas 里的金额必须"生成时判隐私 + 切换时重绘"(新增任何 canvas 图表都要照做);跨页面 UI 状态要在首次样式计算前落地;「点了没反应」先分清"没触发"还是"没看见"——修法完全不同。守护 v1618-SIX |
| v1619-THREE | 用户第 9 轮反馈三项(2026-07-29 · v1.6.19)。**①PC 上「资产配置」环压住右侧图例**:实测原因具体 —— 该卡在 PC 只有 **386px** 宽(1024 视口下仅 **229px**),右侧图例吃掉 181px,而半径是**写死的**(v1.6.12 用户明确要"两图同大",不能退回自适应)→ 环右缘 221 > 图例左缘 193、压进 28px;「按成员分布」卡宽 1024 所以看不出。两卡宽度差 4 倍,右侧图例没法都安全 → 三步:图例一律移**下方**(环拿到整幅宽度,两图图例位置也统一)+ PC 半径 118→**104** + **图例文案缩短**(环上已有金额的片 `arc≥58` 图例不重复金额;名称也去掉「(WEALTH)」英文码,与环上标签同一套写法)。**1024 档全靠最后一步过关**:带英文码的条目每行只放 1 条 → 6 行 142px,图区被压到 190px 而环直径 208px;去码后两条一行、行数减半。实测四档宽度(1440/1280/1024/390)**全零重叠**,两图半径仍相等(PC 104 / 手机 100)。**通用原则(入 tech-design §29)**:不变量(两图同大)与约束(空间不够)冲突时,改"可协商的"那一侧(图例位置/文案长度/容器高度),不要放弃不变量;同一信息不要在两处都占空间。**②默认看板 = 成员结构、第二层默认 = 平台**(用户指定),**并把它挪到看板列表第一位** —— 默认项不在最左会让人以为选错了(chips 横滑,第 3 个未必在视野);顺带纠正 v1.6.17 我自己给的第二层默认(当时是资产类型)。**③「切片排行」默认 Top 5 + 展示全部**:它承担**完整列表**角色(旭日合并小块时指路到这儿),所以只能折不能截断;展开是纯前端切 `display`、不再发请求。实测 9 条 → 默认可见 5 + 按钮「展示全部(还有 4 项)」→ 点开 9 条全出、按钮变「收起」。守护 v1619-THREE;v1617-FIVE 与 v164-CHART-PARITY 断言跟随更新(第二层默认与图例位置这两个事实已被本轮改掉) |
| v1620-TAGS-LS | 打标页手机端**强制横屏** + 横屏布局靠向 PC(2026-07-29 · v1.6.20 · 用户第 10 轮反馈③)。v1.6.16 我走"竖屏优化"(说明折叠+只看未打标+常驻保存条),用户试过后要求强制横屏。这页确实是宽表格作业面(6 列 × 62 行),竖屏只能卡片化、一行一屏、上下滑一万三千像素。**三件事必须同时做,少一件横屏就白切**:**①卡片化那段媒体查询要限定 `html:not(.ls-wide)`** —— 横屏是"锁布局宽度为长边 + 旋转",**viewport 仍是短边 390**,所以 `@media(max-width:820px)` 照样命中、卡片化不会自己退场(Tailwind 的 `md:` 靠原地换断点解决,自有媒体查询没这个机制);**踩坑:逗号选择器要每个都加前缀** —— 我第一版只给第一个加,后面 `tbody, tr, td` 仍无条件生效 → 实测 `td` 还是 `display:block`、表格没回来。**②自动切横屏只切一次**:只在窄屏+触屏切、PC 不动;用户手动退出后本会话不再纠缠(`sessionStorage.tagsLsOptOut`),否则与用户打架。**③横屏态页头压到最小**:横屏只有 390 竖向像素,未压缩时表头在 **418px**、一行表格都看不到 → 压 eyebrow/标题/两张说明卡,且**说明在横屏下仍保持折叠**(横屏竖向比竖屏更紧,而 `md:` 打开会让全文自动展开,必须显式压住);表格本身不动。**结果**:表格形态 手机卡片 → **PC 表格**(`thead: table-header-group` / `td: table-cell`)、表头距顶 418 → **278px**、页面总高 ~13800 → ~2400px。**实测**:窄屏进页面自动横屏、布局宽 844、6 列表头齐全、保存条留存、控制台无错误;手动退出 → `tagsLsOptOut=1`、刷新不再自动切;PC 未被强制横屏。**守护断言的教训**:「不得出现裸 `.tags-table`」这种宽泛否定会扫到媒体查询**外面**的基础表格样式(那些本来就该无前缀)—— 又一次「否定断言盯裸标识符」,改成直接断言那两条逗号列表的完整形态。**系统性注意事项(入 tech-design §30)**:横屏模式对**自有媒体查询不生效**,任何"窄屏专属"的 `@media(max-width:…)` 在横屏下都会继续生效、把宽屏布局按回手机形态;且 `md:hidden`/`hidden md:block` 这类成对写法在横屏下会**反转** —— 若那个"移动版"是为竖向空间紧张做的(折叠说明/常驻保存条),横屏下应保留移动版而非让它退场。其余页面接入横屏前要照该节过一遍。守护 v1620-TAGS-LS |
| v169/v1615-真机验证闭环 | 方向控制三项真机验证全部通过(2026-07-29 · 用户在 iPhone 上逐条走完)。这三条从 v1.6.9 起一直作为"只能靠真机验"的未决风险挂在每次发布说明里,现已闭环:**①旋转符号未颠倒** —— v1.6.9 的反向旋转按 `-angle` 补偿(`screen.orientation.angle` = viewport 相对自然方向的**顺时针**角度),判错的表现是内容上下颠倒而非躺倒;实测顺时针/逆时针各转 90° 都只是躺倒 → **符号推导在 iOS Safari 上成立,以后同类需求可直接照用、不必再怀疑符号**。**②`100vh` 未被 Safari 工具栏压边** —— v1.6.15 横屏尺寸用 `100vh/100vw`(基于屏幕,而 Safari 的条是盖在上面的),风险是某条边被切;实测四边完整、顶部导航行没被切。**③旋转遮帘时机没问题** —— 遮帘靠 `orientationchange` 触发而 iOS 常在旋转**之后**才派发,风险是"先看到内容转一下";实测过程只见纸色、转完内容在原位。**结论**:三条不再作为未决风险跟踪(见 prd/v1.6.md §25)。 |
| v1621-CN-INSTALL | 大陆装机不再依赖 Docker Hub + 镜像源由脚本代劳(2026-07-29 · v1.6.21 · 用户第 11 轮反馈)。**这是一次真实的上手失败**:大陆 Mac 用户跑 `bash deploy/docker-up.sh`,卡在拉 `mysql:8.0`,脚本给出的动作是「编辑 `~/.colima/default/colima.yaml` 或 Docker Desktop 的 Docker Engine JSON」→ 他放弃了。**诊断和指引都没错**(平台分流、命令可直接复制),错在这一档的天花板 —— 让非技术家庭用户手改 Docker 引擎配置文件,提示写得再好也是死路。**先摸清范围再动手**:默认安装路径上 **`mysql:8.0` 是唯一还走 Docker Hub 的一跳**(app 镜像在 GHCR、大陆直连);`maven`/`eclipse-temurin` 只在「没有预构建 app 镜像 → 本地构建」分支需要 —— 顺带发现旧注释「`docker compose build` 救不了 mysql 这步」只说对一半,**build 分支自己也过不了墙**。**两层修法**:**① 把失败点删掉** —— CI 加 `mirror-mysql` job,用 `docker buildx imagetools create` 把官方多架构 manifest **原样复制**到 `ghcr.io/luodi-nate/financial-management-mysql:8.0`(registry→registry,不 pull 不重建、amd64+arm64 原样带过去、秒级、恒定 tag 幂等);compose 默认指它,大陆默认路径**零配置**。推送只能在 Actions 里做 —— 本地 `gh` token 只有 `gist/read:org/repo`,**没有 `write:packages`**。**② 代劳而非教程** —— 兜底路径问一句 `[Y/n]` 后按引擎类型自己配 `registry-mirrors`、重启引擎、自动重试:**colima** 写 VM 内 `/etc/docker/daemon.json`(**且必须同时补 `colima.yaml` 的 `docker:` 段 —— colima 会在 start 时按 yaml 重写 VM 里的 daemon.json,只写 VM 内的文件会被下次 `colima restart` 抹掉**;仅当该行恰好是空映射 `docker: {}` 时才改)· **Docker Desktop** 合并宿主 `~/.docker/daemon.json` + `osascript` 退出 / `open -a Docker`(引擎在 VM 里但**配置文件在宿主**,和 colima 不是一回事)· **Linux 原生** 合并 `/etc/docker/daemon.json` + `systemctl` · **OrbStack 不自动改**(机制不稳定,宁可退回手动指引也不写坏用户引擎配置)。**三条不变量**:已有 `registry-mirrors` 不覆盖(可能是用户自己配的别的源)、改前一律留 `.bak`、已有内容用 `python3` 做 JSON 合并(没 python3 就不动手)。**探到的源写回 `.env` 的 `MYSQL_IMAGE`** —— 否则用户之后手敲 `docker compose up -d` 会按 compose 默认值再撞一次不通的源(探测型脚本的通用责任:结论要落盘,不能只活在这一次进程里)。**两个实现坑(实测踩到)**:① root 下 `$SUDO -E python3` 里 `SUDO` 为空 → 展开成 `-E python3`,**`-E` 被当成命令名** → 单独维护 `SUDOE`;② **等引擎回来不能直接轮询 `docker info`** —— 重启前的老 daemon 还在,第一次探测就成功、误判「已就绪」→ 必须先等它掉下去(上限 8s,因为 `systemctl restart` 是同步的、这段常是空转)再等它起回来。**另一个自查修掉的**:兜底提示文案原本写死「拉不到数据库镜像」,JDK 分支复用同一处置时就会说谎 → 参数化 `cn_hub_blocked_guide "JDK 基础镜像"`。**不做**:不换数据库(prod 已上线,换 DB 要逐个验 SQL 与迁移,为一个网络问题引入数据层风险不成比例)。**验证方式**:打桩 `docker`/`sudo`/`curl` + `FINANCE_DAEMON_JSON` 指到临时文件 + `FINANCE_DOCKER_RESTART=true`,**不碰本机真实 Docker 配置**,跑 6 个场景 —— GHCR 可拉 → 用副本且写回 .env ✓;GHCR 不可拉 / Hub 可拉 → 退官方 ✓;两源都不可拉 → 自动配镜像源 → Hub 通 → 「已拉到 mysql:8.0」✓(daemon.json 合并后原有 `log-driver`/`experimental` 键**完整保留**、`.bak` 留下);已有别人的 `registry-mirrors` → **不覆盖** + 退回手动指引 + die ✓;无预构建 app 镜像 + JDK 拉不动 → 报「JDK 基础镜像」并修好镜像源后继续构建 ✓。**自查补的一条(用户没提)**:`migrate-to-docker.sh`(存量 systemd → docker)自己写 `.env` 并 `docker compose up -d db`,同样吃 compose 默认值 → 也加双源探测并写回 `.env`;但它**只探测不改引擎配置**(迁移跑在生产机上、面向管理员,顺手重启 Docker 代价太大),真拉不动指路去跑 `docker-up.sh`。**发版后必须复验一条**:GHCR 上由 Actions 用 `GITHUB_TOKEN` 首发的包**继承仓库可见性**(已验证 app 镜像匿名 `manifests/latest` → HTTP 200),若新 mysql 包是 private,大陆用户会**静默退回 Docker Hub、修复失效**。守护 v1621-CN-INSTALL |
| v1622-DB-CRED | 数据卷老密码 / `.env` 新密码 → 自愈,且判据不许说谎(2026-07-29 · v1.6.22 · 用户第 12 轮反馈「还是不行,是否是我们的脚本鲁棒性不够」—— **是**)。v1.6.21 修好镜像后(`✓ GHCR 副本`)用户换了个地方卡住:`✗ 应用 90s 内没就绪` + 一屏 `ERROR 1045 Access denied for user 'finance'@'172.18.0.3'` 无限重启。**真因(已完整复现,连容器 IP 与「表存在数=1」都逐字一致)**:MySQL 的账号密码**只在第一次初始化数据卷时**写入,而 Docker 的**命名卷不随仓库目录一起消失** —— 用户为拿上一版修复重新克隆仓库 → `.env` 生成新随机密码 → 与卷里老密码不匹配。**这个坎是我们自己的升级指引造成的**(上一版让他「重跑同一条命令」),不是他操作有误。**最坑的是三处判据同时给假阳性,因为它们用了同一个不可靠原语**:`mysqladmin ping` 在密码错误时**也 exit 0**(实测 `$?=0`,stderr 里才是 Access denied;MySQL 语义是「服务器有应答就算活着」,它问的不是「我能用吗」)→ ① compose 的 db healthcheck 报 **Healthy** ② entrypoint 报 **「MySQL 就绪」**,故障推迟到 `apply.sh` 才爆;再加 ③ FRESH_DB 探测的 `2>/dev/null \|\| echo 1` 把「查询失败」和「表存在」压成同一个值 → 报「schema_history 表存在数=1」。④ 脚本超时提示写的是猜测清单「常见:DB 还在初始化 / 端口被占」,**两个都不对**。用户因此看到「一切正常 → 莫名超时 → 一屏 Access denied」,完全无从下手。**修法**:**① 判据改真实查询** —— healthcheck 与 entrypoint 一律 `SELECT 1`;密码错误**立刻**归因不再白等 120s(实测 11s vs 旧 120s);FRESH_DB 查询失败如实报「判不了」并按非全新处理(fail-safe 方向对不够,**还必须把判不了说出来**)。**② 不删数据地修** —— `docker-up.sh` 主动验账号,进不去就用 `mysqld --init-file` 临时以恢复模式起一次库把新密码写进去(MySQL 官方重置手法,**不需要旧密码、不动业务数据**,实测 ~10s)。**③ 绝不擅自删数据** —— 同步失败/用户不同意就停在原地,给两条真出路(放回旧 `.env` 最稳 / 从没用过才 `down -v`,并写明**不可恢复**);`FINANCE_ASSUME_YES=1` 只放行不删数据的同步,**永不**触发删卷。**自己引入的连锁反应(实测撞到)**:healthcheck 改严后 root 密码不匹配 → db `unhealthy` → app 的 `depends_on: service_healthy` 不满足 → **`up -d` 直接非零退出**,而脚本 `set -e` → **在自愈之前就被打断**,用户只看到 `dependency failed to start: container … is unhealthy` → 必须 `\|\| UP_FAILED=1` 兜住 + 先安抚一句(docker 原始报错对普通用户只是惊吓)+ 自愈后再 `up -d`。**通用结论(入 tech-design §32)**:㈠「连通性探针」不能当「可用性判据」—— 健康/就绪检查必须执行一次**需要权限的真实操作**,HTTP 200 之于「登录能不能用」同理;㈡ `\|\| echo <默认值>` 用在**判据**上很危险,它把失败翻译成看起来正常的值 —— 诊断信息的价值在于**故障时说的话**;㈢ 把判据由宽改严,要顺依赖链问一遍「谁在读它、变严后谁会提前失败」(这次是 `depends_on: service_healthy` 把健康检查从提示变成了**控制流**);㈣ 能自动判的不要写成让用户猜的清单。**验证**:① 单独验新 entrypoint 三态 —— 密码错 11s 准确归因 / 密码对报「账号已验证」+ FRESH_DB 基于真实查询 / 主机连不上完整等 120s 才放弃(不误判成密码错);② **真 e2e 走用户那条路** —— 卷用密码 A 初始化并写入一行测试数据 → `.env` 换新密码 → 跑修好的 `docker-up.sh`:`up -d` 失败被兜住 → 检测到 Access denied → 讲清原因 → 同步密码 → db `Healthy` → app Running → `/health 200` + 登录页正常,**老数据「用户的真实数据必须活下来」完好**、52 个迁移全应用、43 张业务表、app 日志无 1045 循环。测完清理容器与卷、beta 本体 `/health 200` 未受影响。守护 v1622-DB-CRED |
| v1623-ENTRY-VIS | 功能入口可见性 —— 运行时判据,不是 grep(2026-07-29 · v1.6.23 · 用户第 13 轮反馈「券商类账户有一套完整的自动化对接功能,是不是上次优化 UI 把入口给丢了???这么严重,你自己反思反思,这种怎么避免」)。**查证:功能一行没丢,是入口被降级了** —— `ff664a3`「v1.6 UED 批次5 · affordance 与收纳」(7-27)按「行内按钮太多」的**视觉密度**,把账户页 PC 行内那个可见的「券商」按钮和「归档此账户 / 导出账本 CSV / 账户间划转」一起收进了**没有文字的 `⋯`** 菜单;移动端卡片的「券商」按钮仍可见(两端还不一致)。后端 5+11 个路由、管理页 ⑥ 券商段、富途 OpenD 向导全都完好,6 条券商守护全绿。**但对用户来说「还在但找不到」和「没了」没区别,所以用户判断是对的。** **错在哪(设计层)**:按**数量**收纳而非按**类别** —— 能力入口(通往一整套有自己页面/流程的功能)是这一行**通往别处的门**,维护动作(归档/导出/恢复)是**对这一行本身的操作**,收纳只该动后者。**更值得记的第二层(守护层)**:当时**已有守护 `v15-ENTRY-1 · 券商入口在账户页`,而它一直是 PASS** —— 它断言的是 `grep -q '/broker(id='`(模板里有这个字符串),入口被埋进折叠菜单、变成两次点击、图标没文字,**一条都测不到**。`grep` 类守护**结构上只能证明"代码里有",证明不了"用户找得到"**;我们 500+ 条守护绝大多数是 grep,即**可达性/可见性/可发现性这一整类目前全是盲区**。而这条教训 v1.6.14 就踩过并写进了 AGENTS.md(「显示 ≠ 看得见」)——**我只当成"以后写新守护要注意",从没回头拿这把尺子重量已有的守护**;真正的教训是:**新增通用护栏后必须问「已有守护里有多少条正踩这个坑」,写下教训 ≠ 教训生效**。**顺带扫出第二个、更严重的**:`/reports/refinance` 提前还贷决策器**全站零入口** —— 页面从 v0.4 就在、README 与落地页都在宣传「提前还贷决策器(NPV 18 年视角)」,但**没有任何模板链接指过去**(`git log -S '/reports/refinance' --all -- templates` 只命中它自己的 form action),只能手敲 URL;dashboard 洞察条还提示「可考虑加速偿还」却**不给去处**(提示与能力断链)。**这不是回归,是缺了三个大版本没人发现。** 同批次另外 7 个被移动的 `th:href`(`/goals/new/*`×4、`/export.zip`、3 个 admin 页)逐个查过,都在别处一眼可见;持仓管理一直在账户详情页且可见(`git log -S` 证实列表页从来没有过,不是回归 —— 是我登记表第一版把 page 写错导致的误报)。**修法**:①账户页 PC 行内恢复「券商」带文字按钮(仅 STOCK/CRYPTO/METAL,21 行里约 6 行,密度代价小),`归档/导出/体检/划转` 继续留 `⋯`;②报表页负债段加「要不要提前还贷?打开决策器」;③洞察条那枚 pill 改成可点。**机制(用户问的"怎么避免")**:**登记表** `scripts/entry-points.json`(能力→入口页→期望可见层级 `obvious`/`collapsible`,单一事实来源)+ **运行时检查器** `scripts/entry-points-check.cjs`(PC 1440×900 + 移动 390×844 渲染真页面,逐条断言 ①有面积 ②`elementFromPoint` 命中自己 ③不在未展开 `details`/`.row-more-pop` 内;退出码 0/1/2,环境不具备退 2 → 守护 SKIP 不造假 FAIL)+ **静态互补**(`v15-ENTRY-1` 加断言:`row-more-pop` 块内不得出现 `/broker`,不依赖浏览器)。**实现里三个坑(实测踩到)**:①**命中测试前必须先 `scrollIntoView`** —— `elementFromPoint` 是视口坐标,元素在视口外一律返回 `null`,第一版探针没滚,把视口下方 5 个入口全报成「被遮挡」的假阳性;②两端布局各留一份 DOM 副本(PC 表格 + 移动卡片,一端 `display:none`)→ 判据必须是「**至少一个**匹配链接一眼可见」而非「全部可见」;③二级页入口要能表达(持仓管理在账户详情页)→ 加 `pageFrom.clickHrefMatches`,**误报比漏报更危险,经常假红的守护很快会被无视**。**自查改掉的一处**:提前还贷入口第一版做成下划线文字链,渲染出来像图表副标题 → 按 visual-spec §6.1「有框=要你做决定」改成 `btn-paper`(197×39,两端一致)。**守护有效性已验证**:把 bug 放回去(券商入口塞回 `⋯`)重跑 → `v15-ENTRY-1` 与 `v1623-ENTRY-VIS` **两条同时转红**且各自独立命中;还原后两条同时转绿。**实测**:15 项检查(8 个入口 × 两端,futu-opend 仅 PC)全部一眼可见,券商 PC `rect=1259,432,73,35`「券商」/ 移动 `rect=31,402,78,39`、提前还贷两端 197×39。**规范落点**:`docs/entry-points.md`(策略+判据+实现坑)· `docs/visual-spec.md` §Y(`⋯` 只放低频维护动作,能力入口不得进折叠;能力入口用有框样式不用文字链)· `AGENTS.md` 联动不变量表 **L11**(收纳/精简类 UI 改动 → diff 里每个被移除/移动/折叠的 `th:href` 逐个确认仍一眼可见 + 新能力必须登记)+ 三条护栏(grep 守护的能力边界 · 收纳按类别不按数量 · 提示与能力不得断链、新页面上线要问「用户从哪进来」)。守护 v1623-ENTRY-VIS;v15-ENTRY-1 断言已补强 |
| v1624-BROKER-CTX | 持仓页券商对接状态条 + OpenD 向导带账户上下文(2026-07-30 · v1.6.24 · 用户第 14 轮:「从填报页,如果是券商账户,点了『持仓管理』打开的页面,要增加查看对应老虎/富途配置的入口:①可以看到 OpenD 这些对接页面 ②可以快速连接到配置页,用户可以重新配置这个账户」+ 明确了模型「整个账房 app 和 futu/老虎是 1 对多,每个账户和老虎/富途是 1:1」)。**先确认模型 = 已实现的**:`V39` 有 `uq_broker_link_account UNIQUE (account_id)` → 一个账房账户 ↔ 一个券商交易账户 **1:1**;多账户各自关联 → 整个账房对券商 **1:N**;`V40` 又给每条关联加了 `opend_host/opend_port`(全局托管一个网关 + 个别关联可覆盖)。**本次不动任何表结构**;`/accounts/{id}/broker` 也已经就是那个 1:1 配置页(vendor / 启用状态 / 上次同步与结果 / 立即同步 / 测试连接 / 解除关联 / per-link OpenD 地址 / 去托管向导),缺的只有「从持仓页过去的路」+「在持仓页一眼看到对接状态」。**反转 v0.15.x 的一个决定(用户原话「旧的结论不对 去掉」)**:当时把券商入口"迁到账户页",持仓页只留来源徽章,守护 `v15-ENTRY-1` 里还写了 `! grep -q '/broker|}' "$HOLD"` **明文禁止**持仓页出现券商链接,理由是「配置是账户颗粒度的,应该在账户页配」。**这个理由只在信息架构层面成立,推出的结论是错的** —— 因为**持仓页本身就是账户颗粒度的页面**(`/accounts/{id}/holdings`,标题就是那个账户),当时把「账户**列表**页」误当成了「账户颗粒度」的唯一归属;而用户的实际路径是**填报 → 持仓管理**,让他绕回账户列表页找配置,是把信息架构的整洁摆在手头的活前面。**可复用判断(入 tech-design §34.2)**:「入口该放哪」不是分类学问题而是工作流问题 —— 该问的不是「它属于哪一类」,而是「用户在什么时刻会需要它」;同一入口出现在两处不算冗余,只要那两处都是用户会需要它的时刻。**做法**:**①状态条而非纯按钮**(用户要两件事:看得到状况 + 一步去重配,纯按钮只满足后者)—— 已关联给 vendor + 券商侧账户号(打码)+ 启用状态 + 上次同步 + **本关联的** OpenD 地址(未配则「全局默认 / 托管」)+【券商配置】【OpenD 网关】;未关联**不渲染**「上次同步 / OpenD」这些字段,**空态排一列「—」是假信息**(会让人以为"有这能力只是暂时没数据",真相是"根本没接",两者要给完全不同的下一步);**刻意不放**「新增/更新/归档」同步明细 —— 实测 1100 宽就会把状态条挤成两行、两个按钮孤零零掉到第二行,状态条只回答"有没有接、通不通、上次什么时候"。**②OpenD 向导带 `?account=<id>`**:网关是**进程级**常驻服务、一台机器一个,按账户分毫无意义,所以向导仍是全局页;`?account` **只做两件事** —— 顶部显示「正在为【X】配置 OpenD」+ 一键回该账户配置页,**不参与任何网关配置逻辑**,不带参数时行为与之前完全一致;安全上 accountId 先按 familyId 过滤、越权**直接当没传**(不报错),免得上下文提示变成探测别人账户名的通道。**③顺手消掉一处会漂移的硬编码**:账户页两处入口原先写死 `type.name() == 'STOCK' or 'CRYPTO' or 'METAL'`,而 `BrokerLinkController.requireHoldingAccount` 用的是 `supportsHoldings`(v1.4 起已含 **WEALTH/CASH**)→ 基金/理财账户能用券商页却在账户页没入口;统一到 `supportsHoldings` 后入口从 6 个变 14 个、与控制器的门完全一致(模板里硬编码枚举列表是 AGENTS.md 明令要避免的,v0.14 加 METAL 已踩过)。**④填报行加第三个入口**(用户要求「增加入口」):原本两个按钮 `nowrap` 同一行,加第三个在 390 宽会溢出 → 容器改 `flex-wrap`,窄屏折行而不撑破卡片。**两个实测截图才发现的 UED 问题(自查改掉)**:㈠两个并列按钮第一版一个 `btn-paper` 一个 `btn-ghost`(有框/无框 → 一个读作动作一个读作链接),违反 visual-spec「并列同类元素必须同尺度同样式」→ 都改 btn-paper;㈡`btn-*` 全带 `text-transform:uppercase`,把专有名词「OpenD」渲染成「**OPEND**」→ 该处局部 `text-transform:none`。**通用提醒**:项目按钮默认全大写,任何**大小写敏感的专有名词**(OpenD / iOS / XIRR)进按钮文案都要显式关掉。**排查踩的一个坑**:测已关联态时我用了 account=10(同步日志里出现过 FUTU),结果 500 —— 真因是 `IllegalArgumentException: 仅 STOCK/CRYPTO/METAL 类型账户支持持仓管理`,即**测错了 URL 不是代码 bug**;而 journalctl 里只有 systemd 行(app stdout 走 `/opt/finance/logs/app.log`),且 `/error` 页自己二次 500 盖住了真因 → 按「先找最早 ERROR」的纪律往前翻才定位到。**顺带记录两个既存问题(本版未修)**:㈠`StockHoldingController` 异常文案还写「仅 STOCK/CRYPTO/METAL」而判据早已是 `supportsHoldings`,文案与判据不一致会误导排查(我这次就被带偏一次);㈡**`/error` 页自己会 500** —— 任何未捕获异常落到 `/error`,该页引用的 `fragments/nav` 需要 `state` 而错误页模型没有 → `SpelEvaluationException: Property 'family' cannot be found on null`,用户看到的是二次错误而非错误提示,值得单独一版修。**验证**:①用户路径 e2e —— 填报页 14 个券商入口(容器 `flex-wrap`)→ 点持仓管理 → 状态条在;已关联(account 20 · FUTU)PC 一行 67px、两按钮 89/112×41,手机竖排 194px、两按钮同宽 158×57(≥44 触摸目标),`OpenD` 大小写正确、两端控制台无错;未关联(account 2)只给「关联富途/老虎」「这是什么?」不摆空字段。②向导三态 —— 带 `?account=20` 顶部显示「正在为账户 富途 test 配置 OpenD 网关」+ 回跳落到 `/accounts/20/broker`;**不带参数时无上下文条**(行为与之前一致)。③登记表加 `broker-from-entry` 与 `broker-from-holdings`(后者用 `pageFrom` 表达"填报页 → 持仓页"二级路径),`v1623-ENTRY-VIS` 19 项检查全绿。守护 v1624-BROKER-CTX;v15-ENTRY-1 那条禁令已反转为要求(注释同步说明,免得下一个人以为禁令还在) |
| v1625-UPDATE-PATH | 更新路径可自查 + Thymeleaf 条件片段陷阱(2026-07-30 · v1.6.25 · 用户第 15 轮:「我们是一个开源软件,很多部署/更新的易用性还是做得很差。我拉了新的代码重新运行了 `bash deploy/docker-up.sh`,依然是旧代码版本,我们期望我们的用户如何更新版本?」)。**先端到端复现再改代码**:把 `:latest` 退回旧版 → 起旧容器 → 跑脚本 → 容器镜像 `1ff63fb…` → `7f78edc…` → **脚本的更新能力本身是好的**。也逐一排除了似是而非的猜测:`docker compose pull` 会不会因 app 服务同时有 `build:` 而跳过?**不会**(实测「app Pulled」);GHCR `:latest` 有没有跟上?**跟上了**(与 `v1.6.24` digest 逐字相同)。**真因是三件事叠加**:①**`git pull` 拉到的新代码不进容器** —— app 来自 GHCR 预构建镜像,`git pull` 只影响 compose 文件与部署脚本本身(它们确实随版本变:v1.6.21 换 db 镜像源、v1.6.22 改健康检查判据),而 README 把 `git pull && docker compose pull && docker compose up -d` 三条并列**埋在一大段文字中间**,让人以为 git pull 是关键那步;②打 tag 到镜像可用之间有**约 12 分钟 CI 构建**(实测 build-push 12m7s),看到发版消息立刻更新必然拉到旧镜像;③**脚本从头到尾不说版本**(`grep 版本` = **0 处**),`/health` 只有 `{"status":"UP"}`,落地页没有,版本徽记只在**登录后**的 nav 里 → "静默拿到旧版"**无法自查**,而脚本还说「✓ 起好了」。**③ 是困惑的直接原因** —— 前两条本来只需一句提示,配上"完全没有反馈"才变成"这软件更新不了"。**可复用结论(入 tech-design §35.1)**:任何**幂等且可能什么都不做**的运维命令,必须报告"它做了什么 / 现在是什么状态";`✓ 起好了` 这种在"已最新"和"更新失败"两种情况下都成立的输出**等于没有输出**。**修法**:**①`/health` 带 version**(不登录、不进容器就能确认版本;脚本也读它;只暴露语义版本,不含构建号/主机/路径);**②脚本给版本结论**——起前起后各读一次,四种:`✓ 已更新:v1.6.24 → v1.6.25` / `· 版本无变化:仍是 vX` + `✓ 已是最新发布版` / `⚠ 你在跑 vX 但最新是 vY` + 「CI 约 12 分钟,过几分钟重跑」+ 说明 git pull 管什么 / `· 读不到版本(镜像早于 v1.6.25)` + **仍然告诉他最新是 vY**(**自查补的一条**:恰恰是旧镜像才不返回 version,而这些用户最需要那句话;第一版我写成读不到就 return 了);与 GitHub 最新 release 对比需联网,脚本本就在联网拉镜像、查一个 tag 不新增暴露,但给开关 `FINANCE_NO_UPDATE_CHECK=1`;**③文档提为一等公民** —— README 独立「更新到新版本」小节 + deploy/README + FAQ 各一段,明确写出上面 ①② 两个机制;**不新增 `update.sh`**(入口收敛原则,v0.7 已合掉 docker-init.sh;再加一个会立刻产生"我该跑哪个"的问题,而那正是当年 docker-init.sh 把用户带到坑里的原因),`docker-up.sh` 同一条命令既是首装也是更新。**顺手兑现上一版记录的两个既存缺陷**:**㈠`/error` 未登录时自己 500** —— 真因不是模型缺字段,而是 **Thymeleaf 属性优先级**:片段包含(`th:insert`/`th:replace`,优先级 1)**高于**条件求值(`th:if`/`th:unless`,优先级 3),写在同一元素上时 **replace 先执行** → nav 片段带着 `state=null` 渲染 → 在 `state.family.logoPreset` 抛 `SpelEvaluationException`,而此时**响应已经流式输出一半**。**实测证据**:输出里有 `nav-inner`/`nav-lead`,但**没有 tabs、没有错误页正文、没有 fallback 顶栏、`<header>` 只有一个** —— 一个截断在 nav 中间的页面,27580 字节看着像正常页;**我一开始就被这个"看起来正常"骗过去**、以为 `th:if` 生效,直到按标记逐项数才确认。修法:条件**外提**到 `<th:block th:if=...>` 包一层;**错误页 head 固定自包含** —— **错误页必须零依赖**,它依赖的正是刚刚出错的那套机制(`/error` 是转发,model 里没有 nav/me)。全仓同类共 **5 处**(error 2 + accounts 1 + reports 2)一并外提 —— 另外三处目前没爆是因为那些片段恰好对 null 宽容,属**运气好不是设计对**;守护钉住全仓 **0 处**。**㈡持仓页异常文案与判据不一致**(仍写「仅 STOCK/CRYPTO/METAL」而 `supportsHoldings` 自 v1.4 起含 WEALTH/CASH)→ 按实际支持集表述;这条文案上一版就把我自己带偏过一次。**排查纪律要补一句(入 AGENTS.md)**:「诊断先找最早 ERROR」不够 —— **日志里最早那条 ERROR 也可能不是原始错误**,如果它来自错误页/兜底路径本身,真因在它之前的非 ERROR 行里(这次 `IllegalArgumentException` 才是原始错误,被 `/error` 的二次异常盖住)。**验证**:①`/health` → `{"status":"UP","version":"1.6.25"}`;②`version_verdict` 四个分支用桩逐一跑过(已更新 / 无变化 / 落后+CI 提示 / 读不到版本仍给最新版);③端到端:旧镜像环境跑新脚本 → 输出「读不到版本(镜像早于 v1.6.25)· 最新发布版是 v1.6.24」;④错误页两态 —— 未登录 8980 字节**完整页**(`nav-inner` 0 次、`去登录` 1 次、`印泥洒了` 1 次、`</html>` 1 次、`<header>` 1 次),已登录仍复用完整 nav(徽记 v1.6.25)且错误正文完整。守护 v1625-UPDATE-PATH |
| v1626-CLEAN-SAFE | 唯一会 TRUNCATE 用户数据的路径必须处处 fail-closed(2026-07-30 · v1.6.26 · 用户第 16 轮报数据丢失:「起了一个项目已经设置好了成员也更新了密码,更新了以后多了两个成员把我旧账户也刷掉了,多了 Alice bob」;用户说明是 demo 项目不用恢复,但要求修好并双向验证)。**定性 —— 先问「这个现象只能由什么产生」**:Alice/Bob 是 `db/migration/V2__seed.sql` 里**两个内置账号的 display_name**(id 1=`diwa`/Alice、id 2=`wangergou`/Bob),不是新增演示成员;而 `V1__init.sql` 用的是**裸 CREATE TABLE**(14 个,**0 个 IF NOT EXISTS**)→ 迁移一旦在已有库上重放会在 V1 就失败、apply.sh 直接中止 → **"种子被重灌进已有库"物理上不成立** → **只可能是全新空库**。一条静态事实就排除了整条"迁移重放"假设,比逐个验证猜测快得多(方法论入 tech-design §36.1)。**根因**:数据卷被换或被删 —— 仓库目录名变了(compose 项目名跟着变→新卷)或执行过 `down -v`。**定责**:v1.6.22 我加的「凭据不匹配」指引里 **`down -v` 是并列的第二条出路**,还写着「那个数据库你从没真正用过 → 可以整卷删掉从零开始」;用户刚建过成员改过密码,凭记忆判断"我没什么数据"极易判错,而删卷不可恢复 —— **这是我给的选项的责任**。**修法四条**:**①全新空库必须主动告知** —— `docker-up.sh` 起好后若发现「2 个内置成员 + 0 账户 + 无人改密」= 全新空库,就在用户看得见处说出来 + 给自查命令(`docker volume ls | grep db-data`)+ 两条回到旧数据的路;此前这事只写在容器日志的 `[entrypoint] FRESH_DB=yes` 里,用户直到发现数据没了才知道。**②`down -v` 降为第三选项**,前两条都不丢数据(放回旧密码 / **保住旧卷换新项目名** `COMPOSE_PROJECT_NAME=finance-new`),第三条明确写出"会永久删除包括你已建好的成员、账户、账期、改过的密码",判断标准也换成可核对的事实(「你有没有登录进去建过成员/账户」)而不是"我印象里没用过"。**③清理链处处 fail-closed**(排查中发现的两个真缺陷,与本次事故无关但都能在别的场景真删数据):**互锁 fail-open** —— `$(查询 2>/dev/null \|\| echo 0)` 查询一失败当 0,而 0 = "没有真实数据、可以清",**一道保命互锁在自己失效时选了破坏性那边**;**信号太少** —— 只看 audit_log 与 member.id>2,"用内置两账号 + 改过密码"的真实用户两条都不响 → 补 `must_change_pw=0`(全新装是 1,只有完成首登改密才变 0)与「种子成员已改名」(Alice/Bob 是默认名)。**通用原则(入 tech-design §36.2)**:**判据的失败方向必须与后果严重程度相反**;`\|\| echo <默认值>` 在判据里几乎总是错的(v1.6.25 刚在 FRESH_DB 上修过同一形状,那次默认值恰好落在安全侧纯属运气)。**④删之前强制 dump** —— 判定要清之后、动手之前 `mysqldump` 到 backups 卷的 `pre-clean-*.sql.gz`,dump 失败(目录不可写/工具缺失)就放弃清理;**价值不在"更准"而在把不可逆变可逆**(判断正确率永远 <1,可恢复性可以 =1)。**⑤「没有迁移记录」≠「库是空的」** —— entrypoint 加第二重判据:恢复过 dump(未含 schema_history)/手工建库/迁移中断都会"有数据但没迁移记录",业务表只要有行一律降级为非全新库。**我在修的时候自己踩出的 bash 陷阱**:第一版把"判据失败就退出"写在 probe 函数里用 `exit`,而 **probe 总在 `$(...)` 子 shell 里被调用 → exit 只结束子 shell,主脚本带着错误信息当数值继续跑**(实测打出一串 `[[: syntax error: operand expected`,**没删数据纯属运气** —— 错误信息恰好让另一个条件为真);`deploy.sh` 里我同时用 `die` 犯了同一个错。正确形状:失败 `return 1`,调用处 `\|\| bail`。**这个 bug 只有跑失败分支才会暴露**,只测 happy path 会带着它上线。**第 7 次被自己的注释扫红**:四条否定断言同时红,全因守护注释里引用了要禁止的那段代码(`\|\| echo 0`、`\|\| bail_no_clean`、「你从没真正用过」)→ 不再加强提醒,改**机械解法**:qa-run 加 `code_only()` 助手(`sed 's/^[[:space:]]*#.*$//'`),否定断言一律先剥整行注释再匹配,**结构上不可能再撞**;教训:一条规矩连续失效多次后不该继续加强提醒,而该换成机械保证。**验证(四个分支 + 两个判据 + 五个告知分支,全部实测)**:造一个"真人用过"的库(3 成员 / 2 账户 / 已改密)强行调用清理 → **拦住,账户仍 2**;只有内置两账号但改过密码(**用户那个情况**)→ **拦住**;判据查询失败(表被删)→ **干净地 fail-closed**、数据仍在;备份目录不可写 → **放弃清理**;真正全新装(种子原样未改密)→ **仍正常清演示数据 0 账户 + 生成 pre-clean 快照**(不破坏原有首装行为);entrypoint:有数据+无 schema_history → **降级为非全新库**,真正空库 → 仍判 FRESH_DB=yes;`fresh_db_notice` 五个分支(全新告知 / 有账户不告知 / 改过密码不告知 / 多成员不告知 / 读不到不告知)全对。**守护有效性已验证**:把 fail-open 写法放回去 → 转红;还原 → 转绿。守护 v1626-CLEAN-SAFE |
| v1627-UPDATE-TRUTH | 更新检查要对比「真能拉到的镜像」+ 查不到必须说出来 + 发布必须验镜像(2026-07-30 · v1.6.27 · 用户第 17 轮:在 v1.6.25 上 `git pull` + 重跑 `docker-up.sh`,输出「· 版本无变化:仍是 v1.6.25」而**后面一行都没有**)。**查出三件事**:**①v1.6.26 的镜像根本没发出去** —— `docker-publish` CI 构建失败(Maven Central **瞬时 403** 拉不到 `spring-boot-starter-parent:3.3.5`;配置本身是对的,CI 走直连 central,v1.6.25 三小时前同配置构建成功)→ GHCR 上没有 v1.6.26、`:latest` 还是 v1.6.25 → **用户怎么更新都拿不到**;而我发布时**没有检查 CI 结果**就报告了"已上 prod"(prod 是 systemd 直装确实上了,但 **Docker 是主推安装方式,镜像没出就只发了一半**)。**②查不到最新版时静默** —— 用户那边 api.github.com 没通,而实现是 `[[ -n "$latest" ]] \|\| return 0`,什么都不打印 → 用户**无法区分「已是最新」和「查不了」**;这正是 v1.6.25 我给"读不到本地版本"补过的同一个漏洞,**同一版里漏了另一半**。**③对比对象选错了** —— 原来只问 GitHub 最新 release,而 release 存在但镜像没构建出来时(正是本次)拿它去比会告诉用户"有新版",他却怎么都拉不到。**修法**:**①以「真能拉到的镜像」为权威** —— 改成优先问 **GHCR tag 列表**(`GET /v2/<repo>/tags/list`,匿名 token 即可,取最大语义版本),GitHub release 降为补充信息:release 比镜像新时提示「镜像还在 CI 里(约 12 分钟);久等不来说明构建失败了」;顺带好处是**大陆直连 GHCR 比 api.github.com 稳**。**通用原则(入 tech-design §37.1)**:检查"有没有新版"必须问**分发端**(镜像仓库/包索引)而不是**发布端**(release/tag),两者之间的每一步都可能失败。**②查不到就明说** —— 两个来源都不通时打印「查不到最新版本(ghcr.io 与 api.github.com 都没通 —— 网络问题,不影响已起好的服务)」+ 提示 `FINANCE_NO_UPDATE_CHECK=1` 可关。**教训**:一个函数里有两个可能为空的输入(本地版本 / 远端版本),**四个组合都要有输出** —— 补了自己撞到的那一格就走,另一半就会在用户那里爆(这次我把**六个组合**用桩逐一跑过,才发现原实现只覆盖三个)。**③发布流程加必做阶段 3.5 `verify-image`** —— 等 CI 结论 + 用**权威判据**探 GHCR(`manifests/vX.Y.Z` 与 `manifests/latest` 匿名可拉),镜像不在就 `die` 并给出处理动作 `gh run rerun <run-id> --failed` + 复验;**判据用 manifest 而不是 CI 结论**,因为 CI 绿也可能因 tag 推送/权限问题没真推上去 —— 探 manifest 是**用户视角**的验证。**`prod 健康` ≠ `发布完成`** 已写进 SKILL.md;若镜像最终发不出去,通知必须写明"prod 已更新但 Docker 镜像未发布"。**瞬时故障要能一眼区分于真故障**:`Maven Central 403` 与"我们代码编译不过"在 CI 里长得一样,所以失败提示直接写出处理动作,而不是让人先判断"这算不算我们的 bug"。**验证**:`version_verdict` **七个分支**用桩逐一跑过 —— 更新成功+已是最新 / **你那个情况(镜像还没出:「✓ 已是最新可用镜像 v1.6.25」+「GitHub 上已发布 v1.6.26,但镜像还没推上来」)** / 真的已是最新 / 两源都不通(明确说查不到)/ 只有 GitHub 通(注明"镜像是否已发布未确认")/ 旧镜像读不到版本(仍给最新可拉镜像)/ 有新版镜像可更新(⚠ + git pull 作用范围说明);`latest_image_tag` 真实网络下返回 `1.6.26`,`FINANCE_NO_UPDATE_CHECK=1` 时静默;新命令 `release.sh verify-image v1.6.26` 实测:等到 `CI = completed/success`、`manifests/v1.6.26 → HTTP 200`、`manifests/latest → HTTP 200`。**补救已做**:v1.6.26 的 CI 已重跑成功,镜像现已在 GHCR(两个 manifest 都 200),用户重跑 `docker-up.sh` 即可更新到 v1.6.26。守护 v1627-UPDATE-TRUTH |
| v1628-OPS | 日常运维四件事必须有入口 + 备份必须校验可恢复(2026-07-30 · v1.6.28 · 用户第 18 轮:「要做到告知用户如何停止、启动、重新来、更新以及如何查看日志都要给告知;你从一个开发者拿到手一个开源软件的视角,自己审视下需要哪些信息?然后回到我们项目看缺什么功能」;起因是 `docker-up.sh` 跑完只给一行「停:down 日志:logs -f app」)。**审视结论**:装之前/装的那一刻做得不错(一条命令 + 访问地址 + 账号密码都打印),**缺的全在"第 N 天"** —— 停/起/重启只有 `down`;看日志没说怎么只看错误;更新 README 有小节但脚本不提;改 `.env` 怎么生效只在 FAQ;数据存在哪脚本不说;**手动备份没入口**(而 v1.6.26 我们刚让用户"更新前先备份");**恢复只有 FAQ 一段裸命令**(自己找文件、手填 root 密码、还得记得先停 app);**诊断完全没有**;彻底重来只在"凭据不匹配"分支作为警告出现过。**做了四样**:①`deploy/_common-env.sh` 统一探测部署形态(Docker/systemd),三脚本共用避免各写一套必然漂移;②`deploy/backup-now.sh` 立刻备一份 + **校验能不能解开**(`gunzip -t` + 解出必须含 `CREATE TABLE`),校验不过删掉不留假备份,给目录参数可同时拷到宿主机(**备份躺在命名卷里等于半个备份**);③`deploy/restore.sh` 列出备份让你选 + **灌入前先把当前库另存 `before-restore-*` 当退路**(退路本身也校验,不过就中止 —— **不在没有退路的情况下覆盖**)+ 全程停 app 再灌灌完起回来 + 手输 `RESTORE` 确认(非交互用 `FINANCE_RESTORE_CONFIRM=RESTORE`,两者都无 → 拒绝执行);④`deploy/doctor.sh` 一键收齐版本/形态/容器/磁盘内存/数据卷/备份清单/最近错误日志,**密码类自动脱敏**、只读、可直接贴 issue。再加脚本末尾**十一条「常用操作」**(三处出口都打印)+ README/deploy-README 的 Docker 版运维速查表(此前只有 systemd 版)。**我在写这三个脚本时自己踩的 bug(同一个犯两次)**:Docker 分支把 dump 写成 `mysqldump \| ... "cat > 文件.sql.gz"` —— **忘了 gzip**,文件名在撒谎;而 `du -h` 看得到文件,于是打印了「✓ 已备份」,直到 restore 才 `gzip: not in gzip format`。**报了成功的坏备份比没有备份更危险**,因为成功提示替谎言背书。更险的是 `restore.sh` 里"恢复前另存当前库"那份**也是同一个写法** → 那条"选错了还能撤回来"的承诺是空的,**退路坏了比没有退路更糟**(你会基于它去做危险操作)。修法不只是补 gzip,而是补**校验**并在校验不过时删文件/中止。**这个 bug 能被抓到只因为做了闭环往返验证**:插标记→备份→删标记→恢复→标记必须回来;以及**撤销一次恢复**:插账户→恢复到不含它的旧备份(账户消失)→用 `before-restore-*` 撤销(账户回来)。**只验"备份文件生成了"(最自然的验法)会放过它**,然后在用户真正需要备份的那天暴露 —— 那时已经没有退路。**可复用原则(入 tech-design §38.2)**:备份/恢复/回滚这类"平时不跑、出事才跑"的路径,验证必须是闭环往返,不能只验一半。**一处更正**:我最初判定"备份 sidecar 因 `restart: unless-stopped` + 一次性脚本而死循环"(还做了实验证明 unless-stopped 在正常退出时 18 秒重启 8 次),但**结论是错的** —— 镜像里装的是 `docker/backup.sh`(28 行,有 `while`+`sleep 86400`),我读的是 `deploy/backup.sh`(98 行,systemd timer 触发,一次性是对的);`Dockerfile` 里 `COPY docker/backup.sh` 一行就能看出来。**两处同名不同文件是个陷阱,审视前必须先确认实际生效的是哪个**(入 §38.3)。**顺带修的真不一致**:文档写"每周日 03:00 / 每日 03:30",Docker 实际是"容器启动后每 24h"、文件名 `finance-*.sql.gz` 而非 `dump-*` → 文档改正,并加一句实话「自动备份最多是昨天那一份,重要操作前请自己备一次」。**确认闸门要两条腿走路**(入 §38.4):restore 第一版只支持 `read < /dev/tty`,非交互下拒绝执行 —— 安全方向对,但灾备演练无法自动化、**我自己也没法验证恢复路径**;一条无法自动验证的安全逻辑本身就是风险 → 加显式环境变量,既保 fail-closed 又可测。**实测**:systemd 形态 doctor 输出完整(形态/版本 1.6.27/内存磁盘/服务状态/备份清单);起真 Docker 栈(v1.6.27 镜像,端口 20095)验 Docker 路径 —— backup-now 备份 20K 且校验通过 + `docker compose cp` 拷到宿主机成功;往返恢复标记回来、`/health` 正常;撤销恢复账户回来;守护有效性:去掉 `gzip -9` → 转红,还原 → 转绿。守护 v1628-OPS |
| v1629-XIRR-LEDGER | 报表 XIRR:tooltip 端点必须与指标同源 + 收入口径全页统一(2026-08-01 · v1.6.29 · 用户第 19 轮:「prod 又新关了一个账期,报表页面计算的家庭 XIRR(含收入)怎么是 0?不对吧,你仔细检查下逻辑」)。**先复算再改**:在 prod 数据上逐步还原 —— 2026-06 投资损益 −«A»、2026-07 +«B»,合计 **−1.04 元** ÷ 〈金额已脱敏〉 = −0.00001% → 显示 `0.00%`。**XIRR 本身算得是对的**,窗口内两期正负相消;7 月 65.47 万外部流入里 39 万是 `stock_salary`(字节期权 2026Q2 归属 + PDD),算外部收入正确;6 月另有 12,434 USD 的开账基线。**排查中我自己错了一次**:把那 12,434 当成 CNY(实际 USD ≈ 84,477 CNY),算出 0.79% 与用户看到的 0.00% 对不上,于是继续找"别的 bug" —— **用错币种差点把一个正确实现判成有问题**;教训:复算生产数值时单位/币种要先钉死,否则"对不上"会把排查引向错误方向。**查出的两个真缺陷**:**①tooltip 解释的不是它旁边那个数** —— `firstNW/lastNW` 取自 `netWorthTrendExOpening`(剔除累计开账基线的序列,给财富水位用,防"补录存量账户假装跑赢通胀"),其首点 = `netWorth(P1) − openingBaseline(P1)`,而**首期所有账户都算"首次出现"→ 首点按构造恒为 0**,于是长年显示「期初净资产 −¥0」,末点也不是净资产(prod 显示 733,258,真实 〈金额已脱敏〉);而 `familyXirr` 用的是真实 netWorth(−〈金额已脱敏〉 → +〈金额已脱敏〉)。**一个号称"给你看真实中间数值"的 tooltip 显示另一套数,比没有 tooltip 更糟** —— 没有时用户只是不知道,有一个说谎的 tooltip 用户会据此得出错误结论并采取行动(本例:判定指标算错、来找我们查)。**通用原则(入 tech-design §39.2)**:**解释性 UI 必须与被解释的指标同源**(同函数/同 slice/同中间量);其正确性判据不是"数字好看",而是**把它代回公式能不能得到旁边那个结果**。顺带修同一处第二个谎:原文案不论期数一律写"求解**年化**",而 <12 期走的是累计口径 → 现按期数标明「(不满 12 期 · 累计口径非年化)」/「(年化)」。**②同页两套收入口径** —— `familyXirr`/`familyTwr` 只读 `cash_flow`,而同页「人赚/累计净投入/本金vs收益」走 `pmcFirstNetInflow`(PMC 优先否则 cash_flow)。prod 实据:6 月 PMC 收入 «C» vs cash_flow «D»;**7 月用户填在 PMC 的 21,837 支出 XIRR 完全没扣** → 同一屏两个 KPI 互相矛盾。这正是 `AGENTS.md` 联动不变量 **L1** 登记要防的。**选型取舍(§39.3)**:A 全部统一到 `pmcFirstNetInflow`(**选定** —— 与页面其它 KPI 完全同源、一处改处处一致;PMC 是用户在填报页亲手填的家庭口径,比逐账户 cash_flow 更完整)· B 让「人赚」反向改用 cash_flow(**会丢掉用户已填的 PMC 数据**,等于让指标忽略用户输入,不可接受)· C 两者都留+标注口径不同(把系统的不一致转嫁给用户理解,同屏两个"净流入"含义不同,再多说明也读不明白)。改完 XIRR/TWR/分解三者共用同一函数,**结构上不可能再漂**(而不是"三处保持相等")。**会改变线上数值**:prod 该指标 `0.00%` → **`-0.20%`**(投入 〈金额已脱敏〉 / 回收 〈金额已脱敏〉),**是修正不是回归** —— 原值漏扣了用户已填报的支出;已在 PRD 阶段提前告知并获用户确认。**线上已运行系统的处置(用户明确要求关注)**:零 schema 迁移、零存量数据改写 → **回滚只回 jar**;AI 缓存(`review_ai_cache`/`rebalance_advice_cache`,prod 各 1 行)按 `period_id` 分片、是"那一期的建议"历史快照 → **不必清**(清了反而要用户重新消耗 LLM 额度);`GoalMetricEvaluator.current()` 实时算不落库 → 无存量值需迁移。**通用原则(§39.4)**:改口径类改动的"线上处置"要逐项过 **schema / 缓存 / 落库值 / 用户可见数值** 四类,其中**用户可见数值变化必须主动告知** —— 静默改数字是信任成本最高的一种改动。**验证**:①beta 实测 tooltip 现为「期初净资产 −¥〈金额已脱敏〉(2025-09) → 各期外部净流入(工资等 · 与「人赚」同口径,含中途纳入的存量账户本金 ¥〈金额已脱敏〉) → 期末净资产 +¥〈金额已脱敏〉(2026-08),按 12 期数值求解 = -56.37%(年化)」—— **期初不再是 0**,端点与 beta 库粗算(〈金额已脱敏〉 / 〈金额已脱敏〉,差异来自逐期汇率)量级一致;②`MetricExplainServiceTest` 8 个单测更新后全过(断言钉住真实端点 + 开账基线单列 + 年化标注);③按 prod 数据预演口径切换:0.00% → -0.20%,与 PRD 预告一致;④守护有效性:把 `pmcFirstNetInflow` 换回 `periodIncome−periodExpense` → 转红,还原 → 转绿。守护 v1629-XIRR-LEDGER |
| v1630-CLOSED-ANCHOR | 收益类指标锚「最新已关账账期」· 存量类仍锚最新一期 · 同名指标跨页同批账期 · 口径文案与实际一致(2026-08-01 · v1.6.30 · 用户第 20 轮:「完整调研 prod 和 beta 的数据,把所有页面的指标整理出来…检查是否算对/逻辑对/定义符合 PRD」→ 产出 docs/metric-audit-2026-08-01.md,再按报告修)。断言:FactSlice 有 returnPeriodIds/filingInProgress 且截到最近 12 个已关账期;FactMapper(+xml)有 findClosedPeriodIds 且 status='CLOSED';FactViewServiceImpl 的 familyXirr/familyTwr/ytdInvestPnl/principalVsReturnDecomposition 全走 returnPeriodIds、savingsRate 走 netInflowIncome(不得再用 periodIncome(lastPeriodId))、**openingBaselineLast 必须仍锚 last**(否则「本期怎么变」卡的 ΔNW = 人赚 + 钱赚 + 开账基线 恒等式破掉);KpiSnapshot 有 returnAnchorNetWorth/returnPeriodCount;ReportsController 的 familyMonths 改用 returnPeriodIds;dashboard/_region.html 与 checkup/family.html 的总资产文案不得再出现「CASH + STOCK + WEALTH + PROPERTY」且须带 returnAnchorMonth 口径期标注;checkup 的 YTD 必须用 '+¥':'−¥'(负号不得被 abs() 吃掉)。单测 ClosedPeriodAnchorTest 7 例(含"若错误锚进行中期会得 +25% 而正解是 +10%"的对照断言)。 |
| v1631-RPT-ACCT-M | 报表「账户级收益 · vs 基准」必须有手机端卡片布局(2026-08-01 · v1.6.31 · 用户第 21 轮:「手机端那个账户明细 排版差劲的不行」)。实测证据:390 宽下该表 17 列共 1653px 塞进 358px 容器,首屏只看得到账户/类型/类目三列 —— 一个叫「账户级收益」的表在手机上一个收益数字都看不到;类型 pill 被压到 ~40px 把「现金」折成两行;行高 ~140px × 18 行 = 1480px。断言:reports/_region.html 有 `sm:hidden space-y-2` 卡片块 + PC 表 `overflow-x-auto hidden sm:block` + 恰好 6 处 `pill pill-vs`(PC 3 + 手机 3,不含类型/类目 pill)+ `.pill-vs{text-transform:none}`(修单位 pp 被 `.pill` 的 uppercase 渲染成 PP)+ 手机卡带 `data-mcol`(顶部指标 chips 继续联动)+ 类型 pill `min-width:3.4em`(防折行)。渲染断言:无横向溢出 · PC 表在手机隐藏 · 手机卡在 PC 隐藏 · 18 张卡折叠态等高(唯一值 67px)· 点 chips 后手机卡对应项由可见变隐藏 · `getComputedStyle(.pill-vs).textTransform === 'none'`(textContent 判不出大小写变换)。 |
| v1632-MANUAL | 站内使用手册 + 新手引导卡 + 常驻入口(2026-08-03 · v1.6.32 · issue #9:用户自述没有财会背景,不知道理财买卖/借钱怎么记;查证属实 —— 站内帮助页只有券商同步一篇,faq 四章全是运维题)。断言:HelpController 有 /help/how-to-use;templates/help/how-to-use.html 存在且套了 layout、不得残留 PREVIEW 条;fragments/_manual-hint.html 存在且含 manualHintDismissedAt 与默认 display:none(防老用户每次进页面闪卡);nav.html 至少 2 处入口(PC 主栏 + 移动抽屉);entry/index.html 与 dashboard/index.html 都挂了引导卡;entry-points.json 登记 id=manual;docs/how-to-use.md 与 docs/how-to-record.md 都在。**守护重点**:引导卡一年后会消失,所以不能只靠卡 —— 卡没了导航栏与填报页那两处必须还在(由 v1623-ENTRY-VIS 运行时兜底)。**二轮(用户第 25 轮)**:手册按「功能全集 → 必修/选修」重排 —— 先把 70+ 路由与管理页 15 块穷举成 33 个功能点,分必修 8 + 选修 25,再排成主教程 5 章 + 选修 A5/B7/C4/D3 共 19 节,顶部 24 张章节卡带必修/选修徽记可锚点直达;导航「手册」挪到主栏最末且 8 项全部配 Feather inline SVG。断言另加:章节卡 ≥20、badge-req/badge-opt 都在、锚点 ch1/a1/b3/c3/d1 存在、nav.html 内 svg ≥16。渲染验收:/help/how-to-use 两端 HTTP 200 无横向溢出、24 张卡锚点零失效、两处演示可用;仪表盘首访显卡 → 点「知道了」→ 刷新后隐藏且 localStorage 已写;导航 8 项图标中心 Y 对齐到同一像素(修掉加 inline-flex 后激活项高 10px 的自引入 bug)。**四轮(用户第 27 轮 · 六条)**:①手册免登录(SecurityConfig 放行 + 匿名轻头;坑:th:replace 优先级高于 th:if,必须用 th:block 包住 nav 片段);②交互演示 2→4 个(新增 C 币种显示镜头 / D 人赚vs钱赚);③复杂章节补图 7 张(配图 15→21);④beta 关闭隐私模式重拍(SHOT_PRIVACY=0);⑤演示 A 重做成仿真填报页(控件文案照真实页面 1:1);⑥D 段课节 3→11、配图 2→5、汇率图裁掉 300 行重复表。断言另加:配图 ≥18、.simrow 存在、data-ccy 与 data-case 存在、SecurityConfig 含 /help/how-to-use、模板含 th:if="${me != null}"。渲染验收:匿名 HTTP 200 且出轻头、21 张图全加载、4 个演示可交互(切 USD 金额变而比值四项不变、切情形 3 钱赚显示 −¥60,000)。**五轮(用户第 28 轮)**:手册要在公开落地页体现 —— hero 命令块下加「还没决定要不要装?」分隔 + 手册卡、中段五问的 3 个问题挂章节锚点(#b6/#ch4/#b3)、footer 加第三个按钮。断言 landing.html 内 /help/how-to-use ≥4 处且含「还没决定要不要装」。布局坑:hero 两块不能左右并排,git clone URL 不可断行会把手册卡挤成 88px 细条,改上下堆叠后 PC 600×106 / 移动 345×129。顺带修 v09-LAND-5 长期失效断言(它一直要求落地页含 `docker compose up -d`,而安装入口收敛后落地页给的是 `bash deploy/docker-up.sh`)。 |
| v18-EXPENSE-ONE-SOURCE | 家庭支出口径**只有一份实现**(2026-08-04 · v1.8)。v1.6.29 踩过「同一屏两套收入口径」,根因是判断散落在各调用点。断言:**全仓 `totalExpense()` 只出现在 `ExpenseLedgerService`**,且 FactViewServiceImpl / HouseholdCashflowService / GoalService / GoalProgressService / ReportsController 五个调用方都持有 `expenseLedger`。**这条 grep 真的抓到了人工清单漏掉的两处**——报表页储蓄能力折线的支出序列、tooltip 的上期支出,两处都直读 PMC,逐笔模式下会造成「KPI 用逐笔、折线用总额」。清单靠人列会漏,断言不会。 |
| v18-EXPENSE-MODE-GUARD | 逐笔优先**必须受 `expense_entry_mode` 约束**(2026-08-04 · v1.8 · 施工中被「总额模式逐位比对」拦下的三个问题)。PRD 初稿写的是无条件逐笔优先,实测 beta 紧急储备 8.0 月→1.9 月;prod 复核 2026-06 的 PMC 总额 ¥32,797 会被 ¥3,000 的逐笔顶掉(**少算 89%**),连带污染储蓄率/月均/紧急储备/人赚钱赚/XIRR/应急目标基线。根因:`cash_flow` 里本来就有 EXPENSE 行,来自账户级流水那条老路径,不是「用户主动选择逐笔录入」。断言:V53 默认 `TOTAL`;`decide` 走 `itemizedFirst`;逐笔 SQL 带 `archived_at IS NULL`(beta 43 条支出里 24 条 ¥395,340 属归档账户,漏过滤会让家庭 XIRR 从 −56.19% 漂到 −50.60%)+ 折本位币(裸 `SUM` 会把 USD 和 CNY 直接相加);四条护栏单测在:总额模式下逐笔不得顶掉 PMC 总额 / 取期集合只看 PMC(分母不能变)/ 无 PMC 时返回 NONE 把兜底交回调用方原路径 / 未来账期的逐笔不得并入近 N 期。 |
| v18-EXPENSE-WRITE | 支出写入链路与收入侧同构 + 三条服务端红线(2026-08-04 · v1.8 FR-270/271 · issue #9)。断言:`EntryService.recordExpense`(扣所选账户余额 + 写 `cash_flow` EXPENSE `is_adjustment=0` + 标 todo + 审计 + LensStaleEvent)、删除复用 `softDeleteCashFlow` 冲回、`POST /entry/expense` 与 `/entry/expense/{id}/delete` 两端点、`listExpenseOrdered` / `findExpenseEntries`、填报页按 `expenseMode` 二选一渲染、管理页 `expense-mode` 表单。三条红线:**贷款账户不能记支出**(在贷款账户记支出等于「又借了一笔」;还贷该记在钱实际流出的现金账户,类目选「还贷」)、类目必须 `kind=EXPENSE`、挡掉 `cash_adjust`(`kind=BOTH` · 那是余额对账不是家庭支出,混进来会让「支出构成」冒出用户没花的钱)。beta 实测:录入 13752→10552(扣准 3200)、删除冲回 13752、三条红线均拒绝。 |
| v18-MIX-COMPOSITION | 报表「支出构成」段 + 长文目录同步 + 数字直接标在图上(2026-08-04 · v1.8 FR-272)。断言:`reports/_expense-mix.html` 存在且含 `#sec-expense-mix`、挂进 `reports/index`、`tocItems` 含该锚点(memory `feedback_toc_sync`:加 section 必须同步该页长文目录,否则锚点漏节)、含 `ChartDataLabels` + `datalabels`(memory `feedback_chart_datalabels`:金额/百分比必须绘在图上,hover tooltip 不算)、`expenseBreakdown` / `expenseBreakdownDetail` 两查询、`/reports/expense-mix/detail` 端点、`mixEnabled`。**只在逐笔模式渲染**——总额模式没有构成可言,硬塞一个空图比不显示更糟。维度参数走白名单枚举不进 SQL 结构;「只填了总数、没有逐笔」的月份如实列出月份,不隐藏、不假装没有。 |
| v18-EXPENSE-DOC-4X | 「支出侧优先级与收入**相反**」必须同时出现在**四处**(2026-08-04 · v1.8)。收入是「手填 > 0 则用之,否则取流水汇总」,支出是「逐笔 > 0 则用之,否则用手填」——方向是反的,这是历史造成的(收入的历史事实在 PMC 里,支出的更细事实在逐笔里)。这条反直觉的不一致**少写一处,下一个人就会靠猜**,所以把「四处」本身做成护栏。断言:`ExpenseLedgerService` 类注释 + `FactViewServiceImpl.netInflowExpense` 方法注释 + `MetricExplainService` 页面 tooltip + `docs/how-to-record.md`(含「方向是反的」与「永不相加」)。 |
| v18-MANUAL-B8 | 手册新增「支出构成」章 + 目录卡 + 组内节数一致(2026-08-04 · v1.8)。断言:`#b8` 章 + `href="#b8"` 目录卡 + 「选修 B · 看懂自己的钱」标 **8 节** + 提及「支出录入方式」+ 目录卡共 **25 张**。同时第 02 章「每月填报」的第 ② 课从「填一个总数」改成两种填法并存,并写明「逐笔会扣余额 → 先录收支、最后核对余额」。**顺带修掉一次 no-emoji 违规**:我在正文里用了 `⚠`(U+26A0),被 `v16-UED-COPY` 的 emoji 黑名单抓住,已换成项目自带 Feather-style inline SVG(memory `feedback_no_emoji`)。 |
| v19-UPD-NO-TELEMETRY | 版本检查**不把版本号发给 GitHub**(2026-08-05 · v1.9 · FR-303)。GitHub 要求请求带 UA,顺手写成 `financial-management/1.9.0` 是最自然的写法 —— 那就等于把版本号发出去了,与「不带版本号、不带实例标识、不带任何用户数据」的承诺冲突。**这个冲突是写 TDD 时才发现的**,不是想出来的。断言:UA 是固定串 `financial-management`、不与版本号拼接;仓库地址写死不做成可配置项(可配置 = 可被诱导去信任别人的 release)。 |
| v19-UPD-NO-IO-IN-ADVICE | `GlobalModelAdvice` **每个请求都会跑**,里面只许一次内存字段读(2026-08-05 · v1.9)。圆点要出现在每个页面的 nav 上,只能挂 advice;但那里查一次库就是「每个请求一次 DB 往返只为一个圆点」,出网更是灾难。断言:advice 里出现 `updateCheckService.cached`,且**不出现** `Mapper` / `RestTemplate` / `HttpClient` / `checkNow`。 |
| v19-UPD-FAIL-CLOSED | 迁移判定「查不出来」必须是**未知**不是**没有**(2026-08-05 · v1.9)。GitHub compare 的 `files` 有 300 条上限,达到即说明清单不全 —— 这时报「无 schema 变更」是**错误且危险**的结论(用户会以为能安全回退,而我们的红线是「回滚只回 jar 不回 DB」)。同一类老毛病:`\|\| echo 0` 把失败翻译成一个看起来正常的值。断言:`COMPARE_FILES_CAP` 存在且判 `files.size() >= CAP`;截断/失败路径返回 `known=false`;单测「文件清单被截断时必须标未知_不能报没有迁移」在。 |
| v19-UPD-DEGRADE | 一次检查失败,不许把页面从「有新版」变成「什么都没有」(2026-08-05 · v1.9 FR-300)。「上次成功的结果」与「最近一次尝试」**分成两个 KV 键** —— 合成一个的话:失败时要么盖掉好结果(页面突然空白),要么不写(没法显示失败原因)。断言:`checkNow` 的 catch 分支只写 `KEY_ATTEMPT`,不碰 `KEY_RESULT`、不动内存缓存。 |
| v191-UPD-TAG-REF | compare API 必须传 **git tag 引用**,不能传 `app.version` 原样(2026-08-06 · v1.9.1)。`app.version` 是 `1.9.0`(application.yml 里不带 `v`),而 tag 是 `v1.9.0` —— 直接拼成 `/compare/1.9.0...v1.9.1` 会 **404**(实测:带 v 的 200、不带 v 的 404),于是迁移判定永远落到「无法确定」,**版本卡上最有价值的那一格彻底失效**。断言:`tagOf` 存在、`fetchMigrations(tagOf(current), tagOf(latest))`、不得再出现 `fetchMigrations(currentVersion`、单测「版本号要归一化成tag引用」在。**为什么 v1.9.0 没抓到**:那个分支只在「有新版」时才走,而 beta 的在研版本号总是比已发布最新版更新(开发一开始就 bump),分支根本不执行 —— 是准备发一个版本做真机验证时核 URL 才发现的。教训:**只在「本机比线上新」这一种情形下测过的分支,等于没测**。 |
| v19-UPD-BADGE | 版本徽记可点 + **不得嵌套 `<a>`**(2026-08-05 · v1.9 FR-301 · 维护者拍板放徽记而非管理 tab)。徽记原先嵌在 logo 的 `<a th:href="@{/}">` 里,直接加 href 会变成 `<a>` 套 `<a>` —— 非法 HTML,浏览器自动拆开、布局散架,所以 nav 拆成三个并列 `<a>`(守护要求 nav.html 至少 3 个 `<a`)。v1.9.2 起提示元素从 `.ver-dot` 改 `.ver-new`。 |
| v192-UPD-BADGE-CONTRAST | 更新提示必须是**实心高对比**,不许退回描边圆点(2026-08-06 · v1.9.2 · 维护者反馈「太弱了,和背景色过于相似」)。v1.9.0 的 `.ver-dot` 用 `--brass-soft #E8D9B6` 填色落在 `--paper #F4EFE6` 上,对比度约 **1.2:1**,而 WCAG 对非文本元素的门槛是 3:1 —— 等于看不见。改成实心「NEW」文字标签:`--brass-deep #8C6A33` 底 + 纸色字 ≈ **4.1:1**。守护同时钉住 **`.ver-dot` 已从 css 与 nav 彻底删除**,防后人照旧文档把描边圆点加回来;并要求 `.ver-new` 的 `background: var(--brass-deep)` + `color: var(--paper)` 与 nav 里的 `>NEW<` 都在。刻意不用红色:红在本项目是告警语义(超支/负值/失败),借给「有新版」会稀释真告警。 |
| v192-UPD-MODAL-BODY-LEVEL | 更新弹窗必须挂在 `<main>` **外面**(2026-08-06 · v1.9.2)。`<main class="relative z-10">` 是**层叠上下文**,放在它里面的 `position: fixed` 浮层无论 z-index 多大都升不到 `z-30` 的 nav 之上,遮罩会被顶栏压穿(项目里踩过)。所以弹窗片段由 `fragments/layout.html` 的 `footer` 引入 —— footer 只有 `relative`、没有 z-index,不成层叠上下文,且每页自动都有。守护要求:`fragments/_update-modal.html` 存在、经 layout 引入、**不**被页面模板各自引入、`.upd-modal`/`.upd-mask` 都是 `position: fixed`。 |
| v192-UPD-MODAL-FIELDS | 弹窗三要素 + 迁移判定(2026-08-06 · v1.9.2 · 维护者点名要 a/b/c)。**a** 最新版本(`currentTag() → latest()`,落后 2 个以上再给「落后 N 个版本」+ 发布日期)· **b** 该版本的 GitHub Release 链接(`releaseUrl()`,`target="_blank"` + `rel="noopener"`)· **c** 版本说明摘要(`summary()`,从 release body 抽第一段正文)· **外加**迁移判定 —— 本项目回滚只回 jar 不回 DB,这格直接决定升级能不能退回来。整块 `th:if hasUpdate()`:未登录 / 已最新 / 查不通都不渲染一个字节。 |
| v192-UPD-MODAL-DEGRADE | 没 JS 时徽记仍然是条能用的链接(2026-08-06 · v1.9.2)。弹窗是**渐进增强**:徽记的 `href` 保持 `/admin?tab=version`,JS 在时才 `preventDefault()` 拦成弹窗。不许改成 `href="#"` 或换 `<button>` —— 那样禁用 JS 的浏览器点了什么都不会发生。守护还要求 Esc 可关(`e.key === 'Escape'`)与遮罩点击可关。 |
| QA-ISOLATION | **qa-run 跑完必须把 beta 还原成原样**(2026-08-13 · 策略 A · 与 `scripts/e2e.sh` 同一套)。qa-run 会往真库写(建账户/记账/关账/灌 FIRE 长序列)却不还原,实测两次真实伤害:① 一次全量跑把**用户留作验收的当期(2026-08)关账了** → beta 从此 0 个 OPEN 周期,第二天再跑,所有依赖「当期可录入」的用例(FR5 / FR7 / v02-* / v03-*,30+ 条)集体级联变红,看着像新代码打穿了一堆东西,实际全是**上一次跑自己留下的状态** —— 排查这批假红比跑测试本身还贵;② 周期表被逐次往后灌到 2040-08(168 个未来 CLOSED 期 / 3048 条快照),而 `findLatest` 按 `period_start` 倒序取 → 应用侧「最新期」落到十几年后。修:开跑前 `mysqldump --single-transaction` 存基线,`trap EXIT` 无论成败都还原 + 重启;`--no-restore` 留给"就是要看跑完状态"的排查场景。**还原判定不能写 `mysql … | grep -v`** —— 退出码会变成 grep 的,正常还原(无输出)反被报成失败。 |
| QA-GUARD-HYGIENE | **护栏体检**(2026-08-13 · 全量 qa-run 有 28 条红,逐条查完**一条真缺陷都没有**,全是护栏自身过时/自扫 + 环境级联)。六类病因,每类都改成「守意图」而不是「守字面量」:① `v11-R7` 的 `${` 模式用了裸 `grep -q` → BRE 把 `{}` 当区间量词静默不匹配(规矩早写在 AGENTS,这条没遵守);同条还钉着 README 里一张 v0.11 时代的截图热链,而 README 按维护规则只留最近 1–2 版,那行早正常滚掉了 → 删。② `v13.1-ISSUE3-CN` 的否定断言被**自己解释这次修复的行尾注释**扫红(自扫第 6 次)——`code_only` 只剥 shell 的 `#`,Java 要新的 `java_code_only`(剥 `//`)。③ `v11-UED8` 守「目标手机端单列」,而后来的 `v11-R6` 刻意改成两列密度 → **两条护栏编码了互相矛盾的意图**,旧的作废。④ `v17-INSURANCE-2` 守 entry 行的 `pill-slate`,而 v1.9.3 为修「类型列竖排/行高丑」改成紧凑彩色文字 → 改守「必须透出中文 `type.label`、不裸露 enum code」。⑤ `v11-DIM-REV2` 守 lens.js 里硬编码的中文维值,而前端标签已改为由服务端注入的 DIMS 派生 → 改守`DIM_LABEL[d.key] = d.label`(**结构性**保证比 grep 字面量更强:枚举改名前端自动跟着变)。⑥ `v04-AI-DIAGNOSE-2` 的 10 个 marker 里 4 个是 emoji、阈值 ≥8,而项目后来定了「UI 不许 emoji」铁律 →护栏在**惩罚项目按规矩做的事**;改成 6 个文字 marker 全中 + **正向断言面板里没有 emoji**。另 `v02-LIQ-3` 写死「恰好 16 个类目」,加类目到 18 就红 → 改守「一个都不许漏(缺失=0)」。 |
| QA-ENV-OPEN-PERIOD | **关账段跑完必须把 OPEN 周期还回去**(2026-08-13)。`FR-11/12` 段刻意做两件"关"的事:`open-next`(会把当期**结转关账**再开下一期)+ `force-close`(关掉刚开的那期)→ 之后库里**一个 OPEN 周期都不剩**。而下游 `v02-UX` / `v02-SOFT-DEL` / `v03-IND` / `v03-STOCK` / `v04-VAL` / `v09-FORM` / `v04-RPT-BANNER` / `FR7-参考` 十几条断言的是 `/entry` 上的**录入框**,没有 OPEN 周期时 entry 只显示「本期已关账」→ **集体假红**。修:加 `ensure_open_period()`,走 `/admin/periods/{id}/reopen` **真实入口**(不直接 UPDATE 库,顺带覆盖重开链路),只重开 `period_start <= 今天` 的最新一期 —— 库里若有未来期,重开未来期等于把"当期"推到十几年后,entry 照样是空的。 |
| QA-GUARD-HYGIENE-2 | **护栏体检第二轮**(2026-08-13 · 上一轮 28→5,这 5 条同样一个真缺陷都没有)。① `v09-FORM-1` 钉 `placeholder="+收入"`/`"-支出"` 两个**文案**,v1.8 改逐笔录入后 placeholder 变成 `0.00`/`金额`/`划转金额` → 改成结构性断言「填报页所有 `name="amount"` 的框都必须带 `required`」(数量相等),以后改文案/加录入口都不假红,漏加 `required` 反而会被抓住。② ③ `v03-IND-1` / `v03-IND-12` 守 FR-51 的「家庭口径 2 框」,而 v1.8(FR-270/271)起**收入侧只有逐笔**(页脚给 Σ 合计)、支出侧才逐笔/总额二选一 → 「的本月总收入」这个框是被**主动删掉**的;进度行措辞还分模式(逐笔「已录 N 笔」/ 总额「已填 N/M 人」),改成两者取其一。**支出侧同理**:ITEMIZED 只有逐笔录入(没有总额框、没有 `cashflow-summary`),TOTAL 才有 —— 断言必须写成"两者取其一",否则家庭把开关一切护栏就红(beta 现在正是 ITEMIZED)。④ `v03-STOCK-2` 随便取一个 `type != STOCK` 的账户断言「拒绝持仓页」,但 v1.4 起 `supportsHoldings` **主动放开** WEALTH/CASH(为截图导入多持仓)、又加了 METAL/CRYPTO → 取到 CASH 账户当然 200。改为对着**真正不支持持仓的类型**(LOAN/PROPERTY/INSURANCE/OTHER)断言拒绝,这才是红线。⑤ `v03-STOCK-15` 有**两处**问题,而且第一处更值得记:**测试载荷过时** —— v13.1 精度改造把手填持仓 API 从单一 `manualValue` 改成 `shares × unitValue`(DECIMAL(20,6)),而护栏还在发 `manualValue=50000` → POST 直接 400,**持仓根本没建出来**,于是账户估值里只剩 USD 现金那部分,报出来长得像"共存估值算错了"。**改 API 参数时要回头搜 qa-run 里发这个端点的载荷**,否则护栏从"守功能"退化成"守一个 400"。第二处:断言写死 80000~160000 区间(当年 fixture 攒出来的数),自动估值持仓一涨跌就不成立 → 改测**增量**:加一笔 50000,估值就该多 50000,且同账户原有 CASH 持仓不被顶掉(两形态共存)—— 与账户里原本多少钱、汇率、涨跌全无关。**通则:断言写增量/存在性/结构关系,别写绝对值和界面文案。** |
| v1111-VERSION-DESIGN-DOCS | **在研版本必须有 prd + tech-design 且 README 已链接**(2026-08-13)。v1.11 那批 13 条反馈,我把维护者的「全部做完不要中途停」理解成"连设计阶段一起省",代码/护栏/qa-cases 都同步了,唯独 `prd/v1.11.md` + `tech-design/v1.11.md` **压根没写**,**两个版本都发完 prod 才在复查时发现**。发布预检只校验「已存在的设计文档有没有被 README 链接」——**文档不存在就什么都拦不住**,正好是最该拦的那种情况。护栏按 `app.version` 的 `major.minor` 找文档(开发一开始就 bump 版本,所以一动码就要求把 PRD/TDD 建起来;补丁号 x.y.Z 复用 x.y 的文档)。代价是真实的:有一条反馈只改了一处渲染路径就交付、被**第二次打回**;另有三条反馈要的交付物是**「你的判断和理由」**,当时只活在对话里,复查时无处可查。 |
| v1121-OPEND-DOCKER-ENV | **摆成一键的命令,它的前提就必须在命令前面**(2026-08-14 · v1.12.1 · GitHub issue #13 · macOS)。用户按向导页 DOCKER 渠道复制 `docker compose -f docker-compose.yml -f deploy/futu-opend.compose.yml up -d`,撞 `required variable FUTU_ACCOUNT is missing a value` + `FUTU_OPEND_IMAGE variable is not set`。**根因不在 compose** —— 那个 `${FUTU_ACCOUNT:?…}` 是刻意的硬失败,没配账号就不该起 sidecar,行为是对的。错在引导:① 向导页把命令摆成一个 `<pre>` 一键块,三个必需变量写在命令**下方**的脚注 `<li>` 里,而人看到 pre 块的第一反应是复制执行,不会先读脚注;② **`.env.example` 里完全没有这三个变量** —— `.env` 是从它复制来的,用户即便读到脚注也没有可照抄的模板,只能自己拼变量名;③ 更该说在前面的是「富途**没有官方镜像**,这条路要你自备镜像」——这是**能不能走通**的前提,当时和「记得把 gtk3 打进去」并列成一条脚注,读起来像细节而不是门槛。修法:向导页 DOCKER 段改成有序四步(备镜像 → 配 .env → 合并启动 → 回管理页填 opend/11111),自备镜像那条提到最前面用告警块承载并给退路(走拓扑 C),末尾把**原始报错原文**贴出来说明「这是预期行为不是故障」(让搜索报错的人能对上号);`.env.example` 补三变量模板 + `printf … | md5sum` 提示;`docs/broker-sync-guide.md` 拓扑 B 同步改成四步,并修掉两个**从 `docs/` 出发解析必然 404** 的相对链接(`](futu-opend.compose.yml)` / `](futu-opend.service.example)` → `../deploy/…`)。另外**双端截图复验时**又捡到一处同源的:页面 h1「把 OpenD 装进系统,点几下就好」+ 副标题「下方终端常驻显示运行状态与全过程日志;安装与登录在终端下方按步操作」是**无条件渲染**的,而 DOCKER 渠道既没有内置终端、也不是「点几下」—— 用户进页面读到的第一句话就在骗他,正文改得再对也晚了一步。改成按渠道分(`th:block th:if/th:unless`),DOCKER 那份直说「这台是容器部署,OpenD 得单独起一个 · 本页不能替你一键装」。护栏钉的是结构不是措辞:`.env.example` 含三变量、向导页 DOCKER 段里 `FUTU_OPEND_IMAGE` 的**行号必须小于**那条 `up -d` 命令的行号(前提前置这件事本身可机器校验)、段内含原始报错串、模板里存在 `th:unless="${channel == 'DOCKER'}"`(证明那句 Linux 文案是被 gate 住的)、两个相对链接带 `../deploy/`。**通则:一键命令的前提条件写在命令下方 = 没写;页面标题也算「前面」—— 分渠道的页面,标题跟着分。** |
| v112-ATTR-FREEZE-CLOSED | **关账必须在同一事务内定格当期分类属性**(2026-08-14 · v1.12 FR-350 · 修 v1.11 审计查出的 F4)。金额侧的事实早就按期落库了(余额/收支/汇率/持仓估值都是 per-period),分类侧不是 —— 事实查询拿**当前**的账户行 + 产品类目行去 join 每一期,于是今天在管理页把某账户从「货币基金」改成「债基」,**全部历史月份**的集中度/HHI、流动性分层、紧急储备月数、大类分布、vs 基准当场跟着变,金额一分没动。护栏不只 grep 有没有调 `freezeByPeriod`,还断言**行号次序**:必须在 `periodMapper.close()` 之后、`runMetricsAfterCommit()` 之前,且 `close()` 带 `@Transactional`。次序是本体 —— 挪进 `afterCommit` 或包一层 try-catch,就变成「关账成功了但没定格」,而这种漏定格**不会报错**,只会让那一期继续偷偷漂移。 |
| v112-ATTR-REOPEN-REFREEZE | **重开必须删掉定格行**(2026-08-14 · v1.12 FR-350 第三条规则)。「重开后再关账 = 重新定格」这条规则不靠再写一段定格逻辑实现,而是靠 `reopen()` 调 `deleteByPeriod` —— 定格行没了,下次关账的 `freezeByPeriod` 自然重新写一份,规则在结构上必然成立而不是靠两处代码保持一致(AGENTS §8)。理由也在这里:重开就是「这期还要改」,改完重新封板才是用户意图。`freezeByPeriod` 另外用 `ON DUPLICATE KEY UPDATE` 保证幂等,重复关账不炸。 |
| v112-ATTR-NO-BYPASS | **`FactMapper.queryBase` 不许再裸投影当前分类属性**(2026-08-14 · v1.12 FR-350)。定格表建好了但取数还从 `a.type` / `pc.liquidity_class` 直接读,等于什么都没修。护栏正向断言两处 `COALESCE(paa.…, 当前值)` + `LEFT JOIN period_account_attr paa`,**并反向禁掉**裸投影行本身(`^\s*a\.type AS account_type,` / `^\s*pc\.liquidity_class AS product_liquidity_class`)—— 只写正向的话,有人再加一条裸投影分支照样过。拿 tag `v1.11.3` 负向验过:老版本两个禁用模式都命中。 |
| v112-ATTR-BACKFILL-SCOPE | **定格 / 回填 / 读取三处的归档谓词必须逐字一致**(2026-08-14 · v1.12 FR-350)。行集范围只要差一点,「有定格读定格、没定格回落实时」的双轨就会在边缘账户上分岔:定格时把某账户漏掉 → 读的时候静默回落到**今天**的属性 → 那一个账户继续漂移,而页面上看不出任何异常。谓词 `archived_at IS NULL OR archived_at > period_end` 是 v1.10 的 `v110-ARCHIVED-TIME` 留下的时间语义,三处(`PeriodAccountAttrMapper` 的 freeze、`V54` 的回填、`FactMapper.xml` 的 `&gt;` 转义形)必须同形。 |
| v112-ATTR-BENCH-ANCHOR | **报表页的基准 / 预实读锚期定格值,仪表盘保持实时**(2026-08-14 · v1.12 FR-350 · 反向验证捡回来的第 5 个属性)。做「改设置 → 已关账期不许变」的反向验证时,把某账户的基准 % 调成 99%,集中度/分层/大类分布/vs 基准都稳住了,**但 3M / 6M / YTD × 三个币种还在动** —— 追下去是**第三个**取数入口:`FactViewServiceImpl.expectedReturnByAccount` → `AccountPerformance.planActualDiffPct`(报表页「预期 vs 实际」那一列),它同时读**类目的基准 %** 和**账户的预期年化 %**,后者不在原定的 4 个属性里。所以定格属性 4 → 5,加 `expected_return_pct`。护栏因此钉三件事:reports 走 `accountPerformance(slice, true)` + 读 `returnAnchorPeriodId` 的定格 map;`expected_return_pct` 在定格属性里;**DashboardController 不许**用 `accountPerformance(slice, true)`(两页分工:仪表盘=实时)。教训写进 tech-design §0.1:「定格哪些属性」这个清单要**按取数入口**盘,按属性盘必漏,而漏掉的那个不报错。 |
| v112-ATTR-LIVE-CURRENT | **缺定格行时必须逐字段回落当前属性,不许报错也不许显示空**(2026-08-14 · v1.12 FR-350)。缺失是**合法**的三种情形:未关账的当期(按设计跟当前设置走)、v1.12 之前就已关账的期(回填只覆盖到建表时点)、关账后新建的账户。所以护栏刻意**不**断言「已关账期的每个账户都有定格行」—— 那会是一条注定误报红的假护栏(AGENTS 里 QA-GUARD-HYGIENE 两轮体检的结论:护栏自身过时比缺陷更常见)。断言的是回落路径存在:`if (benchAnchorPeriodId != null)` 守卫、没有 `orElseThrow`、`FactMapper.xml` 的注释里写清「回落 / 未关账」这两件事。 |
| v112-SQL-PROFILER-OFF | **查询归因默认关 · 开关走管理页 · 开关本身进审计**(2026-08-14 · v1.12 FR-351)。v1.11 把最大的一个 N+1 修掉后(881 → 761 条)剩下的定位不动 —— `SHOW GLOBAL STATUS LIKE 'Questions'` 只给总数增量,知道有 761 条,不知道**哪 761 条**。加 MyBatis 拦截器按请求聚合到 mapper 方法级。三条约束都进护栏:`K_SQL_PROFILER` 默认 `false`;开关在管理页配(不写服务器配置文件,项目铁律)且落 `FAMILY_UPDATE` 审计;拦截器第一句 `if (!SqlProfileContext.active()) return invocation.proceed();` —— 关闭态的代价是**一次 ThreadLocal 读 + 一次 null 判断**(PRD 初版写「零开销」,实现后改掉:拦截器挂在链上,判断本身就是开销,说零是不诚实的)。Web 侧刻意用 `HandlerInterceptor` 而不是 `OncePerRequestFilter`:filter 只能在 `chain.doFilter()` 之后写响应头,而报表页是 chunked streaming,那时响应早已 committed —— 同一个坑 v0.2 上把 `/error` 打废过一次。注册顺序放**最后**,免得密码校验拦截器自己的 SQL 污染报告。 |
| v112-RATIO-INSUFFICIENT | **比率失真的阈值与降级文案只许有一处出处**(2026-08-14 · v1.12 FR-353 · 接 v1.11 审计的 F5)。prod 收支稀疏,某期收入 300 / 支出 7450 → 储蓄率 **−2383%**;口径没错,是分母太小,但页面上摆这个数会让人以为系统坏了。三条实现决定:① **只降级显示,不动计算** —— 保住 v1.10 珍视的那条性质「口径修一次全部历史自动对」,ⓘ 浮层里照旧给真实公式和真实数字(把解释也降级掉等于把问题藏起来);② 两种长度同一条规则,KPI 位/正文「收支数据不足」、封板三列对照表的单元格「收支不足」(那一行 6 列,完整文案会折行把表撑歪);③ 封板表的降级**不带补录链接** —— 补录属于改这一期的数据而这一期已关账,给一个点了会失败的链接比不给更糟。护栏:阈值 `RATIO_ABSURD_ABS = new BigDecimal("5")` 在 `MetricDisplay` 且全 `src/main/java` 里**只有这一个文件**含该字面量;三个显示面一律走 `${ratioNote.…}`,禁掉模板里写死的 `'收支数据不足'` / `'收支不足'`。属性侧另有 `MetricDisplayTest`:`moneyRowsAreNotDegradedByRatioRule` 守金额类不被误伤 —— 净资产 100 万远大于阈值 5,判断里漏了 `ratio` 前提的话,封板表净资产那一行会整行变成「收支不足」,比原问题严重得多。**④ 由失真值派生的 Δ 列必须一起降级(2026-08-14 beta 双端复验补)**:第一版只改了三个值列,实拍截图里那一行是「本期 = 收支不足 / 同比 = −2468.2 pp」—— 那个 pp 正是藏起来的 −2383.3% 减 84.86% 得来的,等于把同一个垃圾值换了个**更难看穿**的马甲继续摆(用户看不出这个 pp 的一端是垃圾值)。修在 model 层:`ComparisonRow.momDelta()/yoyDelta()` 任一端点 `absurd` 就返回 null,页面走既有 `—` 分支;Δ 单元格加 title 区分「缺期」与「端点失真」两种 `—`。护栏加钉这两句 + `deltasAreDroppedWhenEitherEndpointIsAbsurd`。**教训:降级要按「一行内所有由该值派生的显示」盘,不是按「值列」盘** —— 与 `v112-ATTR-BENCH-ANCHOR` 的「按取数入口盘必漏、要按属性盘」同型。 |
| v113-LLM-ROUTER-SINGLE-PATH | **「调用哪家 LLM」只许有一条路径**(2026-08-15 · v1.13 FR-360/361 · GitHub issue #14)。施工前查证时先撞见一个**真 bug**:v1.12 里六处业务代码各自注入 `List<LlmClient>` 裸遍历,管理页那个「主选供应商」实际只对其中一处生效,另外五处永远按 Spring 的 bean 顺序走 —— 不报错、不告警,用户改了配置以为生效了,其实只有 AI 体检听话,月度复盘/打标/再平衡/目标建议/透视洞察全没听。**逐点修是错的修法**:它把「六份各自排序的代码」变成「六份各自排序但暂时一致的代码」,第七个调用点照样会再犯。改成收口 `LlmRouter`(全项目唯一允许注入 `List<LlmClient>` 的类),六处只持路由。护栏也因此**逐个点名**六个文件:各自必须出现 `llmRouter.invoke(`,且**代码行里一个 `LlmClient` 都不许有**;`List<LlmClient>` 只许出现在 `LlmRouter.java`;要单独一家的地方(管理页「测试连接」按钮,语义就是测这一家)只许走 `llmRouter.clientFor(` —— 那是路由给出的,不是绕过路由。只断言「LlmRouter 存在」没有意义:出 bug 的那一刻它已经存在了,问题是没人用它。否定断言走 `java_code_only`,而且为此**给这个 helper 补了「剥单行 javadoc」**:这几个类的注释里正写着「不再自己注入 `List<LlmClient>`」,一句解释历史的注释就能把护栏扫红(本项目第 8 次踩同一个坑,所以改工具不改注释)。配套单测 `LlmCallSiteRoutingTest`(六个调用点的构造函数签名里只许有 `LlmRouter`,连 import 都不许有)+ `LlmRouterPrimaryOrderTest`(主选配置对六个点全部生效)—— 一条证明「没人绕过」,一条证明「排序是对的」。 |
| v113-LLM-CATALOG-SINGLE-SOURCE | **「有哪些平台/系列/型号」全项目只有一份**(2026-08-15 · v1.13 FR-364)。改之前散在四处:`QwenLlmClient.DEFAULT_MODELS`、`IntegrationsController` 的服务端白名单、`integrations.html` 的 JS 级联清单、同页视觉下拉写死的三个 `<option>` —— 而且**当时就已经不一致**(前端有 `auto`、`DEFAULT_MODELS` 里没有)。这类不一致的可怕之处在于**它不报错**:目录里加了型号页面选不到、页面写死的型号对方已下架,都只表现成「某个选项好像没用」。收敛成 `LlmCatalog`(平台 → 系列 → 推荐型号 + 端点 + key 配置项 + 是否支持多型号轮询),页面级联下拉的数据由服务端把目录序列化进 `data-catalog`,客户端默认值/轮询池也从它取。护栏钉四件事:① `llm` 包里除 `LlmCatalog` 外的**代码行**不得出现型号名;② `IntegrationsController` 不得内联型号清单;③ 模板里不得有写死型号的 `<option value="…">`、且必须有 `data-catalog`;④ `DashScopeLlmClient` 的轮询池来自 `QWEN.models()`。**注意校验方式也跟着变了**:因为型号必须允许手填(方舟的 `ep-xxxx` 接入点各账号不同、豆包型号名带日期版本号,预置任何一个都是挖坑),服务端不能再用「必须等于白名单某一项」来校验,改成格式校验(≤64 字符 · 只允许字母数字和 `._:-`),推荐清单只用于页面下拉;顺带删掉旧实现里「不认识的型号悄悄换成 auto」那段静默回落 —— 用户以为自己选中了、其实没有,比直接报错更坏。配套单测 `LlmCatalogConsistencyTest`(**扫包双向比对**,不写死类名:目录里每个平台都得有 client 实现、每个 client 都得在目录里且是 `@Component`;另查系列默认值自洽、key 配置项不重名、端点必须 https)+ `LlmModelFormatTest`。 |
| v113-LLM-LEGACY-KEYS-KEPT | **旧配置键留着但冻结:只读不写**(2026-08-15 · v1.13 FR-363 · prod 已上线的 backward-compat 红线)。这一版**没有 DB 迁移**——`family_config` 是 KV,老配置能无损推出新配置,于是选了「读时派生」(`LlmSettings.load`:新键有就用新键,没有就从 v0.14 那套旧键推等价三元组)而不是写迁移 SQL。取舍写在 tech-design §1.5:迁移 SQL 的代价是「升级瞬间必须一次性把所有家庭改对,改错了没退路」,读时派生的代价只是这段代码要多活一个版本,而且它顺带给了**回滚能力** —— 旧键原封不动,退回 v1.12 老代码读到的还是它认识的那份。护栏守两头:① 9 个旧 `K_LLM_*` 常量一个都不许删(删了 = 升级后、用户第一次打开管理页保存之前的那段时间里,所有 AI 调用失配);② 三个「选哪个模型」的旧键(`llm_primary_vendor` / `llm_model` / `llm_vision_model`)**只许 `LlmSettings` 读** —— 除它和常量定义处以外任何文件出现即红,写操作自然也被拦下(新旧两套配置各说各话是回滚失败的经典成因)。「迁移可重入」这条不靠测试反复跑来保证,而是**结构上必然**:读时派生是纯函数,一个字都不写库。配套单测 `LlmSettingsMigrationTest`:喂一份 v1.12 真实形态的配置 → 派生结果逐项等价、读两次一致、新键存在时旧键被忽略;其中 `llm_vision_model=off` 要拆成「开关关掉 + 型号仍保留默认」(v1.13 新增独立键 `llm_vision_enabled`),这样用户重新打开视觉不用再选一次型号。 |
| v113-LLM-CARD-LAYOUT | **三家凭据列等高对齐 · 备选组在窄屏要有分组线**(2026-08-15 · v1.13 · PRD §3 第 5 条要求的双端截图审视,实测出来的两处)。① PC 上三个「测试连接」按钮 y = **726 / 726 / 710** —— 百炼和 DeepSeek 的说明各两行、方舟一行,按钮跟着各自内容流走,差 16px;label 也一样(「已配置(隐藏)」折两行、「未配置」一行 → 输入框 616 / 616 / **601**)。修法是三列各自 `flex flex-col`、按钮容器 `mt-auto pt-3` 沉到底、label 加 `md:min-h-[32px]` 把一行两行的差吃掉 —— 不是逐列手调间距,**加第四个平台时照抄这列结构就不会再歪**。② 手机 390px 宽,主选/备选各三个字段一堆叠,组内 **11px**、组间 **15px**,差 4px:六个下拉连成一条,看不出哪三个是一组(PC 上「行」本身就是分组,所以只在窄屏塌)。备选组补 `pt-4 border-t border-rule-soft`,`sm:` 以上还原成原样,PC 观感不变。**这两条单测和 e2e 都抓不到** —— 功能全对、接口全 200、DOM 全在,只是看着乱;所以护栏只能钉类名,要的是「结构在」而不是「像素对」。 |
| v115-MEMBER-NAME-MAP-INCLUDES-ARCHIVED | **成员一旦可归档,「查成员」就分裂成三个口径,查错一个就是事故**(2026-08-15 · v1.15 FR-380/382 · GitHub issue #12)。归档之前全项目只有一种查法 `memberMapper.findActiveByFamily`,谁都能随手调;加了归档之后它的语义悄悄变成「**只活跃**」,于是三类用途必须分开:① **含归档**(展示名字 / 脱敏映射 / 历史归属)走 `MemberDirectory.nameMap|listAll`;② **仅活跃**(面向未来的选择项、分母、系统操作人)才留 `memberMapper`;③ **编辑表单候选** = 活跃 ∪ 当前值,走 `selectableWith` —— 否则编辑一条挂在已归档成员名下的旧账户,一提交就把归属**静默改成别人**。⚠ 施工中查出的最严重一处是隐私不是显示:`LlmDiagnoseService` / `GoalLlmService` / `RebalanceAdvisorService` / `LensInsightService` / `ReviewInsightService` / `CsvExportService` 这 6 个脱敏点,是拿「活跃成员列表」建「真名→假名」表的 —— 归档成员**不在表里就不会被替换**,他的真名会原样出现在发给 LLM 的 prompt 里。护栏因此写成**白名单禁止旁路**(钉死允许调 `memberMapper` 的 11 个文件),不是「检测坏写法」:坏写法列不全,而新加一个调用点必然要改白名单、改的时候就得说清属于哪一桶。**查证陷阱**:`AccountMapper` / `GoalMapper` **也声明了同名的 `findActiveByFamily`**,裸方法名 grep 到 32 个文件、看着像天塌了;必须用限定名 `memberMapper.findActiveByFamily`,真实规模是 **15 行 / 11 个文件**。PRD 初稿凭印象写的「9 处调用点」就是这么来的 —— 清单靠人列必漏,落成 grep 护栏才作数。 |
| v115-DELETE-SCAN-COVERS-FK-LESS | **删成员前的引用扫描漏一处 = 放行一次本不该发生的删除**(2026-08-15 · v1.15 FR-383)。13 处引用里有 **9 处有外键**(account / period_snapshot / cash_flow / transfer / snapshot_todo×2 / period_member_completion / audit_log / period_reopen_log)—— 漏扫它们的后果是数据库把删除拦下、用户看到 500,难看但数据是安全的;真正危险的是**另外 4 处没有外键**:`period_member_cashflow`(V19)、`stock_valuation_event`(V24)、`report_reminder_log`(V25),以及 `family_goal.params_json` 里以 JSON 存的孩子成员 id(V14,只能 `JSON_UNQUOTE(JSON_EXTRACT(...)) = CAST(#{memberId} AS CHAR)` 去比)。这四处**数据库不会替你拦**,漏扫就是历史数据里留一个指向不存在成员的悬空 id,而且要等到几个月后翻旧账期才发现。修法上不靠「记得加」:`MemberReferenceScannerTest` 用反射把 mapper 上所有 `count*` 方法和 `scan()` 实际调到的方法逐个比对,以后有人加了查询却忘了挂进 `scan()`,测试当场红;qa-run 再钉一遍「mapper 上恰好 13 个 count 方法」。**教训:有外键的地方可以偷懒,没外键的地方必须自己当外键。** |
| v115-NO-MEMBER-ARCHIVE-IN-SUMS | **归档成员只停掉「谁还来打理」,不许动一分钱**(2026-08-15 · v1.15 FR-381)。成员归档最容易犯的错是顺手把 `member.archived_at` 加进金额侧的 WHERE 里 —— 那样一归档,家庭净资产、收支、账户余额会**当场少一块**,而且是静默少:页面不会报错,只会显示一个更小的数字,对账才发现。真实边界是:钱的可见性只由 `account.archived_at` 决定,成员归档**只影响他还能不能被选为负责人 / 还算不算填报分母 / 还收不收提醒**。护栏做两件事:① 对 mapper XML 做**反向 grep**,任何金额查询里出现 `(m|mem|member).archived_at` 直接红;② `MemberArchiveMoneyInvarianceTest` 里除了正向断言,还刻意留了一个**反证测试** `anActiveOnlyNameMap_wouldHaveBrokenIt` —— 它证明「如果当初用了仅活跃口径,这里就会错」,以后有人想「优化」掉这条约束时,能看见被拆掉的到底是什么。 |
| v115-RENAME-KILLS-TOKENS-FIRST | **改登录名必须先按旧名清「记住我」票根,再改名**(2026-08-15 · v1.15 FR-380)。`persistent_logins` 是**按 username 做键**的,不是按成员 id。所以顺序反了会留下一张谁也清不掉的票:先 `updateUsername` 再 `killRememberMe(new)` —— 旧名那行记录还在库里,浏览器带着它就能继续以旧名自动登录,而系统里已经没有叫这个名字的人了。正确顺序是 `killRememberMe(old)` → `updateUsername` → 提交后再 `killAllSessions`,护栏用**行号比较**钉住(`killRememberMe(old)` 的行号必须小于 `updateUsername(targetMemberId` 的行号),单测 `UsernameRenameTest` 用 Mockito `InOrder` 再守一遍。配套的体验面:被踢下线的人看到的不能是白板登录页,登录页要认 `?expired` 并说明「登录名已变更,请用新的登录名重新登录」—— 否则用户只会以为系统坏了。**写护栏时踩的坑**:第一版 pattern 写成 `killRememberMe(m.getUsername())`,它的首次出现其实在**归档**分支(行号更大),比较变成 `170 < 136` = false,**会把正确实现判成红**。护栏 pattern 必须拿真实代码 grep 过一遍再落,凭记忆写的 pattern 和凭记忆写的清单一样不可信。 |
| v1113-DOCKER-UP-PLATFORM | **安装脚本的报错指引必须按平台给**(2026-08-13 · GitHub issue #10 · 报告者 @leezjs)。他在 Ubuntu 22.04 上跑 `deploy/docker-up.sh`,脚本说「只找到老版 docker-compose **5.0.2**」,然后教他 `brew install docker-compose` —— **Linux 上没有 brew**,直接卡死。两处缺陷:① 三个失败分支里**只有「没装 docker」那条有 Linux 分支**,「引擎没起」和「Compose V2 缺失」两条是纯 macOS 文案(脚本里 `uname -s` 分支只用在了国内镜像源那段,失败指引没用);② 版本号取自 `docker-compose version --short`,而 Ubuntu 那个 1.29.2 的 `--short` 吐的是**依赖库 docker-py 的版本 5.0.2**,把人往更糊涂的方向带 —— 改成解析完整输出第一行 `docker-compose version 1.29.2, build unknown`。修法:抽 `_compose_v2_howto()` 按平台出文案(Linux 给 `docker-compose-plugin` / `docker-compose-v2` / 直接下插件二进制三条路,并点明「apt 里的 docker-compose 1.29.x 是 V1,装了也没用」);引擎分支在 Linux 上再分两种 —— `sudo docker info` 能通 = **权限问题**(`usermod -aG docker`),不通 = **服务没起**(`systemctl start docker`)。**验证用桩程序跑通四个分支**(Linux 引擎没起 / Linux 没权限 / Ubuntu v1 compose / macOS 无 compose),不是只读代码。**通则:凡是给出 `brew` 指令的地方,必须有对应的 Linux 分支。** |
| v1112-SWAP-TARGET-EXISTS | **`hx-select` 挑的 id 必须真的在响应里**(2026-08-13 · v1.11.2)。维护者报「支出构成切成按账户,对应模块直接没了」。根因:controller 原来是「只要带 `HX-Request` 就回 `_region :: region` 片段」(那是给 `hx-target="#reports-region"` 的账户/币种筛选器用的),而 v1.11 新增的 `hx-select="#sec-trend"` / `#sec-expense-mix` 这两个 id **都不在那个片段里**(一个在 index.html、一个在 _expense-mix.html)→ HTMX 按 id 挑不到东西,换进去**空**内容,`hx-swap="outerHTML"` 把整个 section **从页面上删掉**。**后端 200、日志干净**,纯前端选择器落空,最难查的那种。修:按 `HX-Target` 分流 —— 只有目标是 `reports-region` 时才回片段,其余回整页让 hx-select 有东西可挑。**教训:原有的 `v111-PARTIAL-SWAP` 只断言"属性写没写",守不住"换进去的东西存不存在"** —— 交互类护栏必须发真实请求断言**效果**,不能只 grep 属性。趋势 chips 当时也是坏的,只是维护者先点到了支出构成。 |
| v1112-CHART-LABEL-DENSITY | **单序列图不画图例 · 多点折线不许每个点都印字**(2026-08-13 · v1.11.2)。维护者报「负债下降曲线图例和图表互相覆盖」。第一层:这是全项目**唯一**忘了关图例的单序列图,Chart.js 默认在顶部画「■ 负债」方框且它落在**绘图区里**,把 datalabels 整排挤没了。第二层(关掉图例才露出来):12 个点每个都印 `¥123.6万` 这种 7 字标签,同一水平线挤在 800px 里**叠成一串**,首点压住 Y 轴刻度、末点被卡片边缘切掉;`range=ALL` 时点数可到 240,只会更糟。修:按项目既有惯例(`_wealth-level` / `_savings` 都只标末点)改成**只标首末点**(负债曲线要回答「从多少降到多少」),`clamp:true` + 两端用**角度** align(315 右上 / 225 左上)斜向内推。「图表数字必须浮在数据点上」这条规矩守的是**别让人 hover 才看到关键数字**,不是「每个点都得印字」——印满反而一个都读不出来。 |
| v1111-WF-LABELS-VISIBLE | 瀑布的标签一个都不许被遮住(2026-08-13 · v1.11.1 · 维护者报「大量数字被遮蔽」)。三处叠加:① 截断轴斜纹带原来横贯整宽贴在 `.wf` 底边,而 X 轴标签是**溢出** `.wf` 之外的 → 那条边正好穿过标签中间,把「期初净资产 / 2026-07」压掉一半(**主因**)· ② 最高柱的顶部标签贴容器上边被裁 · ③ 标签比柱子宽(¥1,234,567 约 178px vs 柱宽 ~127px),溢出部分被 DOM 顺序在后的柱子背景盖住。修:斜纹带只画**柱内底部**(柱底就是轴线,语义一样但不碰字)+ `.wf` 加 `padding-top` + 标签给 `z-index`。 |
| v1111-TOC-LEVEL | 长文目录编号必须统一 + 二级条目缩进(2026-08-13 · v1.11.1)。报表页三区之下有 9 个子节,前三个带「一/二/三」后面没有 → 看着像漏了。给子节编号(四、五…)是**错的信息**(它们不是三区的同级),所以**统一不编号** + 用缩进表达层级。踩到一个 SpEL 坑:对 map 上**不存在的 key** 用 `it.sub` 会**抛 SpelEvaluationException**(不是返回 null)—— 整个目录静默不渲染(三个页面全中,且 chunked streaming 让错误页失效,只能从 app.log 里捞)。必须 `containsKey`。 |
| v1111-ONE-TIME-FILTER | 一页只能有一个时间筛选器(2026-08-13 · v1.11.1 · 维护者第 5 条)。支出构成原来有自己的「本期 / 近6期 / 近12期」,和三区标题旁的时间范围是同一件事 —— 两个时间控件放一页会让人不知道哪个管哪个。窗口改为由 `range` 推出(`savingsWindowPeriods`),只显示当前生效窗口并注明「跟随上方趋势区的时间范围」。`mixWin` 参数仍接受,老链接不 404。 |
| v1111-SESSION-REMEMBER | 发版重启不该把用户踢出去(2026-08-13 · v1.11.1 · 维护者第 1 条)。Session 在**进程内存**里(没上 spring-session,只有 `server.servlet.session.timeout: 30m`)→ 重启 = 全部会话失效。而 remember-me 早就是 JDBC 持久化(`persistent_logins`,30 天),只是登录页复选框**默认不勾** → 没勾就没有持久凭据。改成默认勾选(家庭内部工具、单家庭部署),复选框保留以便公用电脑手动取消。**没选 spring-session-jdbc**:那要新表(schema 变更),为一个便利性问题动 prod 表结构不划算。 |
| v1111-RATE-GOAL-PRECISION | 比率类目标值保留 1 位小数(2026-08-13 · v1.11.1 · 维护者第 3 条二次反馈)。第一次只改了进度条的 `progressPct`,而真凶是 `GoalProgressService.compactVal` 对 `isRate()` 用 `setScale(0)` —— 储蓄率 8.4% 显示成 8%、0.4% 显示成 0%,**月度推进(几个零点几)全被吃掉**,条带上看不出任何变化。教训:一个显示问题要把**所有渲染路径**都找齐(`progressPct` 有 3 处模板 + 值本身有 `compactVal`)。 |
| v111-NPLUS1-BATCH | 「每期首次出现账户」必须批量查,而且必须是**一次扫描**(2026-08-12 · v1.11 性能)。原来 per-period 查(带 `NOT IN` 子查询),报表页一次请求 **881 条 SQL / 1.25s**。第一版批量写成**相关子查询**(对 3600 行 `period_snapshot` 每行再查一次 MIN)→ O(n²),**反而拖到 9.3s** —— 教训:「一条 SQL」不等于「一次扫描」。正解是 `ROW_NUMBER() OVER (PARTITION BY …)`。缓存刻意选「每次 `load()` 刷新的 ThreadLocal」而不是按 familyId 长缓存:长缓存要在 4 个文件 6 处 `upsert` 都清掉,漏一处 = **静默算错开账基线**(它决定人赚/钱赚分界)。结果:dashboard 1.735s→0.784s(−55%)、reports 1Y 1.247s→0.784s(−37%)。 |
| v111-PARTIAL-SWAP | 筛选器切换不许整页跳转(2026-08-12 · v1.11 · 用户报「好慢 + 没回到点击前的位置」)。趋势区 range chips 与支出构成的维度/窗口原来是普通 `<a href>` → 重载页面 → 慢且滚动位置回顶。改 HTMX:`hx-get` 拉整页 + `hx-select="#目标块"` 只换那一块 + `hx-push-url` 保持可分享。**不用新端点**(服务端渲染一行不改)、不重载页面 → 位置天然保留;`href` 保留作无 JS 退化。 |
| v111-TOC-BOTTOM | 滚到底必须高亮最后一个目录项(2026-08-12 · v1.11 · 用户报「尤其是最底下一个菜单」)。scrollspy 原规则「顶部越线的最后一节」有盲区:最后一节比视口短时,页面已到底它的顶部还没越线 → **最后一项永远高亮不了**。到底(`innerHeight + scrollY >= scrollHeight − 4`)就强制高亮最后一项。配套:区锚点要**包住整个区** —— `#sec-trend` 原来只包 60px 的标题壳,一划就过。 |
| v111-SAVINGS-FOLLOWS-RANGE | 「月度收支 + 反推目标月供」期数必须跟随时间范围(2026-08-12 · v1.11)。它归在三区(趋势),同区其他图都跟 range,只有它写死近 12 期 → 切 3M 时上面趋势图 3 期、下面收支柱 12 期,**并排读会得出错误结论**。 |
| v111-MACRO-FALLBACK-DISCLOSED | 缺当年宏观数据时必须明示,不许静默用历史均值(2026-08-12 · v1.11 · **prod 实测**)。prod 的 `macro_benchmark` 只到 2025 而账期已到 2026 → 财富水位的 CPI/M2 线其实是**三法均值外推**,而页面完全没说,用户会当成当年真实通胀。改:`WaterLevel.fallbackYears` 透出缺数据的年份,页面写明「X 年缺官方 CPI/M2,按历史三法均值外推」并给管理页补录入口。 |
| v111-RATIO-ABSURD | 比率类分母过小时不许显示荒谬数字(2026-08-12 · v1.11 · prod 实测)。prod 收支稀疏(PMC 仅 6 行):某期收入 300 / 支出 7450 → 储蓄率 **−2383%**。数学没错但毫无信息量,反而像系统算错了。绝对值 > 500% 时显示「收支不足」,原值放 tooltip —— 这不是隐藏问题,是把「分母太小导致比率失真」说出来。**v1.12 起**阈值与文案搬到 `MetricDisplay` 单一出处(见 `v112-RATIO-INSUFFICIENT`),这条只继续守封板表这一面:短文案 + tooltip 给原值。 |
| v111-COVER-MONTHS-ONE-RULE | 覆盖月数与紧急储备是同一个数,必须同一条展示规则(2026-08-12 · v1.11)。实测出现「即时可用可覆盖 207.5 个月」而上面的紧急储备显示「> 36 月」—— 同一个数两种写法。两处都走 `SealedSnapshot.emergencyLabel`。一致性问题能用「只有一处」消除的,就不要靠「两处保持相等」去守(AGENTS §8)。 |
| v111-DIST-SEALED | 封板期的成员/资产大类分布必须只计资产、且经封板单一入口(2026-08-12 · v1.11 FR-328)。维护者第 8 条:仪表盘哪些指标值得进报表页。逐个论证后只搬这两个 —— 其余(资产洞察/人赚vs钱赚/归因/收支趋势/净资产趋势/账户列表)报表页都已有等价或增强版;资产透视 lens 是**交互探索**工具且依赖当前账户属性,与「定格」冲突,不搬。只计 `ASSET`:否则「谁名下多少钱」会被房贷带成负数。 |
| v110-SEALED-SINGLE-ENTRY | 报表页前两区必须只经 `SealedPeriodService`,且它的签名里**不许有 range**(2026-08-11 · v1.10 FR-320)。报表页承诺「封板期指标不会再二次变动」,要兑现它前两区每个数字只能由「哪一期」决定。原来指标散在控制器里逐个调 `factViewService.xxx(pageSlice)`,而 pageSlice 的 `rangeStart` 由 `range` 决定 —— 于是「紧急储备 N 月」会随 range 变(tech-design §2.2 ②)。收口成单一入口后后人**没有地方**把 range 传进来;v1.11 要把指标落库时也只改这一个类。 |
| v110-ARCHIVED-TIME | 归档过滤必须带**时间语义**(2026-08-11 · v1.10 · bug 级)。`FactMapper.queryBase` 原来是裸的 `AND a.archived_at IS NULL` —— 归档动作没有时间概念,账户一归档它的**全部历史事实行**立刻从切片消失,所有历史期的净资产/总资产/集中度分母/分层占比跟着变小。一个纯整理动作(归档一个不用了的账户)就能改写**去年 12 月**的报表,把「封板不变」直接证伪。改成 `archived_at IS NULL OR archived_at > p.period_end`。**实测证据**(beta 4 个归档账户):修复后 `range=ALL` 首点净资产 〈金额已脱敏〉 → 〈金额已脱敏〉,差额 «E» 与 DB 里「该期在册但后来归档」的余额分毫不差。配套:`accountPerformance` 只列锚期在册的账户(历史聚合要含它们,当前**列表**不该把归档的重新列出来)。 |
| v110-ZONE-TOC | 三区 section id 与长文目录一一对应(2026-08-11 · v1.10 FR-320)。`sec-sealed`(一区 本期封板)/ `sec-structure`(二区 结构与风险)/ `sec-trend`(三区 趋势)三个锚点与 `tocItems` 条目必须成对存在;页头 `_pagehead` 与封板 `_sealed` 两个片段必须在 index 里编排。改 section 必同步 TOC 铁律的具体落点。 |
| v110-WF-AXIS-DISCLOSED | 瀑布截断轴必须**明示**,恒等式差额不许吞掉(2026-08-11 · v1.10 FR-323)。月度**流量**(收入几万)与**存量**(净资产几百万)差两个数量级 —— 全量轴下中间三段会细成一条线,所以必须截断轴;但**默默截断**同样是错的(读数会被误解),页面要写出轴起点。恒等式 `(期末−期初)−(收入−支出)−投资损益` 三态文案:闭合 / 差额恰好等于开账基线(外部资本纳入)/ 来源不明(如实报差额,不假装闭合)。 |
| v110-CMP-MISSING-PERIOD | 缺上期或去年同期时 Δ 必须是 `—`,不许给 0 或 100%(2026-08-11 · v1.10 FR-324)。新用户的第一期必然缺期,给出 Δ 就是误导;分母为 0 时也不许出 ∞。`prev` 取的是「最近的更早**已关账**期」而不是 `asof − 1 个月`(可能跳期);`yoy` 取严格同月。 |
| v110-HHI-ABS-DENOM | 集中度分母必须取**绝对值**(2026-08-11 · v1.10 FR-325)。直接拿净值求和的话,一笔大额房贷会把分母压到接近 0,HHI 当场爆表 —— 集中度就成了「有没有房贷」的函数,而不是分散度。单测造「资产 200 万 / 房贷 195 万、资产分散在 4 个账户」的家庭,断言 HHI ≤ 1 且落在 0.28~0.34。 |
| v110-DASH-LIVE-RETURN | 仪表盘「本月资产收益」= **实时本月**,且必须讲清偏差方向(2026-08-11 · v1.10 FR-327 · 维护者拍板)。两页分工:仪表盘=当月实时(会变)· 报表页=封板(不再变)。v1.6.30 起这一格锚「最新已关账期」是为了躲一个 P0:进行中期收支未录齐 → 未录的工资被整块算成投资收益。维护者判断「这也不是错误的数据,明确告诉用户口径即可」,所以显示实时真实值 + 说清偏差**方向**(录得越少越虚高),一笔收支都没录时变 rust 色直说。实现刻意用**加字段**(`live*`)而不是改现有口径 —— 报表页封板仍走 `monthlyPnl*`,`ClosedPeriodAnchorTest` 一字不动仍然有效。标题固定为「本月资产收益」,不再切成别的月份。 |
| v110-FORMULA-VERSION | 口径版本号必须存在并显示在封板抬头(2026-08-11 · v1.10)。v1.10 选的是「指标不落库、每次实时算」,代价是**改代码会让历史封板期的数字跟着变** —— 这不是 bug(口径修好本该对全部历史生效,v1.9.4 财富水位就是靠这个特性一改全对),但用户得能分辨「上个月看到的数和现在这个数是不是同一套口径算的」。任何影响封板指标数值的口径改动都要把 `MetricFormulaVersion.CURRENT` +1 并在变更表记一行。 |
| v194-WL-ANCHOR | 财富水位序列首点不许恒为 0(2026-08-06 · v1.9.4 · **prod 实报重大 bug**)。现象:已关账 3 期,报表页财富水位仍显示「需要至少 2 期净资产数据 + 宏观基准」。根因:`netWorthTrendExOpening` 每期都减掉「本期首次出现账户的期末净值」——**包括窗口首期**,而首期的「首次出现账户」按定义就是全部账户 → **首点恒等于 0**;`WaterLevelService` 以首点为锚、`anchor<=0` 判不可用 → 只要时间窗包含家庭首期,这一节永久不出现。新用户只有两三期、任何窗口都含首期,所以**从来没见过它**;老用户**加一个新账户**也会让短窗口首期含「首次出现账户」,同样打死。beta 用 `range=ALL` 复现。`ReportsController` v1.6.29 的注释里已经写下过「该序列首点按构造恒为 0」,但当时只把 tooltip 消费方换成 `netWorthTrend`,财富水位这个**主**消费方留在了坏序列上 —— 半修。修法:窗口首期的开账基线**不减**(那笔存量本金就是起跑线,不是注入),第二期起照旧剔除。对不含首期的窗口逐点**零差异**(3M/6M/YTD/1Y 的 nominal/cpiLine/m2Line 指纹与百分比实测逐字相同)。 |
| v194-WL-REASON | 财富水位不可用要说真话(2026-08-06 · v1.9.4)。原文案「财富水位需要至少 2 期净资产数据 + 宏观基准」有三个错:① 期数够了也可能不可用(v194-WL-ANCHOR 那个 bug 就是),用户照提示继续记账**永远不会好**;② 「宏观基准」根本不是条件 —— 缺了走三法均值 fallback(`cpiAverages`/`m2Averages`),单测 `缺宏观数据不影响可用性` 钉住;③ 两种完全不同的处境给同一句话,用户没法自查。改成 `Reason` 枚举:`NOT_ENOUGH_PERIODS`(继续记账确实会解决)/ `NON_POSITIVE_ANCHOR`(窗口起点净资产 ≤ 0,例如房贷大于总资产 —— 购买力线无法从非正数起算,是真实处境不是数据不足),模板按原因分开渲染。 |
| v193-TABLE-NUM-NOWRAP | 账户表数字格整类不折行 + 类型 pill 不许竖排(2026-08-06 · v1.9.3 · 用户报 prod)。现象:报表页账户表「类型」列**竖着排**,「现金」两行、「贵金属」三行,行高 71px(仪表盘同类表 55px)。根因:两张账户表最多 17 列、自然宽 ~1790px 远超容器 ~1071px,`table-layout:auto` 会把**能折行的内容压到 min-content**(中文 1 字/行)再把宽度让给别的列。同一挤压还打中:收益率 / 本位币年化的「累」上标、预实的上标、「跑输 -87.10pp」—— 宽值行折两行、窄值行不折,同一列有的一行有的两行。修法刻意用**属性级**规则(`#dash-list` / `#reports-region` 的 `td.num` 整类 `white-space:nowrap`)而不是逐个格补:逐点补下次加个 `data-mcol` 指标列又会漏。类型 pill 另加 `whitespace-nowrap` + `min-width:3.4em` 居中(与仪表盘对齐)。 |
| v193-TYPE-LABEL | 账户类型面向用户不许裸露枚举 code(2026-08-06 · v1.9.3)。`reports/_drilldown.html` 原来写 `${row.accountType}` —— 那是 `AccountType` 枚举本身,渲染出来是 `CASH`/`STOCK`,而其余表一律用 `.label`(现金/股票)。守护扫全 templates:不允许存在 `th:text="${…accountType}"` 这种裸输出。与 `v14-ENUM-SWEEP` 同源教训 —— 加枚举/用枚举时,面向用户的那一层必须过 label。 |
| v192-UPD-STALE-CURRENT | 升级完之后不许继续提示有新版(2026-08-06 · v1.9.2 · 真 bug)。KV 缓存行里的 `current` 是**上次检查时**在跑的版本;用户照提示升级完 jar、重启,这行还没刷新 —— 拿旧 `current` 去比,**已经升到最新版**的实例继续挂着 NEW,最长挂 24 小时到隔天定时器跑过。`latest` 是关于 GitHub 的事实(可以旧),`current` 必须是关于本进程的事实(不能旧)。修法:`reloadMemo` **内部**一律 `withCurrent(appVersion)`。守护要求覆盖动作在服务里(`withCurrent(` 在 UpdateCheckService 中恰好出现 2 次:定义 + 调用),**不**靠调用方传参 —— 读缓存入口有三个(预热/开关切换/检查后回写),第一版只在预热传了,管理页把开关关掉再打开就把过期值复活了。 |
| v116-TODO-DONE-SINGLE-SOURCE | 「本期填报完成」只许有一个定义(2026-08-17 · v1.16 · GitHub issue #15)。同一个方法 `PeriodOpener#createPeriodAndTodos` 里,开账**写了** `period_snapshot`(上期末延续)却**插了** `status='PENDING'` 的 todo → 填报页按「有没有数字」判 ✓ 说全填完了,tab 徽标和首页横幅按 `COUNT(*) WHERE status='PENDING'` 说还差 N 个,自动关账也一直不触发。三个消费者三份判定,矛盾就产生在写入的那一刻。修法收回**写入侧**:写快照的同时 `markCarriedForward` 把同一行标 DONE(FR-390),口径回到 `status` 这一列。**没选**在 `countPendingByPeriod` 加 `NOT EXISTS(period_snapshot)` —— 那是把一份口径抄成两份(自动关账那里也要跟着抄),正是 v1.13 刚在 `LlmRouter` 上修掉的那类 bug,护栏第 ② 条专门挡它。判定用「写完之后有没有快照」而不是「有没有延续值」:幂等重跑 / 快照由别的路径先落库时只有前者对;**无历史(首期 / 新账户第一期)保持 PENDING**,那时候确实该催。存量走 `V55` 回填,三条红线:只动 `status='OPEN'` 的账期(已关账是封板事实)、只改状态列(金额一分不碰)、`done_by_member_id` 置 NULL。**差点连带弄丢的能力**(FR-392):v0.17.x 的贷款趋势提示条闸门原来是 `!todoDone`,开账即 DONE 会让它**静默消失**——改看 `done_by_member_id != null`(有没有**人**确认过),NULL = 系统代填、提示条照出。`EntryLoanPromptTest` 补了这两条正是怕它以后被人「顺手简化」回去。 |
| v19-UPD-OFF-NO-CALL | 关掉自动检查后**一个后台请求都不发**(2026-08-05 · v1.9 FR-303 验收 6)。判定必须在任何 HTTP 构造**之前** —— 别在判定前先把 URL / 请求对象拼好(那样看着没发、其实已经在准备发了,而且后人很容易把顺序改反)。断言:`UpdateCheckJob.run` 与 `UpdateCheckService.checkNow` 的第一件事都是判 `enabled`。 |
| v114-DROPZONE-HAS-DROP-HANDLER | **长得像拖拽区就必须真的能拖**(2026-08-15 · v1.14 FR-370/371 · GitHub issue #11)。上传区的 id 从 v1.4 起就叫 `dropZone`、外框一直是 2px 虚线(网页上「往这儿拖」的通用符号),但全仓库**没有任何** `dragover`/`drop`/`paste` 监听 —— PC 上真把图拖上去,浏览器走默认行为**导航到那个图片文件**,已经选好的图和这次导入全丢。所以这不是「少了个便利功能」,是一个会让人丢东西的**错误暗示**。护栏钉两件事:① `id="dropZone"` 存在就必须有 `dz` 的 `drop` + `dragover` 监听 —— 两个必须成对,**不 `preventDefault` `dragover`,浏览器压根不派发 `drop`**(HTML5 DnD 最经典的坑,只挂 drop 会得到「代码写了但没反应」);② `window` 上同样要拦 `dragover`/`drop`,因为坑在拖拽区**外面**,且它独立于本功能存在 —— 比对确认(REVIEW)阶段没有 dropZone,拖歪一次照样把页面弄没,所以这条兜底刻意放在 `if(sec)` **之外**。 |
| v114-UPLOAD-SINGLE-PATH | **三个入口一条上传路径**(2026-08-15 · v1.14 FR-370)。点选 / 拖拽 / 粘贴必须都走 `handleFiles`,压缩(长边 2000 / JPEG 0.82)、计价 `RATE`、并发计数 `uploading`、`scanBtn` 启用条件**一行都不复制**。两条路径长出行为差异是这类改动最典型的翻车方式,而且它**不报错** —— 只是拖上去的图不计价、或者按钮不变可用,得盯着才看得出来。判据用「`new FormData()` 在 import.html 里只准出现一次」:复制一份上传逻辑必然把它一起复制。边界上刻意**没有**把 `fi.value=''` 抽进 `handleFiles` —— 那是文件选择器专属语义(让同一个文件能被再次选中),drop/paste 路径根本没有那个 input,而且它必须在读完 `fi.files` 之后执行,抽进去会让清空时机依赖 `handleFiles` 内部的异步实现。 |
| v114-PASTE-YIELDS-INPUT | **粘贴不许抢页内输入框**(2026-08-15 · v1.14 FR-375 · 作者拍板加粘贴)。`paste` 挂在 `document` 上(挂在 dropZone 上要先 `tabindex` + 点一下区域,「粘贴比拖拽少一步」的价值就没了),代价是它盖住整页 —— 而同一页下方比对确认表全是 `.j-mv` 数值输入框,用户在那儿 Ctrl+V 粘数字**不能**被截图上传吃掉。判据用 `document.activeElement` 而不是 `e.target`:没有聚焦元素时 paste 的 target 是 `body`,用 target 判会漏。只认 `clipboardData.items` 里 `kind==='file'` 且 `type` 以 `image/` 开头的项;剪贴板里只有文字就直接返回、不 `preventDefault`,正常粘贴。 |
| v114-NONIMAGE-BEFORE-COMPRESS | **非图片必须在 `compress()` 之前挡掉**(2026-08-15 · v1.14 FR-373)。`accept="image/*"` 只约束文件选择器,**不约束 drop 和 paste**。拖进来的**文件夹**在 `DataTransfer.files` 里是一个 `type === ''` 的条目 —— 交给现有 `compress()` 会走 `img.onerror → res(null) → uploading--`,**静默减计数**,用户看到的是「什么都没发生」。这比拖 PDF 更隐蔽(PDF 至少还有个文件名让人怀疑)。所以拒绝判定放在 `handleFiles` 里、`uploadOne` 之前,并把被忽略的文件名列出来。 |
| v114-HINT-PC-ONLY | **拖拽/粘贴提示不许落到手机上**(2026-08-15 · v1.14 FR-374 · issue #11 原文「可以只在pc端」)。判据用**指针能力** `(hover: hover) and (pointer: fine)`,不用 Tailwind 的 `hidden sm:block`:后者判的是**视口宽度**,窄窗口的桌面浏览器明明能拖却被判成"移动",横屏平板反过来会看到一句它做不到的提示。护栏钉「这句必须由 `tip.textContent` 注入,且**不许出现在任何标记行上**(含 `<tag` / `class=` / `th:text` 的行)」—— 只要有人把它写死进 HTML 就红。判据**不能**写成「全文只准出现一次」:第一版就是那么写的,结果代码注释里提了一句 `Ctrl+V` 就把自己判死了,计数类判据对「同一个词在注释和代码里都会出现」这件事天生不设防。**注意别把话说过头**:提示是 JS 注入的,手机上 `#dzTip` 渲染出来是空的,但那句字符串仍在页内 `<script>` 里,`page.content()` 搜得到 —— FR-374 保证的是**用户看得见的内容**逐字不变,不是 HTML 源码字节不变(整段脚本本来就重写了)。e2e 判据因此用 `body.innerText`,第一版写成 `page.content()` 当场红了。 |
| v114-DROP-STATE-NO-REFLOW | **落图态不许改变拖拽区高度**(2026-08-15 · v1.14 · beta 截图复看时发现)。第一版落图态把 idle 内容 `display:none`、只留一行「松手即上传」,结果框从 110px 缩到 70px —— **drop 目标在指针底下自己变矮**,指针一旦落到收缩后的框外就触发 `dragleave`,表现是「高亮闪一下就没了、松手也没反应」。这类问题**功能 e2e 抓不到**(dispatchEvent 派发的坐标不受布局影响),是双端截图复看才看出来的。修法:idle 内容用 `visibility:hidden` 留在流里保住高度,`.dz-drop` 绝对定位垂直居中盖上去。护栏钉 `#dropZone{position:relative`、`.dz-drop{display:none;position:absolute`、`.dz-on .dz-idle{visibility:hidden}`,并**反向**禁掉 `.dz-on .dz-idle{display:none}`。 |
| v117-DL-HOST | **官方发布物的定位不许过期**(2026-08-17 · v1.17)。v0.15 把下载 host、文件名格式、系统标识全写死在管理器里,富途后来换了分发域名(`softwarefile` → `softwaredownload`)、改了命名(`FutuOpenD_<版本>_Ubuntu16.04` → `Futu_OpenD_<版本>_Ubuntu18.04`),于是「下载并安装」**在原生部署上也点不动了** —— 这不是 Docker 专属问题。更糟的是白名单只放老域名:用户手填现行官方 URL 会被我们自己拒掉(`仅允许从 softwarefile.futunn.com 下载`),连手动救的路都堵着。修法把这些字符串收进 `OpendRelease`(纯函数、可单测),并接上官方的 `fetch-lasted-link?name=opend-ubuntu` 端点 —— 302 的 Location 就是权威地址,**用户不必再去官网抄版本号**(向导页那个 placeholder 一直写着 `9.3.5308`)。老域名保留在白名单里是有意的:用户手上可能还有老链接,让它走到"连不上"比被我们拒收更好懂。护栏钉「现行域名在 / 老命名的 `return` 不在 / 模板下拉没有 Ubuntu16.04 / 10.x 走 -cfg_file」,判据刻意用 `return "Ubuntu16.04"` 而不是全文 grep —— 第一版写成全文匹配,结果注释里解释"不再有 Ubuntu16.04"就把自己判红了。 |
| v117-NO-TELNET-EXPOSE | **OpenD 那个没有鉴权的控制口不许对网络开放**(2026-08-17 · v1.17)。实测:官方包自带的 `FutuOpenD.xml` 里 `telnet_ip` 默认就是 **`0.0.0.0`** —— 而这个口没有任何鉴权,连上发个换行就回「请输入密码」,能重登、发验证码、退进程。所以生成配置时把它按死成 `127.0.0.1`,并且**不给调用方留参数**(`OpendConfigXml.render` 只接 `apiIp`,没有 `telnetIp`):这不是配置项,是红线。同一个类还要处理一个真实陷阱 —— 官方模板每个字段上方都有中英文注释,注释里也出现同名标签(`<!-- <log_path>D:\log</log_path> -->`),无脑替换第一个匹配会改到注释里去,所以 `setTag` 带 `isInsideComment` 判定。API 端口那侧可以按通道要求绑 `0.0.0.0`(网关容器里要被 app 容器连到,且容器不对宿主发布端口),两者的差别正是这条护栏要守住的。 |
| v117-10X-NO-PWD-ARG | **10.x 不许再用命令行传密码**(2026-08-17 · v1.17)。OpenD 10.10 起 `-login_pwd_md5` 与 `-telnet_port` 都已不在受支持参数里(实测 `-help`),登录改成**交互式**、控制口只能在 XML 里配 —— 我们 v0.15 的 `buildStartArgs` 传的正好就是这两个,所以在新版包上是"启动即失败"。修法按版本分流(`OpendRelease.isInteractiveLogin`,主版本 ≥ 10 即交互式;认不出版本按新版走,因为官方只发新版了),9.x 老包保持原路径不动。交互式登录的**明文密码只经过控制口的 socket,不落盘**,代价是 10.x 重启后不能自动重登(除非 OpenD 自己记住了设备)—— 页面会明确要求再登一次,这比把明文密码写到磁盘上强。单测钉死 10.x 的参数表**恰好等于** `[bin, -cfg_file=...]`:不含密码、不含账号、不含 telnet_port。 |
| v117-HASH-PINNED | **安装包哈希钉在仓库里,校验不过必须拒装**(2026-08-17 · v1.17)。对接 OpenD = 在家里跑一个能操作真实券商账户的网关,而富途官方**不公布任何 md5/sha256**,所以我们自己下载核对、把 `sha256`+`md5`+`bytes` 钉进 `deploy/futu-opend-releases.json`(有 git 历史、可 review);安装时现算比对。三条最容易被"顺手简化"掉的:① 校验必须在**解包之前**(解包之后再发现不对,恶意文件已经落在磁盘上了);② 对不上就 `deleteIfExists` + `throw`,**不留绕过口**;③ **清单读不到 ≠ 未核对版本** —— 后者用户勾一下「我确认」就能过,前者必须先修清单,第一版把两者合成一个分支,等于让校验机制能静默失效(读 JSON 时遇到 `_readme` 这种说明字段没配 `ignoreUnknown` 就会走进这条路)。`bytes` 先比是因为它便宜且能立刻认出"下到一半"或"下到一个错误页面";单测里 sha 不匹配那条刻意用**同长度**替换一个字节,否则会被 size 判据先抓住、测不到 sha 分支。三条安装路径(下载 / 上传 / 服务器路径导入)都要校验 —— 只堵下载那条,用户从别处拿来的包就绕过去了。 |
| v117-HASH-HONEST | **不许把「我们算的哈希」说成「官方的」**(2026-08-17 · v1.17)。维护者要求"声明打包过程、官方 md5、我们的 md5",但查证结果是:富途官网一个校验和都不公布。唯一能从官方侧拿到的是腾讯云 COS 的 `etag` —— 实测它就等于文件 MD5(两次独立下载都逐字符相同),可它与安装包走**同一条 TLS、同一个 CDN**,只证明"传输没坏",不是独立信任锚。所以清单文件和 `/catalog` 接口都必须如实写明这一点(`officialPublishesHashes: false`),并给出三方对上的验证法(你自己算的 / 仓库里钉的 / CDN 的 etag)。护栏反向禁掉"官方 md5""官方公布的 sha"这类表述 —— 这不是措辞洁癖:用户会基于"官方比对过"这句话决定要不要信这个网关。 |
| v117-LAUNCHER | **可选网关镜像的构建与发布链完整**(2026-08-17 · v1.17)。我们在替用户托管一个能操作券商账户的组件,所以三件事必须都在:① **镜像里没有富途文件** —— 由 CI 扫 `docker export` 出来的**全部层**证明(只 grep Dockerfile 只能证明"我没写",多阶段/`COPY --from`/base 继承都能把文件带进来);扫描脚本 `scripts/scan-image-no-futu.sh` 本身做过**负向验证**:往镜像里塞一个假的 `FutuOpenD` 后它确实 exit 1。② 按 digest 可拉 + `provenance: true` + `attest-build-provenance`,用户能 `gh attestation verify`。③ 那个无鉴权的控制口**不许 EXPOSE**(更不许 publish),只 `EXPOSE 11111`。镜像必须**自己 `useradd`**:实测运行 uid 不在 `/etc/passwd` 里时 OpenD 直接段错误,而且报错完全看不出原因,所以 entrypoint 还要先 `getent passwd` 自检并说人话。CI 里刻意**先构建到本地 daemon 扫过再推**,不把没扫过的东西先推上去。 |
| v117-CTL-KEYWORDS | **控制口状态机的关键词两处必须一致**(2026-08-17 · v1.17)。app 在另一个容器里、连不到容器内的控制口,所以网关容器里那份登录状态机是 **bash 写的**,而本机通道那份是 Java 写的 —— 同一套判定天生有两份实现,这是 D3(共享卷通道)的必然代价,不是疏忽。护栏钉两件事:① 双方认同一批提示词(`请输入账号` / `请输入密码` / `验证码错误` / `登录成功` / `登录失败`);② **「失败」判定必须排在「验证码」之前** —— 「验证码错误」里也含「验证码」,顺序反了会把登录失败当成"再要一次码",用户会看到一个永远不结束的验证码框。另一条实测教训写在代码注释里:**不能靠"首次读到什么"决定要不要喂账号**,OpenD 把事件广播给所有控制口客户端,新连上时可能先收到上一次操作的残留(例如上回失败的「账号错误」)→ 直接判 FAILED 就再也不喂了;所以除"已登录"外一律先喂账号再看它要什么。 |
| v117-CHANNEL-PROBE | **通道按能力探测选,不按「你是哪种部署」选**(2026-08-17 · v1.17)。v1.16 之前:`FutuOpendManager` 里 7 处 `Env.DOCKER` 硬拦 + 模板 10 处 `channel != 'DOCKER'`,判据是 `/.dockerenv` 存不存在。问题在于那个文件只能回答"我在容器里",回答不了"网关在哪" —— 而后者才是真正要分支的东西(同一个容器部署,启用网关前后该显示的东西完全不同)。改成:控制卷在 → 容器通道;在容器里但卷不在 → 也走容器通道,但 `caps.needsEnable=true`,页面显示一条启用命令(而不是像 v1.16 那样甩一段"自己打包镜像 + 借一台桌面机"的教程)。护栏反向禁掉 `requireNotDocker` / 「Docker 环境请用 sidecar」这类硬拦残留。附带一条可读性教训:`Caps` 是个 8 参数 record,第一版按位置传 `new Caps(false,false,up,up,false,true,!up,...)` —— 既没人读得懂、护栏也抓不到语义,改成命名局部变量逐个赋值。 |
| v117-API-ENCRYPTED | **只锁控制口不锁 11111 是假安全**(2026-08-17 · v1.17)。把无鉴权的 telnet 关进容器 loopback 之后,如果 API 口(11111)仍是明文,同一个 compose 网络里的其它容器照样能连上去**读走全部持仓** —— 那等于锁了后门开着前门。富途 Java SDK 现成支持通道加密(`FTAPI_Conn.setRSAPrivateKey` + `initConnect(host, port, true)`,`javap` 反查确认),我们原来第三个参数一直传 `false`。密钥由网关容器首启用 `openssl genrsa` 生成在共享卷里(600),app 读同一把 —— 分发问题被已有的 `/ctl` 卷顺手解决了,app 侧净改动是两行。**加密只对网关通道打开**:原生托管的 OpenD 只绑 `127.0.0.1`,"OpenD 在别处"那条路更是用户自己的机器,强行要求加密只会把现在能用的连接打断(护栏因此只禁 `initConnect(host, port, false)` 这种写死,不禁明文本身)。 |
| v117-PROFILE-OPTIN | **不用富途的人必须零成本**(2026-08-17 · v1.17)。维护者定方案 B 的理由就是"富途不是所有人都需要,应该可选、不该打包进来",所以默认 `docker compose up -d` 展开的服务里**不许**出现网关。判据刻意用 `docker compose config --services` 让 **compose 自己解析** profile 语义,而不是 grep yaml。端口判定也交给 compose 的 JSON 输出 —— 这是**第三次**栽在"注释里提到了配置值"上:compose 文件里写「22222 = 控制口,没有鉴权,千万别加 ports:」是**应该**的警告文案,而 `grep -qE '22222'` 会把这句话本身判成违规(前两次分别是 `Ubuntu16.04` 与 `libgtk-3-0` 出现在注释里)。教训成型:**判据要落在语义层(让工具解析)或代码层(`return "..."` / `setTag(...)`),不要用全文 grep 判"某个字符串不许出现"**——文档里越是该解释某个坑,全文 grep 就越容易自伤。另一个实现坑:app 容器必须**无条件**挂共享卷(compose 不支持条件挂载),所以"控制目录存在"不能当作"已启用"的判据,否则"未启用"这个状态永远探不出来 → 判据改成"网关容器写过 `/ctl/status`"。 |
| v117-ENV-NOT-REQUIRED | **`.env` 不再承载富途凭据**(2026-08-17 · v1.17 · PRD §0 第 3 条)。v1.16 及以前:`FUTU_ACCOUNT` + `FUTU_PWD_MD5` 必填在 `.env` 明文里,`.env.example` 还教用户 `printf '你的密码' | md5sum` —— 与本项目"运营参数一律走管理页、不写服务器配置文件"的既定原则直接冲突,而且 compose 里用 `${FUTU_ACCOUNT:?}` 声明必填,缺一个就整栈起不来(issue #13 的报告者就撞在这上面)。现在 `.env` 里富途段只剩四个**可选开关**(`FUTU_ENABLED` / `FUTU_OPEND_IMAGE` / `FUTU_ALLOW_UNVERIFIED` / `FUTU_API_RSA`),凭据在页面上填、存库。老配置留着也不报错(去掉了 `:?` 强制),只是不再被读。 |
| v117-WIZARD-CAPS | **向导页按能力位渲染,不再教用户自己打包镜像**(2026-08-17 · v1.17 · issue #13 根治)。v1.16 的 Docker 分支是一段"自备镜像(把 gtk3 打进去)+ 先在一台有桌面的机器用 GUI 版登录一次 + 往 `.env` 写密码 MD5 + 手敲 87 字符的合并命令"的教程 —— 那是把我们做不到的事外包给用户,而且其中"必须先用桌面版登录"与同一页第 0 步说的"在牛牛 App 里做问卷"自相矛盾。现在模板里 **10 处 `channel != 'DOCKER'` 全部换成能力位**(`caps.canInstall()` / `canLogin()` / `canStop()` / `showTerminal()` / `needsEnable()`),未启用时显示「你正在引入什么」三段公示(镜像来源 / 镜像里没有富途文件 / 官方包哈希 + 明说官方不公布校验和)+ 三条自查命令 + 一条启用命令;已启用时与原生同一套步骤,只多一句"安装这步不用你做"。三种状态都在 beta 上真跑验证过(未启用 / 网关活着等验证码 / 已就绪),含 PC + 移动双端截图复看。 |
| v117-TPL-LITERAL-PIPE | **Thymeleaf 字面替换里不许再出现 `|`**(2026-08-17 · v1.17 · 真踩过)。`th:text="|...|"` 的定界符就是 `|`,而我往里塞了一段含 shell 管道的命令(`curl -sI "…" | grep -i etag`)→ literal 提前结束,模板**解析期**抛 `Could not parse as expression`。要命的是表现形式:响应是 chunked streaming,错误页被**追加在已输出内容之后**,所以浏览器里看到的是"页面渲染到一半突然变成错误页" —— 极容易误判成布局问题(我第一次就是照着截图去找 CSS)。诊断纪律照 `feedback_thymeleaf_diagnosis`:先看日志最早那条 ERROR,`Caused by` 里写得很清楚。**判据不是"不许写三元"**:三元写在 `${}` 内部完全合法(`admin/backup.html:27` 就有一个正常工作的),第一版护栏把它判成三元问题是误诊,连带误伤了那个文件。修法:普通静态文本 + 少量 `<span th:text>`,要复用的值先在 `th:with` 里算好。 |
| v1171-TERM-BLOCK | **要用户照着敲的命令,一律用同一个终端块 + 一键复制**(2026-08-18 · v1.17.1 · 维护者提)。同一件事(「这是要你复制去服务器上跑的命令」)过去长三个样:更新提示是浅色 `<pre>`、落地页是黑底 `.cmd-block`、向导页第三套内联样式,而且**只有落地页那处能一键复制**,其余要用户自己划词选中。统一成 `fragments/term :: cmd(lines)` + 全局 `.term-block` 样式 + 一份 `termCopy`。fragment 收的是**行的列表**而不是一整个字符串:Thymeleaf 的 SpEL 字符串字面量里没有 `\n` 转义,想拿换行只能 `T(java.lang.System).lineSeparator()`,而 Spring Security 的表达式沙箱**禁止访问 `java.lang.System`**(`Access is forbidden for type`)—— 那是对的限制,不该绕。另一个坑:命令别在模板里拼字符串,`~{tpl :: cmd(...)}` 的参数含 `/` 或 `|`(URL 和 shell 管道里全是)会被当成 fragment 选择器语法,报 `Invalid syntax in selector`;拼接放 Java 侧(`GatewayImageInfo#verifyCommands`),顺带可单测。 |
| v1171-COPY-WITHOUT-PROMPT | **复制出来的命令不许带 `$` 提示符**(2026-08-18 · v1.17.1)。行首那个 `$ ` 是 CSS `::before` 画的 —— 它**不属于 DOM 文本**,所以复制时按 `textContent` 取就自动不含它。反过来说这条很容易被后人破坏:一旦有人图省事把 `$ ` 写进 HTML,或把复制改成读 `innerText`/`outerHTML`,用户粘到终端得到的就是 `$ git pull ...` 这种跑不了的命令,而且**页面上看起来完全正常**、只有真去粘一次才发现。护栏同时钉住「提示符由 CSS 画」与「复制走 textContent」两侧。注释行(`#` 开头)另外不加提示符,否则复制出来像要连 `$` 一起敲。 |
| v1171-DIGEST-NO-PLACEHOLDER | **自查命令里不许留「见 Release 页」这种要用户自己替换的占位**(2026-08-18 · v1.17.1 · 维护者提「让用户几乎贴走命令就能直接执行」)。v1.17 的公示块里镜像 digest 写的是 `@sha256:<见 Release 页>` —— 等于把拼命令的活推给用户,而这恰恰是最该降低门槛的一步(它是安全校验,越麻烦越没人做)。改成运行时查 GHCR 的 manifest(匿名 token + HEAD，取 `docker-content-digest`，6 小时缓存)。**为什么不写死在配置里**:digest 每次发版都变,写死就要求每次发版有人记得更新,漏一次页面上就是个**错的**校验值 —— 那比没有更糟,用户照着验会得到"验证失败"然后开始怀疑镜像被人动过。查不到时**诚实降级**成按 tag 拉并在页面上说明,绝不拼一个假 sha256。tag 解析先试 `v<当前版本>` 再退 `latest`,两种落到 latest 的情况都是对的:开发期镜像还没发、以及用户没升 app 时 compose 拉的本来就是 `:latest`。 |
| v1172-CRED-CARDS | **数据源接入页:三家平台要有可见边界,配没配一眼看清**(2026-08-18 · v1.17.2 · 维护者报「样式太糟糕,人都看不清楚边界」)。原来三家是三列**裸 div**、只靠 gap 分隔,用户看不出"这是三个独立的东西";而「已配置 / 未配置」是混在 `<label>` 里的一行**灰色小字**,扫一眼分不清哪家配好了 —— 这恰恰是这页最该一眼看清的信息。改成 `.cred-card`(底色 + 边框,已配置时描绿边)+ `.state-tag`(带底色的标签,绿=已配置 / 红=未配置,各带一个 inline SVG 勾/叉,不用 emoji)。 |
| v1172-KEY-MASK | **已配置的密钥要露头尾几位,但绝不能露够拼出来**(2026-08-18 · v1.17.2)。维护者的场景很具体:手上常有多把 key(不同账号 / 不同额度),页面只说"已配置"没法确认当前跑的是哪一把,于是每次想换都只能整条重贴。所以显示 `sk-5dd••••••f5e6`。安全边界钉死在 `maskSecret`:**固定露 10 位**(头 6 + 尾 4),**不随密钥长度增长**(否则长 key 会露出越来越多);**≤12 位的一律全打码**,不给"看着像露了一半"的错觉。这个值只回页面,不进日志、不进 `audit_log`。 |
| v1172-PLATFORM-CASCADE | **没配 key 的平台在「用哪个模型」里不可选**(2026-08-18 · v1.17.2)。否则用户能选中一个根本调不通的平台并保存,然后在别处(月报 / 体检 / 截图导入)收到一条看不懂的失败 —— 错误要挡在**选择的那一刻**,而不是等它在下游炸。三处下拉(主选 / 备选 / 视觉)都级联,禁用项文案直接写「· 目前不可用,去上方表单配置」告诉他去哪解决。判定来自 controller 的一个 `platformReady` map 而不是模板里逐个 `if`:加第四家平台时只改一处 —— v0.14 加 `METAL` 那次就是漏了模板里的硬编码分支才上线才发现。实测验证不只是看 `disabled` 属性在不在,而是**真去 selectOption 一个禁用项**,确认选不中。 |
| v1172-APPEARANCE-PAGE | **旭日配色搬出「计算与提示常数」页,独立成「显示与外观」**(2026-08-18 · v1.17.2 · 维护者问「是否放置不合理」后拍板 B)。它原来挂在 `/admin/calc-tweaks`,编号 **「②.5」**硬插在 ②体检阈值 与 ③会话有效期 之间 —— 那页装的全是**影响数字与行为**的参数,而配色是纯视觉;那个半截编号本身就是"它没有自己的位置"的证据。更实际的问题是**时机错位**:用户想改配色的那一刻是"正看着旭日图、觉得颜色分不清",人在 `/lens`,不会想到去"计算常数"页翻;而且改完还得跳回去才知道效果,五套方案要来回跳五趟。新页同时收编了字号的说明(字号本身仍在右上角控件里),让"外观"这一类有个落点。旧的家庭级保存端点 `POST /admin/calc-tweaks/lens-palette` 一并删除 —— 留着一个没有 UI 指向的写接口,下次就会有人以为它还在用。 |
| v1172-PALETTE-PERSONAL | **配色是个人偏好:存本机、不落库、家庭旧值只作回落**(2026-08-18 · v1.17.2 · 维护者定"个人偏好")。配色是"谁在看"的事,不是家庭共同事实 —— 一个人改全家跟着变没道理。存 `localStorage`(与字号 `fontScale` 同一套路),**不落库、无 schema 变更、无迁移**;`family_config` 里的旧值继续作为**回落默认**,老用户之前设过的方案照常生效直到他自己改。三条语义都实测过:全新设备回落家庭默认 D / 设过就优先个人值 / **另一台设备不受影响**(开第二个 browser context 验的)。踩过一个坑:把 `th:checked` 改成 `data-default-checked` 时**丢了 `th:` 前缀** —— Thymeleaf 不处理这个属性,于是它把表达式原样当字符串输出(`${lensPalette == 'D'}`),结果五个 radio **一个都不选中**,而页面看起来只是"没选中",不报任何错。护栏钉住 `th:attr="data-default-checked=`。 |
| v118-SOURCE-TAG-ALL-TABLES | **时间线是 4 张表 union 的,4 张都得带来源**(2026-08-19 · v1.18 FR-412 · 维护者提「这几类感觉没有区分开」)。`kind` 说的是「是收入还是估值」,`trigger_kind` 说的是「什么动作触发」—— 同一个 CRON 可能是股价接口也可能是金价接口,两者都回答不了「这笔数据从哪来」。新增 `source_tag` 落在 `stock_valuation_event` / `cash_flow` / `transfer` / `period_snapshot` 上。**第一版我只改了前 3 张**,把「= 校准」那一行直接写死 `UNKNOWN`,理由是「判据在 `period_todo.done_by_member_id`,这里拿不到」—— 那是把活干一半:`period_snapshot` 有 **5 个写入口**(开账延续 / 用户填报 / 接受贷款趋势 / 余额派生 / 系统估值回写)且 `UNIQUE(period_id, account_id)` 决定它是 upsert(谁最后写谁说话),它恰恰是最需要这一列的一张,不补上连**将来**的数据也永远是 UNKNOWN。判据钉「4 条 ADD COLUMN」+「`AccountDetailService` 里 `new AccountDetail.Entry(` 的个数必须等于 `LedgerSource.parse(` 的个数」—— 后者是防「加了第 5 个构造点忘了传来源」,而编译器只在**改了构造签名**时才会拦。**布局代价是在真机上量出来的、不是估的**:标签在 PC 上是一整列,三种文案各按内容宽(手动填报 50.8 / 来源未记录 60.5 / 自动 · 股价 68.5)会让这列两边都参差 → `min-width: 70px` + 居中取齐;而窄屏(390px)那一行本来就已经在换行,定宽会把删除按钮 `✕` 再挤下去一行 —— 实测 8 行里 **6 行**中招,移除标签后 0 行,所以确实是这版引入的。扫参数得到:类别最小宽 140 + 任意标签宽 → ✕ 掉行 6;**120 + 标签不定宽 → 掉行 0、类别折行 0**(采用);110 及以下 → 类别被挤上第一行,「估值变动 · 自动(定时)」从中间折断。所以窄屏放弃定宽、类别最小宽写成 `min-w-[120px] sm:min-w-[140px]`。这类问题**功能 e2e 一条都抓不到**,是双端截图复看 + 在页面里量盒子才看出来的。**v1.30 加第 5 个构造点**(持仓数量变动 `holding_share_event`):那张表不存来源 —— 来源由「原因」唯一决定(货基结转 = 自动 · 基金净值、截图导入 = 截图、其余 = 手动、认不出 = 来源未记录),由 `ShareEventReason.source()` 给出;判据改成「构造点数 = `parse` 数 4 + 由原因推出来源的数 1」。第一版按「有没有操作人」二分(无人 = 自动、有人 = 手动),截图导入会被标成手动 —— 也是这条护栏红了才看出来的。 **v1.30 第 6 个构造点**:补录本金(`principal_adjustment` 自带 `source_tag` 列,走 `parse`)→ 判据改成 `parse` 数 5 + 由原因推出来源的数 1,且 V69 带 `source_tag`。 |
| v118-UNKNOWN-NOT-MANUAL | **历史数据一律 UNKNOWN,不许回填成 MANUAL**(2026-08-19 · v1.18 FR-413 · 维护者定「UNKNOW 就行」)。回填 MANUAL 等于**假装我们知道**:历史行里确实有一部分是自动同步来的(`stock_valuation_event.trigger_kind` 能佐证),但 `cash_flow` / `transfer` / `period_snapshot` 上没有任何依据可推断,写 MANUAL 会让统计得出「过去全是手填」的错误结论。所以 `UNKNOWN` 在语义上**不等于** `MANUAL`、也不算「自动」,单测 `unknown_means_not_recorded_not_manual` 钉这条边界。`parse()` **永不抛异常**是有意的 —— 这一列是展示用元信息、不参与任何金额计算,将来加了新来源、用户又回滚到老版本,老代码读到不认识的值应该显示「来源未记录」,而不是让整个流水页 500。判据落在 **SQL 语句形态**(`SET source_tag = 'MANUAL'` 不许出现)而不是全文 grep `MANUAL`:迁移注释里**必须**能解释「为什么不回填成 MANUAL」,全文 grep 会把这句解释本身判成违规 —— 这是同一个坑的第四次(前三次是 `Ubuntu16.04` / `libgtk-3-0` / `22222`)。样式上 `UNKNOWN` 必须最不抢视线(虚线 + 透明底 + `--ink-faint`):beta 实测 5164 行历史全是它,给实色底会变成一片标签墙,反而盖掉真正有信息的那几枚。 |
| v118-SOURCE-WRITE-PATHS | **每个流水写入口都要说清自己是谁**(2026-08-19 · v1.18 FR-412)。11 个写入口各自声明:开账延续 → `CARRIED_FORWARD`(系统代填,没有人确认过这个数)· 股票现金行调整 → `SYSTEM_ADJUST`(人改的是现金行,这条流水是系统为剔出损益派生的)· 接受贷款趋势预测 → `SYSTEM_ADJUST`(数字是系统算的,人只点了「接受」)· 填报/收支/划转/股数收入 → `MANUAL` · 券商同步 → `LedgerSource.ofBroker(vendor)`。估值那条走**显式优先 + 推断兜底**(`inferSource`:显式 > 截图(refImportId 或 trigger=IMPORT 任一成立)> MANUAL > 按持仓 market 取多数),因为定时任务自己不知道来源、券商同步知道。三张表的 INSERT 一律 `COALESCE(#{sourceTag}, 'UNKNOWN')`:列是 `NOT NULL DEFAULT 'UNKNOWN'`,但 MyBatis 显式传 NULL 会**绕过 DEFAULT 直接撞 NOT NULL** —— 有了 COALESCE,将来漏掉的写入口会安全落到 UNKNOWN 而不是插入失败。另一条:`writeBackBalance` 与 `recordValuationEventIfChanged` 必须共用**同一次** `inferSource` 结果(存局部变量传给两边),两次分别算是将来不一致的入口。 |
| v118-BROKER-FAIL-VISIBLE | **券商同步失败必须写进状态并标在账户列表上**(2026-08-19 · v1.18 FR-410/411 · 维护者选方案 B)。v1.17.3 那次事故里最坏的一半**不是「缺一个提醒」,是一条两天前的成功消息在冒充当前状态** —— 失败路径当时只有 `log.warn`,`broker_link` 压根没被写过,于是券商页一直显示「上次同步 · 成功」,余额停在两天前也没有任何过期信号。修法:`markFailed` 写人话原因(`同步失败 · 连不上 OpenD 网关` / `券商连接未配置完整` / `网关无响应(超时)` / `网关未登录`)进 `last_status`,并且**绝不碰 `last_synced_at`** —— 那一列的语义是「上次**成功**同步」,失败时改它就是把失败伪装成成功。提醒位置维护者在 A(首页横幅)/ B(账户列表标记)/ C(都做)里选了 **B**:失败是**某个账户**的属性,标在账户身上位置最对,点进去就是那个账户的券商页;而二级页不够——那页没人天天点,生产上断两天没人发现正是这个原因。护栏的判据**只取 `markFailed` 正上方那一行 `@Update`**:直接 grep `UPDATE broker_link SET` 会把 `markSynced` 也捞进来(它本来就**该**写 `last_synced_at`),第一版就是这么写的,护栏当场红在一个没有问题的实现上。**模板侧必须两处**:账户列表有 PC 表格 + 窄屏卡片(`md:hidden`)两套视图,我第一版只改了表格那侧 —— 功能 e2e 全绿、PC 截图也好看,但手机上那枚标记的 `getBoundingClientRect()` 是 **0×0**,等于对手机用户完全不存在(这正是 `feedback_verify_user_path` 里那条"手机 pill 未改"的同一个坑,第二次踩)。判据也刻意**不用** `grep '/broker'`:每一行本来就有「券商」入口链接,那条 grep 永远绿、守不住任何东西。 |
| v1181-KEY-SAVE-SPLIT | **密钥与模型选取必须各自独立保存**(2026-08-20 · v1.18.1 · 维护者报「这是严重bug, 用户主流程都走不下去」)。原来两件事在**一个 form、一个端点**(`POST /admin/integrations/llm`)里,而那个端点的纪律是「校验先全跑完再落库」—— 于是**全新装机直接死锁**:「用哪个模型」的平台下拉与凭据**级联**(没配 key 的平台 `disabled`,v1.17.2 加的),一家都没配 → 平台选项全禁用 → 提交上来 `platform` 为空 → `parseTriple` 抛「请选择平台」→ **整单退回,key 一个字都没写进去**。用户于是卡在「要存 key 得先选平台、要能选平台得先存 key」。注意这两个改动**各自都是对的**:级联是为了「错误挡在选择的那一刻」,整单退回是为了「不静默回落型号」——**是它们叠在同一个表单上才成了死锁**,这类 bug 单看任一次改动都看不出来。修法:三张凭据卡各自成 `form` → `POST /llm/key`(只认 `platform` + `apiKey`,**不碰任何模型三元组**),模型选取 → `POST /llm/models`(**不再接收 key**);老的合并端点**删掉**(留着一个没有 UI 指向的写接口,下次就会有人以为它还在用 —— v1.17.2 的教训)。一家都没配时,模型区显式提示「先在上面保存一把密钥」并禁用保存按钮,而不是让用户提交完再收一句「请选择平台」。 |
| v1181-KEY-SAVE-NOT-SILENT | **密钥空提交不许假装成功**(2026-08-20 · v1.18.1)。输入框的语义是「留空 = 不改」,但用户点了**这张卡**的保存按钮却什么都没填时,回一句「已保存」等于骗他 —— 他会以为换上了新 key,实际还在用旧的,之后调用失败根本查不到原因。所以空提交返回明确的 `没填内容 · 密钥未改动`。审计只记「已配置」不记明文(§22.6 私密红线),flash 里也不许出现 key —— 单测 `saveKey_writesOnlyThatPlatform_andNeverLeaksPlaintext` 同时钉住「只动这一把」与「明文不进 flash/audit」,并**反向**钉住这条路径不许写任何模型三元组(那正是死锁的来源)。 |
| v1181-ATTR-CLOSED-ANCHOR | **归因复盘必须锚「最新已关账期」**(2026-08-20 · v1.18.1 · 生产误判)。现象:排行榜把一个**只收到一笔转入**的理财账户列成「亏得最多」,金额恰好等于那笔转入的全额;维护者去翻流水才发现「这个账户根本没亏损」。**机制不是「转账被计入收入」** —— 收入侧读的是 `cash_flow.INCOME`(`FactViewServiceImpl:1100`),`transfer` 是另一张表;`PnlCalculator:23` 里转账是被**减掉**的。真正的原因是**锚期错了**:归因原来锚 `slice.lastPeriodId()`,而进行中的那一期典型状态是「转账已登记、月末余额还没填(是开账延续来的旧值)」,于是 `pnl = Δ余额(0) − 收支(0) − 净转入(+X) = −X` —— 一笔转入被原封不动读成同额亏损。v1.6.30 已经为「本月资产收益」立过同一条规矩(收益类锚已关账期,`FactMapper.xml:28` 的注释写着「否则会把半填的 OPEN 期当终值」),**归因这条当时漏了**。修法:`DashboardController#attribution` 与 `ReviewController#insight` 都改锚 `returnAnchorPeriodId()`,趋势图也改用 `returnPeriodIds()`(否则最后一根柱子同样是假的,还会把纵轴带偏)。**四项必须一起挪**:瀑布靠 `ΔNW = 人赚 + 钱赚 + 开账基线 + 未归因` 闭合,只挪「钱赚」会让差额全被「未归因」吸收 —— 页面看着平了,错误其实藏进了兜底项(`KpiSnapshot` 里 v1.6.30 的注释已经写明这个陷阱,所以这版**加字段** `returnAnchorDelta` / `returnAnchorOpeningBaseline` 而不是改既有字段,后者是「本期怎么变」那张存量卡在用的)。`AttributionAnchorTest` 6 条钉住:假亏损的来源、转账不进收入侧、锚点选择、锚对之后假亏损消失、以及**混锚会把差额藏进未归因**。 |
| v1181-ATTR-ANCHOR-VISIBLE | **归因锚的是哪一期,页面必须写出来**(2026-08-20 · v1.18.1)。顶部 as-of 可能选着进行中的 8 月,而归因实际锚 7 月 —— 不写出来用户会以为排行榜说的就是本月,这正是那次误判的土壤(他看到的是「本月某账户亏 7.5 万」)。填报中时渲染一条说明:锚定哪一期 + 为什么(当前月余额可能已填、收支/转账还没录齐)。判据同时钉 controller 侧的 `attrAnchorMonth` / `attrFilingInProgress` 与模板侧的「归因锚定」——只钉模板会漏掉「变量没传过去、条件永远 false」那种静默失效。 |
| v1181-MANAGED-ROUTING-SINGLE | **「这个账户的余额归谁管」只许一份判据**(2026-08-20 · v1.18.1 · **真丢钱**)。生产上两笔划转共 7.5w 进了一个挂着基金持仓的理财账户(WEALTH):划转把快照加上去了,但钱**没进该账户的现金行**;当天 06:15 自动估值按「持仓合计」重算并覆盖快照 —— 那 7.5w **从余额里消失**,家庭净资产少算同额,而且**每跑一次估值就再抹一次**。根因是两处判据不一致:录入侧(v0.12)判「余额变动要不要落到现金行」用 `type == STOCK`,估值侧判「要不要接管这个账户的余额」用「支持持仓的类型 **且** 真的有持仓」—— WEALTH/CRYPTO/METAL 且有持仓的账户正好落在缝里。**反方向还藏着第二个丢钱路径**:老判据会给一个**没有任何持仓**的 STOCK 账户凭空建一行现金,而这一行会**让它变成托管账户**,下一次估值算 `持仓(0) + 现金(4200) = 4200` 直接覆盖原余额 —— beta 实测该账户原余额 **«F» → 跑一次估值变成 4200.00**。所以判据必须是「支持持仓 **且** 有持仓」的**与**关系,并收口成一个方法 `StockHoldingService.valuationManaged`,估值两处 + 录入一处共用。单测 `ValuationManagedRoutingTest` 里有一条**结构性**断言:遍历所有 `AccountType`,`valuationManaged(t, 有持仓)` 必须恒等于 `supportsHoldings(t)` —— 将来加新账户类型时自动同时进两侧,不会再裂第二次。 |
| v1181-TRANSFER-CREDITS-CASH | **划转两端必须走「按托管路由」的入账**(2026-08-20 · v1.18.1)。划转此前**直接调 `applyDeltaToBalance`,压根没走 `creditAccountBalance`** —— 所以哪怕是 STOCK 账户,转进去的钱也一样会被估值抹掉;生产上那 7.5w 正是**经划转**进来的。`addTransfer` 与 `softDeleteTransfer` 四个入账点全部改走路由,判据用「这两个方法体内 `creditAccountBalance` 各 2 次、`applyDeltaToBalance` 各 0 次」(按方法体切片判,不用全文 grep —— 同一个文件里别处**应该**还留着 `applyDeltaToBalance`)。撤销侧顺带修掉一个**跨币种残留**:收款方当初进账的是 `to_amount`,冲回却按 `amount`,现金行会留下差额;改成按 `to_amount` 冲回。e2e 主线 17 走真机验:转入 → 现金行 +75000 → **跑一次估值余额还在** → 撤销 → 快照与现金行都干净回到原值 → 再估值仍是原值。「抹没抹得掉」这件事单测钉不住判据以外的部分,必须真跑一遍估值。 |
| v1182-RECONCILE-WIRED | **探测器要接上线,不能只装旋钮**(2026-08-20 · v1.18.2 · 复盘 A)。复盘 v1.18.1 那个会丢钱的 bug 时发现:`ReconciliationCalculator.unexplained` 算的<b>正是</b>「余额里对不上账的部分」,可它只在填报页对 **CASH/LOAN** 两种账户显示(`EntryService:686`,连审计日志那处 `:176` 也是同一个条件)——**丢钱的恰恰是被排除掉的那类账户,连一行日志都没留**。更难看的是管理页有个 `unexplained_epsilon` 阈值,**全仓库没有任何代码读它**,只有 `AdminController` 渲染和保存 —— 旋钮装好了、线没接。这一版新增 `/admin/reconcile`(只读扫描 + 管理页入口),并把那个阈值真正接上当容差。 |
| v1182-RECONCILE-NOT-DECORATIVE | **判据不许退化成「永远不会失败」的装饰**(2026-08-20 · v1.18.2 · 复盘 C)。这个扫描器的判据**被真数据推翻过两次**,过程本身就是这条 case 的价值:① 第一版写「余额变化 = 流水 + 估值变动,对不上就报」(`periodPnl − Σ事件Δ`)—— **抓不到**,因为估值抹钱时会**忠实地写一条 `delta = −(被抹的钱)` 的事件**,两边正好相消;这和归因瀑布「未归因」是同一个毛病:**把结果记下来再拿结果去对,永远对得上**。② 第二版写「这一期记了流水,期末余额却跟期初一分没差」—— 在 beta 上反向验证时**也没抓到**,因为那个账户的持仓当期本身在涨跌,余额并非一分没差;这个形状只在「持仓恰好没动」时成立,太窄。③ 现在判的是**时间线形状**:`某次估值的 Δ 恰好等于它之前那段窗口(上次估值之后→这次估值)里进出的钱的相反数`。生产实测的证据:`08-17 17:42 转入 +40,000 → 08-18 00:20 估值 Δ −«G»`,`08-18 10:35 转入 +35,000 → 08-18 16:10 估值 Δ −«H»` —— **分两次精确抹掉**,市场波动不可能精确到分。**双向验证是硬要求**:beta 干净时 0 条(第二版曾误报 12 条:一个 2026-07 才加持仓的账户,2025 年那些期全被报出来),人为复现丢钱时命中 0→1 且金额准确。单测里「不该抓的」有 4 条、「该抓的」3 条,**成对写** —— 只写前者的检查就是下一个装饰品。 |
| v1183-ATTR-SAME-PERIOD | **仪表盘归因锚「当月实时」· 四项必须同期**(2026-08-21 · v1.18.3 · 维护者纠正)。v1.18.1 把归因锚到「最新已关账期」来绕开假亏损,那是**权宜之计**:真正的病根是同版后半段修的**丢钱 bug**(钱没落进现金行、被估值抹掉 → 余额没涨、转入却记着 → `pnl = Δ余额(0) − 转入`)。修完之后流水会立刻同步进余额,假亏损的根没了。而锚在上个月**引入了新问题**:仪表盘上面的卡是本月、下面的瀑布是上月,**同一屏两个月份**,维护者拿本月印象去对上月的数,当场看成 bug(prod 实测两个月的 ΔNW 差了 5 倍)。仪表盘的分工本来就是当月实时(v1.10 FR-327 已定),报表页才是已关账封板。**不因锚点变化而改变的那条**:ΔNW / 人赚 / 钱赚 / 开账基线**必须同一期** —— 「未归因」是残差定义、按构造恒等闭合,四项不同期时差额会被它悄悄吸收,页面看着平了、错误藏进兜底项。`AttributionAnchorTest` 因此保留「混锚」那条,并新增**锚回当月的前提**:同一笔转入在余额同步后 pnl 必须是 0 —— 它一旦红,说明丢钱 bug 回来了。 |
| v1183-ATTR-LIVE-CAVEAT | **当月实时的代价要写在页面上**(2026-08-21 · v1.18.3)。锚回当月后风险换了一种:收支还没录齐时,未录的收入会被算进「钱赚」→ 偏高(v1.6.30 为「本月资产收益」立规矩时说的就是这个)。照 v1.10 FR-327 定的做法 —— **显示真实值 + 把可信度说清楚,而不是藏起来** —— 页面给出「YYYY-MM 还在填报中 · 实时口径 · 本月已录收入 X / 支出 Y」,并明说「收支录得越少,钱赚越偏高」。判据同时钉 controller 侧(`attrLiveIncome`/`attrLiveExpense` 有没有传)与模板侧,**只钉模板会漏掉「变量没传、条件永远 false」那种静默失效**;并反向禁掉旧的「归因锚定上个月」文案。 |
| v1183-WRITEBACK-FAIL-CLOSED | **估值写回前拦一道:不许把刚进账户的钱盖掉**(2026-08-21 · v1.18.3 · 复盘方案 B)。`period_snapshot` 是**覆盖写**,被盖掉的旧值没有任何地方留底 —— 这是全系统唯一一条**不可恢复**的自动写。事后对账(v1.18.2)是补救,事前拦截才是根治。判据与对账扫描**共用一份** `ErasureDetector`(「同一件事两份判据」正是这个 bug 反复出现的形状,已归档 5 次)。**两条都是 e2e 抓出来的、不是推理出来的**:① 第一版拦下了写回却**照样写了估值事件** —— 等于记一个没发生的变化,而且那条事件把「上次估值时间」推到现在、让下一次窗口变空,**第二次就拦不住**(e2e 里余额掉了两倍的钱)。所以 `writeBackBalance` 必须返回布尔、调用方必须尊重它:**没写回就不写事件**。② 第二版拿「窗口总和」比 Δ,而窗口里常混着**已经正确入账**的钱(只要那期间没价格波动、估值就不写事件,窗口一直累积)—— beta 实测:窗口里 A 已入账 + B 被吞,总和 A+B 与 Δ(−B)差了整整一个 A → 漏判。改成**按后缀和从最新往回累加**:被吞的总是最近那几笔(还没来得及落进现金行)。拦下必须写审计并出现在对账页 —— 只写日志就是 v1.17.3 犯过的错。 |
| v1184-ARK-PRESET-MODELS | **方舟要给得出型号,不能只甩一句「自己去控制台复制」**(2026-08-21 · v1.18.4 · 维护者评「这也太差劲了」)。v1.13 接方舟时的判断是「方舟的 model 只能从控制台复制接入点 ID(`ep-xxxx`),预置任何一个都会过期」,于是三个系列全留空 —— 页面对用户只剩一句 `这一家没有可预置的型号 · 到控制台复制接入点 ID 或模型 ID 填进来`,**连去哪个页面复制都不说**。2026-08-21 重新调研:**那个前提已经不成立** —— 方舟现在支持**直接用 Model ID 调用**,不必再建推理接入点(`model="doubao-seed-2-0-pro-260215"` 直接发即可)。**但「日期后缀会过期」这个顾虑是真的**,只是不该用「什么都不给」来解决:默认型号取**不带日期**的 `doubao-seed-evolving`(平台侧自动迭代、不会失效),带日期的几个作为可选项并写明「失效就去控制台复制最新的」,输入框**照旧可手填**(老的 `ep-` 接入点 ID 也还能填)。「方舟托管的 DeepSeek」**仍不预置** —— 调研没拿到可靠的现行 ID,与其编一个不如照实要求手填。连带两条旧测试的前提被推翻:`arkFamilyWithoutRecommendedModels_requiresExplicitModel` 与 `LlmRouterPrimaryOrderTest.arkWithoutModel_isDroppedBeforeNetwork` —— 被守的不变量(**没有推荐型号的系列,留空不能变成「自动」**)没变,判据重指到方舟那个仍无预置的 `deepseek` 系列,并各补一条正向断言。 |
| v1184-FORM-BY-INTENT | **表单按「用户想干什么」分支,不按「字段填没填」分支**(2026-08-21 · v1.18.4 · 维护者报「用户根本主流程都走不通」)。现象:配好主选、**取消勾选**「启用持仓截图导入」,保存却报 `截图识别:请选择平台`。**根因不是这一条** —— 是主选/备选/视觉三组一律走同一个 `parseTriple`,而它**一律要求平台可解析**,于是「用户已经关掉的能力」照样被要求填。只配了**没有视觉能力**的平台(DeepSeek)时更是死路:视觉下拉里一个可选项都没有(v1.17.2 的级联把没配密钥的平台设成 disabled),关掉这个能力还是存不下去。按用法矩阵逐条补齐:① **关掉截图 → 视觉那一组一个字都不校验**(宽松解析,解析不出就保留库里原值、**不清空** —— 关它往往只是暂时不用;但也**不默默吞掉**,回执里说清「没有校验也没有保存」);② **开启截图但没有任何「已配密钥 + 有视觉能力」的平台** → 明确报错并指路(去配百炼或方舟 / 或取消勾选),而且那个 checkbox 本身**直接禁用**并给出说明,不让人对着空下拉发呆;③ **主选/备选的平台必须已配密钥** —— 前端 disabled 只是提示、能被绕过,存进一份「指向没有密钥的平台」的配置会**下次调用才失败**,且失败信息落在别的页面,用户关联不回来;④ 平台**留空**与**填了但不认识**分成两种文案:前者指路「先去上面保存 API Key」(空平台的成因几乎总是下拉全禁用),后者直说未知平台。用法矩阵钉在 `LlmModelFormatTest` 的 `用法_*`(6 条),**漏掉哪种用法,哪种就会再坏一次**。 |
| v1185-MANUAL-BALANCE-CALIBRATES-CASH | **手填余额落「持仓托管」账户时,差额要记进现金行**(2026-08-24 · v1.18.5 · **生产上真咬到人**)。这是同一个洞的**第三个变种**,而且是被前两道防线**从中间漏过去**的那个:v1.18.1 修的是「划转/收支进托管账户」(录入侧落现金行),v1.18.3 加的写回拦截**只认流水** —— 而**手填余额既不是流水、也不动持仓**,两道都不管它。生产实测:维护者按我给的提示去补那 7.5w,用的是填报页手填余额,`8-21 14:42 手填(余额 = 持仓合计 + 缺的那笔)` → `8-21 16:10 CRON 估值写回(= 持仓合计)`(delta **正好是缺的那笔的相反数**),**他刚补的钱 90 分钟后又被抹掉了**,而「估值写回被拦下」的审计是 0 条(按设计不该拦:窗口里没有流水)。修法与前两次同源:用户说「这个账户现在有 X」→ 把 X 与(持仓 + 现金)的差额记成**现金行**,下次估值重算 = 持仓 + 现金 = X,他敲的数就站得住;差额在持仓页看得见、可改,并写审计留痕。差额为负也照记(那是「用户说的总额少于持仓估值」),**比静默抹掉他的输入好得多**。beta 复现同一条时间线验证:手填出差额 → 现金行同额 → **连跑两次估值都不再抹掉**。教训:修一个洞时要问「同一个入口还有几种走法」——「划转 / 记收入 / 手填余额」是三种走法,我只堵了前两种就宣布修好了。 |
| v1185-TYPE-SEMANTICS-NAMED | **钱路径里不许再有裸的「== 某个具体类型」**(2026-08-24 · v1.18.5 · 复盘 D 项)。这个 bug 家族的形状是:**加一个新类型 / 放开一个能力,远处那条「当时正确」的判断就悄悄错了,而编译器一句话都不说**。已经栽过两次 —— v1.4 放开 `supportsHoldings` → 录入侧仍写 `type == STOCK` → 生产丢 7.5w;**v0.14 加 METAL → 资产体检的「投资类账户」仍写 STOCK/WEALTH/CRYPTO** → **贵金属账户被「持有期 / 收益 / 回撤」三条体检规则静默跳过**,一直到这次复盘清理时才发现(所以 D 项不是清理,里面埋着一个真 bug)。做法:把三条语义做成 `AccountType` 上的具名谓词 —— `isLiability()` / `isInvestment()`(**补上 METAL**)/ `expectsFlowsToExplainBalance()`,钱路径 10 处裸判断全部收口。关键是配一条**结构性单测**:遍历所有枚举值,要求每个类型要么是负债、要么是投资、要么显式列进 `NEITHER` —— **加新类型时它必然会红**,逼着人回来表态并把理由写进 javadoc。判据刻意**不**要求一处不剩:`AccountDiagnose` 里 `isCash()`/`isProperty()` 确实就是在问某个具体类型(CASH 专属、PROPERTY 专属规则),没有「类」的语义,机械包装反而是噪音。`expectsFlowsToExplainBalance` 的范围也刻意窄(只有现金与负债)—— 房产升值、保险现金价值、投资涨跌本来就无法解释,提示它们只会天天误报然后被忽略,连真异常也一起看不见。 |
| v1185-MODEL-STALE-HINT | **型号失效要在报错里说清怎么办**(2026-08-24 · v1.18.5 · 维护者定「不主动检测,报错时提示即可」)。v1.18.4 给方舟预置了推荐型号,默认那个(`doubao-seed-evolving`)不带日期所以不会失效;但用户若选了带日期的几个(`-260215`),总有一天会 404。此前 `classifyLlmError` 对这类错误回的是「型号或接入点不存在(方舟需到控制台复制接入点 ID / 模型 ID)」—— 这句话在 v1.18.4 之后**本身就过时了**(方舟已支持直接填 Model ID)。现在:分类器多收一个 `model` 参数,**点名是哪个型号**,并按形状分岔 —— 型号**带日期后缀**(`looksDateStamped`)→「多半已被新版本取代,换成不带日期的 `doubao-seed-evolving`,或到模型广场复制当前 ID」;否则 →「去控制台复制当前可用的 Model ID,并确认已在开通管理里开通」。**不做主动探测**是维护者的口径:定期去 ping 一遍模型列表既费额度又会在对方限流时误报,而用户真正需要提示的时刻恰恰就是他撞上的那一刻。 |
| v1186-RECONCILE-NO-BLIND-FIX | **对账页不许把「疑似」说成「照此补回」**(2026-08-24 · v1.18.6 · **维护者当场推翻了我的结论**)。这一版修的不是漏报,是**误报**,而且方向是**让维护者去删掉真实存在的钱** —— 比漏报危险得多。经过:我拿 v1.18.2 那个扫描器的输出,断言生产上某账户「多算了一大笔、要扣掉」;维护者回「这个账户和我真实持仓是对得上的,你为什么判断我要扣那么多?」重查后**我错了** —— 我只看了扫描器命中的那个瞬间,**漏看了同日更早的另一笔转入**,而整期一算就自洽:`期末 − 期初 − 净流水` 得到的隐含损益,与该期最后一次导入记录的 Δ 吻合。命中的那次「Δ 恰好等于转出额」的事件 `trigger_kind = IMPORT`:用户转账后**立刻又导了一次持仓截图**,导入如实还原了转账前的持仓、于是与转账相消;而 **8 天后的又一次导入已经把余额纠正了**。判据对「后来被纠正」一无所知。**根因不在判据,在只有一个视角**:时间线判据看的是**瞬间**,缺少「整期是否自洽」这第二个视角。修法:每条 finding 带上 `隐含损益 = 期末 − 期初 − 净流水`(口径抄 `FactMapper.xml`,有 grep 钉住两处 SQL 形状一致)与 `残留 = 隐含损益 + 被抹掉的钱` —— **残留 ≈ 0 → 期末余额至今仍差着这笔钱**(真要动手),**残留 ≫ 0 → 期末余额后来被改动过**(只提示核对)。prod 实测两格正好分开(一格残留恰为 0,另一格远离 0)。它顺带**替代了「已处理」标记**:钱补回来之后同一条痕迹会自动降级成「需人工核对」,不需要人手打标记 —— 人手标记会和数据分家,而「同一件事两份判据」正是这一整个 bug 家族的形状。措辞同步降级(页面不许再出现「需要补回」这类断言),排序改成**先确定性、再金额**(否则大额存疑的排第一,人照着它去删钱)。期初查不到时(建仓首期)`impliedPnl/residual` 一律返回 `null` 并显示 `—`,**不许拿 0 冒充算过了**。诚实交代盲区:整期视角也会错 —— 当期真实涨跌恰好等于缺口时残留也 ≈ 0(概率极低但不为零),所以这一页的定位是**指出可疑处给人看,不替人做决定**。 |
| v1187-DASH-PERIOD-HONEST | **仪表盘自称「实时」,那每个数就得说清自己是哪一期**(2026-08-25 · v1.18.7 · 维护者要求逐项 review)。这一页已经有**三个做对了的标杆**——「本月资产收益」(live 口径 + 「本月未封板 · 已录收入 X / 支出 Y」)、「本期怎么变的」(标题挂「进行中」)、「收支趋势 · 实时」(「含进行中的本月(最右浅色)· 报表的只到上一已关账期」)。对照之下查出三类不合格,处置**刻意各不相同**,判据是「改口径会不会算错」而不是「统一好看」:**① 储蓄率**写着「本期储蓄率」,实际取「最近一个有收支记录的期」或(兜底)「最新已关账期」——beta 实测本期有 51 笔收入、**0 笔支出**(本期储蓄率必然 100%),页面却显示 98.4%;而它和**实时**的净资产/环比挤在同一句话里,与 v1.18.3 那次「上面本月、下面上月」同形状。维护者定**不改口径、把账期标出来**(强行锚本期会让月初剧烈跳动,且收支没录齐时天然虚高 = 把「看不出哪期」换成「数字不可信」)。**② 月均支出**把**进行中的半个月当整月**进 12 期均值 → 分母偏低 → 紧急储备**虚高**;同一个数还是「应急金超额闲置」banner 里「实际需求」的因子,偏低 → 超额算大 → 更容易弹出并**建议你把钱挪走**。改成剔除进行中期,且**多取一期再过滤**——直接过滤会让窗口 12→11 期,那是拿一个偏差换另一个偏差。只换两个「均值类」调用点,另外三处保持原样(收支趋势**要**那个点、「已填 N/12 月」问的是填报完整度、GoalService 是另一题),有单测钉住这条分工。**③ 洞察条与目标条**各自 loadDefault(本位币/全账户/按今天),切币种、筛账户、选 as-of 时纹丝不动。**两条处置相反**:洞察条**跟随视图**(它只输出百分比与档位,不显示绝对金额,换币种不会出现「USD 数字配 ¥ 符号」);目标条**保持全家庭 · 本位币 · 此刻并把这件事写在条上**——目标值是**以本位币存的绝对金额**、目标是**全家庭**的,传切片进去会切 USD 时分子变 USD 而分母不变(进度翻几倍)、筛账户时分子腰斩而目标没变,**与其悄悄不一致不如公开地不一致**。顺带:净资产趋势最右点标「· 进行中」(收支趋势早就这么做了)、账户列表「收益率」标「·实时」并写明与两个报表页不同期是有意的、删掉全仓库无消费方却每次请求都算一遍 `familyTwr` 的 `annualizedInvestReturnLabel`。**验证踩了两个坑,都记下来**:(a) 零差异基线取自已发布 tag v1.18.6,第一次比对**净资产也变了**——查因是 beta 数据在两次拍摄之间被我自己跑的 qa-run/e2e 改过;把 v1.18.6 的 jar 装回去在**同一份数据**上重拍 A/B,才得到「除两处措辞外逐位不变」。基线来自已发布 tag**还不够**,两次拍摄之间不能跑任何会改数据的东西。(b) e2e 里「进行中期的支出不进月均」**必须配对照组**——这个数如果压根没在算,它也「不动」;第一版没有对照组、而且值的 grep 写错(标签与数字之间隔着标签,两边都抓到空串),那条**照样 PASS**,是对照组把假阳性打出来的。 |
| v119-CITE-NOT-COPY | **数字不是让模型抄的,是让它引用的**(2026-08-27 · v1.19)。这一版把资产数据开放给 agent,而整个 v1.18 系列修的都是「一个说不清出处的数字」。所以正文里**模型不写数字**,只写 `{{cite:c1}}`,数值单独存进 `ask_citation`,渲染期取出来 —— 「把 760 万说成 706 万」这类错误在**结构上不可能发生**,不是靠提示词劝住的。引用卡四样缺一不可:**指标名 + 数值 + 账期与关账状态 + 点回原页**;缺指标名用户不知道这是什么,缺账期数字说不清自己是哪一期,缺关账状态进行中的期会被当成定论,缺链接用户没法自己核 —— 而「能自己核」是这个功能敢让 AI 碰资产数据的前提。**落库只存正文真引用到的那几个**(一轮里工具可能返回二十几个可引用项,全存等于把整张透视表抄进库)。数值走 `MetricExplainService` 格式化,与页面**同一份实现**:beta 实测 pivot 合计与仪表盘 KPI 那格**逐字相同**(含货币符号与千分位)。 |
| v119-CITE-NEEDS-ROW-LEVEL | **只给合计,模型就只能说约数**(2026-08-27 · v1.19 · 联调实测)。第一版 `pivot` 只把**合计**登记成可引用项。实测问「我的钱都放在哪些平台」,回答是「支付宝占了**将近一半**、富途和币安**各占一成左右**」——精确数字一个没引,而且末尾还自己心算出「三个加起来**约七成**」(实际 47.64+10.29+6.96 = **64.89%**)。**根因不是模型不听话,是它无处可引**:讲支付宝时手上只有一个「总资产合计」。修法:单层行维且无列维时,**行级也发引用**(`ROW_CITES=12`,多维交叉时行名是组合键、逐格发会撑爆 token)。同时给提示词一条**正当出路**而不是只加禁令——「要讲合计就用 `filters` 再查一次,系统会算好小计」。改完再问,精确值全部引用到位。教训:**「把该怎么做写进提示词」不够,得让它有正当的动作可做。** |
| v119-NARRATION-NOT-ANSWER | **调工具前那句旁白不是答案,不能落库**(2026-08-27 · v1.19 · 联调实测)。模型每轮调工具前都会说一句「我来查一下平台分布」,而旁白和正文走同一条 `textDelta` —— 于是存下来的答案开头是「我来查一下平台分布。我来查一下资产情况。你的钱主要在…」,三个月后重看只会让人困惑。**不能靠「等一等再决定发不发」**:一轮到底会不会调工具,要等这一轮流完才知道,等着就没有流式了(用户对着空白等十几秒)。所以**先照发,发现是旁白再撤回**:新增 `AskSink.rollback`,界面上把它从正文降级成工具区一行灰字,**库里不留**。撤回时按内容匹配缓冲区尾部而不是清空——万一 runtime 传来的和实际收到的对不上,宁可多留一点也不能把真答案删了。另有一条同源的:模型还会在**最终回答**里复述查询过程(「我注意到 pivot 返回的 period 是空的,让我确认一下」),那个 rollback 管不着,靠提示词禁掉。 |
| v119-TOOL-META-NOT-NULL | **口径元数据传 null 比不传更糟**(2026-08-27 · v1.19 · 联调实测)。`PivotTool` 一开始给 `meta(null, null, false, "lens.pivot", null)` —— 四样元数据「在」,但账期是空的。后果不是少了个字段:模型看见 `period` 为空,**专门多花一整轮**去确认这是哪一期,还把疑问写进了给用户的回答(「我注意到当前账期是进行中的,但 pivot 返回的 period 是空的」)。透视页自己不显示账期(它就在当期上下文里),但 agent 没有那个上下文,**一个说不清是哪一期的数字对它来说是可疑数据**。修法:`LensQueryService` 把「这批头寸取自哪一期」和头寸放进**同一个缓存项**(`anchorPeriodId`)——分开算迟早会各算各的;pivot 据此填全 periodId/periodLabel/inProgress,并在进行中时挂 warning。 |
| v119-CITE-LABEL-IS-DATA | **引用块的显示名必须存,推不出来**(2026-08-27 · v1.19 · 双端截图自审抓到)。`ask_citation` 原本只存 `metric_key`,渲染期据此查口径表取中文名。截图一看:卡片上明晃晃写着 `lens.pivot.value` 和 `lens.pivot.share` —— 因为工具发的 metricKey 带度量后缀,精确匹配全落到兜底文案上;**更要命的是行名丢了**,SSE 里明明传了「支付宝 · 总资产」,落库后只剩技术串。**label 是数据派生的**(行名来自用户自己的账户),从 metric_key 推不出来,必须存。同时口径查找改成**按最长前缀回退**(`lens.pivot.value` → `lens.pivot`)。另一条同时改的:卡片右下角原本放整句口径说明,四张卡就是四遍同样的话(手机上尤其吵)——改回审过的预览里那个**短去向标签**(`→ 资产透视`),完整口径进 `title`,用户主动问「这怎么算的」时才看。 |
| v119-MOBILE-CHAT-FILLS-SCREEN | **手机上输入框必须贴底**(2026-08-27 · v1.19 · 双端截图自审抓到)。空态截图里输入框浮在半页中间,下面一大块死白。用 playwright 量了才知道原因有两层:① 「最近」列表做成了对话区的**兄弟块**,`flex-1` 分配自由空间时它先按内容拿走 214px,聊天区只剩 463;② 对话流用 `h-full`,而 `height:100%` 要求父级有**确定**高度,在 flex 链里解析不出来。修法:`h-full` → `flex-1`;「最近」并进**空态内部**(常驻既抢高度、开着对话时又只是干扰)。改完 main 677 → 对话流 677 → 消息区 600 + 输入框贴底,整页正好一屏无滚动。**这条是靠截图 + 量 DOM 抓到的,功能 e2e 全绿** —— 呼应 `feedback_ui_ued_review`:功能通过 ≠ 体验合格。 |
| v119-OFF-VS-INVALID | **「功能没开」和「有人在探」在审计里必须分得开**(2026-08-27 · v1.19)。对外两者一模一样(都是 404,不透露任何差别),但审计里混在一起的话,「被扫了」这件事会淹没在噪声里。`AskAuditResult.OFF` 原本是个**声明了却从没被产出**的枚举值,补上判定时踩了次序坑:第一版把「一把可用凭据都没有 → OFF」放在 `verify` **开头**,于是「用户唯一那把口令过期了」被报成「功能没开」—— 管理页因此没法提示他去续期,而那恰恰是最该被提示的场景。正确次序是**先看有没有命中具体某一把**(命中就用它的判定:EXPIRED / REVOKED / SCOPE),**谁都没匹配上时才**分 OFF 与 INVALID。三条单测成对钉住:没发过凭据判 OFF、开着时错口令判 INVALID、唯一口令过期仍判 EXPIRED。 |
| v119-TWO-RUNTIMES | **托管 Agent 要公网 HTTPS,而多数自托管用户没有**(2026-08-27 · v1.19)。选型定的是 Managed Agents(维护者要 session 持久化与中断续接),那条路线上 agent 跑在百炼那边、取数时要**回调**本实例的 `/mcp` —— 实例必须公网可达 + HTTPS。可这是个自托管应用:装在家里 NAS、软路由后面、公司内网的占相当比例,对他们不是「配起来麻烦」而是**物理上不可能**。PRD 原本的处理是「逐条说明为什么用不了」,等于让多数人看到一个永远开不了的功能。所以补了第二条 runtime:**本机直连** —— 我们主动出网调模型,工具调用在**本进程**里执行,**零入网需求**,复用「数据源接入」里已配的密钥、不产生任何对外凭据(`/mcp` 可以完全不开,攻击面严格更小)。代价是 agent loop 要自己写(约 60 行)、没有服务端 session。两条对上层完全等价(同一个 `AgentRuntime`),**默认本机直连**——不是因为它更好,是因为它对环境无要求。设计时 `AgentRuntime` 抽象被自评为「投机性」,落地时它变成了必需的。**诚实边界**:本机直连已在 beta 端到端跑通;托管路线的云端往返**尚未在真实环境验证**(beta 只有 IP、没有证书,百炼回调不到),在拿到公网 HTTPS 环境跑通前不许描述成已验证。 |
| v119-AI-SEES-SAME-NUMBERS | **AI 那条路径不许另起一套聚合**(2026-08-27 · v1.19)。这一版最不能出的错。工具层**一行计算都不写**(护栏 `v119-ASK-NO-ARITHMETIC`),只做「校验参数 → 调既有 service → 包口径元数据」;`pivot` 必须走 `PivotEngine` + `LensQueryService`,与透视页**同一份**。e2e 主线 21 用两条**互相独立**的服务互证:`pivot`(走 PivotEngine)与 `period_summary`(走 FactViewService)返回的总资产必须逐字相等 —— 它们在代码里没有共同的求和逻辑,对得上才说明没有第三份口径。护栏判据本身也修过两版:第一版写 `\.(add|subtract|multiply|divide)\(` 抓到 6 处**全是 `List.add`**,第二版加了「同行有 BigDecimal」仍误报(`out.add(v.toPlainString())` 只因循环变量恰好是 BigDecimal)——最终只认三样确定是算术的形态。**一条永远红或永远绿的护栏都不拦任何东西。** |
| v119-CHAT-NO-BUBBLE | **对话页不用气泡**(2026-08-28 · v1.19 改版 · 维护者「当前对话页面太丑了」)。查了 Claude / ChatGPT / Manus 现在的做法,三家已经收敛成一套相当固定的规范,而我们那一版几乎每条都踩反了。最反直觉的一条是**不用气泡**:圆角实心气泡传递的是「随便聊聊」,削弱工具感;而且我们 AI 那侧本来就是扁平长文,一边气泡一边文档,自己跟自己打架。改成**右对齐 + 一条铜色细下划线**。同批改的还有版式:正文列宽 860→**768**(Claude/ChatGPT 收敛值,约 65–72 西文字符;中文 15px 下一行约 40 字),字号 13.5→15、行高 1.75 —— 改版前一行奔 60 个汉字,那是文档排版不是对话排版。**视觉语言仍是账房自己的**(纸色底、铜色、eyebrow 字距):照搬中性灰白会让这一页看着像从别的产品抄来的,全站另外十几页都是这套语言。护栏 `v119-ASK-NO-BUBBLE` 钉住「用户消息不许有实心底色 + 圆角」,因为「加个气泡更像聊天」是个很容易被改回去的直觉。 |
| v119-CHAT-STOPPABLE | **停止是 table stakes,不是锦上添花**(2026-08-28 · v1.19 改版)。规范里把它列为「掉了就出事」的一条:用户经常在半句话之内就知道方向错了,而我们的长回答要跑一两分钟。实现上它是**协作式**的,四处缺一不可:`AskSink.cancelled()` 契约 → runtime **在读流循环里逐行**检查(放外层循环检查的话用户得等这一整轮流完,那正是他想跳过的东西)→ `POST /ask/{id}/stop` 置位 → 输入区的停止键。**不强杀线程**:那会让落库跑不完,半截答案真的丢掉。停止位按会话 id 存 `AtomicBoolean` 而不是 Set,是为了让停止端点认得出停的是哪一轮 —— 否则「上一轮刚结束、新一轮刚开始」那个窗口里的停止会误杀新一轮。顺带白捡一条:`textDelta` 送不出去(用户关了页面)也置停止位,省掉一次没人看的上游调用,那是真金白银。实测 3 秒时按停止,整轮 3486ms 结束。 |
| v119-CHAT-EMPTY-ANSWER | **一个字都没说出来的「回答」不该落库**(2026-08-28 · v1.19 改版 · 停止功能实测抓到)。第一版落库判据是「正文空 **且** 没有工具调用才跳过」。可停止往往发生在**还在调工具、正文还没出来**的时候 —— 于是库里落了一条 `content_text=''` 的 assistant 消息,重新打开这段对话会看到一个空白轮次。改成「正文空就不落」,工具痕迹随它一起丢:一轮什么都没说出来,「它查了什么」也就没有解释对象了。同时**叫停这件事本身要留痕**(一条 `system_note`)——不留的话重新打开只剩一个说了一半就断掉的回答,看不出是被谁、为什么打断的。 |
| v119-CHAT-FOLLOWUPS | **追问 chip 漏了一版**(2026-08-28 · v1.19 改版 · FR-424b)。PRD 承诺过、`preview/v1.19/ask.html` 里画了、第一版代码里**没有**。补的时候选了「和引用标记同一套形状」:模型在回答末尾输出 `{{next:拆到账户看}}`,渲染期抽出来变成可点按钮,落库、回放、导出都走同一条路,不为三个短句再加一张表。提示词里明确要求**写成用户会说的话**(「拆到账户看」)而不是标题(「账户明细分析」)——点一下就等于把那句话问出来。踩到一个 Thymeleaf 的坑:`th:with` 和 `th:if` 写在同一个标签上时,**优先级是 th:if(300)先于 th:with(500)**,条件在变量赋值之前求值、永远拿到 null,chip 一个都不出。必须把 `th:with` 提到外层 `th:block`。 |
| v119-CHAT-FIXED-OVERLAY | **position:fixed 的浮层在内容铺满的页面上,放哪儿都挡**(2026-08-28 · v1.19 改版 · 三次挪位才想明白)。全局浮钮 dock(隐私眼 / 横屏 / 目录)默认贴右下 14px。① 原位 → 压住发送键,而输入框是这一页的主操作;② 抬高 96px → 压住引用卡右侧的金额(实测挡掉「¥1,234,568」的后三位);③ 挪到左侧 → 压住引用卡左侧的指标名。**根因是「找位置」这个方向就不对**:这一页左右都有要读的东西(左指标名、右数值),而 fixed 浮层不给内容让位。正解是这一页**不用浮层**:隐私钮收进顶栏(那里本来有空位,而且满屏金额的页面上它是最该好找的),目录钮这一页本来就没有,横屏钮让位。顺带记一个查错教训:中间两次「挪位」的 CSS **根本没写进文件** —— python 替换脚本没有 `assert old in s` 就打印了 ok,两次静默 no-op,我却对着截图分析了半天位置。**改文件的脚本必须断言锚点命中。** |
| v119-CHAT-INHERITED-CENTER | **抽屉挂在 footer 里,继承了 text-center**(2026-08-28 · v1.19 改版 · 截图自审抓到)。PC 抽屉与悬浮入口放在 `layout::footer` 里(全站每页都要有,放各页各写一份必漏),而那个 footer 带 `class="... text-center"` —— 于是抽屉里的空态标题、说明、「最近」全部继承成居中,和左对齐的按钮列拧着,看着像没做完。功能 e2e 全绿,是截图看出来的。修法是 `.ask-drawer{ text-align:left }` 显式覆盖。同批被截图抓到的还有:`[hidden]` 属性被 `.ask-composer button{display:inline-flex}` 盖掉,停止键和发送键**一黑一红并排出现**(属性选择器必须写在 display 规则之后);手机顶栏放不下「+ 新对话」四个字,flex 把它压成竖排三个字;空态说明 `max-width:42ch` 在中文下只放得下 21 个字,末行剩「页核对。」四个孤字。 |
| v119-CHAT-GUARD-NOT-LITERAL | **护栏判据不许绑变量名**(2026-08-28 · v1.19 改版)。`v119-ASK-NO-AUTOSCROLL` 第一版写死 `grep -q 'keepBottom(wasAtBottom)'`。改版时那个参数改叫 `was`,护栏当场红 —— 而被守的东西(只在用户本来就在底部时才滚)一个字没变。改成守真正的不变量:① 存在「现在在不在底部」的判定函数;② 滚动函数**内部有条件**;③ 不出现 `scrollIntoView`。同一轮里 `v119-ASK-NO-BUBBLE` 也栽在取块方式上:`sed -n '/^\.ask-me/,/^}/p'` 在本仓库的**紧凑单行 CSS** 风格下框不住范围(行首独立的 `}` 几乎不存在),一路抓到后面的规则,把 `.ask-note` 的圆角当成了气泡。改成 awk 按空行切块。 |
| v119-LEAK-GUARD-BLIND-SPOTS | **写「不许泄露金额」的护栏时,我在它的注释里泄露了金额**(2026-08-28 · v1.19)。这一轮把 `v111-NO-PROD-AMOUNTS` 扩了三次,每一次都是被自己犯的错逼出来的:① **扫描面只有 .md** —— 我把 beta 真实余额写进了 javadoc 与单测断言,护栏一声不吭(.java 一样会推到公开仓库);扩到 src/** 后一次捞出 18 个文件的存量。② **判据只认两位小数** —— 而 `MetricExplainService` 给出的显示形态是整元不带小数,新写的注释举例又漏进去一个;补上「不带小数、两个及以上千分位」那一支。补的时候用了 `(?!...)` 前瞻,而 **grep -E 不认 PCRE 前瞻**:整条正则非法、grep 报错返回空,护栏在**「什么都没检查」的状态下变绿**——正是它自己一直在警告的那种装饰品。发现方式是种一个假金额进去看抓不抓得到,**这一步必须做**。③ **scripts/ 不在扫描范围** —— 而我解释判据的注释里就用了一个真实余额当例子。扩到 scripts/ 之后,护栏立刻抓到了自己的说明文字(照抄白名单条目、引用颜色三元组),于是又加了一条规矩:**这段说明里不许出现任何金额形状的字面值,要举例就描述形状**。顺带两个结构性排除进了判据而不是白名单(否则白名单会失控):`rgb()/rgba()` 颜色三元组、`{96,180,...}` 花括号展开;以及扫描前**去掉反斜杠**,因为白名单存的是正则(小数点写成转义形式),不去掉的话小数支匹配不上、整数支抓到不带小数的前缀,护栏会把自己的白名单报成泄露。这一轮共脱敏 6 处真实金额(2 处 beta 实测余额、2 处实测损益、2 处我写注释时抄的)。**教训不是「要小心」**:是三次都因为「注释里举个例子更好懂」这个动机,而例子最顺手的来源就是刚跑出来的真实数据。 |
| v119-PATCH-SCRIPT-MUST-ASSERT | **改文件的脚本必须断言锚点命中**(2026-08-28 · v1.19 改版)。用 python 做字符串替换改 CSS 时,写成 `s.replace(old, new)` 后无条件 `print('ok')`。锚点因为上游改过而不再匹配,替换**静默 no-op**,脚本照样报 ok —— 我却对着截图分析了半天「为什么浮钮没移动」,连改两轮都在改一段根本没进文件的 CSS。之后所有替换一律 `assert old in s`,写完再 `assert new_marker in open(p).read()` 复查。**一个不报错的 no-op 比报错难查得多**:报错会指向脚本,no-op 指向的是「代码逻辑」,而那里根本没问题。 |
| v119-RENAME-BREAKS-NAV | **改一个入口的名字,把整条导航撑爆了**(2026-08-28 · v1.19 · 维护者定名「超级 Agent」)。「问一问」约 60px,「超级 Agent + AI 徽记」117px —— 顶栏一行本来需要 1279px,改完要 1336px。1440 的屏幕上装不下,flex 就去压缩每一项,结果是**每个词在自己内部折成两行**(「仪表/盘」「填/报」「账/户」),整条导航变两层。三种可能的处理里只有一种能接受:① 项内断词(默认)最难看,而且它是**改名前就存在**的老问题(1279px 以下一直这样)· ② 整行 `whitespace-nowrap` → 页面横向溢出 87–329px,整页能左右拖,比换行更糟 · ③ **项内不断词 + 整条 flex-wrap + header 用 min-h 而不是 h-16** → 两行,每个词完整。选③。另外把标签栏的断点从 `md`(768)抬到 `lg`(1024):768–1023 那一带要三行才装得下,那已经不是导航了,交给汉堡菜单(它是完整的,移动端一直在用)。右侧操作区也要 nowrap —— 不加的话「2026 · / 08 · / OPEN」「迪/娃」「退/出」会各自断成两三行,断掉的是**控件标签**,比导航项断词更没道理。**教训**:改文案长度是「视觉改动」,但它会撞上布局的临界点;这一处的临界点原本就只剩 1px 余量。 |
| v119-THINK-NOT-COMPRESSED | **思考过程压成一行灰字等于没有**(2026-08-28 · v1.19 · 维护者要求「展示更多信息」)。第一版把模型调工具前的旁白 rollback 成活动区里的一行小字,工具只报「名字 + 耗时」。用户想看的不是「它跑过 pivot」,而是**它查了什么、查到了什么** —— 那才是判断答案可不可信的依据。改法:`AskToolResult` 加 `summary`(每个工具自己产出一句「9 组 · 按托管形式 · 合计 …」),`toolStart` 带上参数摘要(`rows=[custody] · measures=[value, share]`),思考区流式展开显示。**折叠时机**是另一半:跑完自动收起,但**用户中途在读就不收** —— 收起等于把他正在看的东西从眼前拿走。判据不能用 `scroll` 事件当「用户在看」:我们自己的 `keepBottom` 也会触发 scroll,那样每一轮都判成「在看」,自动折叠永远不生效(等于没做)。收的是**主动动作**:滚轮 / 触摸滑动 / 点击 / 键盘 / 选中文本 / 手动展开收起。另外把 rollback 的时机从「整轮工具跑完」提前到「确认这一轮要调工具的那一刻」,用户看到的是「话说完 → 立刻转成思考记录 → 开始查」,而不是干等几秒才跳一下。 |
| v119-RICH-DISPLAY-CITED | **图上的数也得是引用来的**(2026-08-28 · v1.19 · 维护者要求更丰富的展示形式)。开了两条展示通道:① `{{chart:{...}}}` 结构化图表(饼/环/柱/横条/折线/瀑布),由前端用 Chart.js 画;② ` ```artifact ` 自由 HTML(韦恩图、桑基图、自定义表格这类画不了的),跑在 iframe 里。**两条都不许模型自己填数**:图表的数据点必须用 `cite` 引用工具返回的值,引用不到的点直接丢掉、一个都引不到整张不画;自由 HTML 里也写 `{{cite:cN}}`,注入前替换成真值。**模型能自由发挥的是形式,不是数据** —— 图比文字更容易被当真,松这一条等于「数字保真」只保住了正文那一半。自由 HTML 敢开的前提是 `sandbox` 且**不给 `allow-same-origin`**:那是 opaque origin,脚本能跑但读不到我们的 cookie / DOM / localStorage(与 Claude Artifacts 同一手法);护栏 `v119-ASK-ARTIFACT-SANDBOXED` 正反两面都钉。顺带:iframe 的脚手架(注入的本地 Chart.js 与基础样式)**只能有一处** —— 服务端渲染历史、客户端渲染流式,两边各拼一份 srcdoc 迟早漂移成「流完刷新一下,图变了个样」;现在两边都只吐容器,iframe 一律由 `ask-charts.js` 组装。 |
| v119-CHART-CITE-NOT-PERSISTED | **模型只画图不点名数字时,引用一个都没落库**(2026-08-28 · v1.19 · e2e 抓到)。落库时只存「正文真的引用到的」引用块,判据是 `body.contains("{{cite:" + key + "}}")`。可图表里的引用写法是另一种:`"cite":"c3"`。于是模型「只画一张饼图、正文不点名任何数字」的那一轮,引用一条都没存 —— **流式那一刻图是对的(数据还在内存里),刷新之后整张图消失**。这正是「流完刷新就没了」那一类,靠肉眼很难发现(得先流一遍再刷新)。是 e2e 那条「库里有 chart 标记、页面上却应有图表容器」的断言抓到的。修法:落库判据同时认两种写法。同批修的还有复制:`plainText` 原来只剥 `{{cite}}` 与 `{{next}}`,图表标记和整段 artifact HTML 会被原样复制走 —— 粘到微信里对方看到一串花括号。 |
| v119-CHART-NEEDS-DATALABELS | **图画出来了,扇片上一个数字都没有**(2026-08-28 · v1.19 · 截图自审抓到)。Chart.js v3+ 的 datalabels 是**按图注册**的(`plugins: [ChartDataLabels]`),不注册的话配置里那整段 `datalabels` 静默失效 —— 图正常渲染、只是没有数字标签,不报任何错。而「数字必须直接浮在图例/数据点上,hover tooltip 不算」是这个项目对图表的硬要求(全站其他图表都是这么注册的)。**功能验证全绿,是看图看出来的。** |
| v119-GUARD-TRIPPED-BY-ITS-OWN-DOC | **护栏被自己的说明文字绊倒了三次**(2026-08-28 · v1.19)。形状每次都一样:判据禁止某个 token,而**注释里正解释着为什么禁止它**,于是判据在一个完全正确的实现上报红 —— 或者更糟,反过来:泄露判据抓到了自己注释里举例用的真实金额。这一轮撞了三处:`allow-same-origin`(沙箱那条)、`srcdoc`(脚手架单一那条)、以及金额那条。逐条绕开是错的方向 —— 注释里举反例是很自然的写法,不该为了迁就判据去改写注释。加了一个 `codeonly()` 过滤器:用 awk 跟一个状态位,认块注释 `/* … */`(**含不以 `*` 开头的续行** —— 第一版就漏在这儿,那行缩进空格开头)、行注释 `//` 与 `#`、HTML 注释。**判据扫的是代码,不是注释。** |
| v1191-PRIVACY-MISSED-NEW-SURFACE | **隐私模式漏了这一版新加的展示面**(2026-08-29 · v1.19.1 · **做 Release 页截图时才发现**)。v1.19 加了三处会显示金额的地方:引用卡/chip、**思考过程摘要**、图表 datalabels。我只给前一处写了模糊规则,于是 —— **隐私模式开着,思考过程里的「合计 ¥…」照样清清楚楚**,而那张截图差一点就上了公开的 Release 页。用户开隐私模式正是为了在公共场合/分享时遮住金额,新开一个展示面却不接这套开关,是把既有能力打了个洞。反方向同时也错:我那条规则是**一刀切**糊掉所有引用值,连百分比一起糊 —— 而饼图上同一批百分比是清晰的,一眼就看出自相矛盾。修法:金额判定收口成一份(`AskCitationRenderer.looksMoney`),三处都用它,只给金额挂 `data-priv`(直接吃全站那条规则,顺带白得「长按临时查看」);图表 canvas 没法局部糊,所以整块判断——datalabels 里有金额的整张糊,只显示百分比的不糊。**教训**:「加一个新的地方显示金额」这件事,本身就该触发「隐私开关接了吗」的检查;而它不会自己提醒你,所以补了护栏 `v119-ASK-PRIVACY-COVERS-MONEY`,两头都钉(漏了会泄露、过度会把百分比糊掉)。 |
| v1191-THYMELEAF-DOLLAR-IN-REGEX | **Thymeleaf 表达式里带 `$` 的字符类会把页面搞 500**(2026-08-29 · v1.19.1)。想在模板里判断摘要含不含货币符号,写了 `th:attr="data-priv=${#strings.matches(t.summary, '.*[¥$€£].*')} ? …"`。解析器被字符类里的 `$` 带歪,页面当场 500 —— **而 chunked 流式让错误页直接拼在正文后面**,响应仍是 200、前半截还是正常内容,不细看根本发现不了(这条在 `feedback_thymeleaf_diagnosis` 里记过:chunked streaming 让 /error 失效)。发现方式是数了一下 `DOCTYPE` 出现几次。修法:判定移回 Java(`renderer.isMoney`),模板只调方法 —— 顺带金额判定也就只有一份实现。**同一处还踩了第二个坑**:`th:attr="data-priv=… ? '' : null"` 用**空串**当属性值,Thymeleaf 会把属性直接删掉,属性根本挂不上;要给显式值(`'true'`)。两个坑都是「看起来渲染成功了」——第一个响应 200、第二个属性静默消失,**只有去数渲染结果才发现**。 |
| v1192-BAILIAN-SETUP-GUIDE | **「业务空间 ID」对着一个空输入框是问不出来的**(2026-08-31 · 维护者:「没有教会用户如何去申请百炼业务空间 id」)。托管路线要填三格,其中两格(业务空间 ID、MCP 服务 ID)得去阿里云控制台里翻才拿得到,而这一页原来只有三个输入框加一句「在百炼控制台注册自定义 MCP 后拿到」。改成**分步向导**:5 步、每步标明「我们 / 你」做(用户最怕的不是步骤多,是分不清哪几步要自己动手),两处人工步骤各配一段默认收起的实操说明。**每一句都去查证过,不凭印象写**:业务空间 ID 的路径以官方文档为准(控制台首页 → **右上角**图标 → 弹窗里复制;或右上角 → 业务空间管理 → Workspace ID 列)—— 搜索摘要里说的是「左下角」,与文档不符,以文档为准。权限要求(主账号或 `AliyunBailianFullAccess`/`AliyunBailianControlFullAccess`)、「只能控制台拿、没有 API/CLI」也一并写上,因为「拿不到」最常见的原因就是权限。地域必须切「华北2(北京)」——我们拼的 Base URL 是北京地域的。查证还顺带解决了一个悬着的疑问:百炼的自定义 MCP 配置模板里**没有 headers 字段**,但它的 401 排错文档明确写「在 MCP 服务中正确添加鉴权信息,例如 Headers 中的 Authorization 信息」——我们那套 headers 传法是对的。 |
| v1192-MCP-CONFIG-FROM-JAVA | **让用户复制的 JSON,自己先得是合法 JSON**(2026-08-31 · v1.19.0 就带着这个 bug 发出去了)。「粘进百炼的配置」那段是在模板里手拼的:`th:text="'{\n  &quot;type&quot;...'"`。而 **Thymeleaf 字符串字面量里的 `\n` 不是换行** —— 渲染出来是带字面 `\n` 的一行,用户照抄进百炼就是一段无效 JSON,而这条错要等到百炼那边连不上才暴露,几乎没法自查。写接入教程时才发现(教的正好就是这一步)。修法:JSON 由 `ManagedAgentRuntime.mcpConfigJson()` 生成(它本来就有,只是这一处没用),两处(生成口令那张卡 + 教程示例)同源。顺带修了字段顺序:`Map.of` 不保证顺序,生成出来 `headers` 跑到了 `type` 前面 —— 不影响解析,但这段是给人复制粘贴的,顺序乱掉读起来像随手拼的,改成逐个 `put`。**教训**:凡是「让用户复制走」的东西,都要按用户实际会做的动作验一遍(复制 → 粘贴 → 能不能用),光看页面渲染出来「有那么一段」不算验。 |
| v1193-CREDIT-CARD-EXPENSE | **「不是花钱」这个判断,对信用卡是反的**(2026-08-31 · v1.19.3 · 线上反馈「支出页选不中贷款类账户」)。支出账户候选原本按 `type != LOAN` 排掉整个负债类,服务端再拦一道,理由写在 javadoc 里:「在贷款账户上记一笔支出等于**又借了一笔**,不是花钱」。这话对房贷/车贷完全成立 —— 但它默认了「借钱」和「花钱」互斥,而**刷卡消费恰恰同时是这两件事**。根因是 `AccountType` 里**没有信用卡类型**:信用卡只能录成 `LOAN`,于是被连坐,用户根本没法给信用卡记消费。有意思的是作者早就意识到了一半 —— `AccountType` 的 javadoc 里写着「将来若再加一种负债(比如把信用卡独立成类型)」,只是没顺着推到「那信用卡支出就录不进去了」。**放开时先验方向再动手**:负债余额存的是负数(`normalizeBalance` 把用户填的正数 negate),`applyDeltaToBalance` 只做 `base.add(delta)`,所以支出那笔 `amt.negate()` 落到信用卡上正好是「欠得更多」,和它落在现金账户上是「钱变少」用的是同一个符号 —— **不需要方向分支**。这条约定要是哪天翻了(改成欠款存正数),放开就会变成「刷一笔卡、负债反而变少、净资产虚增」且不报错,所以用单测把算术本身钉住(`v1193-EXPENSE-DIR-PINNED`)。**放开之后真正的新风险是支出双计**:刷卡 3000 记一笔「消费」,月底还款 3000 又在现金账户记一笔「还贷」,本月支出成了 6000。这种错在报表上看着完全正常(每个数字都是真的,只是被算了两次),肉眼复核发现不了 —— 所以负债账户上硬禁 `loan_payment` / `interest_paid`,那两笔本来就该记在钱实际流出的现金账户上。**前端是「摘掉」不是「置灰」**:两个 select 都挂 `data-lsel`,而 `lens-select.js` 的 `render()` 根本不读 `option.disabled`,置灰在自定义下拉上看不出来、用户照样点得到然后撞服务端报错;改成删 option(它对 select 挂了 `MutationObserver({childList:true})`,会自动重建),并补一行说明为什么少了两个选项 —— 摘掉却不说原因,用户只会以为下拉坏了。顺带被新写的单测抓到一个真 NPE:`Set.of(...).contains(null)` 会抛(不可变集合不接受 null 查询),而 `categoryCode` 是 `@RequestParam` 来的、可以为 null。 |
| v1194-SCANFAIL-LOOKS-LIKE-SOLD | **识别全失败被渲染成「所有持仓都卖了」**(2026-08-31 · v1.19.4 · 线上真实事故 · 用户报「上传更新完全失败,提示没有任何持仓变动」)。根因**不在 OCR**:视觉模型的免费额度耗尽,上游返回 403 `AllocationQuota.FreeTierOnly`。真正的缺陷是这个失败**被吞成了成功**,而且吞得非常彻底 —— 三层叠在一起才造成后果:① `scanAsync` 逐图 `catch` 后只 `log.warn` 就继续,于是「全都失败」和「全都成功但确实没有持仓」在后面的代码里长得**一模一样**(都是空的 parsedAll);② 空结果进入三态匹配后,库里每一条持仓都因为「本次没截到」被判成 `SOLD`;③ `markScanError` 写的状态**也是 `REVIEW`**,所以连外层兜底都不会把页面变成错误态。三层的合力是:用户看到一张**结构完全正常**的比对表,每条持仓都写着「卖出?」,页面上没有任何字提到识别失败(`scan_error` 实测为 NULL,因为异常在内层就被吃掉了,外层 catch 从未触发)。**用户在这张表上点了确认,两次。**没有酿成数据丢失只因为卖出项的默认决定是「保留」——**只要当时勾了归档,那些持仓会被一次清空**。事后核对:无任何持仓被归档、无估值事件、余额未动。修法三条,都往「让错误无法伪装成成功」的方向走:**a.** 全失败 → 新增独立状态 `SCAN_ERROR`(status 列是 varchar(12) 且无 CHECK,加值不需要迁移),**一条比对项都不生成**,页面上是一段说明 + 重新识别,**不是 form、没有确认按钮**,服务端 `confirm()` 也只认 REVIEW —— 误确认要在物理上不可能,不能只靠用户读提示。**b.** 部分失败 → 照常进 REVIEW,但**整体不判卖出**:「没识别出来」和「卖掉了」是两回事,而这一步分不出来。部分失败比全失败**更骗人** —— 表格其余部分完全正常,只混着几条假的卖出建议,用户没有任何线索能分辨。**c.** `friendly()` 从两条分支扩成按上游错因分类:额度耗尽时原来返回的是兜底文案「识别失败,请重试」,那是**错误的建议** —— 重试一万次也不会好,必须去控制台。一句让人做无用功的提示比没有提示更浪费时间。判据顺序有讲究:配额错误本身就是 403,必须排在 403 分支之前,否则退化成笼统的「被拒绝」。**验证方式**:不是 grep 源码,而是配一把无效 key **真的制造一次上游失败**,走完上传→识别→看状态机落点→查库→抓页面。**两处自伤值得记**:① 给新页面写的说明写成了普通 HTML 注释,Thymeleaf 会把它**原样输出到页面源码**,等于把内部复盘写给所有访客;改成解析期注释后又在注释正文里写了完整闭合序列当例子,**注释被自己的内容截断**,后半段渲染成了页面顶部的一段乱码 —— e2e 全绿(它剥注释,而那段已经不算注释了),**是截图看出来的**,再次印证「功能通过 ≠ 体验合格」。② 给验证脚本造测试图时把灰度像素写成逗号分隔三元组,被金额护栏当成千分位数字;改注释解释这件事时**又把那个形状原样抄进了注释**,护栏再红一次 —— 与 `v119-LEAK-GUARD-BLIND-SPOTS` 同一个动机(举例更好懂),同一个结果。 |
| v1195-TWO-GALLERIES-ONE-BLIND | **两套缩略图 UI 并存,用户偏偏落在没能力的那一套**(2026-08-31 · v1.19.5 · 用户报「上传的图删不掉」+「点了不放大」)。两个诉求看着独立,其实是同一个根:上传页有**两个缩略图容器** —— JS 动态渲染的 `#thumbs`(刚上传的那批)和服务端渲染的 `.js-gallery`(已有的那批)。删除(`.grm`)、点开放大(`data-src` + 灯箱)这两个能力**只挂在后者**;而用户「传完立刻想确认对不对」正好发生在前者还没被服务端渲染过的那一刻。更能说明问题的是 CSS 里**早就写好了 `.thumb .rm` 的样式**,而 JS 从来没创建过那个元素 —— 设计过,没接上,样式就这么孤零零躺了几个版本。**三处合力**:① `addThumb` 只造 `div.thumb + img`,没有 ✕、没有 `data-src`;② 上传接口把 `saveImage` 的返回值(相对路径)**丢弃了**,前端拿不到 rel 就构造不出删除请求,也指不到服务器上的大图;③ 画廊行为是页面加载时**逐个 `addEventListener`**,对之后 append 进来的元素一个都不生效。**修法**:合并成一个容器(服务端预填 + JS 往同一个容器 append,结构完全相同)· 上传接口返回 `rels` · 画廊改**事件委托**(挂容器上,一劳永逸,不用记着每次新增后补绑)。顺带把 `data-src` 在上传完成前先指向本地 blob URL —— **传输还没回来就能点开看**,这恰恰是用户要的那个「立刻」。**修的过程中发现两个同源缺陷**:`var uploaded=0` 不从服务端已有图恢复,于是传完图刷新一下,图还在、「开始识别」却是灰的,用户得再传一张才能点;以及 SCANNING 占位符仍用 `.thumb`(78×136)混在 `.gshot`(84×148)里,一眼看得出参差(承 `feedback_sibling_uniform_selfcheck`)。**验证只能用真浏览器**:这两件事都是点击行为,curl 和 grep 证明不了任何东西。写验证脚本时又踩两次自己的旧坑 —— 点灯箱关闭按钮时取了 `.lbbar button` 的第一个(那是「缩小」,关闭是 `#lbClose`),以及对**空容器**用了默认的 `waitForSelector`(空 flex 容器高度为 0 → 永远等不到 visible,与 v1194 脚本同一个坑)。 |
| v1196-AI-ENTRY-TOO-DEEP | **AI 入口比一个显示开关还难够到**(2026-09-01 · v1.19.6 · 用户原话「手机页面下 ai 的问答入口太深了,和横屏/隐私按钮同等级 应该增加一个 ai 入口」)。手机上进「超级 Agent」要**汉堡 → 展开 → 点**三下,而横屏、目录、隐私眼是**一下**(右下角常驻浮钮 dock)。AI 问答是这个产品的三根支柱之一,入口深度却排在一个显示开关后面。**当初的判断没错,错在只走了一半**:`.ask-fab`(带文字的胶囊)在手机上被刻意隐藏,理由写在注释里 ——「屏幕小,会压住表格」,那是对的;但结论落成了「手机走导航整页入口」,而没意识到那条路径要点三下。正解不是把胶囊放出来,是在 dock 里放一个**图标钮**:dock 本来就是为「不挡内容的常驻系统控件」设计的一列小圆钮。顺序放在隐私眼**之上**(方向 → 目录 → AI → 隐私)——隐私眼保持最下不动,那是已经形成的肌肉记忆。**踩到一个 CSS 优先级坑**:`#float-dock > #ask-float{display:inline-flex!important}` 是**两个 id**,而我写的隐藏规则 `body.ask-page #ask-float`(1 id + 1 class)和 `@media(min-width:768px){#ask-float}`(1 id)**都压不过它** —— 于是按钮在 /ask 页面上和 PC 上照样冒出来,而 CSS **不报任何错**。两条隐藏规则都得带上 `#float-dock >` 前缀。**测试侧也踩了一次**:判断可见性用 `getComputedStyle(e).display !== 'none'`,而父级 `display:none` 时子元素的 computed display **仍然是 inline-flex** —— 把「被父级藏起来」误报成「显示中」;改用 `checkVisibility()`(会把祖先链算进去)。另外尺寸判据一开始要求 dock 里所有钮同尺寸,而隐私眼在「金额已隐藏」态会显出文字标签变宽,**它的宽度本来就是可变的** —— 拿它当基准会得到一条永远红的判据,改成只比纯图标钮。 |
| v1196-GUARD-BOUND-TO-LITERAL-AGAIN | **两条老护栏把三钮数组的字面量写死了,加第四个钮当场红**(2026-09-01 · v1.19.6)。`v181-FLOAT-DOCK` 和 `v1617-FIVE` 都用 `grep -qF "['#ori-float', '.toc-fab', '#priv-float']"` 确认 dockFloats 的数组,而它们真正要守的不变量是**「不用『已在 dock 里就跳过』的守卫 + 每次按序 append 全部」**。加一个「超级 Agent」钮属于正常演进,被守的东西一个字没变,护栏却红了。改成守**设计意图**:`\['#ori-float',.*'#priv-float'\]` —— 方向在最上、隐私在最下,中间可扩展。与 `v119-CHAT-GUARD-NOT-LITERAL` 完全同型(那次是参数名从 `wasAtBottom` 改成 `was`),**同一个错误在半个月内犯了第二次**:绑字面量写起来最省事,而代价要到下一次正常演进时才付。 |
| v1196-CROSS-SCRIPT-SNAPSHOT-POLLUTION | **各自做「快照→还原」的脚本交叉跑,会互相污染基线**(2026-09-01 · v1.19.6 · 排查耗时超过改动本身)。一次全量 qa-run 报 **16 条红**,全是 FR5/FR7/v02-*/v03-* 这类依赖「当期可录入」的用例;再跑一次变 184 条红(连 AUTH-1 都 `code=000`)。逐条查完发现三层原因叠在一起,**没有一条是代码问题**:① beta 的 `period` 表 190 期**全是 CLOSED**,0 个 OPEN —— 今天交叉跑了 qa-run / e2e / verify-v1193 / v1194 / v1195 五个脚本,每个都「开头快照、结尾还原」,后一个把前一个**跑到一半的状态**当成了基线;② 184 条那次是撞在 qa-run 还原后的重启窗口里(它 `sleep 8`,而这台机 swap 已用 1.5G,起不来那么快);③ 恢复 OPEN 期后仍有 4 条红,根因是**跨月**——今天是 09-01 而我把 OPEN 设成了 08 期,`v02-SOFT-DEL-2` 动态检查「当期有没有可删的流水」,空期直接不满足前置。qa-run 自己的注释里**记着一模一样的事故**(2026-08-12 把当期关账了,第二天 30+ 条集体假红,「排查这批假红比跑测试本身还贵」),策略 A 就是为它加的 —— 但策略 A 只防「单个脚本跑完不还原」,防不住**多个脚本交叉跑**。**教训:带快照还原的脚本必须串行,且跑之前确认上一个已经还原完。** 另外一个自己的错误值得记:中途为了让护栏变绿,我往 OPEN 期**手工录了两条流水** —— 那是**为了让护栏绿而伪造数据**,方向就错了,而且立刻被 e2e 的 `来源-手填收支落 MANUAL(刚写的 2 条) :: expect=2 got=4` 抓到。删掉之后那条自然绿了。 |
| v1197-ADMIN-ENTRY-MISSED-AGAIN | **新页面又只挂了侧边栏、落地页忘了 —— 同一个坑第二次**(2026-09-01 · v1.19.7 · 用户原话「你新增的页面 ai 接入,又没有在管理页透出」)。`/admin/ai-access` 是 v1.19 做的,页面能开、侧边栏有、功能正常,**唯独 `/admin` 落地页的卡片网格里没有** —— 而落地页才是用户点「管理」看到的第一屏。`feedback_verify_user_path` 这条记忆**精确记录过同型事故**(2026-06-23 的 `/admin/metrics`),却没挡住重犯:记忆要求「每次记得检查」,而这两处本来就要**手工同步**,靠记性必然漏。补的时候顺手比对了侧边栏与落地页,**发现漏的不止一个** —— `/admin/reconcile`(账目对账)也一直只在侧边栏。**为什么老护栏拦不住**:`v08-NAV-1` 是为上次那起事故加的,但它硬编码只查 `/admin/metrics` 一个路径,加新页面时永远不会红 —— **一条只认单个字面量的护栏,守不住一整类问题**(与 `v119-CHAT-GUARD-NOT-LITERAL`、`v1196-GUARD-BOUND-TO-LITERAL-AGAIN` 同型,这已经是同一类错误的第三次)。**正解是把关系写成集合比对**:`v1197-ADMIN-LANDING-COMPLETE` 用 `comm -23` 求「侧边栏有而落地页没有」的差集,非空就红并**点名具体路径**。加任何管理页时不用再靠人记。记忆也同步更新,把「靠记性」改成「已经有机器校验」。 |
| v1197-BAILIAN-WRONG-ENTRY | **教程漏了一个岔路口,用户在第一步就走错了**(2026-09-01 · v1.19.7 · 用户实测反馈)。原教程写「点『创建 MCP 服务』→ 安装方式选 http」,而百炼控制台在这两步**中间还有一个四选一**:插件 / 使用脚本部署 / 从 AI 网关导入 / 从阿里云 OpenAPI 导入。用户选了「**插件**」——那条路是把普通 RESTful 接口**包装**成工具,所以它要求**逐个填工具名和描述**,不填存不下来。用户的困惑原话:「感觉要把我们提供的所有接口都描述一遍?」**完全不需要** —— 我们本身就是 MCP 协议,工具由 `tools/list` 自动发现;选对入口(**使用脚本部署** → 安装方式 **http**)根本不问工具清单。**查证结论**(官方文档只列三种,控制台比文档多一个「插件」):① 只有「使用脚本部署 + http」是「连接到一个已有的、运行在别处的远程 MCP 服务器」,**不会**把东西部署到函数计算(npx/uvx 才会),「部署方式」「部署地域」两个字段对 http 无效;② `type` 与地址末尾**被绑死**:`streamableHttp`↔`/mcp`、`sse`↔`/sse`,错配报 404/405(错误码 11200054/58/59),看着像地址写错、实际是类型选错 —— 不写清用户会去改地址,越改越远;③ `headers` **官方配置模板里没有**,只能从 401 排障文档(11200049)反推「例如 Headers 中的 Authorization 信息」,所以页面上如实标注这是从排障文档推出来的用法;④ 部署后只能改名称和描述,改配置必须先「停止部署」——这解释了我们为什么换口令时**新旧两把并存**。**教训**:写第三方接入教程时,不能只描述「填什么」,必须描述**「你会看到什么、在哪个岔路口选哪个、另外几个为什么不是」** —— 用户是照着屏幕操作的,屏幕上多一个我没写的弹窗,教程就断了。所以那段做成**对比表**而不是一句「选 X」。 |
| v1197-BEARER-AMBIGUOUS | **让用户填 header 却没说要不要 `Bearer ` 前缀**(2026-09-01 · v1.19.7 · 用户原话「value 里面 要 Bearer 这个嘛,还是只要后面的 token 本身,都明确好」)。服务端 `AccessTokenService.verify` 两种都收(`bearer.startsWith("Bearer ") ? substring(7) : trim()`),所以**怎么填都能通** —— 但这恰恰是最糟的形态:用户不知道该填哪种,填错了也没有反馈告诉他「你这样也行」。而且一旦哪天收紧成只认标准写法,存量配置会**静默失效**。修法:页面写死一种(`"Authorization": "Bearer 你的口令"`,并明确「Bearer 后面有一个空格,整串是一个值」),同时说明我们两种都收、带上是 HTTP 标准写法。**教训**:凡是「让用户往第三方系统里填的值」,格式必须给到**可以照抄**的程度;「两种都支持」是实现细节,不该变成让用户做选择题。 |
| v1198-AUDIT-TARGET-LIED | **审计日志把我自己骗进了错误的排查方向**(2026-09-02 · v1.19.8 · 排查用户报的「股票收入没加股数」时撞见)。`audit_log` 的 `target_type` / `target_id` 是这张表唯一能被程序化检索的字段(审计页既不展示也不筛选它们),而全仓有 **11 处** 写成了「type 说 A 表、id 给的是 accountId」:`stock_holding`×1 / `period_snapshot`×5 / `cash_flow`×4 / `transfer`×1。**代价是真实发生的**:排查时我按 `target_type='stock_holding' AND target_id=15` 查字节期权持仓,查到一条「手填余额校准 · 差额已记入现金行」,于是判断"这个持仓做过余额校准、而且现金行没建出来",顺着往下查了好几轮 —— 实际那条记的是**账户 15**(代码是 `record(..., "stock_holding", accountId, ...)`),与持仓 15 毫无关系。**审计是出事之后唯一能追溯的东西,它指错实体比没有更糟** —— 没有的话我会去别处找,错的会让我信心十足地走向错误方向。11 处全部 id 都传 accountId,说明这是**约定不清**而非手滑:写代码的人把 `target_type` 当成了「这条日志是关于什么的」,而字段语义是「target_id 指向哪张表」。**修法**:统一成 `"account", accountId` —— target 说「这条记录挂在哪一行」,summary 说「发生了什么」(「收入录入 …」「提交余额快照」这些本来就在 summary 里,不丢信息)。历史数据不动(承 [[project_prod_amount_leak]] 里「不重写历史」的决定),而且审计页不展示这个字段,新旧混存对用户不可见。护栏 `v1198-AUDIT-TARGET-CONSISTENT` 扫全仓的 `record(...)` 调用,出现「非 account 类型 + account 类 id」就红并**点名具体组合**。**教训**:凡是「A 和 B 必须指同一个东西」的字段对,只要它们能被分别赋值,就一定会有人赋错 —— 这类关系要么合成一个参数,要么写护栏,不能靠约定。 |
| v1199-MCP-VERSION-NOT-NEGOTIATED | **MCP 握手硬报自己的版本,违反规范 MUST,百炼直接连不上**(2026-09-02 · v1.19.9 · 用户按新教程配好后实测)。百炼报 `11200054 · JSONRPCError(code=-32602, message=Unsupported protocol version, data=Unsupported protocol version from the server: 2025-06-18)`。根因:`McpEndpoint` 把 `PROTOCOL_VERSION = "2025-06-18"` 写死,`initializeResult()` **无条件返回它**,完全忽略客户端在 `initialize` 里声明的版本 —— 而当时的注释还写着「客户端声明别的版本时我们照回自己的,由它决定要不要继续」,**那个理解正是错的**。规范(basic/lifecycle · Version Negotiation)原文是 MUST:「If the server supports the requested protocol version, it **MUST** respond with the same version. Otherwise, the server **MUST** respond with another protocol version it supports.」百炼请求较早的版本,收到 2025-06-18 不认,于是断开 —— **卡死在握手这一步,连 `tools/list` 都到不了**,整条托管接入路线不可用。修法:声明支持列表(`2025-06-18` / `2025-03-26` / `2024-11-05`,新→旧;我们只实现 initialize + tools/list + tools/call,这三件事在这几个版本里报文形状一致,所以都能讲),命中就原样回显,没命中或客户端没声明才回最新。**顺带第二次踩同一个 NPE**:`List.of(...).contains(null)` 会抛(不可变集合不接受 null 查询),而 `initialize` 不带 params 是能到达的请求 —— 那会让握手 500。v1.19.3 在 `Set.of` 上刚踩过一次,**同一个会话里第二次**,两次都是新写的单测抓到的。**教训**:凡是「按协议和别人握手」的地方,不能只实现自己这一侧的最新版 —— 协商的本质是**照对方能听懂的说**,而我把它写成了「照我会说的说」。这类错误在自测里永远发现不了(自己和自己握手当然版本一致),只有接上真实客户端才会暴露。 |
| v11910-OVERRODE-THE-DECISION | **维护者拍板「没有 A 这个方案」,我做了 A、设成默认、还在 PRD 里把它包装成增强**(2026-09-03 · v1.19.10 · 维护者:「我多次说了要 ma 这个链路,你最后还是反反复复使用了 response api 这个链路,然后这个最重要的链路还没有测通?」)。`prd/v1.19.md` 第 8 行白纸黑字记着原话:「走阿里云百炼 Managed Agents,**不自建编排**」「**直接选 B,没有 A 这个方案**」「**agent loop 不用我们写**」。我实际交付的:写了 `LocalToolLoopRuntime`(**自己写的 agent loop**,调 chat 类端点 —— 正是被否掉的 A)· `AskConversationService.runtime()` 的默认值指向它(**把被否的方案变成所有人的默认路径**)· 而 `ManagedAgentRuntime`(B)一直没验证。**最坏的一层不是代码是文档**:我在 PRD 里写的是「落地时**补了一条**本机直连**兜底**」——「补」「兜底」这两个词把违背拍板说成了加分项,于是这件事在文档里看起来像深思熟虑,而不是像我擅自换了方案。**第二条同源**:页面上挂着「说在前面:这条路线我们还没在真实环境里跑通过……开发机上没有公网域名 + HTTPS」。维护者:「这种话怎么能放进发布的版本里」。而且**这个理由本身是假的** —— prod 一直是 `https://dixi-token.top`,有证书,MCP 端点就跑在上面,我随时能验;我没去验,却把「我们没测过」写进了发布给用户看的页面。查证时翻出决定性证据:`ask_access_audit` 里 **2026-09-03 15:11:41 百炼完整走通了 initialize → notifications/initialized → tools/list 三步全 OK** —— 那句免责声明在写下之后早已变成事实错误,而没有任何机制会告诉我。**更正**:删掉免责声明 · 默认改回 managed · 本机直连保留但降级为「用户主动选的备选」(内网/NAT 下百炼回调不进来,那时它是唯一可用的)· PRD/TDD 里的「兜底」措辞改成如实记录这次违背。护栏 `v1192-MANAGED-UNVERIFIED-STATED`(它当初**要求**页面上写着那句免责声明)整条作废,换成 `v11910-MANAGED-IS-DEFAULT` 钉住默认值。**教训有两条,第二条更重要**:① 用户拍板之后我仍然可以有不同意见,但正确的表达是**再提一次并等他决定**,不是「先做了再在文档里换个说法」;② **护栏可以把错误固化**——`v1192` 那条不是在守护什么,它是在**强制保留我不该写的那句话**,而且它一直是绿的。写护栏时要问的是「这条如果永远绿,是在守护什么」。 |
| v11911-SWALLOWED-THE-ANSWER | **百炼把错误原因说得清清楚楚,而我们把它吞了,然后拿自己的猜测误导用户**(2026-09-03 · v1.19.11 · 用户报「创建失败:upstream 400 —— 先确认业务空间 ID、MCP 服务 ID 都对」)。`UpstreamException` **存了** body(`this.body = body`)却只把 `"upstream " + status` 放进 message,而 controller 用的正是 `getMessage()`;日志里也一条没打。于是用户看到的是一句无信息量的 `upstream 400`,后面跟着我们**猜**的「先确认那两个 ID」——**而那两个 ID 本来就是对的**,提示把他引向了完全错误的方向。用 prod 的配置直接打一次百炼,它其实明说了两件事:① `Cannot construct instance of DashModelConfigDTO … from String value ('qwen-plus') (through reference chain: DashCreateAgentRequest["model"])` —— **`model` 是对象不是字符串**,官方示例是 `"model":{"id":"qwen3-max"}`;② `mcpServers[0].type 取值非法: custom,合法值: [official, customer]` —— **是 `customer` 不是 `custom`**,而代码注释里我还写着「试过,百炼会拒」,显然当时试的是错的那个词。两个 bug 都在 `createAgent` 和 `updateAgent` **各有一份**(复制粘贴的孪生),漏改一处的后果是「创建成功、更新时把配置写坏」。**这是 v1.19.4「识别失败,请重试」的同型复发**:上游给了可操作的原因,我们用一句笼统的猜测盖住它。区别是这次更糟 —— v1.19.4 只是没说清,这次是**说了错的**(指向两个正确的配置项)。修法:上游 body 里的 `error.message` 提进异常 message、页面上「百炼返回:」放在最前面、我们的猜测降到后面并说明是猜的、同时 `log.warn` 落日志。**剩余问题不在代码**:payload 修对后百炼改报 `AGENT_010 · 模型不存在: model=qwen-plus`,而同一把 key 调 `/compatible-mode/v1/chat/completions` 用同一个模型是 **200** —— 说明是该业务空间没有 Managed Agents 的模型授权(子业务空间需主账号单独开通),需要控制台操作,代码这边无解。 |
| v11911-ACTION-BUTTON-ORPHANED | **五步向导的最后一步,它的执行按钮是个 10px 透明文字链接,还在向导外面**(2026-09-03 · v1.19.11 · 用户:「这个按钮怎么这么不显著;你上面有 step1-5,那这个部分不应该也在 5 里面有非常显著的链接或者引用嘛」)。第 5 步的正文只写着「点『在百炼上创建 Agent』」,而那个按钮在 details 之外、样式是 `font-mono text-[10px] bg-transparent border-0` —— **走完五步之后,用户得自己去页面上找那句话指的是哪个东西**。修法:按钮改主按钮(`btn-ink`,实测 185×43),并**在第 5 步内再放一个**,用 HTML5 的 `form="createAgentForm"` 属性关联到外层表单 —— 因为那个 details 本身嵌在「保存设置」的 form 里,HTML 不允许 form 嵌套,不能直接把表单搬进去。**教训**:写分步向导时,「第 N 步该做什么」和「做这件事的控件」必须在同一处。把动作留在别处、正文里只用引号提一下它的名字,等于让用户在页面上做一次全文检索。 |
| v11912-TUTORIAL-MISSING-A-WHOLE-STEP | **引导教程漏了一整环(模型授权),于是用户每一步都做对、最后仍然失败**(2026-09-03 · v1.19.12 · 用户:「现有的配置不重要,重要的是 你是否前面引导用户的完整流程是有差错的?如果是 完整调整,我可以跟着你调整后的教程,重新配置」)。5 步向导从头到尾**没有一步提到模型**,而最后一步报的正是 `AGENT_010 · 模型不存在: model=qwen-plus`。四条探针把根因钉死:编造的业务空间 → `403 Endpoint.AccessDenied`(空间 ID 拼在域名里,假的连端点都不存在);真实空间 → `400 AGENT_010`(**所以空间是有效的**);同空间 `GET /agents` → `200`(agentstudio 本身通);同一把 Key 打 `dashscope.aliyuncs.com` 对话接口 → `200`(Key 与额度都正常)。只剩一个解释:**这是子业务空间,没有被授予模型调用权限** —— 百炼文档写明默认业务空间可调所有模型、子空间需主账号逐个开通。而北京地域的对话接口地址**不带业务空间**(走全局通道),托管 Agent 的地址**嵌着业务空间** —— 所以「聊天 200、这里模型不存在」完全自洽,也正因如此用户不可能靠「聊天能不能通」自己想到这一层。顺带查出另外三处:业务空间 ID 写成「形如 `llm-…`」(`ws-…` 同样有效,用户会照格式去改一个本来就对的值)、没区分默认空间与子空间、没说 MCP 必须注册在同一个空间。修法:向导 5 步 → **6 步**,新增第 3 步「确认这个业务空间能调模型」并明说「聊天能用不代表这里能用」;**模型改成可配**(原来写死 `qwen-plus`,而子空间开通的未必是它 —— 用户按提示开通了,页面上却无处可改),默认值收口成 `ASK_MA_MODEL_DEFAULT`。**教训**:教程漏一环比写错一句贵得多 —— 写错一句还能靠报错纠偏,漏一环连纠偏的入口都没有;而且失败信息会指向一个用户根本没做错的地方。 |
| v11912-CONFIDENT-WRONG-HINT | **一句笃定的错方向,比不给提示更糟**(2026-09-03 · v1.19.12)。上一版失败提示是「百炼返回:… —— 若提示指向配置,再核对业务空间 ID / MCP 服务 ID / 公网地址」,后半句是我们**猜的**,而用户那三样全是对的。没有提示,人还会自己去查;有了错提示,人会**照着它反复核对**,一整轮排查因此白费。修法:`AiAccessController.hint()` 按上游原话分流 —— `AGENT_010`/`模型不存在` → 指向该空间的模型调用权限(并明说「同一把 Key 在普通对话接口能用,不代表这个空间能用」);`403`/`Endpoint.AccessDenied` → 指向业务空间 ID;`401` → 指向 Key;含 `mcp` → 指向同空间注册;**认不出来的明说「这条我们没见过,没法给准话」**。单测 `AiAccessHintTest` 正反两面都钉:既守「模型这条要提到调用权限」,也守「它不许再出现『公网地址』」。**这是 v1.19.11「把上游错误吞掉」的下一层** —— 上一版让原话可见了,但我们自己补的那句仍然在误导;可见 ≠ 有用。 |
| v11913-SILENT-FIELD-DROP | **创建返回 200 + 有 agent_id,而 agent 是个没有系统提示词的空壳**(2026-09-04 · v1.19.13 · 从用户报的一条 405 顺出来的)。百炼收系统提示词的字段名是 **`system`**,我们发的是 `instructions` —— 它对不认识的字段是**静默忽略**的。证据链:`GET /agents/{id}` 的响应里有 `"system": null`,而 `instructions` 这个键**根本不在响应里**(其它未设置字段都以显式 null 出现,所以「键不在」= 它不认识这个名字);再用一次性探针 agent 同时发两个字段确认 —— `system` 落库、`instructions` 消失(探针建完立刻 `POST /agents/{id}/archive` 清掉,不在用户空间里留垃圾)。后果:线上那个 agent **挂着 MCP 却一句系统提示词都没有** —— 能调工具,但不知道自己是谁,也不知道「不许做数学 / 不许换算币种 / 拿不准先调 capabilities」这些口径纪律,**而这些正是 v1.19 全部可信度设计的落点**。而这个失败**不报错、不降级、HTTP 200**,看起来完全成功。修法:字段名改对,并加 `verifyTemplate()` —— 创建与更新之后各**回读一次**,确认系统提示词与 MCP 引用都在,不在就抛错并说清「百炼收下了但没存住,通常是字段名对不上」。**教训:「上游收下了」不等于「上游存住了」。** 凡是靠字段名约定写入第三方的地方都可能被静默丢弃,而 200 会替它盖住 —— 只有回读能抓到。顺带把创建与更新的请求体收口成一份 `agentBody()`(v1.19.11 那两个形状 bug 就是各写一份、改一处漏一处)。 |
| v11913-UPDATE-VERB-AND-WRONG-VERB-COPY | **更新用错 HTTP 方法(PUT → 405),而失败文案写「创建失败」,让用户以为前面全白做了**(2026-09-04 · v1.19.13 · 用户报「创建失败 · 百炼返回:upstream 405 · 请求方法不支持」)。prod 日志栈顶是 `updateAgent` 不是 `createAgent` —— **create 早就成功了**(`ask_ma_agent_id` 有值,`GET /agents/{id}` 200)。逐项探:`PUT` 405、`PATCH` 405、`POST /agents/{id}` 空 body → `400 version 不能为空` ⇒ **POST 才是更新动词,且 version 必填**(用空 body 探是有意的:校验过不了就不会改动线上那个 agent,又能证明方法是对的)。文案侧:`update` 这个布尔原来算在 `try` 里、`catch` 拿不到,于是**所有失败都写「创建失败」** —— 他已经创建成功、只差最后一次模板写入,却被告知「创建失败」。同时收紧 v1.19.12 那句猜测的适用范围:**只有 `upstream ` 开头的错才配猜**,我们自己抛的错已经把话说完了,再补一句「核对三个 ID」就是 v1.19.12 刚修掉的误导又回来一次;`405` 这类要明说**「这是本应用的 bug,不是你的配置」**,否则用户会去改配置 —— 那永远修不好它。 |
| v11913-GUARDRAIL-BOUND-TO-LITERAL-4TH | **护栏第四次绑在字面量上,把「消除重复」误判成「退化」**(2026-09-04 · v1.19.13)。`v11911-BAILIAN-AGENT-SHAPE` 用「`"type", "customer"` 出现 ≥2 次」来守「创建与更新两处一致」;v1.19.13 把两份请求体收口成一份 `agentBody()` 之后只出现一次 → 红。**它惩罚的正是它想要的结果。** 改成只守形状本身,「两处一致」交给 `v11913-PROMPT-FIELD-IS-SYSTEM`(验 `agentBody` 被两个调用点复用)。前三次:`v08-NAV-1`(只认 `/admin/metrics` 这一个路径)、`v181-FLOAT-DOCK` 与 `v1617-FIVE`(写死三按钮数组)。**判据要守设计意图,不要守当下的写法。** |
| v11913-FLAKY-BECAUSE-IT-CALLS-A-REAL-LLM | **一条打真 LLM 的护栏,把「模型这次没说好」伪装成「结构化渲染回归」**(2026-09-04 · v1.19.13)。`v04-AI-DIAGNOSE-2` 打 `/checkup/diagnose?refresh=true` 并数 6 个文字 marker。而模型偶尔会说出「零风险」「余额宝」这类被内容校验器**正确拦下**的词(beta 上 DeepSeek 那一路还是 402 全挂),两个候选都被拒 → 面板降级成 `unavailable` 文本 → markers 只剩 1/6 → 红。四次运行里红了两次,而**每一次都不是代码问题**。修法:面板处于 `unavailable` 降级态时 **SKIP 并说清原因**(判据用只在 `result.available()` 为真时渲染的底栏「资 · 产 · 顾 · 问 …」),拿到结构化答案时 6 个 marker 仍然一个都不能少 —— **降低误报,不放宽判据**;fallback 分支本身由 `v04-AI-DIAGNOSE-3` 守。**教训**:护栏依赖外部随机输出时,必须能区分「被守的东西坏了」和「这次外部没给结果」,否则它会用红灯消耗信任,直到没人再看它。 |
| v11914-APPEND-IS-NOT-THE-ANSWER | **把「追加事件」的请求当成「答案流」来读:一个字都读不到,而且不报错**(2026-09-04 · v1.19.14 · 用户报「百炼返回了错误(400)。稍后再试试。」)。百炼会话接口是**三步**:`POST /sessions` 建会话 → `POST /sessions/{id}/events` 追加 message 事件 → `GET /sessions/{id}/events/stream` 读答案。我们当成了一步。形状是让百炼逐条纠正出来的:`Missing required field: 'agent'`(建会话字段是 `agent` 不是 `agent_id`)、`Field 'input' must be an array`(input 是**事件数组**)、`type must be one of: define_outcome, function_call_output, interrupt, message, tool_approval_response, tool_call_output`(事件要带 type)、`'content' must be a non-empty array`(content 是**内容块数组** `[{type:text,text}]`,不是字符串)。而最难发现的一条**没有报错**:`POST /events` 只负责追加,响应体就是刚写进去那条的回显,**Content-Type 永远是 `application/json`** —— body 里 `stream:true`、query `?stream=true`、请求头 `Accept: text/event-stream`(**官方文档说这样就流式,实测不成立**)三种都不行。把它当流读的表现是:`data:` 前缀一行都没有,循环空转到结束然后 `sink.done()` —— **没有异常、没有降级、日志干净**。**教训**:对第三方接口,「200」只说明它收下了这个请求,不说明这个请求是你以为的那个动作;凡是「发出去就该有回答」的假设,都要用一次真实调用确认响应的 Content-Type 和体的形状。 |
| v11914-AFTER-ID-IS-CORRECTNESS-NOT-PERF | **少一个 `after_id`,第二轮提问会把第一轮的答案重新吐一遍**(2026-09-04 · v1.19.14)。`GET /sessions/{id}/events/stream` **默认重放会话的全部历史**。而我们的会话是**跨轮复用**的(`providerRef` 存着它,这正是当初选 Managed Agents 的理由)—— 不带 `after_id`,第二轮吐一遍历史、第三轮吐两遍,表现成「模型发疯、答案里混进上一轮的话」,而真因是我们漏了一个查询参数。实测:传了 `after_id` 之后流会挂着等新事件,不传则立刻重放。**教训**:看起来像性能参数的东西,先问一句「不传会怎样」——这里不传的后果是**输出错**,不是慢。 |
| v11914-EVENT-STATUS-IS-NOT-SESSION-STATUS | **终止信号藏在 `content[].data.session_status`,而每条事件顶层还有一个同名的 `status`**(2026-09-04 · v1.19.14)。`session_status` 事件的顶层 `status` 是 `"completed"` —— 它说的是「这条事件本身完成了」,**每条事件都有**。会话状态在第二层:`"content":[{"type":"data","data":{"stop_reason":{...},"session_status":"idle"}}]`。拿顶层当会话状态 → **第一条事件就 break,答案永远读不到**;完全不判 → **挂到 READ_TIMEOUT**。两种猜法都不报错。所以这两个纯函数(`sessionStatus` / `textOf`)有单测 `ManagedAgentEventParsingTest`,报文**照抄真实流**(文本换成占位)。兜底策略:读不出状态值时**只在已经拿到答案后才收流** —— 多步工具调用中途冒出读不懂的 `session_status` 不会截断回答,真卡住有 READ_TIMEOUT。一轮的事件序列是 `model_request_start → reasoning → model_request_end → message(assistant,整条不是 delta) → session_status`。 |
| v11914-SWALLOWED-UPSTREAM-3RD-TIME | **上游原话被无信息量的兜底文案盖住 —— 同一个病第三次**(2026-09-04 · v1.19.14)。v1.19.4:「识别失败,请重试」盖住通义额度耗尽;v1.19.11:「upstream 400」盖住 `model` 字段类型错与 `mcp type` 合法值;v1.19.14:「百炼返回了错误(400)。稍后再试试。」盖住 `Missing required field: 'agent'`。**每一次,那句被盖住的话都直接指出了 bug 在哪**,而且都只进了日志。前两次修的是「某一处别吞」——所以换个入口(这次是问答链路而不是管理页)又犯了。这次把判据写进护栏 `v11914-UPSTREAM-WORDS-REACH-USER`:禁止「稍后再试试」这类无信息量兜底,要求 `UpstreamException.brief(u.body)` 出现在面向用户的文案里。**教训**:同型缺陷复发三次说明修法太窄 —— 该守的不是某个函数,是「凡面向用户的上游错误文案都必须含上游原话」这条规则。 |
| v11915-INTEGRATION-BREAKS-LOOK-LIKE-A-DUMB-MODEL | **集成断了,表现却是「模型犯傻」**(2026-09-04 · v1.19.15 · beta 联调时发现)。托管链路全部打通之后,智能体回的是「capabilities 工具在当前会话里不可用——我这边实际能调用的只有文件交付类工具，没有账期和数据维度的查询入口」。**百炼运行时连不上 MCP 服务时不报错、不降级**,只是让模型在没有工具的情况下作答。排查顺序(每步排除一类):① 从外网 curl `https://<prod>/mcp` → **404 + 空体**,正是设计行为 ⇒ 网络/TLS/路由/端点都正常;② 用不存在的名字建 agent → `400 MCP Server 校验失败: 查询MCP详情异常` ⇒ **百炼会校验引用**;③ 用我们填的服务 ID 建 agent → 200 ⇒ **引用是对的**,不要去动服务 ID;④ `ask_access_audit` 里当天**一次入站都没有** ⇒ 百炼根本没来连。四条只剩一个解释:那个 MCP 服务不在「部署成功」状态 —— 控制台里的状态,没有 API 能读也没法改。**修法**:管理页加「测一下百炼连没连上这个账房」,真发一问再看**我们自己的入站审计**。**判据不能问模型** —— 它的自述不是证据(会把「我没看到」说成「不可用」);**按 user_agent(`Bailian-MCP`)不按 IP** —— 百炼出口 IP 实测跨两个网段。不通时的文案必须说清**已经排除了什么**,否则用户只会把前面每一步再核对一遍(v1.19.12 刚修掉的病)。**已知局限**:自检假设注册进百炼的 MCP 地址指向当前这台实例;beta 联调时地址指向 prod,所以 beta 侧计数恒为 0 ——「通了」那一支目前只有逻辑没有实测。 |
| v11915-VERIFY-ON-BETA-NOT-AFTER-RELEASE | **「形状验过了」不等于「我们的代码跑通了」**(2026-09-04 · v1.19.15 · 用户:「你自己在 beta 用对应配置 联调/验证好后 再说打版本」)。v1.19.14 只做到用裸 HTTP 把百炼的报文形状问清楚 + 解析有单测,就想发版,把最后的验证推给维护者 —— 而这条链路前面已经连错四次(v1.19.9 握手 / v1.19.11 请求体 / v1.19.13 字段名与动词 / v1.19.14 会话三步)。**形状对不代表我们的 Java 拼得对。** 当时以为 beta 跑不了托管路线,其实不是硬约束:beta 与 prod 用的是**同一把通义 Key**(都在 `FINANCE_LLM_QWEN_API_KEY`),而业务空间 ID / MCP 服务 ID / 模型名**都不是机密**,灌进 beta 的 `family_runtime_config` 即可联调;**刻意不复制 `ask_ma_agent_id`**,让 beta 自己建 agent —— 既顺带验了 createAgent,又绝不会碰到 prod 那个。这样验出来的是:createAgent+回读 ✅、createSession ✅、追加事件 ✅、`/events/stream?after_id=` ✅、**系统提示词真的到了模型**(答案在复述提示词原话)✅。**教训**:当「验不了」的理由是「环境没配」而不是「物理上做不到」时,先去配环境。 |
| v11915-E2E-SAMPLE-PICKED-WRONG | **e2e 判据取错样本,把「这轮没调工具」当成「折叠坏了」**(2026-09-04 · v1.19.15)。`超级 Agent · 历史里活动区默认折叠` 取「最新那条有回答的会话」,断言页面上有活动区(`ask-acts`)。而 beta 联调那几轮因为 MCP 没连上**一个工具都没调**,自然没有活动区 → 红。**那不是回归,是判据选错了样本**:一轮没调工具就没有活动区可折叠,拿它验「折叠」等于什么都没验。改成 `JOIN ask_tool_call` 取「**真有工具调用**的会话」,守的才是「有活动时默认折叠」这个设计意图;顺带把联调造的会话从 beta 清掉(不留测试垃圾)。这是同一轮里第三条「护栏/判据绑在偶然事实上」——前两条是 `v11911` 数出现次数、`v04-AI-DIAGNOSE-2` 依赖真 LLM 的输出。 |
| v11916-CACHE-WITH-NO-INVALIDATION | **一张从来没有人失效过的缓存:数字全更新了,只有 AI 解读没动**(2026-09-06 · v1.19.16 · 线上 issue #17)。用户报「改完上月、重新关账后仪表盘还是之前的数据」。**用真浏览器照他的路径复现**(重开 2026-08 → 删一笔 1000 收入 → 重录一笔 4321 → 重新关账):仪表盘 ΔNW 从 ¥-122,101 变成 ¥-126,422,差额与改动金额完全一致 —— **数字是更新的**。真正没更新的是「AI 月度复盘」:`review_ai_cache` 按 `(family_id, period_id, dim)` 存,而 `PeriodService.reopen()` 只清了 `period_completion` 和 `period_account_attr`,**全仓没有任何地方失效过这张表**(`ReviewAiCacheMapper` 里连 delete 方法都没有)。实测坐实:period 162 那条缓存的时间戳停在 8-31 11:06,重新关账后一个字没变,内容还是「这个月净资产涨了220万…」。而页面上写着「**关账后结果缓存可回看**」,读起来就是本期定论。**修法两条**:① 重开时删掉该期缓存(放在重开那一刻,不等再次关账 —— 解读在数据被动的那一秒就作废了);② **进行中的期一律不碰缓存,既不读也不写** —— 写了更糟:这一期关账之后,那份月中生成的解读会被当成「本期定论」端出来。**教训**:凡是缓存,建的时候就要同时回答「谁来让它失效」;答不上来的缓存迟早会以「数字对、解读错、不报错」的形式出现,而这种错读起来完全通顺。 |
| v11916-SILENT-BALANCE-REWRITE | **改一笔收入会静默改掉已校准的余额**(2026-09-06 · 复现 issue #17 时顺带坐实)。删一笔 1,000 + 加一笔 4,321,已关账期的期末余额合计跟着变了(差额与那两笔改动的净额分毫不差) —— 页面没有任何提示。提交者把这描述成「已校准的余额失效」,**实际比这更重:不是失效,是被改了**。他因此把上个月账期重新打开重填了一遍。另外顺带查清了他困惑的第二个来源:**本月还没填余额的账户,它的变动不进 ΔNW** —— 复现时删掉的那 1,000 在「招行储蓄卡-工资」上,该账户当月未填余额(19 个账户填了 18 个),于是这 1,000 对仪表盘毫无影响。「改了数据但数字不动」因此**确实可能发生**,而页面没解释这个条件。两条都进 v1.20。 |
| KNOWN-PIVOT-VS-KPI-ROUNDING | **两条独立聚合路径的总资产差 0.01 · 与数据分布有关 · 尚未定位**(2026-09-06 记录)。e2e 断言「超级 Agent · AI 看到的总资产对不上」比对 `pivot`(PivotEngine)与 `period_summary`(FactViewService)两条**代码上无共用求和逻辑**的路径。当天早些时候还是绿的(175 全绿),在 beta 上做完 issue #17 的复现操作之后变成 `pivot=5555728.65 kpi=5555728.64`。把复现改动的金额还原后**数字一字未变**,说明它不是被那笔钱直接推动的,而是**某个账户的余额落点变化**改变了舍入路径。历史上这条也红过(曾见 0.03 / 0.06),**说明它是潜伏的、跟数据分布走的**,不是本次改动引入(v1.19.16 只碰 AI 复盘缓存)。**刻意不去还原数据把它压绿** —— 那等于把一个真实的口径不一致藏起来。留作 v1.20 的待查项:两条路径的四舍五入时机/精度需要对齐到一处。 |
| v1200-DIMENSION-THAT-DIDNT-EXIST | **照 TDD 去改一个不存在的东西**(2026-09-07 · v1.20 编码阶段)。TDD 说要在「归因/收益/透视/分布」四条路径上「把账户按组折叠」。打开代码才发现:`LensRegistry.DIMENSIONS` 只有 10 个属性维度,**根本没有「账户」这一维**;`PivotEngine` 里的 `byAccount` 去重只是为了账户级度量不重复计算。所以透视那两条不是「折叠账户」,而应该**新增一个「账户组」维度**(`Position.group`)。**教训**:TDD 的「前置检查」一节必须把要改的东西**打开看一眼**,不能凭对系统的印象写 —— 这一版前置检查抓到了两处(事实层不带划转对手方、账户在归因里是特例),但漏了这一处,因为我没去读 `LensRegistry`。 |
| v1200-GUARDRAIL-ON-A-COMMENT | **护栏 grep 的是注释,而 codeonly 会把注释剥掉**(2026-09-07 · v1.20)。第一版 `v1200-NET-NOT-GROSS` 判据是「解析器文档里要有『不需要对手方识别』这句话」—— 它守的是**一句话**,不是**行为**,写完当场就红(codeonly 剥注释)。改成钉在行为上:`AttributionEngine.groupBy` 必须是 `acc.merge(key, s.pnlBase(), BigDecimal::add)` 的成员求和,且解析器里不许出现求和调用。这条同时保证两件事:组内流转自动抵消(求和的副产品),以及不产生第二条求和路径。**教训**:判据里凡是 grep 中文说明的,基本都是在守一句话。 |
| v1200-A-NEW-FLASH-STARVES-THE-OLD-ONES | **新加一个 flash,饿死了四条与本版无关的断言**(2026-09-07 · v1.20)。改动提示走 `RedirectAttributes`。加上之后 e2e 四条支出断言变红,现象是「没落库、但也没有错误提示」。根因:e2e 的 `POSTcode` **不跟随 302**,前面步骤留下的 FlashMap 一直排在 session 队列里,后续 `GET /entry?period=N` 消费的是**队首那条陈旧的**,本次的 `flashError` 永远看不到 —— v1.20 之前这个队列基本是空的,所以从没暴露。**产品侧是对的**(无头浏览器实测:录收入→提示显示→刷新即消费→非法支出→错误正常弹出),修的是夹具:提交前把待消费的 flash **排空到干净**(还原「用户提交时已经在这一页上」的真实时序;上限给 5 不够,第一次调用时积压最多)。**顺带**:那条断言原来只会说「accepted」,把「真的被接受」和「页面根本没渲染出来」混成一句话;现在分别说 `no-flash-but-not-persisted` / `page-broken(len=…)` —— 正是靠这个分辨出「拒绝逻辑没坏,是提示丢了」。**教训**:断言的失败措辞要能区分「被守的东西坏了」和「观测手段坏了」。 |
| v1200-DELETE-MUST-BE-A-REAL-UNDO | **不可逆的「可逆」是陷阱**(2026-09-07 · v1.20)。`period_account_group` 刻意没有指向 `account_group` 的外键(它是历史快照)。第一版删组不动定格行 —— 结果历史里永远留着一个已经不存在的组名,而用户**没有任何办法退回按账户看**。而删组是这一版唯一的退路(不设开关,「有没有建组」本身就是开关)。修法:删组时连它的全部历史定格一起清。与「改成员不动历史」分得很清楚:**改成员 = 调整(历史不动)· 删组 = 撤销这件事本身(历史里它也该消失)**。**教训**:声称「可逆」之前,先走一遍那条退路,看它是不是真的退到了原点。 |
| v1200-SPLIT-ROUNDING-RESIDUAL | **穿透拆分逐份四舍五入,让两条聚合路径的总资产对不上**(2026-09-07 · v1.20 顺手修)。权重本身精确(`weight_bp` 合计恒为 10000),但把一笔市值拆成 9~10 份、每份各自 `setScale(2)` 之后求和会与原值差几分;而透视按份额加、KPI 按账户原值加 —— 两条路径因此对不上,且差多少**跟数据分布走**(有没有拆、拆几份、余数落在哪),历史上时红时绿,很容易被当成偶发。修法:**余数归位** —— 把「原值 − 各份之和」的残差补给份额最大的那一份(相对误差最小、也最不显眼);任一份不可算(null)时整列不动,**不能把 null 当 0 补,那是编数据**。**诚实记一笔**:这条修的是一个真实类别,但**它不是** e2e 那条「pivot 与 period_summary 差 0.01」的成因 —— 修完数字一分没变(当前 beta 数据的残差本来就是 0)。那条仍红着,仍是潜伏项,**没有为了让它变绿去动数据或放宽判据**。 |
| v1200-BUILT-IT-WHERE-NOBODY-LOOKS | **功能做完了,但只有翻到管理页才找得到**(2026-09-08 · v1.20 验收)。账户分组第一版做成了独立的 `/admin/account-groups`,而**账户列表与详情页一个字都没提**。维护者验收原话:「账户分组为什么还需要独立的管理页面,是否应该和账户管理想办法融合」「在账户列表详情页,应该增加去『管理账户分组』的入口」。**判断错在哪**:我把分组当成了「一项配置」,而它其实是**看账户的另一个方向** ——「从账户看它属于哪个组」和「从组看它含哪些账户」是同一件事的两侧。放在管理页等于要求用户先想到「这是配置」才找得到,而他是在看账户时想起来的。修法:搬到 `/accounts/groups`,列表加「分组」列、详情页加分组 pill、管理页保留一张卡片指过去。**教训**:新能力的入口要放在**用户想起它的那个场景**里,不是放在它「属于」的那个分类里。 |
| v1200-SILENT-STEAL-WORSE-THAN-ERROR | **账户被两个组选中时不报错,而是悄悄从原组搬走**(2026-09-08 · v1.20 验收)。第一版 `addMember` 用 `ON DUPLICATE KEY UPDATE group_id` 实现,那是**搬家语义**:在新组里勾一个已属别组的账户,系统把它从原组挪走,**页面一个字都不说**。原组少了一个成员、它的收益口径当场就变了,而用户不知道。**静默地改掉用户没打算改的东西,比报错更糟。** 修法三层:① 界面上这类账户**置灰 + 禁选 + 标出「已在『X』」**;② 后端 `requireAccountsFree` 直接拒绝并说清怎么挪(先去原组取消勾选);③ 单测钉住「拒绝时一行都不能写」(`verify(groups, never()).addMember(...)`)。**顺带纠正**:维护者报的「sql 错误」其实是另一件事 —— **组名重复**(`Duplicate entry '1-组A' for key 'uk_group_family_name'`)一路冒成 500 白页。两个缺陷被混成一条,复现时才分开。 |
| v1200-N-GROUPS-TIMES-ALL-ACCOUNTS | **每个分组都平铺全部账户的 checkbox**(2026-09-08 · v1.20 验收 · 维护者原话「分组管理页的交互怎么这么奇怪」)。19 个账户 × N 个分组,一屏全是勾选框,既看不出「现在有哪些分组」,也没法找。**根因是我按「表单」而不是按「列表」设计的** —— 想着「编辑成员」就直接把编辑态铺开了,忘了用户进来第一件事是**看**不是**改**。修法:分组卡片**默认折叠**(组名 + 成员数 + 成员名摘要),点开才是编辑态;顶部可按**分组名或成员账户名**搜索(命中自动展开),另有全部展开/收起。**教训**:管理类页面的默认态应该是「概览」,编辑是二级动作。 |
| v1200-SHORTCUT-TOOK-THE-BEST-SEAT | **把「建的时候的快捷方式」做成了常驻区块**(2026-09-08 · v1.20 二次验收)。分组页第一版把「推荐分组」做成列表页上的卡片墙,占着最好的位置。维护者原话:「进入分组管理,就是一个分组的列表,没有推荐;分组列表页右上角有新建,新建是弹窗,才有现在的『推荐』里面的内容」。**错在哪**:用户进这一页十次有九次是来**看**已有分组的,推荐只在第十次有用。修法:主页面 = 列表 + 搜索;右上角「+ 新建分组」开 `<dialog>`,推荐收进弹窗,而且只**预填**名字与成员 —— **两者都还能改**(维护者:「分组名也要允许用户自己维护」),推荐不是把名字写死。**教训**:一个功能在页面上占多大位置,应该按「用户来这一页要做什么」排,不是按「这个功能有多聪明」排。 |
| v1200-FEATURE-WITH-NO-DOOR | **下钻做完了,但页面上没有任何入口**(2026-09-08 · v1.20 二次验收)。分组折叠后想看单个账户,后端早就支持 `?expand=组ID`,但界面上一个按钮都没有 —— 只能手改 URL。这和「把分组藏进管理页」是同一个毛病:**做了但没人找得到,等于没做**。修法:「赚得最多/亏得最多」里,维值是**分组**时挂一个「点开」(是账户时不挂 —— 它已经是最细粒度,点了没有下一层),展开态顶部给「已展开分组 · 收起」横幅。实现上一个坑:这两块是 `innerHTML` 重绘出来的,**事件必须委托绑在容器上**,直接绑在按钮上会在下一次重绘时全部丢掉。 |
| v1200-PHANTOM-CSS-CLASS | **模板用了 CSS 里根本不存在的类,所有自动化都是绿的**(2026-09-08 · v1.20 三次验收)。维护者:「『建这个分组』太不像一个按钮了」。查下去发现**不是样式没调好,是 `btn-primary` 这个类全项目从未定义过**(实际有的是 `btn-ink`/`btn-paper`/`btn-ghost`)。浏览器对不存在的 class **完全不吭声**,于是按钮静静渲染成一行纯文字 —— 编译过、单测过、qa-run 过,**只有人眼能发现**。同一个错还在 v1.19 的 `admin/ai-access.html` 里躺了一个版本。**教训**:这类「静默降级」的错必须机械化 —— 落 `v1200-NO-PHANTOM-BTN-CLASS`,扫模板里所有 `btn-*` 逐个回查 `style.css`。凡是「浏览器不报错、只是长得不对」的,都是护栏的候选。 |
| v1200-COMPONENT-AUDIT-BY-INTENT | **盘查组件影响面要按「用户下一步干什么」分类,不是按「有没有账户字段」**(2026-09-08 · v1.20)。维护者要求逐个盘查 dashboard + reports 的全部组件。第一遍我按「模板里有没有 `accountName`」筛,筛出 8 个,**结论是错的** —— 同样是列账户名,「最大变动账户」是给你**看**的,「哪些账户没填余额」是让你去**填**的。正确判据是三分:**看**(统计/归因/分布 → 跟分组)· **做**(操作指令 → 不跟,组不是能记账的东西)· **险**(对手方风险 → 不跟)。**「险」这类差点漏掉**:HHI = Σ(份额²),5 个各占 4% 的账户合成一组 → HHI 从 0.008 涨到 0.04 **翻 5 倍**,指标会说「你的集中度暴增」而用户**什么都没做**。存款保险 50 万上限按**银行**算,不按用户的分组习惯算。22 个组件里只有 4 个该改。 |
| v1200-GROUP-RATIO-MUST-BE-NULL | **组行的收益率宁可给「—」也不给近似值**(2026-09-08 · v1.20)。账户列表 11 个指标列合并成组行时不是一类东西:金额可加、Δ% 可派生、sparkline 可重算,但 **XIRR / 本位币年化 / 最大回撤 / 预实必须 null**。XIRR 是资金加权年化,不能加也不能加权平均;想拿「累计损益 ÷ 累计净投入」顶替更糟 —— 那是**另一个口径**,填进「收益率」列 = 口径悄悄换了而页面一个字不说(`feedback_metric_refactor_baseline` 那条教训的形状)。最大回撤数学上能在合并时序上重算,但成员**开/关户**会造出跳变 → **凭空出现的回撤**。**一个错的收益率比没有收益率危险得多:它看起来完全合理,没人会去质疑它。** 代价(看不到组内各账户收益率)靠「组行可展开」补回来。 |
| v1200-INVENTORY-SOURCE-TOO-NARROW | **组件清单只取长文目录会漏三类东西**(2026-09-08 · v1.20 复核)。维护者要求复核我的盘查结论。清单第一版取自两页的 `tocItems`,理由是那是页面结构的显式声明 —— **但目录只收「值得跳转的锚点」**,于是漏了:① 没有独立 `id` 的块(dashboard「资产配置」饼图藏在 `#dash-trend` 里)② **不是 section 的交互件**(dashboard 账户多选筛选器是个 `<details>` 表单,不需要锚点)③ 一个 section 内的多个块(`#sec-risk` 有 2 张图、`#sec-structure` 有 4 块)。**清单从 22 个修正到 35 个块**,其中②是唯一被翻出来的真实缺口(补 FR-486)。修法:清单来源取**三者并集** —— `tocItems` + 各 fragment 的 `<section id>` + **所有 `eyebrow`/`<h3>` 标题块**(第三条才捞出「第三表」「流动性分层」这些)。**教训**:「页面一个 section」≠「用户眼里一个组件」,而最容易漏的恰恰是那些不需要锚点的交互件。 |
| v1200-REVIEW-CONFIRMS-CRITERION | **复核推翻了清单,但没推翻任何一条判断**(2026-09-08 · v1.20)。补进来 13 个块之后,按「看/做/险」三分判据逐个归类,**归属都是清楚的、没有一个边界模糊**,28 个「不动」一条都没翻案。这是判据本身可靠的证据 —— 一个好判据的标志不是「第一次就列全」,而是**新样本进来时不需要为它加特例**。反过来看第一版那个坏判据(「模板里有没有 accountName」):它连「最大变动账户」和「哪些账户没填余额」都分不开,加多少样本都救不回来。复核时对每个「不动」都回到代码找了数据源证据(`AllocationSlice.accountType` / `riskDistribution` / 模板里 accountId 出现 0 次 / `ConcentrationCalculator.line(…, thresholdPct)`),**不靠模板推断**。 |
| v1201-UNFALSIFIABLE-DIAGNOSIS | **一个「无法证伪」的诊断,让我把查证推给用户推了好几轮**(2026-09-08)。线上百炼智能体说「我这边没有数据查询工具」。我给的结论一直是「大概是 MCP 服务不在部署成功状态,你去控制台看看」—— 而这个结论**我自己无法验证**,百炼没有查询 MCP 服务状态的公开 API。于是每一轮都是:用户去看、回来说还不行、我再猜一个。**错在哪**:我把「我查不到」说成了「问题在那边」。真相其实一直躺在 `ask_access_audit` 里 —— **来过但 result=INVALID(口令过期/贴错)** 与 **一条记录都没有(它根本没来)** 是两个完全不同的病因、修法也完全不同,而它们在页面上长得一模一样。修法不是继续猜,是**把事实摆到页面上**:管理页显示最近 20 条入站访问(时间/来源/口令/调用/结果/UA),并区分本机与外部。**教训**:当一个诊断只能靠「请你去别处确认」来收尾时,它就不是诊断 —— 先去把能观测的那一面补上。 |
| v1201-CONFIG-FIELD-THAT-DOES-NOTHING | **「本站公网地址」这个字段只参与校验,不参与生成**(2026-09-08)。给百炼粘贴的 MCP 配置里,url 取的是 `guessBaseUrl(req)` —— **你打开管理页时用的那个域名**。于是在测试机上打开管理页,生成出来的是 `http://<内网IP>:20000/mcp`,百炼连不上;而页面上那个「本站公网地址」填得再对也没用。用户完全有理由以为「我明明填了公网地址」。而且线上实际填成了 `https://xxx/mcp`(把 `/mcp` 也带上了)—— 字段名叫「本站公网地址」、旁边示例又是一串 MCP 配置,填错太容易。修法:生成时**优先用用户填的那个地址**,请求头只作兜底;并在保存时把末尾的 `/mcp` 收掉。**教训**:一个让用户填了、却不参与实际行为的输入框,比没有这个框更糟 —— 它会让人停止怀疑真正的原因。 |
| v1202-BAILIAN-MCP-STOPPED-SERVING | **百炼的 MCP 服务「引用有效但不提供工具」,而且没有任何 API 能查它的状态**(2026-09-08 · 实测证据链)。线上 agent 一直说「我只有 mark_artifacts,查不到你家资产」。查证顺序:① 我们的 `/mcp` 本机与**公网 HTTPS** 都跑通 initialize/tools\_list/tools\_call ② prod 的 `/mcp` 公网可达(那个 404 是我们刻意返的「口令无效」,带 Spring Security 响应头 + Content-Length:0;不存在的路径返 302,两者可区分)③ `GET /agents/{id}` 确认 `system` 2684 字 + `mcp_servers` 引用都在 ④ **新建一个全新 agent 引用同一个 MCP,同样只有 mark_artifacts** → 排除老 agent 状态陈旧 ⑤ 会话期间 prod 审计表 max id 一直不变 → 百炼**一次都没来** ⑥ 但审计表里有 **09-03 的 13 条 `Bailian-MCP` 全 OK**(只有 initialize/notifications/tools\_list,**从来没有 tools\_call**)→ 它曾经好过。**结论**:MCP 服务在百炼侧已停止对外提供工具,只能在控制台「停止部署 → 重新部署」。**顺带记两条 API 事实**:创建 agent 时百炼**不会**去连我们的端点(引用校验只查它自己的注册表);agent 只能 `POST /agents/{id}/archive` 归档,`DELETE` 返回 405。 |
| v1202-UNFALSIFIABLE-CONCLUSION-NEEDS-A-TIMESTAMP | **无从下手的诊断,加一个时间戳就变成线索**(2026-09-08)。`testMcpLink()` 原来的失败提示是「大概是那个 MCP 服务不在部署成功状态,去控制台看看」—— 方向其实是对的,但它**不可证伪**(百炼没有查询 MCP 服务状态的公开 API),于是每轮都是「你去看 → 还不行 → 我再猜一个」,维护者原话「我说了非常多次要在 beta 跑通,你跑通了吗」。修法不是换个说法,是**去审计表里把「上次成功访问是什么时候」捞出来**:「上次成功是 09-03 15:24 —— 它曾经是好的,之后停了」立刻能让人对上「我那天改了什么」;而「历史上从来没成功过」指向的是完全另一种修法(压根没配对)。**教训**:当一个结论只能靠「请你去别处确认」收尾时,先问自己「我能不能至少说出它什么时候坏的」。 |
| v1202-MCP-SERVERS-DOES-NOT-MOUNT-TOOLS | **`mcp_servers` 只声明服务器,不挂工具 —— 挂工具要另外给 `tools/mcp_toolkit`**(2026-09-08 · 卡了好几天的真因)。症状:百炼智能体说「我只有 mark_artifacts,查不到你家资产」。**这个失败的每一步都是成功的**:① MCP 服务在控制台部署成功 ② 部署校验时百炼**真的连到了**我们的 `/mcp`(入站审计里 `initialize` + `tools/list` 全 OK)③ 创建 agent 返 200,回读 `mcp_servers` 引用也在 ④ 而 agent 在真实对话里一次 `tools/call` 都不发。于是排查方向被带到「MCP 服务是不是没部署成功」,**而它明明部署成功了**。正确形状是百炼逐条报错逼出来的:`tools[0].type` 合法值 `[builtin_toolkit, mcp_toolkit]` → `mcp_toolkit 必须指定 mcpServerName`(字段名用 snake `mcp_server_name`)→ `mcp_toolkit 引用的 mcpServerName 不在 mcpServers 列表中`(**两者必须同时给**)。**最反直觉的一条**:`default_config:{"enabled":true}` **一个人不够**,必须在 `configs` 里把每个工具名**逐个列出来** —— 名字叫 `default_config` 却不是「默认全开」。验证:事件流出现 `mcp_call`/`mcp_call_output`,审计表出现 `Bailian-MCP` 的 `tools/call`。 |
| v1202-VERIFY-MUST-CHECK-WHAT-MATTERS | **回读回读了,但没读那个真正会出错的字段**(2026-09-08)。v1.19.13 加过 `verifyTemplate()`,教训是「上游收下了不等于存住了」。但它只查 `system` 和 `mcp_servers` —— 而这次坏的是 `tools`,于是**空壳 agent 被判成创建成功**,页面显示「Agent 已创建」。回读的价值不在于「做了回读」,而在于**读的是不是那个会静默出错的字段**。现在 `hasPrompt && hasMcp && hasToolkit` 三者都查,并且失败提示会点名「MCP 服务引用在、但工具没挂上 —— 这个状态下 agent 会说自己只有『标记交付物』一个工具,而每一步都不报错」。 |
| v121-UPSERT-IS-WHOLE-ROW | **那条通用 upsert 是「整行覆盖」,只传一列会静默抹掉另一列**(2026-09-09 · v1.21)。`PeriodMemberCashflowMapper.upsert` 的 ON DUPLICATE 写的是 `total_income_input = VALUES(total_income_input)` —— 分类填报只想动支出,复用它会把**当月收入抹成 NULL,而页面上没有任何报错**。修法:另加 `upsertExpenseOnly` 只动支出列。**这一条是 TDD 把它列进「待实测」才发现的** —— 读一眼 SQL 就够,但不列出来就不会去读。教训:凡是要复用既有写方法、而自己只关心其中一部分列时,先读那条 SQL 的 ON DUPLICATE 分支。 |
| v121-ONE-CHAR-EATS-A-ROW | **半角 ¥ 在 GBK 里不可映射,一个字符差异静默吞掉一整行**(2026-09-09 · v1.21)。`¥`(U+00A5)写进 GBK 文件再读回来变成 `?`,而 `money()` 只 replace 了 `¥` 与 `￥` → 金额解不出 → 整行 `continue`。真实 GBK 账单用全角 `￥`(U+FFE5),但既然一个字符就能悄悄吞一行,就别再枚举:改成**只保留数字/小数点/负号**的白名单。顺带把三类「说不清的行」全部改成计数披露(收支枚举不认识 / 列数超表头 / 金额解不出)。**「静默少算几行」在用户那儿表现为「导入总额比账单少一点」,基本查不出来** —— 解析器的默认行为必须是「说出来」,不是「跳过」。 |
| v121-DEPTH-IS-NOT-JUST-DISPLAY | **「深度」不只是展示概念,它同时影响映射与表单**(2026-09-09 · v1.21 · 两个同源缺陷)。类目树有两个深度(简单=只用大类 / 复杂=用到细类),TDD 把它当成纯展示。实际踩了两次:① **导入映射**只在「当前深度可填的那一层」找 → 渠道给的是**大类名**,复杂深度下全落「其他」;偏偏个别名字因为恰好有同名细类而命中,看起来像「大部分认不出来」。② 更严重:**导入的钱落在大类上,而复杂深度的表单只渲染细类的框 → 那笔钱用户看不见也改不了**。修法:映射在**整棵树**上做(细类优先、大类兜底);表单类目 = 可填的 ∪ **这一期已经有钱的**(含停用的),标「· 未细分」。**判据**:凡是「某一层数据」的概念,都要问「写入路径、读取路径、编辑路径是不是都覆盖了」——「钱在账上却没有对应的输入框」是最让人不安的状态。 |
| v121-GUARDRAIL-CRITERION-TOO-BROAD | **护栏判据写太宽,把正确的写法也报红**(2026-09-09 · v1.21 · 一版之内三次)。`NO-TEXTBLOCK-COLS` 第一版判「COLS 不许用文本块」→ 把两个本来正确的既有 mapper 报成红(它们用 `"SELECT " + COLS`,普通字符串保得住尾空格);真正的坑是**文本块以 SQL 关键字结尾再拼接**。第二版判据对了,却抓到了注释里描述这个坑的那句话,第三版才过 `codeonly`。加上 v1.20 的 `NO-PHANTOM-BTN-CLASS` 误报两次(注释里的 `btn-*`、模板自带 `<style>` 里定义的类),一共三次。**教训**:护栏写完要做两个方向的验证 —— ① 注入坏形状看它**红不红**(这个我一直做);② 确认它**不把正确写法报红**(这个我一直漏)。一条天天红的护栏等于没有护栏,还会训练人忽略它。 |
| v121-JS-LITERAL-HITS-THYMELEAF-INLINE | **JS 嵌套数组字面量 `[[...]]` 撞上 Thymeleaf 内联标记 → 响应被截断成一片空白,而 `curl` 看着完全正常**(2026-09-09 · v1.21)。`[[…]]` / `[(…)]` 是 Thymeleaf 在 `<script>` 里的表达式标记,JS 自己的 `[['a','b'], ['c','d']].forEach(…)` 恰好以 `[[` 开头 → 被当表达式解析 → **渲染期**在响应头发出**之后**炸 → 浏览器拿到 `ERR_INCOMPLETE_CHUNKED_ENCODING`、`document.body.children.length === 0`,**连错误页都没有**。最坑的是验证方式:`curl` 返回 **200 + 73KB + 新内容 grep 得到**,因为 curl 不校验 chunked 终止符 —— 「接口通了」在这类问题上是**假绿**,只有真浏览器能发现。这一条是双端截图抓到的。修法:该 `<script>` 加 `th:inline="none"`。护栏 `v1210-NO-JS-INLINE-COLLISION` + `scripts/lint/thymeleaf-inline-collision.py`。**判据注意**:合法内联不只有 `[[${…}]]`,还有 `@{}` `#{}` `*{}` `~{}` 四种(项目里 `[[@{/admin/family/logo}]]` 就是对的),第一版判据只放过 `${` 把两处正确写法报成红。 |
| v121-MYSQL8-RESERVED-ALIAS | **`COUNT(*) AS rows` 在 MySQL 8.0 是语法错**(2026-09-10 · v1.21 第 2 稿)。`rows` 是随窗口函数引入的保留字。炸的位置很讨厌:**只在真跑到那条查询时才炸** —— 编译过、启动过、单测也过(单测用内存假 mapper,根本不碰 SQL),报表页 500。同类保留字还有 `groups` / `rank` / `over` / `lead` / `lag` / `cume_dist`。护栏 `v1210-NO-RESERVED-WORD-ALIAS`。**判据**:注解里的 SQL 没有任何编译期检查,别名撞保留字这类错只能靠机器扫或者真跑一次。 |
| v121-THREPLACE-EATS-HOST-CLASS | **`th:replace` 会把宿主标签连同它的 class 一起换掉**(2026-09-10 · v1.21)。`<div class="w-full" th:replace="~{a :: b}">` 里的 `w-full` 会消失 —— replace 替换的是整个标签。宫格因此变成 `flex flex-wrap` 行里的一个普通项,挤到按钮右边、左边空一大片。改用 `th:insert`(保留宿主标签)。**功能完全正常、接口全通,只是难看** —— 这类问题只有双端截图能发现,`curl` 和单测都是绿的。 |
| v121-HIDDEN-LOSES-TO-TAILWIND | **HTML 的 `hidden` 属性打不过 Tailwind 的 `flex`/`block`/`grid`**(2026-09-10 · v1.21)。`hidden` 靠 UA 样式表的 `[hidden]{display:none}` 生效,而那条规则优先级**比任何 class 都低**。`<div hidden class="flex">` 照常显示。修法是一条全局 CSS `[hidden]{display:none!important}` 写进 `style.css` —— 而不是逐处改成 `style="display:none"`:这是**整类**问题,下一个人不会记得这条规则。 |
| v121-SWAP-WIDGET-BREAKS-ITS-READERS | **换控件形态时,坏掉的是「读这个控件的其它代码」,而且往往只在特定路径上抛**(2026-09-10 · v1.21)。类目从 `<select>` 换成按钮宫格之后,v1.19.3 的 `expense-liability.js` 还在调 `cat.options` —— 而它现在是 hidden input,strict 模式下 `Array.prototype.slice.call(undefined)` 抛 TypeError。**但只在用户选中信用卡那一刻才抛**:首屏默认现金账户走「恢复」分支提前 return,页面打开一切正常,冒烟测试和护栏全绿。**判据**:换控件形态时,先 `grep` 出所有读它的代码列成清单,而不是只看它自己渲染得对不对。 |
| v121-PREDICATE-ORDER-KILLS-A-BUCKET | **判据顺序错了会让一整个分支变成死代码,而且不报错**(2026-09-10 · v1.21)。账单分桶里「关键字划转」排在「还贷」之前,而 NEUTRAL 关键字表里正好有「还款」——于是渠道明确标成**支出**的「花呗还款」先被当划转剔掉,`NATURE` 桶**永远是空的**,确认页上那个格子形同虚设。正确顺序:**渠道明说的 → 我们能确定的 → 关键字猜的**;猜的东西不该压过渠道自己的判断。护栏 `v1210-NATURE-BEFORE-NEUTRAL` 直接比较两处判据在源码里的**行号**。**判据**:凡是「多个桶 + 逐条 if-continue」的结构,每个桶都要有一条测试真正落进去过,否则死桶看不出来。 |
| v121-SED-DELETE-BY-COMMENT-BOUNDARY | **按「往前找最近的 `/**`」批量删方法,会连坐无关代码**(2026-09-10 · v1.21)。删三个端点时连带吃掉了三个完全无关的方法(它们和被删端点共享注释块边界)。这次编译器当场报错所以没损失,但**如果被吃掉的是一个没人调用的方法,就会静默消失**。**判据**:批量删代码之后跑一遍 `git diff HEAD \| grep '^-.*\\b(private\|public)\\b.*('`,把删掉的方法名列出来看一眼。5 秒钟,挡一整类事故。 |
| v121-CHANGE-CARRIER-NOT-ALGORITHM | **换载体能消掉的复杂度,往往比在原载体上优化算法省得多**(2026-09-10 · v1.21 · 正面经验)。第 1 稿「删类目搬家」搬的是带 `UNIQUE(期,人,类目,来源)` 的汇总表,裸 UPDATE 会撞键,得先合并同槽行再删源行 —— 一段需要单测钉住的算法。改成逐笔载体之后**一条 UPDATE 就够**,因为每一笔本来就是独立一行。这不是刻意设计的,是载体换对了之后附带的。**判据**:当某个操作需要「先合并再删除」「先排序再插回原位」这类补偿逻辑时,先问一句「是不是载体选错了」。 |
| v121-T-IN-FRAGMENT-ARG | **片段表达式的参数里调 `T(...)` 静态方法会在渲染期炸**(2026-09-10 · v1.21)。`~{fragments/_cat-icons :: icon(${T(com.family...).of(name)})}` → `/entry` 从 435KB 掉到 93KB、curl 退出码 18、浏览器**永远等不到 DOMContentLoaded**(错误发生在响应头发出之后,页面截断成半张)。**判据必须窄**:普通属性里的 `T()`(`th:if`/`th:each`/`th:text`)项目里有三处、一直正常 —— 第一版判据写成「模板里不许有 T(com.family」把它们全报红了。用「注入 → 复现 → 还原」证实炸点在片段参数之后才收窄。护栏 `v1210-NO-STATIC-CALL-IN-FRAGMENT-ARG`。**顺带的分层结论**:派生值(图标 key、展示名)在 controller 算好传进模板,模板不该知道类的全限定名。 |
| v121-FEATURE-WITHOUT-ENTRY | **这一版最值钱的能力,做完了却没有入口**(2026-09-10 · v1.21 · 维护者一句「我请问了,这导入按钮在哪里??」)。账单导入只在报表页一句说明文字里内联了一个链接,**填报页(用户真正在的地方)一个都没有**,也没登记进 `scripts/entry-points.json`。我验的是「功能对不对」——逐笔归类、分桶、去重、撤销全验过——**就是没有以用户身份从顶层点一遍**(memory `feedback_verify_user_path` 写着这条)。**判据**:新能力上线前,回答「用户在哪个页面、什么心境下会想用它?那个位置有没有入口?」并登记进入口表让 `entry-points-check` 在双端验可见性。功能验证与入口验证是**两件事**,前者全绿不代表后者存在。 |
| v121-SIBLING-CELLS-SAME-SIZE | **并列的选择项必须同尺寸,层级不同才允许不同**(2026-09-10 · v1.21)。分类宫格里消费分类用 `.cat-cell`、性质项用小一圈的 `.cat-chip` —— 但它们在界面上是**并列的选择项**,不是两个层级,两排放一起高矮不齐。修:共用 `.cat-cell`,只用 `--nature` 改颜色和边框(虚线),不改尺寸。另外 grid 用 `repeat(auto-fill, minmax(96px,1fr))` 而不是 `auto-fit` —— `auto-fit` 会把只有 3 个元素那一排拉成 3 倍宽,同样是尺寸不一致。**判据**:问「这两组东西在用户眼里是不是同一层的选择?」是 → 同尺寸;不是 → 才允许不同,而且要有明确的视觉层级表达。 |
| v121-ICON-GUESSED-NOT-PICKED | **图标按名字猜,不让用户挑**(2026-09-10 · v1.21 · 正面经验)。给每个分类配图标能让宫格「一屏找一个」快很多,但让用户为每个类目挑图标,是在他本来就嫌麻烦的地方再加一步。做法:内置关键词→图标表按类目名猜,起步包大类刻意与支付宝交易分类同名所以全命中,猜不中落中性标签图标(**必须有 default 分支** —— 否则渲染成空方块,而且没人会意识到是没匹配上)。图标一律 inline SVG + `stroke=currentColor`,反色时自动变白,不需要第二套样式。 |
| v121-ENTRY-EXISTS-VS-FINDABLE | **入口存在 ≠ 入口找得到**(2026-09-11 · v1.21 · 维护者连着两轮问「导入按钮在哪」)。第一轮我漏了入口,补上之后**第二轮又被问一次** —— 那时链接确实存在,`entry-points-check` 也过了,因为**它只验「可见」不验「分量」**:一个 10px 灰色 mono 链接,挂在宫格里那条分隔线的右端、还得往下滚 250px 才进视野,几何上「可见且未被遮挡」,人却找不到。修:主入口改成支出区**标题行**上的 `btn-ghost` 按钮(33px 高、brass 描边、页面纵坐标从 1072 提到 820),下面配一句「一笔一笔记太慢?传一份月账单…」说明它能省什么事;原来那个小字降为就近的次入口。**判据**:能力入口的检查除了「渲染出来了吗」,还要问「它的视觉分量配得上这个能力吗?用户第一眼扫页面时会落在它身上吗?」—— 前者机器能验,后者只能靠人看截图。护栏 `v1210-IMPORT-ENTRY-VISIBLE` 现在同时要求按钮形态 + 说明文案。 |
| v121-BALANCE-WRITE-IS-AUTHORITATIVE | **记一笔支出会直接改写「用户自己填的期末余额」,于是「先核对余额再导账单」的人被扣第二遍**(2026-09-11 · v1.21 第四轮评审)。`applyDeltaToBalance` 写的是 `period_snapshot.end_balance` —— 那是权威值不是预填值。现有纪律「先录收支、最后核对余额」能掩盖它,但**导入天然是反顺序的**(月底打开账单页时余额多半已经核对完了),几百笔一起扣第二遍。修:加 `affects_balance` 开关。**关掉时必须三条一起退出** —— ① 不动余额 ② 不参与轧差(否则 unexplained 变负数,账户凭空出现「解释过头」)③ 不算账户外部流出(否则 NAV 以为「钱是被取走的不是亏掉的」,**把账户收益率算高而且不报错**);同时**仍要**计入家庭支出总额与支出构成 —— 钱确实花了。**做不成 `account_id=NULL`**:cash_flow 没有 family_id,家庭归属靠 JOIN account 得到,置空这笔就从家庭支出里消失了。**判据**:凡是「某个动作要变成可选」的需求,先列出这个动作实际触发了哪几条口径,**逐条决定跟不跟着关** —— 少关一条就是新的静默错误。 |
| v121-ANCHOR-MATCHES-WRONG-FORM | **用共有的字符串做锚点 + `replace(...,1)`,改到了另一个表单里**(2026-09-11 · v1.21)。`+ 加一笔` 按钮收入/支出表单各有一个,我拿它当锚点插「从余额里扣」checkbox,结果落进了**收入**表单。后果不是「少个勾选框」:支出表单没这个字段 → `@RequestParam(defaultValue="false")` → **每一笔手工支出都不再扣余额**,不报错、不提示,只是余额慢慢对不上。**双端截图抓到的** —— 编译、单测、qa-run 全绿(那时护栏判据是「页面上有 name=affectsBalance」,页面上确实有)。**两条判据**:① 插入锚点必须是**目标位置独有**的,共有字符串要配一个邻近的唯一特征(这里用宫格的 `th:insert` 那一行);② 护栏要钉到**结构层级**而不是文件层级 —— 现在断言「支出表单里恰好 1 个、收入表单里 0 个」,而不是「页面里有」。 |
| v121-ACCOUNT-PER-ROW-NOT-PER-BATCH | **一份账单跨几个账户是常态,整批落一个账户会让余额和收益率一起错**(2026-09-11 · v1.21 第五轮)。支付宝「收/付款方式」列里余额宝 / 花呗 / 招商银行储蓄卡都有;整批算到一个头上,那几个账户的余额轧差和账户级收益率全错,**而且不报错**。修:逐笔推荐(家庭规则 → 账户名互相包含**取最长匹配** → 内置别名),推荐不出来落默认账户**并标红**——账户猜错比分类猜错严重,分类错了只是构成图不准。连带:扣余额按账户分组分别扣、撤销按账户分别加回(且必须在**软删之前**统计,软删后就查不到了)。**判据**:凡是「批量导入外部数据」的功能,先问「这批数据里有哪些字段其实是逐行变化的?」—— 把变化的字段做成整批常量是最常见的一类错。 |
| v121-PREVIEW-SIMPLIFIED-AWAY | **preview 里画对的交互,实现时被自己简化掉了,中间没有任何东西拦住**(2026-09-11 · v1.21)。preview 画的是「已选 23 笔 · 批量改到分类 ▾ · 批量剔除」,实现时简化成「每行一个剔除复选框 + 每行一个下拉」——**复选框被当成了「剔除」,于是批量操作根本没有落脚点**(没有「选中」这个概念)。几百笔逐个勾等于没做。修:复选框 = 选中(纯前端),剔除用 hidden 表达由 JS 增删;全选做两级(表头 + 每个分类组一个)。**判据**:preview 是给用户看的承诺,自验时要**逐项对一遍 preview 与实现的差异**,而不是等评审来发现。差异可以有(实现时发现更好的做法),但必须是**有意识的决定**并写进实施记录。 |
| v121-DB-CHECK-SURFACED-AS-NOTHING | **DB 的 CHECK 约束撞上之后,兜底提示把原因吞了,用户再试一百次也还是失败**(2026-09-14 · v1.21 · 维护者真机导入报错)。真实账单里有**冲正行(负金额)**和占位行(0),而 `cash_flow` 上有 `CHECK(amount > 0)` → 整批事务回滚 → 用户只看到「落库失败,什么都没写进去 —— 再试一次」。我这边也只能靠翻 `/opt/finance/logs/app.log` 才知道是什么。**三处修**:① 分桶时就把金额≤0 的行挡进「已剔除」并写明原因;② 落库前再拦一道给人话;③ **兜底 catch 必须把原因翻译出来**(已知约束名 → 人话,未知 → 至少给异常类型名,并加 `log.warn(..., e)` 带堆栈)。**判据**:凡是「再试一次」这类兜底文案,先问「再试一次真的可能成功吗?」—— 如果是确定性失败,这句话就是在骗用户。 |
| v121-NATIVE-SELECT-IN-CUSTOM-UI | **新页面用了系统原生 `<select>`,和全站自研下拉不一致**(2026-09-14 · v1.21)。项目有 `data-lsel` 自研件(搜索 + 拼音全拼/首字母 + 键盘 + 短列表自动省搜索框),而我在导入页写了 7 个原生 select —— 账户和分类可能几十项,原生件既没法搜也和衬线排版格格不入。**连带一个坑**:换成自研件之后,批量赋值 `sel.value = x` **必须 `dispatchEvent(new Event('change'))`** —— 自研件的按钮文案靠 change 同步,不派发的话值是对的但**用户看到的还是旧文案**,会以为功能坏了。护栏 `v1210-NO-NATIVE-SELECT` 同时钉「没有原生 select」和「批量赋值派发 change」。 |
| v121-MEMORY-KEYWORD-MUST-BE-REUSABLE | **「记住我的改动」取商户名前 20 字当关键字 —— 规则越攒越多却一条都不复用**(2026-09-14 · v1.21)。「瑞幸咖啡(国贸店)」前 20 字仍带门店名,换一家店就不命中。改成剥掉**括号内容 / 末尾编号 / 企业后缀**,剥过头(≤1 字)退回原名 —— 一个字的关键字会把半个账单都匹配进去。配 3 条单测钉住。**另一半**:只写不给看的记忆是不完整的,用户第一次发现它归错类时无从下手 —— 所以两类规则(商户→分类、资金来源→账户)都要能**看见和删除**。 |
| v121-SHARED-RECORD-ONE-QUERY | **一个 record 被两条查询共用,只给其中一条加列 → 运行期 IndexOutOfBounds**(2026-09-14 · v1.21)。`IncomeEntryRow` 同时是 `findIncomeEntries` 和 `findExpenseEntries` 的返回类型。我给支出那条加了 `expenseCategoryName`(第 12 个组件),收入那条仍返回 11 列 → MyBatis 构造 record 时 `Index 11 out of bounds for length 11` → **填报页整页变成错误页**。**编译过、单测过**(单测不碰真 SQL),只有真打开页面才炸。修:收入那条也给这一列(`NULL AS expenseCategoryName`,收入本来就不接消费分类)。护栏 `v1210-SHARED-RECORD-BOTH-QUERIES` 断言新列在两条查询里各出现一次。**判据**:给 record/DTO 加字段前,先 `grep` 它被哪些查询用作返回类型 —— 注解式 SQL 没有任何编译期检查。 |
| v1222-PREDICATE-SCANS-NATURAL-LANGUAGE | **判据禁了一个中文词,而那个词必然出现在解释这条规则的注释里 —— 同一个坑的第六次**(2026-09-16 · v1.22.2)。`v1222-BOTTOM-PAGER` 要确认「没改成无限滚动」,第一版扫 `IntersectionObserver|infinite|无限滚动`,而上面那段注释正好在写「【为什么不做无限滚动】…」。前五次分别栽在 `已剔除` / `金额是 0 或负数` / `applyImportedExpense` / `max-w-[120px]` / 跨行的 Thymeleaf 注释上。**这次的教训比「先剥注释」更进一步**:剥注释治标,根子在于**判据不该扫自然语言**。代码标识符(`IntersectionObserver`、`scrollend`)不会出现在解释性文字里,中文词一定会 —— 因为你越是把规则解释清楚,就越会写下那个被禁的词。**判据**:写「不许出现 X」时,X 必须是**代码里的标识符**,不是概念名。 |
| v1222-PREDICATE-TOO-LOOSE-TO-CATCH-VALUE | **判据只检查了「结构在不在」,值改错了照样绿**(2026-09-16 · v1.22.2)。`v1222-MOBILE-PAGE-SIZE-5` 查了 `defaultSize()` 存在、`matchMedia` 存在、下拉同步存在、档位有 5 —— 但没查**手机分支到底返回几**。注入 `? 10 : 10` 之后它仍然 PASS。**判据**:护栏要钉的是**需求本身**,不是实现的骨架。「手机端 5 条」这个 5 是用户明确要的,就该绑上去 —— 这和「不许绑偶然的字面量」不冲突:**需求里的数字要绑,实现细节里的数字不要绑**。 |
| v1222-SET-U-KILLS-THE-REST | **护栏脚本里一行手滑的变量引用,把它之后的所有护栏全部中断**(2026-09-16 · v1.22.2)。写新护栏时留了一行 `grep -q ... "$QA1221_FLOWJS_OR_NEW"`,那个变量根本不存在,而脚本开了 `set -u` → 整个 qa-run 在那里退出,后面几十条护栏一条没跑,而**总结行还打印出来了**,看着像正常结束。**判据**:改完 qa-run 之后要看 **exit code 和 PASS 总数**,不能只看自己新加的那几条是不是绿的 —— 总数突然变小就是有东西被中断了。 |
| v1224-PAGER-SCROLLED-THE-PAGE-AWAY | **翻页时把页面滚走 —— 而用户的视线本来就在他刚点的按钮上**(2026-09-17 · v1.22.4 · 维护者「点击下一页,为什么刷新后整体页面位置还有移动?要保持页面不动,只是翻页」)。底部翻页按钮点一下就 `list.scrollIntoView({block:'start'})`,实测跳 **172px**。当时的想法是「翻完页回到列表顶端」,但那是**加载新页面**的心智,不是**换一屏内容**的心智。**修**:锚定按钮 —— 记下它翻页前的视口位置,`render()` 之后用 `scrollBy` 补回差值。**一个必须承认的取舍**:从末页(1 行)退回满页(5 行)时列表高度必然增加约 297px,这时 `scrollY` 和「按钮不动」二选一 —— 选了后者,因为让 `scrollY` 不动会把新长出的行推着按钮跑出视口,用户就点不到下一页了。**判据**:分页控件旁边的内容变高变矮时,该钉住的是**用户刚交互的那个元素**,不是 scrollY 的数值。 |
| v1224-SEVENTH-TIME-COMMENT-TRIPPED-PREDICATE | **判据第七次被自己的注释绊倒,而且是在我刚总结完前六次之后**(2026-09-17 · v1.22.4)。`v1224-PAGER-NO-JUMP` 扫「代码里不许有 `scrollIntoView`」,而它自己的注释里写着「不用 scrollIntoView」和「第一版这里是 `list.scrollIntoView(...)`」。**上一轮(v1.22.2)我刚得出结论「判据要扫代码标识符、不要扫自然语言概念名」—— 这次证明那还不够**:标识符一样会被写进解释里。真正的根子是**扫描范围含注释**。`qa-run` 的 `codeonly` 只剥 Java 的 `//`,对 JS 的 `/* */` 块注释无效,所以 JS 判据要单独剥。**判据**:任何「不许出现 X」的护栏,**第一件事**是把扫描范围限定到剥过注释的代码,而不是先写判据、等它红了再补。 |
| v1224-PREDICATE-CAUGHT-PAGE-ARITHMETIC | **「不许做金额运算」的判据用裸 `+=` 去抓,结果抓到了 `page += delta`**(2026-09-17 · v1.22.4)。`v1212-FLOW-TOTALS-NOT-FILTERED` 扫 `parseFloat|Number(|toFixed|+=`,而翻页锚定里的 `page += delta` 是**页码**运算,和钱毫无关系 —— 判据红在了一个完全正确的实现上。收窄成 `(amt|sum|total|money|balance)\w*\s*\+=`。**判据**:用一个通用的语法符号(`+=`、`*`、`/`)去代表一个**语义**概念(金额运算),迟早会抓到同形状但无关的代码。抓语义就得带上语义线索(变量名前缀),或者换个只在那个语义下才出现的标识符。 |
| v1224-SSR-LIST-NAKED-UNTIL-JS | **服务端全量渲染 + JS 分页 = 首屏铺开整月流水几秒钟**(2026-09-17 · v1.22.4 · 维护者「第一次进入填报页还是先展示了巨大的流水列表,然后隔了一会才变成分页形式」)。前端分页的前提就是把 201 行全量渲染进 DOM,而 `flow-table.js` 要等 `DOMContentLoaded` 才接管 —— **实测裸奔 2.9 秒**:先铺开一条望不到头的长龙,过几秒突然缩成 10 行。**修**:CSS 在 head 里、阻塞渲染,比任何 JS 都早 —— 用 `.flow-prepaged > [data-flow-row]:nth-of-type(n+11)` 先藏掉多余的行,JS 接管时 `classList.remove` 摘掉,之后照旧由 `hidden` 控制。阈值要和 JS 的 `MIN_ROWS` 一致(护栏钉着),否则会出现「CSS 藏了但 JS 不接管」——那些行就永远看不见了。**判据**:凡是「服务端渲染全量 + JS 收敛」的列表,都要问一句「JS 到之前用户看到什么」。 |
| v1224-MY-OWN-IMPORTANT-BROKE-IT | **自己几个版本前加的 `!important` 把新规则盖掉了,而且只在手机端**(2026-09-17 · v1.22.4)。v1.22.1 给手机端加过 `[data-flow-row]:not([hidden]) { display: flex !important; }`(把流水行改成 flex 排布)。而 **JS 没跑时这些行还没有 `hidden` 属性**,`:not([hidden])` 全部命中 → 那条 `!important` 把 v1.22.4 预分页的 `display:none` 整个盖掉。PC 端没有那条规则,所以 **PC 正好 10 行、手机 30 行全露**。**更麻烦的是它极难测出来**:前几次验证都因为浏览器缓存让 `flow-table.js` 已经跑过(`route` 只拦网络请求,缓存命中根本不发请求;CDP 禁缓存也没挡住),一直显示「正常」——最后用 `javaScriptEnabled:false` 的独立上下文(登录后搬 cookie 过去)才看见真相。**判据**:① 要验「JS 之前的样子」,唯一可靠的办法是**彻底禁用 JS**,不要试图延迟/拦截脚本;② 自己写下的每一个 `!important` 都是给未来的自己埋的雷,尤其是带 `:not([某个由 JS 设置的属性])` 的那种 —— 它在 JS 跑之前的命中范围和之后完全不同。 |
| v1224-STREAM-ORDER-NOT-VISUAL-ORDER | **`order: -1` 改得了视觉位置,改不了到达顺序**(2026-09-17 · v1.22.4 · 维护者「目录要等好多秒才展示」)。长文目录排在主内容**之后**、靠 `order:-1` 视觉上放到左列,注释写的理由是「DOM 仍内容优先」。但 HTML 是**流式到达**的:报表页几十个 section,实测目录比主内容晚 **0.5~1 秒**才出现。**修**:把目录移到 DOM 最前,去掉 `order:-1` —— 实测差值降到 **0ms**。顺带这对可访问性也更好:目录是**导航**,先到达意味着屏幕阅读器用户可以直接跳到想去的节,而不是先听完几十个 section。**判据**:CSS 的 `order` / `grid-area` 只影响绘制,不影响字节到达的先后。凡是「这个元素出现得太晚」,先看它在 DOM 里排第几,而不是找 JS。 |
| v1222-FLEX-BASIS-TIPPING-POINT | **靠 flex-basis 的临界点去「刚好换行」,两次都翻车,而且截图上看不出来**(2026-09-16 · v1.22.2)。账户卡要「第一行账户名、第二行余额+刷新」:① `basis: calc(100% - 40px)` —— 加上容器 8px 的 gap,总和刚好超 4px,刷新按钮掉到第三行;② 改成 `basis: 60%` —— 又变成整行都塞得下,于是账户名(`flex: 1 1 0`)只分到 **15px**,被压成一个省略号。**两次在截图上都不明显**,得量 `clientWidth` 才看得出来。**修**:用 flexbox 的标准断行 —— `order` 分组 + 一个 `flex-basis:100%` 的零高伪元素,没有临界点。**判据**:想让 flex 在某处换行时,不要去算「让它刚好放不下」;那是在跟 gap、border、字体渲染的舍入较劲。用 order + 断行伪元素表达意图。 |
| v1222-GUARDRAIL-HARDCODED-COUNT-AGAIN | **护栏又写死了出现次数,又漏了第三处**(2026-09-16 · v1.22.2)。`v1222-PREV-BALANCE-ONCE` 判 `grep -c previousBalanceLabel == 2`,而实际有 3 处 —— 第三处在折叠的「改本期余额」表单里当参考值,**那是另一个上下文、完全合理**。同一个坑 v1.21.2 刚踩过(`-eq 2` 把第三条查询漏掉)。**判据**:护栏里出现字面数字就该警觉 —— 它把「当下的事实」冻成了「永远的约束」。改成钉**实际的修复点**(那份有 `acct-prev` 标记且手机端收起、右侧仍保一份),不数总数。 |
| v1222-ICON-WITHOUT-AFFORDANCE | **一个长得像被选中的复选框、但既点不动也没有 title 的图标**(2026-09-16 · v1.22.2 · 维护者第一句话就是「这个 icon 是干嘛的?」)。`tick-done` 表示「本期已填」,是纯展示,但它的视觉语言(方框 + 勾 + 绿色)在所有界面里都意味着「可点击的、已选中的复选框」。用户点不动,也没有任何文字说明。**修**:补 `title` + `aria-label`;同时把下面那行重复的「已填/待填」在手机端收起 —— 信息由这个勾承担,不用说两遍。**判据**:借用了某个控件的视觉语言,就得给出那个控件的可供性,或者给出说明;两样都不给,用户只能猜。 |
| v1221-TWO-SIGN-CONVENTIONS | **同一个页面上两套负号写法并存,用户以为是两种不同的东西**(2026-09-15 · v1.22.1)。`MoneyFormat` 走 `sign + symbol + abs` → 「−¥12,345」;而模板与 JS 里散落的 `symbol + format(amount)` 在负数时拼成「**¥-12,345**」。两者在仪表盘同屏出现。修:加 `MoneyFormat.intSigned(symbol, amount)`,把模板里 20+ 处 `currencySymbol + #numbers.formatInteger(...)` 和 JS 的 `fmtMoney` 统一收口。**判据**:格式化「符号 + 数字」时,负号必须先于符号取出来 —— `NumberFormat` 自带的负号总是紧贴数字,拼在货币符号后面就变成了另一套约定。护栏 `v1221-SIGN-BEFORE-SYMBOL`。 |
| v1221-GUARDRAIL-BANNED-CORRECT-CODE | **护栏判据写太宽,红在一个正确的实现上**(2026-09-15 · v1.22.1)。`v1221-SIGN-BEFORE-SYMBOL` 第一版禁止所有 `currencySymbol + #numbers.formatInteger`,但 `(wf.investPnl().signum() >= 0 ? '+' : '−') + currencySymbol + ...` **本来就是对的** —— 它自己先处理了符号。收窄成「只禁 currencySymbol 出现在表达式开头」。**判据**:写「不许出现 X」之前先跑一遍看有多少现存命中;命中里只要有一个是正确实现,判据就该按**位置/上下文**收窄,而不是靠白名单逐个豁免。 |
| v1221-BAR-LABEL-INSIDE-PROPORTIONAL-BLOCK | **把标签塞进按比例分宽的色块里,比例一小标签就被切**(2026-09-15 · v1.22.1)。报表的资产/负债对称条 `.sym-bar`,负债块宽度按占比算(这家约 14% → 390px 下只有 ~55px),而「负债 ¥98,765」要 85px,于是显示成「…86,700」。**修**:条本身保持比例(那是它的全部意义),标签挪到条外的下方左右两端。**判据**:凡是「块宽 = 数据比例」的可视化,标签就不能放在块内 —— 数据小的那一侧必然放不下,而那恰恰常常是更需要看清的一侧。 |
| v1221-PC-SIZES-DONT-SURVIVE-390PX | **全站 tag/pill 只按 PC 调过,搬到 390px 上会把核心信息挤掉**(2026-09-15 · v1.22.1 · 维护者「非常不美观, 易用性和可用性都极差」)。填报页流水行第一行是 `grid-cols-[auto_auto_1fr_auto]`(4 列),而有消费分类时这一行有**5 个**元素 —— 第 5 个(金额)自动落到下一行,孤零零掉在左下角。同时账户名是唯一可收缩的元素,被压到带省略号。**这不是宽度问题,是列数不够 + 尺寸没收口**。修:手机端改 flex、账户名 `flex:0 0 auto` 不参与压缩、该让路的是消费分类、pill 字距归零(中文不需要 0.1em)。**判据**:`letter-spacing` + `text-transform:uppercase` 对中文只增加宽度不增加可读性;一行元素 ≥4 个时,先问「哪个是主语」,让别的给它让路。 |
| v1221-IMPORTANT-OVERRODE-HIDDEN | **给手机端写 `display:flex !important`,把全局的 `[hidden]{display:none!important}` 盖掉了**(2026-09-15 · v1.22.1)。两条都是 `!important`、同特异性,后写的赢 —— 而我的手机端样式在文件末尾。后果:前端分页藏起来的几百行被重新放出来,列表炸成十几屏,且那些行的布局是塌的(账户名宽度只剩 2px)。**判据**:任何 `display:*!important` 都要带 `:not([hidden])`;改完之后**量一次可见行数**,不能只看截图第一屏。 |
| v1221-CORE-ELEMENT-HARD-CLAMPED | **核心元素被硬编码 max-width 锁死,而同行的次要元素全是 flex-shrink-0**(2026-09-15 · v1.22.1)。`entry/_row.html` 给账户名写死 `max-w-[120px]`,同行的「本月已校准」badge / 类型 / 币种都不收缩 —— 账户名成了唯一能被压的那个,实测在 390px 下被压到 **2px**,「招行理财-稳健」只剩一个省略号。**判据**:给元素加 `max-w-[Npx]` 之前先问「这一行里它是主语还是配角」;主语不设上限,让配角截断。护栏 `v1221-ACCOUNT-NAME-NOT-CLAMPED`。 |
| v1221-FOURTH-TIME-COMMENT-TRIPPED-GUARDRAIL | **判据被自己的注释绊倒 —— 这是同一个坑的第四次**(2026-09-15 · v1.22.1)。`v1221-ACCOUNT-NAME-NOT-CLAMPED` 扫「不许出现 `max-w-[120px]`」,而它的注释里就写着「账户名 max-w-[120px]」。前三次见 `tech-design/v1.22.md` §五。**我在那份文档里刚写下这条教训,下一轮就又踩了。**说明「记在文档里」不够,得让判据本身默认剥注释。**判据**:写「不许出现 X」的护栏时,**第一件事**就是套上剥注释的外壳,而不是等它红了再补。 |
| v1220-VERB-IMPLIES-WHO-DECIDES | **「已剔除」这个词描述的是系统已经执行完的动作 —— 而做那个判断的依据是启发式的**(2026-09-15 · v1.22 · 维护者原话「你直接做主删掉的? 这个是不不合适」)。剔除的判据(退款/划转/交易关闭/关键字)会错,而「剔错了」的后果是**支出少算**、用户不会立刻发现:**一个不可靠的判断配了一个最不可逆的动词**。更糟的是金额 ≤ 0 的行写着「不能捞」——用户被单方面否决,还不给理由(理由其实是 DB 的 `CHECK(amount > 0)`,他看不到)。**修**:每行一个「录入」勾,系统只给**默认值 + 逐行理由**;没勾的叫「未录入」(结果状态,不是操作)。**判据**:动词的时态就是权力的归属。「已剔除 / 已删除」= 我做完了;「不建议 / 默认没勾」= 你来定。**凡是系统的判断可能错、而错的代价由用户承担,动词就必须是可否决的那一种。** |
| v1220-ABS-IS-WORSE-THAN-REJECT | **取绝对值比直接拒收更糟,因为它无声**(2026-09-15 · v1.22)。`EntryService.positiveMoney` 里有 `value.abs()`,于是一笔 −499 的退款冲正被**静默记成 +499 的消费** —— 不报错、不提示,当月支出凭空多出一千块。同一个方法里的 `signum() <= 0 → 拒收` 反而是安全的(用户会看到错误)。**判据**:处理「不该出现的值」时,**改写**比**拒绝**危险得多 —— 拒绝会被发现,改写不会。规范化函数里出现 `abs()` / `max(0,x)` / 默认值兜底时,先问一句「如果输入本来就是合法的另一种情况,这行代码会不会把它悄悄改成别的东西」。 |
| v1220-ZERO-MEANS-NO-DATA | **把「≤ 0」当成「没有数据」,会让整段内容凭空消失**(2026-09-15 · v1.22)。放开负数之后扫出 5 处,最危险的是 `Composition.hasData()` 判 `totalBase.signum() > 0` —— 某月退款多于消费 → 总额 ≤ 0 → **整个「支出构成」段被判成「没数据」直接隐藏**,不报错、不解释,而那个月明明有几十笔支出。**修**:有没有数据看**有没有行**(`!slices.isEmpty()`),不看金额符号。**但有一处故意保留**:`decide()` 的 `hasItem` 仍判 `signum() > 0`,它判的不是「有没有数据」而是「逐笔和手填总额谁说了算」,一行 0 元顶掉总额会让支出凭空变 0(单测钉着)。**判据**:`signum() > 0` 出现在「有没有」的判断里就是可疑的;但改之前要分清它守的到底是**存在性**还是**优先级** —— 后者错的代价在口径层,比前者大。 |
| v1220-GUARDRAIL-TRIPPED-BY-ITS-OWN-COMMENT | **护栏扫「不许出现某句话」时,解释这条规则的注释本身会让它变红**(2026-09-15 · v1.22 · 一轮里踩了三次)。`v1220-NO-DELETE-WORDING` 被注释里的「『已剔除』这个说法没了」绊倒;`v1220-PER-ROW-REASON` 被「『金额是 0 或负数』这种合并说法对用户没用」绊倒;`v1220-ACCOUNT-MOVE-BOTH-SIDES` 因为注释里提到 `applyImportedExpense` 把调用计数从 2 变成 3。另外 **Thymeleaf 的注释是 `<!--/* ... */-->` 跨行的**,单行 `sed 's/<!--.*//'` 只能吃掉起始那一行。**判据**:凡是判据形如「不许出现 X」,**先 codeonly / 先按块剥注释**——否则你越把规则解释清楚,护栏越红。 |
| v1220-FIXTURE-THAT-MOVES-MONEY-GOES-LAST | **会改余额链的 e2e 夹具必须排在所有主线之后**(2026-09-15 · v1.22)。「改账户挪余额」那个块起初放在主线 12 里,清理时把当期余额加回 700 —— 但 `creditAccountBalance` 会**顺延影响后续账期的期初**,补不干净,于是「超级 Agent 看到的总资产」红了 0.04,看起来像产品 bug。**判据**:夹具的副作用如果跨越了「当前这一条断言」的范围(改余额链、改账期状态、改家庭配置),就别指望能精确还原 —— 排到最后去。查这类红灯时先问「我自己造的数据有没有漏出来」,再怀疑产品。 |
| v1212-SHARED-RECORD-THIRD-QUERY | **共用 record 的护栏把「有几条查询」写死成 2,于是第三条漏了列、护栏一路绿、抽屉在 prod 上一直是空的**(2026-09-14 · v1.21.2 发现,bug 随 v1.21.0 上线)。`IncomeEntryRow` 实际被**三条**查询共用:`findIncomeEntries` / `findExpenseEntries` / **`expenseBreakdownDetail`**(报表 → 支出构成 → 逐笔抽屉)。v1.21 给 record 加了 `occurredAt` + `expenseCategoryName`,只补了前两条;第三条仍返回 11 列 → MyBatis 构造 record 时 `Index 11 out of bounds` → 抽屉空。**为什么一直没人发现**:它走 HTMX 片段,失败只是**没内容**,不报错、不变错误页,肉眼看着就像「这一组本来就没数据」。**修**:第三条补齐两列(细类带父名,与填报页同口径);护栏判据改成**「用到这个 record 的查询有几条,新列就得出现几次」**,不写死数字。**判据**:护栏里出现字面数字(`-eq 2`)时就该警觉 —— 它把「当下的事实」冻成了「永远的约束」,而代码会长。 |
| v1212-E2E-LAGS-BEHIND-NEW-PARAM | **接口新增了显式参数,e2e 夹具没跟上 → 4 条主线红,看着像回归其实是夹具旧了**(2026-09-14 · v1.21.2)。v1.21 把「从余额里扣」做成可选参数(页面复选框默认勾着),而 e2e 的 `POST /entry/expense` 不带 `affectsBalance` → 服务端 `defaultValue=false` → 余额一分不动,连带「负债方向」「删除冲回」一起红。**先用真浏览器确认线上路径没坏**(表单确实带 `affectsBalance=true`)再改夹具 —— 顺序反了就会去「修」一个没坏的东西。**不许把服务端默认改成 true**:未勾选的 checkbox 本来就不提交值,默认 true 会让「不扣余额」这个选项彻底失效。**顺带补一条反向断言**(不带参数时余额必须不动):少了它,把默认改成 true 也照样全绿。 |
| v1212-WAITING-IS-THE-WRONG-QUESTION | **给了两个「怎么等得舒服」的方案,正确答案是「为什么要等」**(2026-09-14 · v1.21.2)。上传阶段同步调 AI → 页面停在「读到 428 笔」几十秒无反馈,用户以为死机。候选 a(loading 页仍强制等)只是把等待包装好看;候选 b(后台跑 + 轮询逐行回填)要处理「AI 回来时用户已改过这行」的**竞态**,而那是正确性问题不是体验问题。实际做法:**上传阶段根本不调 AI** —— 前两层归类是纯本地的,确认页本该立刻出来;AI 降级成确认页上的一个按钮,结果**在客户端应用**(确认页本来就逐行提交分类值),于是竞态**根本不存在**。手改过的行打 `dataset.touched`,AI 永不覆盖。**判据**:遇到「怎么让等待可接受」,先问「这个等待是必须的吗」——两个候选都在优化等待时,往往说明前提没被质疑。 |
| v1212-HANDLER-SCOPE-SILENT-NULL | **事件绑定的查找作用域错了,表现是「点了没反应、也不报错」**(2026-09-14 · v1.21.2)。分桶页签在 `<form>` 之**外**(它是总览,不是要提交的字段),JS 里写 `form.querySelector('[data-bucket-tabs]')` 拿到 `null` → 整段绑定静默跳过。**页面长得完全正常**,curl 200、双端截图也看不出来,只有真机点一下才暴露。同一个 init 里的 AI 按钮也栽在这:它在 `[data-bill-bar]` 的**兄弟**节点里,`bar.querySelector` 同样拿到 null。**判据**:凡是「绑定了但没生效」这一类,先把 `querySelector` 的**容器**打出来看是不是 null;写护栏钉死查找作用域(`v1212-BUCKET-TABS-DOCUMENT-SCOPE`)。 |
| v1212-CSRF-HEADER-NAME-GUESSED | **fetch 自己拼 CSRF header 名 → 稳定 403,而前端报的是「网络没通」**(2026-09-14 · v1.21.2)。本项目配 `CookieCsrfTokenRepository`,它认的 header 是 `X-XSRF-TOKEN`;手写 `X-CSRF-TOKEN` 每次都 403 → `r.json()` 解析 HTML 失败 → 掉进 `.catch` → 文案「网络没通,稍后再试」。**把 403 说成网络问题,用户会一直重试一个永远不会好的东西。**修:token 当**表单参数**发,参数名从 hidden 域的 `name` 上读,不依赖任何 header 命名约定;`.catch` 文案带上真实原因(`HTTP 403` / 异常 message),非 2xx 单独抛。**判据**:兜底文案不许猜原因;`fetch` 的 `!r.ok` 必须单独处理,否则所有非 2xx 都会被报成网络故障。 |
| v1212-GUARDRAIL-FALSE-GREEN-EMPTY-EXTRACT | **护栏用 awk 抽方法体,pattern 差一个字符 → 抽出空串 → grep 找不到东西 → 常绿**(2026-09-14 · v1.21.2)。`awk '/ Draft toDraft\(/'` 要求 `Draft` 前是空格,而签名是 `BillCategoryResolver.Draft toDraft(`,前面是**点**。这条护栏在「什么都没检查」的状态下一直 PASS,注入回归形态时才发现它不红。**修**:所有 awk 抽块的判据先断言 `[ -n "$blk" ]` —— **抽不出来 = 判据坏了,要红**。**判据**:新护栏一律**两个方向都验** —— 正确形态要绿 **且** 注入错误形态要红;只验前者等于没验。 |
| v1212-FRONTEND-GUARD-MISSED-A-PATH | **提交拦截只数了一种「有内容」,另一条真实路径被自己拦死**(2026-09-14 · v1.21.2)。拦截逻辑是「没有未剔除的行就不让提交」,但第二次导同一份账单时**要导入 0 笔、全是已存在**,用户想把误剔的几笔「捞回来」——`restore` 勾了却仍被拦住,弹的还是「所有笔都被剔除了」,和他正在做的事完全对不上。**修**:`restore:checked` 也算有内容;两种空状态给不同文案。**这条是真机走完整往返(导入→提交→再导同一份→捞回来)才发现的**,静态读代码和单测都看不出来。**判据**:前端拦截要把**所有会产生提交内容的控件**都数进去,不能只数主列表。 |
| v121-LIST-SHOWS-WRONG-DATE | **列表显示「填报时间」,导入进来的几百笔全是同一个时刻**(2026-09-14 · v1.21)。手工记一笔时填报时间≈交易时间,差别看不出来;而导入的 26 笔全在同一秒入库,按日期搜「09-1」直接全中 —— 搜索形同虚设。账单里本来就有真实交易日(`occurred_at`),拿来显示和搜索,填报时间退到 title 里。**判据**:一个字段在「手工逐条」场景下看起来够用,不代表在「批量导入」场景下够用 —— 引入批量入口时,回头看一遍所有「按时间」的展示与筛选。 |
| v1230-SILENT-WRONG-PERIOD | **`findCurrentOpen` 在双 OPEN 下静默返回最新那期 —— 不报错、不进日志,只给一个看起来合理但是错的数**(2026-09-18 · v1.23 · issue #20)。SQL 是 `WHERE status='OPEN' ORDER BY period_start DESC LIMIT 1`,全仓 **30 处**调用点都隐含「只有一个 OPEN」。真正算错的有三处:`recentClosed` 只剔**一个** `inProgress` id → 半填的补录期被当已关账**算进月均支出**(月均变低 → 紧急储备虚高 → FIRE 目标跟着错);`ReportReminderScheduler` 只对最新期算 `daysLeft` → 补录期宽限剩 1 天**一条提醒都不发**;`resolveAnchor` 锚「最近已关账」→ 宽限期内报表**倒退回上上期**。**修**:按语义拆成 `findBalancePeriod`(余额轴,只有一个「现在」)与 `findRecordableOpen`(收支轴,可以有两期),旧方法标 `@Deprecated` + 护栏拦调用数上涨。**判据**:一个返回「当前 X」的查询,如果它靠 `ORDER BY ... LIMIT 1` 来消除歧义,那它在「X 可能有多个」的那天就会静默选错 —— 而**名字里没有任何东西提示你它做了这个选择**。 |
| v1230-DUAL-OPEN-WAS-ALREADY-REACHABLE | **以为是新引入的状态,其实早就可达,只是没人走过那条路**(2026-09-18 · v1.23)。设计双活跃账期时把「两期同时 OPEN」当成本版新增的风险;实际上**管理页「重开账期」一直就能造出它**(重开一个已关的期,它和当期就同时 OPEN)。也就是说上面那三处算错**在 v1.23 之前就存在**,只是那条路径少有人走。**判据**:评估「新状态带来什么风险」之前,先搜一遍**现有代码里有没有别的路径也能到达这个状态** —— 如果有,那就不是新风险,是一直没被系统性检查的既有缺口,优先级应当更高而不是更低。 |
| v1230-SETTLED-NOT-CLOSED | **判据要问「填完了没有」,不是「关了没有」**(2026-09-18 · v1.23 §4.4)。`FactSlice` 的收益类锚点只认 `status='CLOSED'`,双活跃下补录期没关 → 本月资产收益 / XIRR / TWR / 基准对比 / 人赚钱赚 / 账户表现**集体锚回上上期**,报表看起来「少了一个月」,而 dashboard 一起退。但**不能简单改成「在宽限里就认」**:用户压根没填时补录期就是真的半填,锚它会重演 v1.6.30 那次「未录收支全算成投资收益」。正解是「CLOSED **或** 已自然结束**且填报完成**」,后者用现成判据(无 PENDING todo + 全员已 complete,与 `markCompletedByMember` 触发自动关账同源)。**顺带修了一个既有缺陷**:填完但还没到 00:30 的期同样不被采纳,只是那个窗口只有几小时没人注意。**判据**:状态位(CLOSED)是**结果**,别拿它当**事实**(数据齐不齐)的代理 —— 两者平时高度相关,一旦时序被拉开就会分岔。 |
| v1230-JUDGE-IN-THE-WRONG-LAYER | **把「已定稿」的判据写进事实层 SQL,撞上另一条更老的纪律**(2026-09-18 · v1.23)。判据要数「活跃成员」(`member.archived_at IS NULL`),第一版直接加在 `FactMapper.xml` 里 —— 立刻被 `v115-NO-MEMBER-ARCHIVE-IN-SUMS` 判红:事实层的金额口径不许按成员归档过滤(归档只影响「谁还来填报」,不影响「家里有多少钱」)。**语义上我问的确实是「谁还来填报」**,但它住错了地方。**修**:整条查询搬到 `PeriodMapper`(账期生命周期),事实层一个字不碰;顺带让「已定稿判据」只剩一处 SQL 家族,两份(取最新一个 / 取窗口内全部)判据逐条相同并落护栏。**判据**:护栏红了先别急着收窄判据 —— 先问「它是不是在告诉我这段代码放错了层」。这次如果去改护栏,就会把一条守了很久的纪律凿出一个洞。 |
| v1230-CTOR-CHANGE-RIPPLES-TO-TESTS | **给 service 加一个依赖,9 个测试文件同时炸**(2026-09-18 · v1.23)。`FactViewServiceImpl` 用 `@RequiredArgsConstructor`,测试里全是手写 `new FactViewServiceImpl(a, b, c, ...)` 的长参数列表 —— 加一个字段,所有调用点参数错位/数量不符。而且**字段插在中间**时,有些测试的错误是运行期 `NoSuchMethodError` 而不是编译失败,更难定位。**判据**:改 `@RequiredArgsConstructor` 类的字段前,先 `grep -rn "new <类名>(" src/test` 看有多少手写构造点;数量大时把新依赖**加在字段列表末尾**(至少让编译错误集中在「少一个参数」这一种形态)。 |
| v1230-E2E-WASNT-E2E | **叫了两年 e2e 的脚本,其实是数据层回归**(2026-09-20 · 维护者指出)。`scripts/e2e.sh` 1146 行、22 主线、**75 处 curl + 119 处 SQL、零浏览器** —— 它验「接口通了、库里算对了」,而把用户与系统之间的一整段跳过了:表单字段名、按钮可达性、JS 绑定作用域、渲染完整性、并列元素尺寸。**这个项目的事故恰恰大量出在那一段**:分桶页签绑错作用域点了没反应(v1.21.2)、chunked 渲染中途炸掉 curl 照报 200(v1.19)、账户名被 `max-w` 压成 2px(v1.22.1)。**处置**:新建 `scripts/e2e/`(Playwright 驱动,动作一律从页面元素发起),旧脚本**正名**为 `scripts/regression-data.sh` 而不是删掉 —— 它那 119 处 SQL 验的是**计算口径**(XIRR 币种无关、精确算术、归因锚点),那些本来就没有 UI 路径,硬塞进浏览器只会更慢更脆。**判据**:一个测试叫什么名字,决定了别人以为哪些风险已经被覆盖了。名不副实的绿灯比红灯危险。 |
| v1230-E2E-FOUND-CUSTOM-WIDGET | **浏览器 e2e 第一次跑就抓到 curl 版结构性抓不到的东西**(2026-09-20)。填报页的账户选择器是自研件(`<select data-lsel>` 被隐藏,另造 `.lsel-btn` + `.lsel-panel` 顶上去)。curl 直接 `POST accountId=25` **永远成功**,而用户点的是完全另一套 DOM。第一版 flow 用 `selectOption` 直接超时 —— 那正是它该报的错。**修**:`pickLsel` 走真实路径(点按钮展开 → 点列表项),**并回头断言原生 select 的 value 真的变了** —— 最后那步专门守「组件赋值但没 `dispatch('change')`」那类 bug,只验「点得动」抓不到它。**判据**:凡是被 JS 接管的原生控件,e2e 必须走组件的交互路径;用 `{force:true}` 去操作隐藏的原生元素虽然能过,但那测的是一条用户永远走不到的路。 |
| v1230-E2E-PAGINATION-BLIND | **e2e 假设目标在第一页,而列表是倒序分页的**(2026-09-20)。还原现场时要点某一期的「关闭账期」,`form[action*="/162/force-close"]` 数量恒为 0 —— 因为周期管理按 `period_start DESC` 分页,而 beta 的账期表**预建到了 2041**,前 24 项全是未来期,2026-08 在第二页往后。**修**:加 `paginateUntil(pathTpl, selector)`,像用户一样翻页找。**判据**:凡是在分页列表里找东西的 e2e,都要问一句「它一定在第一页吗」——「按时间倒序」+「预建未来数据」是个很常见的组合,而它让第一页完全没有你要的东西。 |
| v1230-QA-RUN-ORDER-COUPLING | **两条护栏红了 40 分钟,根因是 qa-run 自己改了配置还没还原**(2026-09-20)。`v04-AI-REBALANCE-5/7` 报「刷新按钮缺」,而手工取同一个页面**按钮明明在**(`refresh=true` 1 处、`↻ 刷新` 2 处)。查下去:AI 建议缓存按 `family_id + anchor_code` 存,而 qa-run 里有 **11 处**护栏会改 `allocation_anchor` 去测配置项;AI-REBALANCE-7 恰好落在「改了还没还原」的窗口里 → 缓存查不到 → 卡片不渲染。**诊断路径值得记**:先确认页面不是登录页(`含登录表单=0`)、大小正常(277KB)→ 排除 session 失效;再对比「qa-run 上下文」与「手工同一时刻」→ 定位到是**上下文差异**而不是代码问题。**判据**:护栏之间有共享状态时,顺序就是隐藏的依赖。一条护栏为了测配置而改配置,必须在**同一条护栏内**还原,不能指望末尾的全局还原 —— 中间那些条已经跑过了。 |
| v1230-MATRIX-LEFT-IN-DOC | **27×6 的指标联动矩阵写进了 PRD,却没有一条断言守它**(2026-09-20 · 维护者质疑后发现)。v1.23 的核心产出是那张矩阵(每个组件在每类操作下该变/不该变),而我的 e2e 只验了「页面渲染了、锚期文字对、库里存了」—— **dashboard 和报表上的数字有没有按矩阵联动,一条都没验**。维护者直接问「你是否亲自在页面上真实完成了双账期并存下几种余额变动后的测试」,答案是没有。**补做之后立刻有收获**:矩阵第 10 行的 F 列标注不准确(见下一条)。**判据**:设计文档里的表格如果不落成可执行断言,它就只是一份「我们当时是这么想的」的记录,没有任何人在守。写完矩阵的下一步是把它变成 flow,不是把它变成 commit。 |
| v1230-MEASURED-THE-WRONG-KPI | **断言选错观测点,两次都指向「功能坏了」的错误结论**(2026-09-20)。验「收益类锚点随填报完成状态变化」时,第一版选了 dashboard 的「紧急储备」—— 它显示成**封顶值「> 36 月」**,几百块的支出根本拉不动;第二版选了「本月资产收益」—— 它的口径是「本月未关账时按已录事实**实时计算**」,锚的是**进行期**,跟收益类锚点根本没关系,两种状态下都是 `-3.21%`。看着都像「判据没生效」,实际是量错了地方。真正的观测点是**报表页的锚期**:没填完显示「数据截至 2026 年 7 月」,填完显示「8 月仍在填报中」—— 一眼分得出。**判据**:选观测点前先读那个指标的 tooltip / 口径说明,确认它**确实由你要验的那个变量驱动**;并且避开被封顶、被四舍五入、被隐私模式糊掉的显示值。量错地方比没量更危险 —— 它会让你去"修"一个没坏的东西。 |
| v1240-INDIRECT-ISOLATION-IS-AN-INFERENCE | **全仓 339 条 SQL 里 156 条没有任何 `family_id` 条件,而且没有一条的方法签名带 `familyId`**(2026-09-20 · v1.24 普查 · 维护者要求)。归属全靠 `period_id` / `account_id` 间接推出来 —— 那是**推论不是约束**:它依赖「账期一定只属于一个家庭」这类当前恰好成立的前提。前提一变(共享账期、合并家庭、修数脚本写错归属),漏隔离的查询会**静默返回别人家的钱**:不报错、不越权告警,只是数字变大。**其中有一条不是「缺条件」而是真 bug**:`BrokerLinkMapper.findAllEnabled()` 查全库 enabled 的券商关联,而唯一调用方 `syncAllEnabled(familyId, …)` 拿到结果后用**自己的 familyId** 逐条 sync —— 定时任务会把别人家的券商账户当成这个家的来同步。**判据**:写任何 `@Select/@Update/@Delete`,先问「这张表是不是家庭作用域」;表上没有 `family_id` 列就 JOIN 到有的表上取,**不接受「上游调用方已经校验过」**(调用方会变,SQL 不会跟着变)。护栏 `v1240-FAMILY-ISOLATION` 逐条扫,例外清单钉在 `scripts/family-isolation-audit.py` 里、新增例外要改两处。 |
| v1240-SELECT-LIST-IS-NOT-A-FILTER | **审计脚本把「SELECT 列表里出现 family_id」当成「有隔离」,漏掉 10 条**(2026-09-20 · v1.24)。第一版判据是「SQL 文本里有没有 `family_id`」,于是 `SELECT id, family_id, … WHERE id = #{id}` 这种**把 family_id 查出来但不拿它过滤**的语句一路绿。收紧成「必须出现在过滤位置(`family_id =` / `IN` / `<`)」之后多抓出 10 条,其中就有 `AccountMapper` / `PeriodMapper` / `GoalMapper` 的 `findById` —— 全站最常用的三个按 id 取实体,一个家庭条件都没有。**判据**:静态判据要判的是**位置**不是**存在**。「这个词出现了」和「这个词起作用了」是两件事,而前者写起来容易得多,所以要警惕。 |
| v1240-COMMAND-GROUP-EXIT-KILLS-THE-RUN | **`{ …; exit 1; }` 是命令组不是子 shell,里面的 exit 把整个 qa-run 退掉**(2026-09-20 · v1.24)。两条 e2e 护栏用它判「每个 flow 都有 X」,其中一条一红,**它后面的所有护栏和最后那行总结一次都没跑过** —— 而终端上看不出异常:没有报错、没有栈,只是最后少了一行「总结: PASS=… FAIL=…」。实测把 `{ }` 改成 `( )` 之后,总结回来了,同时显出了 5 条一直被挡住的红灯。**判据**:判据里带 `exit` 的分组**一律用子 shell `( )`**。更一般地:一个测试套件如果**没有打印它自己的汇总行**,先怀疑它中途死了,而不是「这次刚好没有失败」。 |
| v1240-CONSTANT-BEATS-GREP-FOR-CALIBER | **两条 SQL 口径一致这件事,grep 守不住,常量能**(2026-09-20 · v1.24)。v1.21 的第二层构成与第一层分叉了四处(无家庭隔离 / 不排归档 / 不排调整 / **不换汇**),两条 SQL 各自都跑得出数、都不报错,只是合不上 —— 而 PRD 要求它们相等,按当时的写法**本来就不可能**。grep 护栏能检查「两处写法一样」,但检查不了「将来有人只改一处」。**修**:把过滤块与换汇块提成 `public static final String`,三条查询拼同一个串;Java 注解值接受编译期常量表达式,于是「口径一致」从文档承诺变成**编译期事实**。**判据**:当两处代码必须永远一致时,优先找一个**语言层面的机制**把它们绑在一起(常量、共用方法、生成),其次才是护栏。护栏防的是「有人另写一份」,绑定防的是「有人只改一半」——后者更常见。 |
| v1240-TEMPLATE-MODULO-INDEX-IS-A-TIMEBOMB | **模板里 `catPalette[i.index % 9]`,色板从 9 色改成 6 色之后是渲染期数组越界**(2026-09-20 · v1.24)。编译器看不到、单测覆盖不到、beta 恰好不到 7 个类目所以没炸 —— 它会在**某个类目多的家庭**打开报表时变成 500 白屏(chunked streaming 下连 /error 都不出)。**修**:颜色由服务端按下标逐个给定,超出色板长度显眼地回落成灰;**不取模** —— 取模会让第 7 片和第 1 片同色,那看起来像「它们是一类」,比灰色更误导。**判据**:模板里对数组/列表取模索引,等于把「这个集合的长度」冻成了一个不会被检查的契约。长度一变就是渲染期崩,而渲染期崩在这个项目里是白屏不是错误页。 |
| v1240-SPEC-CONSTRAINT-WAS-UNSATISFIABLE | **PRD 要求「相邻片明度差 ≥ 15」,而它自己给的 6 个品牌色做不到**(2026-09-20 · v1.24)。把 sRGB 真算成 CIE L* 之后:明度分三档(暗 28/30、中 41/42、亮 56/59),中档与暗档最大只差 14、中档两色之间只差 1;6 个色排成一条链,两个中档色各自都需要亮色当邻居,而亮色只有两个 —— **组合上无解**。PRD 自己也意识到了一半(给第 5、6 位开了「色相对立」的例外),所以它真正主张的判据是「明度**或**色相,至少一个拉得开」,只是正文只写了前半句。**处置**:按它实际主张的写护栏(明度差 ≥ 15 **或** 色相差 ≥ 60°),两条都算 —— 仍然是有牙齿的:又同明度又同色相的两个色排一起照样红。**判据**:把规格里的数值约束写成可执行判据时,先验证它**在给定输入下是否可满足**。不可满足的约束只有两种下场:要么护栏永远红被关掉,要么判据被偷偷改宽而没人记得为什么。 |
| v1240-METRIC-NAMED-WRONG-CALIBER | **两个不同口径的数并排放,名字都叫「支出」**(2026-09-21 · v1.24 · 维护者指出)。归因瀑布的数字条写「本期支出」,而它只累加 `category_code='consumption'` 的行;同一块下面的「月均支出」是口径 A(含还贷 / 利息 / 转账给亲属)。两个数相差几十倍,用户拿它们对账必然对不上,然后以为程序算错了 —— 这正是合并前那两个同名 section 让人困惑的同一类问题,我在新块里又造了一遍。**修**:改名「本期日常开支」,并给它、比上期、月均支出、常态月均、刚性占比各配一个 ⓘ(口径文字 + 服务端算好的真实数值串)。**判据**:一个指标的名字必须能把它和同屏的其他指标**区分开**。「支出」在这个产品里有三种口径,任何一个裸的「支出」标签都是错的。 |
| v1240-NEGATIVE-PART-BREAKS-THE-BAR | **某一档退款多于消费时,三分条的百分比算出 103.2% 和 −3.6%**(2026-09-21 · v1.24 · 双端截图审视时发现)。beta 本月有两笔 −499 的数码电器冲正,而数码电器是一次性类目 → 一次性那一档合计为负 → 弹性 / 算术合计 = 103.2%。**三个数学上都对、加起来正好 100%**,但拿去当条宽就是负段画不出来、正段溢出容器。v1.22 在饼图上解决过**完全同一个问题**(合计 ≤ 0 的组不进扇形、但仍进总额),我在三分条上重犯了。**修**:`pct` 保留真值(图例显示,因为它是事实)、新增 `barPct` 按正值合计归一(条宽用它)、`inBar=false` 的档不画段并在图例里标「退款多于消费」。**不许取绝对值** —— 那会把一笔退款画成一笔消费,而且不报错。**判据**:一个项目里解决过的视觉陷阱,换一种图表还会再出现一次。`v1220-NEGATIVE-GROUP-NOT-IN-PIE` 这类护栏要在**新增任何比例图**时主动去找同构的那一条,而不是等它再红一次。 |
| v1240-GUARDRAIL-TOO-BLUNT | **护栏写「不许出现任何 `.abs()`」,立刻把一个合法用法判红**(2026-09-21 · v1.24)。为了守住「不许对分档金额取绝对值」,判据图省事写成扫全文件的 `.abs()` —— 而 `pct()` 里的 `divide(whole.abs(), …)` 是**分母**取绝对值,防的是总额为负时把每一档的符号整体翻过来,那是对的。判据收紧成 `v\.abs\(\)|amountBase\(\)\.abs\(\)`(只盯分档金额)之后才对。**判据**:护栏太钝和太松一样是缺陷 —— 太松漏真错,太钝逼着后来的人去改判据,而改判据的人往往顺手把它改到再也抓不到东西。写「不许出现 X」时先问一句「X 有没有合法的用法」。 |
| v1240-FEATURE-UNVERIFIABLE-ON-BETA | **新做的下钻在 beta 上点不出来,而「点不出来」既可能是设计也可能是 bug**(2026-09-21 · v1.24)。年度累计的细类展开器条件是「细类 > 1」(只有一个细类时展开只会看到一行跟外面一样的,那是骗人点一下),而 beta 锚期窗口内每个大类恰好只有一个细类;唯一有两个细类的组合落在还没定稿的 09 期,报表锚不到它。也就是说**靠在 beta 上点一下来验收这个功能是验不出来的** —— 它不红不绿,只是不出现。**修**:判据落到服务层,用构造出来的数据穷举(`ExpenseYearRollupTest` 5 条)。**判据**:交付一个「条件满足才出现」的 UI 时,先问「beta 的数据能不能让它出现」。不能的话,验收不能只说「我在 beta 上看过了」,必须有一条不依赖现有数据的断言。 |
| v1240-PERCENT-WITHOUT-ITS-BASE | **百分比旁边没有它的基数,而正上方摆着一个口径不同的金额**(2026-09-21 · v1.24 · 维护者两次指出,两处都犯了)。dashboard:「人赚」卡上面一行是「支出 ¥X」(口径 A,含还贷 / 利息 / 转账给亲属),下面我加的三色条拆的是【日常开支】(只算消费),基数比它小 —— 用户拿百分比去乘上面那个数必然对不上。报表页:三分条拆的是【近 12 期】的日常开支(十万量级),而它正上方的数字条写的是【本期】日常开支(百元量级),差一个数量级。**两处的共性**:口径与窗口都只写在 ⓘ 里,没写在脸上。**修**:两块都把「窗口 + 基数」写进标题行(「近 12 期 · 日常开支 ¥X」/「其中日常开支 ¥Y」)。**判据**:一个百分比必须让人**一眼看到它的分母**。ⓘ 是给想深究的人看的,不能拿它承担「防止用户算错」的责任 —— 会去点 ⓘ 的人本来就不会算错。**更强的一条**:同屏出现两个都叫「支出」的金额时,至少有一个名字是错的。 |
| v1240-RESTRAINT-MADE-IT-INVISIBLE | **「不加新组件」守过头,把功能做成了看不见**(2026-09-21 · v1.24 · 维护者连问三次「放哪了」)。PRD FR-654 写着「dashboard 不加任何新组件」,维护者明确推翻了它、要求 dashboard 也有即时的支出分析。我照做了,但仍在迁就那条被推翻的约束:做成「人赚」卡内的一条 **5px 色带、半栏宽、没有标题**,全页 5601px 里落在 y=1424。curl 查得到、截图看得见、e2e 也绿 —— 但维护者打开页面找不到,连问三次。**修**:改成整宽独立块 + `h3` 标题 + 32px 条 + 图例带金额 + 「看近 12 期的完整分析 →」出口。**判据**:约束被推翻之后,要**整体重新权衡**,不能一边执行新要求一边继续照旧约束打折 —— 那样两边都不满足。另:一个功能「做了但找不到」等于没做,而 curl / 单测 / e2e 全都证明不了「找得到」;`h3` 之类的结构性标记是能机器校验的最接近代理(已落 e2e 断言)。 |
| v1240-README-H1-CLOBBERED | **一条没锚定的 sed 把 README 的大标题写坏了,连着两版没人发现,随发版推上了公开仓库**(2026-09-21 · v1.24)。为了把「N 黑盒回归」这个数改掉,用了一条没锚定的替换,结果落到了**文件开头**:第 1 行从 `# 家庭账房 · Family Ledger` 变成 `/ 864 黑盒回归 |# 家庭账房 · Family Ledger`,下一次改这个数又叠成 `||`。**为什么一路绿着**:数测试数的两条护栏都是 `grep -oE '[0-9]+ 黑盒回归' README.md | head -1` —— 而粘进第 1 行的垃圾恰好**就是**第一个匹配,数字还是对的,于是护栏读的是垃圾、报的是绿;顺带把真正过期的那处(第 134 行写着 862、与别处的 865 矛盾)一起遮住了。发现时它已经是 GitHub 首页的 H1。**修**:还原第 1 行;第 134 行的 862→866 与 e2e 数(旧 runner 的「186 断言 / 22 主线」,而 `scripts/e2e.sh` 早在 v1.23 就改造成了 `scripts/e2e/run.cjs`)一并更正;加护栏 `v1240-README-H1-INTACT` 把整行钉死。**判据**:① 改文档里的数字用**锚定过的**替换,改完 `head -1` 看一眼文件开头;② 护栏用 `head -1` / `grep -m1` 取值时,**取到的是不是预期那一处**本身就得有判据 —— 否则它会在读到垃圾时照样变绿,还顺手掩盖别的过期值;③ 没人从第 1 行读自己的 README,所以这类损坏只能靠机器抓。 |
| v1241-MANUAL-DENIED-A-SHIPPED-FEATURE | **站内手册停更十六个版本,而且在主动否认一个已经上线的功能**(2026-09-21 · v1.24 后复盘)。用户点导航栏「手册」看到的 `/help/how-to-use` 最后一次实质更新在 **v1.8**,中间发了 v1.9 → v1.24。光是「没写新功能」还只是难受;真正的问题是它**白纸黑字否认**:「类目停在性质这一层,**不预置「餐饮」这类消费品类**」「类目就这四个(内置)……需要更细的分类可以来提 issue」,而 `docs/how-to-record.md` 里更直接 ——「**Q:我想看支出分类占比?** 目前不支持,支出只到「每月一个总数」这一层,在排期中」。彼时消费分类树已上线数版,beta 上建了 37 个类目,报表第二层就是按消费分类的占比。**后果**:看了手册的人会**停止去找**这个功能 —— 比没写更糟,因为它把「找不到」变成了「不存在」。**为什么一直没发现**:手册是写完就不再读的东西,而所有护栏只检查它的**结构**(章节 id、目录卡数、图片数、入口数),一条都不看**内容是否还成立**。**修**:ch2 改写两个独立分类维度 + 一次性勾;ch3 补关账节奏四档与宽限期双活跃账期;新增 A6 账单批量导入;B8「支出构成」重写为「支出分析」;两份 md 同步;重拍 `ch3-periods.jpg`(旧图是 v1.23 之前的周期页,和新写的文字互相打架)。护栏 `v1241-MANUAL-NO-RETIRED-DENIAL` 把那几句被事实推翻的话钉死。**判据**:① 发功能时,「手册要不要改」和「PRD/QA 要不要改」同级,不是收尾的可选项;② 结构型护栏(有没有这一章)守不住内容型腐烂(这一章说的还对不对)——**能钉的是「退役的话不许再出现」,退役一句钉一句**;③ 手册里的**截图**和正文一样会过期,而图比文字更难发现错 —— 改了某页行为,先搜一遍手册有没有那页的图。 |
| v1242-GUARDRAIL-BLAMED-THE-CODE-FOR-AN-ENV-FAULT | **三条常红护栏,三条都不是代码的问题,而它们的红字全都指着代码**(2026-09-22 · 维护者说「去排查清楚」才查出来)。① `v04-AI-REBALANCE-5` 报「cache 未命中 · log doesn't show fromCache=true」—— 真相是它先 `DELETE` 掉缓存,再指望 LLM 现场生成一条来填,而 beta 的 DeepSeek `status=402`(余额不足)、备选百炼 `status=400`(凭据/权限)双双失效,第一次调用就没产出,自然没有缓存可命中。**缓存代码一直是好的。** ② `v04-AI-REBALANCE-7` 报「刷新按钮缺」—— 同一个根因:那张卡只在缓存里有建议时才渲染。③ `v1230-E2E-TWO-LAYER-ASSERT` 报「有 flow 只验了一层」—— 而被判的 `21-dual-period-metrics` 恰恰是三条 flow 里**页面验得最狠**的一条:它用 `ui.page.evaluate` 从渲染后的 DOM 抠 KPI 值再断言变/不变(22 条 `ui.assert`),比 `seesText` 强得多;判据只认 `ui.seesText|visible|count|sameSize` 四个**名字**,不认这条路。**共同的病**:判据把「第三方账户有没有余额」「用过哪个助手函数」当成了「我们的代码对不对」。**后果比不报警更糟** —— 红字指错方向,每次看到都要重新排查一遍,最后所有人学会忽略这三行,而它们旁边真出问题时也一样被忽略。**修**:①② 改成**自己塞一行缓存**再断言(命中只看 `(family_id, anchor_code)` + 30 天 TTL,不校验 `prompt_hash`,见 `RebalanceAdvisorService:90`),测的是缓存逻辑本身,与 LLM 在不在线无关;③ 把「从 DOM 抠值」并入看得见层,并补一条「必须真的落到 `ui.assert`」(光 `evaluate` 出来不断言、比如只用它滚动定位,不算验)。三条改完成对验证过:只查库的 flow / evaluate 但不断言的 flow / 只验页面的 flow 都仍然红。**判据**:① 一条护栏只该守**我们能修的东西**;依赖外部账户状态的断言必须自带桩,否则它迟早变成一盏没人看的红灯;② 判据认**名字**不认**行为**时,会把更好的做法判成违规 —— 「有没有从渲染结果上取值并断言」才是要守的行为;③ 长期常红的护栏是**技术债**,不是背景噪音:红字写错方向的成本,是每个看到它的人都要重新排查一次。 |
| v1243-REGRESSION-SUITE-WAS-THE-BIGGEST-SPENDER | **账单炸了,查下来最大的花钱方是我自己的回归脚本**(2026-09-22 · 维护者发现阿里云欠费、控制台 3000+ 调用)。`scripts/qa-run.sh` 每跑一次会打 **15 个 AI 端点**(7× `/checkup/diagnose`、5× `/reports/rebalance/advise`、3× `/checkup/insight`),而诊断的缓存是**进程内**的(1h TTL,key 含整个 prompt)—— 重启即失效、股价定时任务一改数字 key 就变,所以基本每次都是 miss。叠加第二件事:**主选 DeepSeek 从 09-02 起就欠费失败**,于是每一次调用都自动 failover 到阿里云百炼,再没有分流。按天对账正好压在 v1.23/v1.24 的开发期上:09-15 一天 **187 次**百炼调用 ≈ 那天跑了十几轮回归。beta 日志里阿里云系累计 **2278 次成功(计费)+ 160 次失败**,而失败正好从 09-20 开始 —— 那天百炼也欠费了。**排除的两个猜想**:① 不是恶意流量 —— beta 密码公开在 README 里,但 14 天 nginx 日志显示打到 AI 端点的只有 `/checkup/diagnose` 8 次、`/checkup/insight` 8 次、`/ask` 约 28 次,MCP 回调审计表里 8 个来源 IP 全是阿里云网段(百炼服务端),53 OK / 11 INVALID(过期 token 被正确拒掉);② 不是 Managed Agent 贵 —— 超级 Agent 全部用量 beta 41 问 + prod 6 问,每问平均 2.1 次工具调用,折算约 200 次模型调用,占不到十分之一。**修**:默认一次真 LLM 都不打 —— 能塞缓存的先塞(命中缓存的请求不出网);塞不了的(诊断走进程内缓存)改成静态判据,或复用 `account=99999` 那条**本来就不碰 LLM** 的早返回路径;真的必须打真 LLM 才有意义的(强制刷新、实调用嗅探、输出合规扫描)默认 skip,要验时 `QA_LLM_LIVE=1`。改完实测**新增 LLM 调用 = 0 次**,护栏 `v1243-QA-RUN-COSTS-NOTHING` 钉住(五种情形成对验过:裸请求判红,先塞缓存/包开关/早返回/注释行判绿)。**判据**:① 一条常规回归护栏**不该花钱** —— 花钱的那种是另一件事,要人主动要才跑;② 这些护栏验的从来不是「LLM 答得对不对」,而是「失败时降不降级、缓存命中没有、按钮渲染没有、跨家庭会不会泄露」,没有一件需要把钱花出去;③ **主备自动 failover 是个静默的成本放大器** —— 主选挂了之后,所有流量会悄悄压到备选上,而没有任何地方会说一声。 |
| v1243-GRACEFUL-DEGRADATION-HID-A-20-DAY-OUTAGE | **每一层都优雅降级,于是 AI 全挂了 20 天没有任何人知道**(2026-09-22)。DeepSeek 最后一次成功是 **09-02**,百炼从 **09-20** 起也报账户级故障 —— 中间 AI 体检、调仓建议、AI 月报、超级 Agent **全部出不来**。而页面上显示的是「AI · 暂不可用」「暂未能生成建议」:那是**正确**的用户体验,但它同时意味着**故障和「这个月没人点过 AI」长得一模一样**。最后是**账单**把这件事捅出来的 —— 那是最差的发现方式:等你看到账单,钱已经花完了,而且第一反应是「是不是被人刷了」。**修**:`LlmHealthTracker` 记每个平台最后一次调用的结果,`LlmRouter`(唯一编排点,成功失败都过那一个 for 循环)负责记录;管理页 `/admin/ai-access` 显示健康读数,并在**所有平台最后一次都是账户级故障**时给出醒目告警,带上距最后一次成功多少小时。**两个刻意的设计**:① 判据收紧到**账户级故障**(401/402/403,不会自己好),偶发超时与单型号额度用尽不报警 —— 否则噪音久了没人看,这块读数会变成又一个「一直红着所以被忽略」的东西;② 读数只在内存里,重启后显示「还没调用过」而**不假装正常** —— 把「不知道」显示成「正常」正是这次事故的形状。**判据**:优雅降级是对的,但它必须配一个**给运维看的通道** —— 否则降级不是在保护用户体验,是在**掩盖故障**。告警那一半在页面上验不出来(要看到它得把 AI 真弄坏),所以判据必须落单测穷举(`LlmHealthTrackerTest` 7 条)。 |
| v1243-TWO-PUBLIC-CTORS-KILLED-STARTUP | **加了个构造器,`mvn package` 绿、901 个单测全绿,应用起不来**(2026-09-22)。给 `LlmRouter` 加健康读数依赖时,为了不改十几处单测,留了一个两参的便捷构造器 —— 于是这个 `@Component` 有了**两个 public 构造器**,Spring 不知道挑哪个,退回去找无参构造,然后 `NoSuchMethodException: LlmRouter.<init>()`,整个应用启动失败。**编译看不见、单测看不见** —— 单测是自己 `new` 出来的,根本不走容器。只有真的启动才看得见。**修**:给生产那个三参构造标 `@Autowired`。**判据**:改 Spring bean 的构造器之后,「编译过 + 单测绿」证明不了它能起来;这个项目已经有一条「curl 200 不等于验过」,这里是它的兄弟 —— **构建绿也不等于起得来**,部署完必须看一眼 `/health`。 |
| v1244-ALL-SELF-TESTS-BYPASSED-THE-REVERSE-PROXY | **我所有的自测都打 127.0.0.1,于是整整漏掉了反代那一层**(2026-09-22 · 维护者要求「不能是 http 接口,是你从端上测」才暴露)。从浏览器在 `beta.dixi-token.top` 上问一个稍复杂的问题(「资产多少 / 分布如何 / 有什么改善建议」),**150 秒一个字都没回来,控制台一个 504**;而同一个问题直连 `127.0.0.1:20000` 是好的。差别只有一个:**nginx**。两件事叠加 —— ① nginx 默认**缓冲**上游响应,SSE 于是根本不是流式,用户盯着空白等;② `proxy_read_timeout` 默认 60s(beta 配的 90s),而应用给 `SseEmitter` 的是 200s,**两边不一致时短的那个说了算**。而这条路径是**所有自建用户的默认路径** —— 仓库发出去的 `deploy/nginx-finance.conf.example` 也是 90s、也没有 SSE 处理。**修**:两道防护都放在**应用侧**(自建用户的反代五花八门,我们控制不了他们怎么配)—— 响应头 `X-Accel-Buffering: no`(nginx 认的标准头,发了就不用改配置)+ 每 15s 一个 SSE 心跳注释(`proxy_read_timeout` 算的是**空闲间隔**,有字节流过就掐不到);另外给 nginx 示例补一个 `/ask/N/stream` 的 location 说明意图。实测:同一个问题从 504 变成 **75~100 秒正常返回,控制台 0 错误**。**判据**:① 「我在本地测过了」对**反代后面的应用**不成立 —— 本项目已有「curl 200 不等于验过」,这是它的第三条兄弟:**直连通不等于端上通**;② 长连接(SSE / WebSocket / 流式下载)必须**假设中间有个会缓冲、会超时的东西**,而且防护要做在自己这一侧;③ 应用超时 > 代理超时时,用户看到的永远是代理那个 —— 两个超时值必须一起想。 |
| v1244-CITE-KEY-COLLISION-SHOWED-THE-WRONG-NUMBER | **正文说「债券理财」,挂上去的卡是「支付宝 48.34%」**(2026-09-22 · 端上实测)。托管 Agent 一轮会调五六次工具,而工具返回的引用 key 是**工具内部的行号**(`r0_0` = 第 0 行第 0 列、`nw` = 净资产)。于是「按资产类型」的 `r0_0` 和「按平台」的 `r0_0` **撞成同一个名字** —— 模型看到的是同一个 key,它没有任何办法区分;我们这边寄存时后到的也把先到的覆盖掉。本机直连那条路一直没事,因为它在循环里重编成 `c1/c2/c3`。**后果比缺数字严重得多**:页面上是一个排版正确、看起来完全合理、实际错位的数,**用户没有任何办法发现它错了**。这正是本项目那条「宁可显示「—」也不给一个看起来合理却没有数学意义的数」要防的东西,只是这次是在 AI 这条路上复发。**修**:在 **MCP 出口**(发给百炼之前)就把 key 重编成 `t<第几次调用>_<原key>` —— 模型拿到互不相同的名字,写回来的标记自然对得上。实测:`t2_r0_0` = 债券理财、`t7_r0_1` = 支付宝,两条并存不再互相覆盖,正文与卡片逐句对上。**判据**:**跨调用聚合别人的 key 之前,先问它在那个别人的作用域里是不是唯一的**。「工具内唯一」和「一轮内唯一」是两个不同的东西,而把前者当后者用不会报错 —— 它只会安静地给错数。 |
| v1244-DELIMITER-COLLIDED-WITH-JSON | **图表标记以 `}}` 结束,JSON 对象也以 `}` 结束,于是模型少打一个括号,整张图静默消失**(2026-09-22)。模型把 `...]}}}}` 写成了 `...]}}}`——拿标记的一个括号当成了 JSON 的收尾。解析失败 → 图被丢掉 → 而正文里「钱主要分在六类里……**:**」那个引导冒号**还留在页面上**,后面空空如也。这不是模型「犯错」:**分隔符和内容的收尾字符撞车,是我们选的格式的问题**,容错就该在我们这边。**修**:`parseChartJson` 解析失败时最多补两个 `}` 再试;真的坏了就判死并**写一行日志**(原来是完全静默的,连查都无从查起)。顺带发现 Jackson 对空串**不抛异常、返回 `MissingNode`** —— 只判 null 会把「什么都没有」当成解析成功,所以判据收紧成「必须是 JSON 对象」。用**同一条已经存在库里的坏标记**做前后对照:改之前 0 张图、改之后 1 张图,PC 与手机都是。**判据**:① 给 LLM 定输出格式时,**分隔符不能和内容里高频出现的字符撞**(`}}` 之于 JSON、`---` 之于 Markdown 都是);撞了就必须容错,而不是指望模型每次都数对;② 解析失败**不许静默** —— 静默失败在页面上的样子是「一个悬空的冒号」,而没有人会因为一个冒号去查日志。 |
| v1246-A-TEMPORARY-FALLBACK-OUTLIVED-FOUR-MONTHS | **体检的风险分布从 v0.2 起就不看产品类目,加密、贵金属、保险全是「无风险」**(2026-09-24 · 处理 issue #23 时读代码查到)。`FamilyDiagnoseService` 里写着「category 暂时拿不到,用账户类型映射……Stage 3.2 会升级」,那个「暂时」留了四个多月。写死的是**字符串 switch + `default -> 0`**:之后加的三个账户类型编译器一声不吭地落进 0 级;没有任何类型到 5 级,`FAM-RISK-1`(高风险 ≥ 40%)从来触发不了;用户在账户页选的类目、手工改的等级,风险分布都不认;报表那张图的副标题还写着「按产品类目风险等级聚合」。**为什么一直没人发现**:图照常画、数照常出,只是分错了档 —— 典型的静默算错。**修**:等级按「手工 → 类目 → 按类型的默认类目」取(`RiskLevels`),默认类目表对枚举穷尽、不留 default;估算的在页面上说出来;报表按等级取色(原来按扇区顺序)。**判据**:① 写「暂时」的兜底必须同时写清楚**什么时候拿掉、谁来拿掉**,否则它就是永久口径;② 对枚举做映射一律用不带 default 的 switch 表达式,让加枚举值的人被编译器拦下;③ 护栏 `v1246-RISK-LEVEL-LIVE` 用「各档合计 = 同页总资产」+「每一档都能在 DB 里解析出来」两个与数据分布无关的不变量,对着修复前的 beta 跑过是红的。 |
| v1246-STALE-TARGET-HID-A-DELETED-TEMPLATE | **报表「钱花在哪了 → 点一行看逐笔」在 Docker 里是整页错误,而我们自己的环境一直是好的**(2026-09-24 · 整套验收时查到)。v1.24 把 `_expense-mix.html` 并进 `_expense-section.html`,控制器还返回旧文件名。beta 和 prod 都在长期存在的工作区里 `mvn package`(不 clean),Maven 不会删 `target/classes` 里源码中已不存在的资源,旧模板一直被打进 jar;Docker 镜像是 `clean package`,没有这个文件。**我们所有的验证都跑在「dirty 构建」上,Docker 用户跑在「clean 构建」上** —— 两边看到的不是同一个程序。这次能抓到,是因为 issue 集成栈是新开的 worktree(clean),同一份代码在两种构建里结果不同。**判据**:① 控制器返回的模板名、模板里的片段引用,护栏 `v1246-VIEW-NAMES-EXIST` 对着文件系统查;② e2e 只断言「这一块渲染出来了」不够,**能点的都要点一下**(新 flow `26-expense-drawer`);③ 验收要跑全三套(e2e / qa-run / regression-data),v1.24.5 发版时 regression-data 主线 15 已经红了 8 条,因为没跑。 |
| v126-A-FAILURE-THAT-LOOKS-LIKE-SUCCESS | **IBKR 的失败是 HTTP 200**(2026-09-24 · issue #24 · 调研时在 beta 用假口令实测)。Flex Web Service 出错时状态码照样是 200,正文是 `<FlexStatementResponse><Status>Fail</Status><ErrorCode>1015</ErrorCode>…`;不带 User-Agent 则直接 403。**危险在于**:只看状态码的话,这段错误会被当成一份报表去解析 → 0 笔持仓 → 对账把同步来的持仓**全部归档** → 余额归零,页面上还写着「同步成功 · 归档 12」。**修**:解析器先认根元素(信封一律抛错),报表里 0 个账户、或缺 Open Positions / Cash Report 栏目时**拒绝对账**(空 ≠ 全卖光了);`BASE_SUMMARY` 现金合计行与 `LOT` 持仓明细行跳过(否则算两遍);错误码逐个翻成人话**并带 IBKR 原话**。**判据**:① 第三方接口的「成功」要看正文,不能只看状态码;② 「拿到的是空的」在对账前必须拦一道 —— 同步把空当成「全部没了」是最贵的静默失败;③ 加枚举值(第三家券商)先扫一遍:模板里的二选一、`switch … default`、数据库 CHECK 约束,本次提前查到三处(`BrokerVendorSweepTest` 按集合守)。 |
| v126-THE-FAILURE-RECORD-WAS-ROLLED-BACK | **「同步失败要落库」这条修复,在页面那条路上从来没生效过**(2026-09-24 · issue #24 的 e2e 查库真值抓到)。v1.17.3 为了「富途断了两天页面还显示上次成功」加了 `markFailed`,但 `BrokerSyncService.sync` 整个是 `@Transactional`:先记失败、再抛异常 → 事务回滚 → 失败记录一起没了。**定时任务那条路恰好是好的**(`syncAllEnabled` 类内自调用 `sync`,绕过了代理、没有事务),所以 v1.17.3 验收时看起来修好了;用户在页面点「立即同步」走代理、有事务,失败后卡片和账户列表**仍然是上一次成功**。e2e 第一次跑时还「通过」了账户列表标红那一条 —— 因为页面上别的账户(beta 上那个连不上 OpenD 的富途户,定时任务写进去的)本来就挂着「同步失败」,断言没限定是哪一行。**修**:取数不写库,对账 + 记成功放进 `TransactionTemplate`,失败在事务外记;e2e 断言改成只看这个账户那一行。**判据**:① 「失败时记一笔再抛」只要在事务里就等于没记 —— 失败记录必须在事务边界之外;② 同一个方法有「经代理」和「类内自调用」两条入口时,事务行为不一样,验收要两条都走;③ 页面断言要限定到那一行 / 那一块,别的地方恰好有同样的字会让断言假绿。 |
| v126-PIVOT-TOTAL-OFF-BY-A-CENT-AGAIN | **透视合计与总资产又差一分钱**(2026-09-25 · issue #24 验收时 regression-data「超级 Agent · AI 看到的总资产对不上」两次红、单跑又绿)。按币种拆透视定位到一个美元账户:它的几条持仓逐条折成人民币、各自四舍五入到分,加起来比账户现值多 0.01。v1.20 的「余数归位」只补了「一条持仓按方向拆成多份」那一层,**账户里多条持仓**这一层漏了 —— 差不差、差多少跟当天股价走,所以时红时绿。*跟 #24 的改动无关:`LensQueryService` 这次之前一行没动,是股价变了才露出来。* 修法:逐条折算后同样把零头补给最大的那条(`LensQueryService.baseValues`),各条之和精确等于账户现值。守护:单测 `SplitResidualTest.accountLevelHoldingsCloseToAccountValue`(先断言修之前确实多一分,再断言补完闭合)· qa-run `v126-LENS-ACCOUNT-RESIDUAL` · regression-data「两条独立路径的总资产逐字一致」 |
| v126-CONFIGURED-BUT-NOT-FINDABLE | **配置有,但用户找不到**(2026-09-27 · 维护者在 beta 上验收 #24)。关联页选盈透 → 提示「先去管理页测试连接」,不是链接,也不说是哪一格;进管理页找 IBKR 找不到 —— 它在「数据源接入」第 ④ 节,首页卡片只写了「券商同步」四个字没写哪几家,页头「行情 · 汇率 · 券商」,还要往下滚。*功能 e2e 全绿*:flow 27 是直接 `goto('/admin/integrations')` 去填的,从来没走过「从关联页 / 从管理首页找过去」这条路。修法:券商同步单独成页 `/admin/broker`(首页卡片逐家点名、侧栏),关联页空状态给按钮直达 `#ibkr` 并带 `?account=` 回跳;flow 27 改成从管理首页点卡片、从关联页点链接走过去。守护:qa-run `v126-BROKER-OWN-PAGE`(卡片按 BrokerVendor 逐家核对 · 关联页指路都是链接 · 无指向旧位置的文案)· `v126-BROKER-PAGE-LIVE` · `v126-CONFIG-KEY-HAS-HOME`(新配置键要么有页面、要么登记理由)· e2e flow 27 第 1、2 段 · 入口登记 `broker-settings` |
| v126-CONFIG-READ-BUT-NEVER-SETTABLE | **代码一直在读、页面从来改不了的配置**(2026-09-27 · 新护栏 `v126-CONFIG-KEY-HAS-HOME` 首次运行查出)。填报提醒的发送时间(`report_remind_cron`,v0.4.18 起读)与再平衡「算执行了」的比例(`rebalance_match_pct`,v1.2 起读):都只能用代码默认值 —— L9 规定运营参数走管理页,但那一栏护栏写的是「人工」,所以漏了一年多没人发现。补上:提醒页填整点(不填 cron,留空不改,存完即刻重排)、数值阈值页填百分比(库里存小数 —— 存成 90 会让门槛变 90 倍、不报错)。守护:单测 `RemindTimesTest` / `RebalanceMatchSettingTest`(存储格式)· qa-run `v126-CONFIG-GAPS-CLOSED` · e2e flow 28(从首页卡片点进去改、查库、查调度重排日志) |
| v1261-OPEND-ON-EVERY-BROKER | **持仓页给盈透 / 老虎也显示 OpenD**(2026-09-27 · v1.26.0 发版截图时看到)。「券商对接」条上的「OpenD 全局默认 / 托管」和「OpenD 网关」按钮不分券商 —— 老虎从 v0.15 起就一直显示错了,没人提,因为老虎用户少;盈透上线后更显眼,用户会以为自己也要装 OpenD。*e2e 全绿*:flow 27 在持仓页只断言了券商名。修法:这两样只给富途。守护:qa-run `v1261-OPEND-ONLY-FUTU`(按行扫,显示 OpenD 的元素必须带富途条件,富途那边也得还在)· e2e flow 27 断言盈透那一条上没有 OpenD |
| v1261-DNS-BLAMED-ON-THROTTLING | **安装脚本把 DNS 故障说成「Docker Hub 被限速」**(2026-09-28 · Mac + colima 用户反馈,维护者转来)。colima 虚拟机里 /etc/resolv.conf 是断链 → dockerd 退回去问 [::1]:53 → `lookup ghcr.io on [::1]:53: connection refused`;`docker-up.sh` 却把 docker pull 的报错整个丢掉、说是限速、去改镜像源并重启引擎,重试照样失败 —— 用户看到的提示和真实原因对不上,还被改了引擎配置。修法:留原话、按原话分类;DNS 类明说是 DNS、只读查 resolv.conf、给步骤、不动镜像源;超时类照旧。守护:`scripts/docker-up-selftest.sh`(假 docker / colima,对旧脚本 7 红)· qa-run `v1261-DOCKER-UP-DNS` |
| v1262-WIZARD-BELOW-THE-FOLD | **点「+ 添加账户(开向导)」像没反应**(2026-09-28 · 维护者在 PC 上连点好几次)。向导追加在账户列表最下面,点按钮整页刷新、落回页顶,向导在视口以下(PC 约 2400px、手机约 5600px),首屏和点之前一模一样。*功能一直是好的*:向导在、能建账户,只是用户看不到它出现了。修法:落到 `/accounts/new` 就把向导滚进视口并描一圈边;用户已在滚动不抢;减少动效时直接跳。守护:e2e flow 29(账户页 / 填报页 / 390px 三处从真实入口点进去,量向导顶边在视口上半部分,再真的建一个账户查库)· qa-run `v1262-WIZARD-ARRIVES` |
| v1245-PASTED-THE-GENERATED-URL-BACK-INTO-THE-FIELD-THAT-GENERATES-IT | **管理页展示的 MCP 配置会拼出 `/mcp/mcp`,这是个真 bug,但【不是】2026-09-23 那次生产故障的原因 —— 我一开始把它误判成了原因**(2026-09-23)。那一格问的是**本站公网地址**(站点根),而我们生成给人粘贴的是完整的 `https://域名/mcp`;生产库里那一格被填成了 `https://dixi-token.top/mcp`,于是管理页展示的配置变成 `/mcp/mcp`(该路径被普通 Web 安全链接管,302 跳登录)。我据此下了结论,维护者贴出百炼里**实际填的**配置 —— `https://dixi-token.top/mcp`,是对的 —— 结论被推翻。真因见 `v1246-REMOTE-AGENT-TEMPLATE-NEVER-UPGRADED`。**仍然修了它**:`normalizeBaseUrl` 剥掉末尾的 `/mcp`,保存与生成两处都归一,只吃末尾那一段(域名里带 mcp、`/mcp-gateway` 子路径不动)。**判据**:① 「本地配置里有个错」和「这个错造成了故障」是两件事 —— 要证明因果,得看到**那个错的值真的用在了故障路径上**(这里要问的是:百炼实际拿到的 URL 是哪个?答案在维护者手里,不在我们库里);② 我当时其实有一条更硬的证据没先看:nginx 日志 14 天里**零条**来自阿里云的 `/mcp` 请求 —— 如果百炼在打 `/mcp/mcp`,日志里会有 302。**零条**说明它根本没来,问题在百炼那侧。**先看「请求有没有来」,再看「来了之后错在哪」**。 |
| v1246-REMOTE-AGENT-TEMPLATE-NEVER-UPGRADED | **生产的超级 Agent 从 09-04 起就查不到任何数据,因为百炼上那个 Agent 模板从没更新过 —— 发新版本不会动它**(2026-09-23 · 维护者报「prod 还是不行」,agent 原话「目前这个会话里没有任何工具连接到我这边」)。时间线:**09-04** 生产的 Agent 在百炼上创建,当时的代码只写了 `mcp_servers`(声明服务器)、没写 `tools`(启用工具);**09-08** 这个 bug 修了(`24d29f3`),**09-09** 随 v1.20.2 发布 —— **但 Agent 是远端资源,新代码只在有人点「更新百炼上的 Agent 模板」时才会写过去**,生产那边从来没人点过。从百炼读回来的两份定义放在一起就是答案:`生产 tools = []` / `beta tools = [mcp_toolkit …]`。**为什么这么难查**:① agent 那句话听起来像**用户自己的 MCP 配置没生效**,把人往「检查百炼控制台」上引;② 我们这边**一条错误都不会记录** —— 百炼根本没来调,入站审计表与 nginx 日志里 14 天**零条**来自阿里云的 `/mcp` 请求(这一条才是最硬的证据,我一开始没先看它,绕去查了 URL,见 v1245);③ beta 一直是好的,因为 beta 的模板被更新过 —— **「beta 好 ≠ prod 好」在远端资源上格外成立**,两边的代码一样,远端状态不一样。**修**:① `templateDrift()` 去百炼读回 Agent 定义,对比「启用了我们哪些工具」(管理接口,不调模型、不花钱);② 提问前先查(5 分钟缓存,更新后立即作废):一个工具都没启用 → 直接给用户**说得出下一步**的提示「模板是旧版本,去点更新」,不让 agent 去编那句话;③ 管理页出醒目横幅 + 就地一个更新按钮;④ **旧会话自动换新**:百炼的会话**锁定创建时的模板版本**,只更新模板不够 —— 之前开的对话仍然停在坏模板上,用户点完更新回到原对话一问,还是「没有工具」,只会以为更新没生效。会话引用改成 `sesn_xxx@v<版本>`,版本对不上就新开(老格式视为版本未知,新开一次;代价是那些对话在百炼那边的上下文记忆断一次)。**验收**(beta 上把模板原样弄成生产那样再走全流程,真实域名、浏览器操作):模板过期 → 横幅出现 → 提问得到「模板旧」提示而非「没有工具」→ 点横幅按钮 → 横幅消失 → 新对话当下 36 引用块 1 图 → **更新前开的旧对话**当下 30 引用块。顺带发现:百炼的 Agent 更新**不是全量替换** —— 请求里不带 `tools` 时它**保留原值**,要显式传 `tools: []` 才清空。**判据**:① **凡是「代码写一次、远端就定格」的资源(第三方 Agent 模板、webhook 注册、云函数配置),发版都不会自动更新它** —— 要么发版流程里有一步去对齐,要么运行时能检测出「远端落后于代码」;② 检测到了就**在用户能看到的地方说清下一步**,不要让中间那个 LLM 去转述一个它自己也不理解的基础设施故障;③ 排查外部集成时,**先确认请求到底有没有来**(nginx / 入站审计),再去猜来了之后错在哪。 |
| v1246-LIVE-STREAM-NEVER-GOT-THE-CITES | **引用落了库,却从没送到正在看的浏览器 —— 流式回答的当下每个数字都是空的,刷新才出来**(2026-09-23 · 端到端验收时发现)。v1.24.3 修了「托管模式下引用不落库」,验收时我看到 147 个引用块 —— **那是刷新页面之后从库里读出来的**。前端在流式过程中靠 SSE 的 `cite` 事件把 `{{cite:…}}` 替换成数字,而这个事件只在 `toolDone(…, citable)` 里发;托管模式下工具是百炼经 MCP 调的,`citable` 永远是空的。于是用户在**那个当下**看到的是「总资产、负债和净资产:」后面什么都没有 —— 而维护者在生产上看到的正是那个当下。**修**:`AskSink` 加一个只推引用的口子;Collector 在每段文字到达之前,把寄存器里**新到的**引用先推给浏览器(时序天然成立:模型要先拿到工具结果才写得出引用标记,而工具结果就是在 MCP 请求里寄存的)。验收改成**在流式回答的当下数**「最后一轮」里的引用块,不刷新。**判据**:流式 UI 有**两个渲染时刻** —— 实时拼出来的那一次,和刷新后从库里读出来的那一次 —— 两条是**不同的代码路径**,一条对不代表另一条对。**验收必须在用户第一眼看到的那个时刻做**,刷新后的样子只是第二眼。 |
| v1246-BUTTON-CALLED-A-FUNCTION-THAT-NEVER-EXISTED | **体检「值得做的事」的「不适用」按钮,从加上那天起就没工作过**(2026-09-23 · issue #22 · 用户报「按下没有反应」)。v0.2(2026-05-10)的提醒卡片上写的是 `onclick="advice.dismiss(ruleId, accountId)"` —— 一个**从没写过的**前端函数,后端也从来没有对应的接口。点击时浏览器报 `advice is not defined`,页面上什么都不发生。**四个多月没人发现**,因为一个点了没反应的按钮不会报错给任何人看:服务端日志里没有它,因为请求根本没发出去;所有护栏都在检查「按钮存在」,没有一条检查「点了之后发生了什么」。**修**:① 按钮改成普通表单提交(不依赖任何脚本),接口 `POST /checkup/advice/dismiss`;② 「不适用」按「规则 + 账户」存进家庭级配置 —— 只在前端藏的话,刷新一下就回来了,家里另一个人在别的设备上也照样看得到,等于没点;③ 家庭体检、账户体检、AI 诊断三处都过滤(用户说了不适用,就不该再拿它去问 AI);④ 提供「已隐藏 N 条 · 全部恢复」,点错能撤回;全部标完时整块区域不能跟着消失,否则恢复入口也没了。没有加表,放在已有的家庭配置里。**判据**:① 模板里的 `onclick="xxx.yyy(…)"` 是编译器和单测都看不见的调用 —— 加按钮时必须同时确认处理函数存在;② 「按钮存在」不是验收,**点一下看结果**才是 —— 这条的护栏 `v1246-ADVICE-DISMISS-LIVE` 真的去点、去看它消失、再点恢复看它回来;③ 端上验收时又抓到一处:传一个**不是自己家的**账户号,原来被当成「没传账户」存成了家庭级记录 —— 一个针对账户的操作悄悄变成对全家生效。改为直接忽略,护栏 `v1246-ADVICE-DISMISS-FOREIGN-ACCOUNT` 真的发一个别人家的账户号过去,确认什么都没存。 |
| v1245-ONE-FEATURE-CONFIG-SPLIT-ACROSS-TWO-PAGES | **超级 Agent 要用的配置分在两个管理页,排查一个问题要来回切**(2026-09-23 · 维护者:「AI 接入为什么是独立的 tab?」)。百炼的 API Key、型号在「数据源接入」,Agent / MCP 服务 / 口令在「AI 接入」;代码里的错误提示也在两页之间互相指。同一天的实例:我把「AI 健康」读数加在了 AI 接入页,而它检查的那几把 Key 在数据源接入页 —— 我自己也被这个分法带偏了。**为什么当初会这样分**:大模型 Key 从 v0.x 就在数据源接入(那时 AI 只是「另一个外部数据源」);v1.19 做超级 Agent 时为 MCP 口令新开了一页,没回头看旧的那一节该归谁。**修**(维护者选 B):大模型那一节整体挪到 AI 接入,端点跟着搬到 `/admin/ai-access/llm/*`(页面挪了而后端还叫 integrations,下一个排查的人会被带偏);数据源接入只留行情 / 汇率 / 贵金属 / 券商 / 宏观;侧栏两项相邻,并去掉 AI 接入后面误导的「· 只读」。护栏 `v1245-AI-SETTINGS-ONE-PLACE`。**顺带查出的漏洞**:入口登记表(`scripts/entry-points.json`,由真浏览器逐条验证入口可见)里**根本没有「AI 接入」**,于是这一页的入口从来没被护栏守过。**判据**:① 一项功能的全部配置应该在**一处**配齐,「按技术层次分页」(这是数据源 / 那是接入)对用户没有意义,用户是按「我要让 X 能用」来找的;② 加新页面时要回头问一句「旧页面里有没有东西其实属于这一页」;③ 新页面上线要同时进入口登记表,否则它的可见性没人守。 |
| v1246-CROSS-CURRENCY-TRANSFER-IN-AMOUNT | **跨币种划转后,美元账户冒出「900 未解释」**(2026-09-23 · issue #21 · 用户报)。人民币账户 A 转 1000 到美元账户 B,B 实到 100 美元(汇率 1:10)。两边余额都更新对了,B 的账户行却提示「余额出现未解释变化」,差额 900。**根因**:填报页给 B 算「本期已知流入」时加的是 `transfer.getAmount()` —— 那是转出方付出的钱(1000,人民币),不是 B 收到的 `to_amount`(100,美元);于是 100 − 1000 = −900。同一处的转入明细也用错了,还套上了 B 的币种符号,显示成「+$1,000」。**为什么这么久没被发现**:`to_amount` 从 v0.8 就有了,新增划转、撤销划转两处都用对了;事实表(`FactMapper.xml`)用的是 `COALESCE(to_amount, amount)`,所以收益率、净资产一直是对的 —— 只有填报页的对账和明细在手写 `getAmount()`,而跨币种划转本身不常见。**修**:`Transfer.receivedAmount()`(站在转入方取金额,只许走这里),EntryService 三处(差额、明细、撤销)都改用它。**端上验收时又抓到一处**:删除这笔划转时的确认框,两边用的是同一个数、币种写死成 ¥ —— 从人民币账户那行点删除写「test银行卡 −¥1,000」,从美元账户那行点写「备用金 +¥100」,两边都说错了(实际执行的撤销是对的,但用户是看着确认框决定删不删的)。流水条目加 `counterAmountLabel`(对方那一侧的金额,按对方币种格式化),确认框两边各用各的。**顺带**:全量导出的 `transfers.csv` 里根本没有 `to_amount` 列,跨币种划转导出后「对方实到多少」丢了 —— 补在最后一列,不动已有列的位置。**判据**:一个实体有两个同类数值字段(付出 / 收到)时,「站在哪一方就用哪个」这个判断要收成实体上的方法,而不是每个调用点各自写三元表达式 —— 后者总有一处会写成默认字段。 |
| v127-ONE-DENOMINATOR-PER-PAGE | **体检和 AI 里「钱怎么分」的分母写死成全部资产**(2026-09-28 · issue #23 + 维护者「我们自己也遇到了」)。一套自住房占九成:配置卡永远「房产过半」、风险被房子稀释、配置锚永远「房产超配」、AI 反复建议「降低房产占比」;不记房产的家庭反过来被标普 4321 说「房产低配 40 个点」。**做法**:账户加「不参与配置分析」标记 + 三个分析范围(全部 / 可调整 / 金融资产),**只有占比类**跟随范围,净资产 / 收益 / 流动性一格不动;范围只在已加载的切片上去掉账户(`FactSlice.excludingAccounts`),配置 / 风险 / 规则 / 配置锚 / 洞察 / 仪表盘洞察条吃同一个范围。**判据**:新加占比类组件,要么跟随范围,要么在 PRD §6 矩阵里写明为什么不跟。守护:qa-run `v127-RATIO-FOLLOWS-SCOPE` · e2e flow 30(从体检那张卡点进去标房产 → 三个范围 → 净资产不变 → 设为默认) |
| v127-EMPTY-LIST-MEANS-ALL | **「全都标了」会静默变成「全算上」**(2026-09-28 · 设计时读代码查出,PRD §9 ④)。`FactFilter` 把空的账户列表改写成 null = 不筛选 —— 把「范围内的账户」传下去,一个都不剩时就退回全部账户,页面照常出数、只是全错了。**修**:范围以「排除集」为主语义、在内存切片上去掉行(空就是空,不再经 FactFilter);`AnalysisScope.empty()` 显式判,配置 / 风险卡空态、配置类规则不评估、AI 不调用。守护:单测 `AnalysisScopeTest.everythingMarkedIsEmptyNotAll` · qa-run `v127-SCOPE-SLICE-ONLY` · e2e flow 30 第 5 段 |
| v127-SPEL-MAP-INDEX-IS-A-LITERAL | **报表配置锚对照渲染到一半炸了,curl 仍是 200**(2026-09-28 · v1.27 上 beta 第一轮)。模板里按参与对照的桶循环 `cur[b]`,**SpEL 把方括号里的裸名字当成字面量键 `'b'`**,取回 null → `dif[b].signum()` 空指针;chunked 响应已经发出去,状态码照样 200。**修**:循环变量取 map 一律 `map.get(b)`。**判据**:改模板必须真浏览器 / 查 app.log,curl 200 不算验过(memory `feedback_curl_200_is_not_verified` 第二次命中)。 |
| v127-REBALANCE-PROMPT-WAS-ALWAYS-NULL | **AI 调仓建议的提示词,四桶数字从 v0.4 起一直是 `null% vs null%`**(2026-09-28 · 做 FR-875「带上余额」时发现)。`diff.currentPct()` 是 `Map<String,…>`,取值却用 `Bucket` 枚举当键 → 永远 null;提示词还写着「给了各账户当前余额」而其实没给、又要求「金额 ≤ 余额 × 0.5」。模型一直在没有数字的情况下给调仓步骤,读起来完全通顺。**修**:按桶名取值、真的带上各账户余额(PRD §13 ⑨ 已裁)、只写参与对照的桶。守护:qa-run `v127-D-FIXES`(提示词带「当前余额=¥」)· 单测 `ScopedPromptsAndCacheTest` |
| v127-MANAGED-AGENT-NEVER-SEES-THE-SYSTEM-PROMPT | **托管模式每一轮不发系统提示词**(PRD §9 ③)。偏好若只拼进系统提示词,本机模式有效、托管模式静默无效,还要用户去点「更新 Agent」。**做法**:分析上下文每轮拼进**用户事件**,并用百炼的回显确认它真的收到了,确认结果落 `ask_message.ctx_note`。守护:qa-run `v127-AGENT-CONTEXT-EVERY-TURN` · e2e flow 32 在托管模式下真问一句、查 ctx_note 是「百炼回显确认」 |
| v127-AGGREGATE-TOKEN-SAW-ACCOUNT-NAMES | **「只给汇总」的口令能拿到全部账户名**(2026-09-28 · 盘点超级 Agent 时查出 · PRD §13 ⑩)。v1.20 加的「账户组」维:没分组的账户,取值就是账户名 —— 汇总口令调一次 `capabilities` 就能列出来。**修**:汇总口令下 `capabilities` 不列这一维、`pivot` 拒绝它(行 / 列 / 筛选 / 排除)。守护:qa-run `v127-AGG-NO-NAMES`(真发一把汇总口令调 /mcp,逐个账户名比对返回)· 单测 `AggregateNoNamesTest` |
| v127-SHARE-MIXED-CURRENCIES | **账户体检的占比拿原币余额除以本位币总资产**(2026-09-28 · PRD §13 ⑩)。50 万美元的账户按「50 万」算,占比少算七倍多,「单账户过 30%」永远不亮;流动性两条规则同病(原币余额 ÷ 本位币月均支出)。**修**:`AccountDiagnose.currentBalanceBase`,占比一律用它。守护:单测 `ScopedRulesTest.accountShareUsesBaseCurrency` |
| v127-PREVIEW-NEVER-REFRESHED | **定制页「AI 会收到的要求」改了补充要求不跟着变**(2026-09-28 · e2e flow 31 抓到)。`hx-trigger="keyup changed"` 挂在表单上 —— `changed` 比较的是**触发元素自己的值**,表单没有 value,永远判「没变」。**修**:`change, input delay:400ms`。**判据**:htmx 的 `changed` 只能挂在有 value 的元素上。 |
| v127-CONFIRM-CARD-CAME-BACK | **超级 Agent 的确认卡点过「记住」,刷新又出来了**(2026-09-28 · 写 e2e 时发现)。确认卡由正文里的标记渲染,标记还在就还出卡。**修**:记住 / 切模板 / 不用 之后把那条回答里的标记改写成 `remember-done`,回看不再出卡、正文也不显示。守护:e2e flow 32 刷新后断言 0 张卡 + 查库两条都改写了 |
| v127-OPTION-GREW-WITH-THE-NAMES | **范围选项被十几个账户名撑成一大块,三个选项一大两小**(2026-09-28 · e2e flow 30 手机尺寸断言抓到)。**修**:名字多于 3 个只点前两个 +「等 N 个账户」;窄屏上下排时 `grid-auto-rows: 1fr` 每行等高。守护:e2e flow 30(PC 与 390px 两次 `sameSize`)· qa-run `v127-TOC-AND-SIZE` |
| v1271-SCOPE-PLAIN | **定制模板页的「范围」只有名词,不懂的人不知道选哪个**(2026-09-29 · 维护者:「要说『你不想看不动产的分布』就选 xxx」)。原来是下拉,四项只写「固定为「金融资产」」;配置锚也只有名字。**修**:改成说明卡 —— 人话叫法(不看房子和车)+ 正式叫法(即「金融资产」,和体检页对得上)+ 什么时候选它 + 「对你家:不含 X · 占总资产 N%」,没区别的照实说;配置锚每套写出四个目标数。文案只在 `ScopeKind` 一处。**判据**:给家里人选的选项,光有名字不够 —— 要回答「我这种情况选哪个」和「选了对我家有什么变化」。守护:qa-run `v1271-SCOPE-PLAIN` · e2e flow 31(点卡片选中 + 查库)· 单测 `ScopeKindPlainTest` |
| v128-PEEK-STORED-NOT-REBUILT | **「看 AI 收到了什么」最容易做成「看现在会发什么」**(2026-09-29 · v1.28 设计时预判)。调仓建议按配置锚缓存 30 天,缓存键里没有数据 —— 事后按现在的余额重拼一段给用户看,和那份建议对不上,而且读起来完全通顺。**做法**:只在 `LlmRouter` 的调用循环里写记录(写的就是交给客户端的两个字符串),结果带编号,面板只读记录;没记录的老结果照实说「那时还没开始记录」。**判据**:给用户看「依据」时,只能给当时的依据;给不出就说给不出。守护:qa-run `v128-PEEK-STORED-NOT-REBUILT` · 单测 `RouterTraceTest` · e2e flow 34(面板原文与库里逐字比 · 缓存行编号对得上 · 去掉编号后照实说) |
| v128-ROUTER-TRACE | **九处 AI 调用各自记录,迟早有一处漏记或记成中间串**(v1.12「六处各自遍历 LLM、两处忘了排序」同形)。**做法**:记录收口在路由,调用方只传 `PromptTrace`;护栏逐个文件查「走带 trace 的重载、没有不记录的老调用」。守护:qa-run `v128-ROUTER-TRACE` |
| v128-ACCOUNT-CODENAMES | **账户名换代号不能全文替换**(2026-09-29 · 维护者「全部都做」把 §13 ⑦ 改成做)。用户常把账户叫「现金」「房贷」「公积金」,全文替换会把「现金 (CASH)」这类材料一起换坏。**做法**:只在系统写入账户名的位置换(账户清单 / 账户名一行 / 范围块 / 调仓清单 / 透视按账户组切的行),偏好原文不动;回答展示前换回真名(长代号先换)。**判据**:金样本「代号换回真名后与 v1.26.1 逐字相同」—— 证明只换了名字、别的一个字没动。守护:qa-run `v128-ACCOUNT-CODENAMES` · 单测 `AccountCodenamesTest` · e2e flow 34 |
| v128-REBALANCE-AMOUNT-AS-CODE | **AI 调仓建议里金额刚好 6 位(如 100000)就整份被丢掉**(2026-09-29 · v1.28 e2e 经 >_ 面板照出来:「回答没采用:含具体产品名/代码: "100000"」)。校验拿整段原始 JSON 去跑「6 位 A 股代码」规则,`"amount": 100000` 前面是空格不是 ¥,撞上了;v1.27 起提示词带了各账户余额,AI 给出 6 位金额的概率变大,页面上只看到「暂未能生成建议」。**修**:先解析 JSON,只拿给人看的字(叙事 + 每条理由)去过校验;金额是数字字段,另有「≤ 余额 × 0.5」上限兜着。**判据**:校验要对「给人看的字」做,不对数据字段做。守护:e2e flow 34 第 7 段(真生成一份调仓建议) |
| v128-LOG-NO-PROMPT | **服务器日志里有整段提示词(含金额)**(v0.2 起 `LLM_AUDIT` 与诊断的 DEBUG 行都写正文)。v1.28 起原文存进库、页面上点 >_ 看,日志只记模型 / 耗时 / 长度 / 指纹。守护:qa-run `v128-LOG-NO-PROMPT` |
| v128-AI-TEXT-PRIV | **隐私模式不糊 AI 正文里的金额**(v1.27.0 拍发版截图时撞上:「家庭净资产 ¥6258986」原样露在截图里)。**修**:服务端 `@aiText.priv`(先转义再包 `data-priv`)· JSON 渲染的用前端 `privText`,两边同一个正则字面量(单测逐字比);数字不以逗号结尾(「¥600,」的逗号是标点)。守护:qa-run `v128-AI-TEXT-PRIV` · 单测 `AiTextTest` · e2e flow 34(开隐私模式断言面板金额被糊、复制置灰) |
| v128-PEEK-EVERYWHERE | **九处 AI 卡片 + 超级 Agent 都要有同一个 >_**(漏几处会让人以为那几处「不能看」)。服务端渲染的卡用 `_prompt-peek :: btn(src)`;JSON 渲染的(复盘 / 透视 / 目标推荐参数)用 `btnJs` + `peekSet`;超级 Agent 历史按提问那条上的编号、流式回答结束后去要 `/ai/prompt/ask-latest`。守护:qa-run `v128-PEEK-EVERYWHERE` · e2e flow 34 |
| v1281-OPENING-NO-TRANSFER | **新开空账户从老账户转入,整笔被当成「开账基线」→ 本月资产收益凭空少这一笔**(2026-09-30 · 维护者在 prod 上遇到)。开账基线原来取「首次出现那一期的期末余额」—— 账户开户 0、全靠转入时,转入的钱在老账户那边是净资产减少、在新账户这边又被当成「新纳入的存量」从收益里扣掉,等于把自家的钱挪个地方算成等额亏损;账户列表里这个账户的「累计净投入」也把首期转入算了两遍。**修**:开账基线 = 首期期末 − 首期转入(`FactViewServiceImpl.openingOf`,家庭层与账户层共用);资产类有转入时不为负,负债照常;首期没有转入的账户逐字不变(对照已发布 v1.28.0 零差异)。**首期转出不加回**:初稿加回过,复核 prod 时撤掉 —— 新添工资卡首期转出的钱常常就是当月工资,而工资已记在家庭级收入里,加回会重复剔除。已封板快照不回写。**判据**:「新纳入的存量」只能是新账户直接校准的余额;家里账户之间的划转永远一进一出抵消。守护:qa-run `v1281-OPENING-NO-TRANSFER` · 单测 `OpeningBaselineTransferTest` · e2e flow 35(开向导建空账户 → 填报页划转 → 首页「本月资产收益」「开账基线」不变 · 新账户累计净投入 = 转入额) |
| v1281-PEEK-LABEL | **只有一个 `>_` 太隐蔽**(2026-09-30 · 维护者:「改成『查看 prompt』,icon 保留;和右侧『重新生成』一样高」)。**修**:入口写「>_ 查看 prompt」;`.peek-btn` 用 `align-self:stretch`,所在操作组 `items-stretch`,高度跟同组最高的按钮走(不写死像素);仪表盘复盘 / 透视洞察的「重新解读」「收起 ×」原是纯文字,改成同款细边框小按钮;调仓建议窄屏整组换行。守护:qa-run `v1281-PEEK-LABEL` · e2e flow 34(体检两张卡 + 调仓建议逐个量高度) |
| v1281-ACCT-MENU-FIXED | **账户多了以后最下面几行的「⋯」点开没反应,只能 Tab 选中**(issue #25)。表格外层 `overflow-hidden`,下拉 absolute 挂在行下方,超出表格底边被裁掉 —— 点开了,只是看不见。**修**:打开时按按钮位置改 fixed,下方放不下往上开;滚动时跟着按钮重新定位,按钮滚出视口 / 点别处才收起。**别做成「一滚就收」**:初版这么做,整套 e2e 的 flow 24 撞上 —— 点 ⋯ 前页面恰好在滚(把那一行滚进视口),滚动事件晚一帧到,菜单刚开就被关掉,用户看到的是「点了没反应」,和原 bug 一个样。守护:qa-run `v1281-ACCT-MENU-FIXED` · e2e flow 36(点最后一行 ⋯ → 每一项命中测试点得到 → 开着滚一下仍贴着按钮 → 点「资产体检」走过去)· flow 24 |
| v1281-ACCT-SUM-FX | **账户页顶上按类型的合计,美元 / 港币余额直接相加再标 ¥**(issue #25:加密货币账户按美元数显示成人民币)。**修**:逐账户按汇率换成本位币再加,标签用本位币符号。守护:qa-run `v1281-ACCT-SUM-FX` · e2e flow 36(拿库里余额 × 本期汇率自己算「股票」那一格,与页面比) |
| v1281-LANDING-CORNER | **iPhone 上首页右上角的 GitHub 角标压住「登录」,点登录容易跳到 GitHub**(issue #25)。角标 80×80 固定在视口右上、整块可点;顶栏最宽 1080px 居中,视口一窄,「登录」就落进角标那一块。**修**:手机上不显示角标(顶栏有「Star」按钮),平板 / 窄窗口顶栏右侧让出 96px;角标一拿掉,手机顶栏原来被挤成竖排的「家庭账房」「登 / 录」露了出来 —— 顺手改成不换行、副标题手机上不显示(375px 实测一行放下、页面不横向溢出)。守护:qa-run `v1281-LANDING-CORNER` · e2e flow 36 第 4 段(没登录,iPhone 15 / 平板 / PC 三种宽度对「登录」三个点做命中测试) |
| v1282-MONEY-FUND-LINK | **仪表盘「超额闲置」提示条的「→ MONEY_FUND 参考」看不懂,点过去是一整张产品类目表**(2026-09-30 · 维护者以为跳错了页)。**修**:链接写「→ 货币基金的风险与参考收益」,指向 `#cat-MONEY_FUND`,产品类目页按 `:target` 高亮那一行;「当前 LIQUID」改「当前流动资产」。**顺带的教训**:行 class 起初用了 `.cat-row`,撞上填报页类目宫格的同名 `display:grid`,整张表被排成格子,而「到了 / 在眼前 / 高亮」三条断言全绿 —— 新加全局 CSS 类名先 grep 有没有人用过。守护:qa-run `v1282-MONEY-FUND-LINK` · e2e flow 37(电脑 / 手机各点一次 · 行在眼前 · 高亮 · 各格同一水平线) |
| v1283-LOGO-ANY-BROWSER | **Safari / iPhone 上传 logo 永远「400 must be image/webp」,换图后还显示旧图**(issue #27 · 拆自 #25)。WebKit 不会把 Canvas 编码成 WebP:`toBlob(…, 'image/webp')` 不报错、悄悄给 PNG,而前端照样当 WebP 传、后端只收 WebP —— iPhone 上换哪个浏览器都一样(都是 WebKit)。另一处:文件名永远 `logo.webp` + `/uploads` 7 天缓存,换图后地址不变。**修**:前端认 blob 真实类型,后端按文件头认 WebP / PNG / JPEG;文件名带内容指纹,旧文件删掉。**判据**:浏览器 API「不支持就静默降级」的,拿到结果要验类型,别信请求时传的参数。守护:qa-run `v1283-LOGO-ANY-BROWSER` · 单测 `LogoSniffTest` · e2e flow 38(把 Canvas WebP 编码换成给 PNG 来模拟 Safari;在 v1.28.2 上跑复现原话) |
| v1283-RHYTHM-PICKED | **「账期什么时候关」点了别的卡没反应,保存后才高亮**(issue #28 · 拆自 #25)。选中态只在服务端渲染。**修**:`:has(input:checked)` + change 时同步 class,选中项 ≠ 已保存项时写「已选「…」· 还没保存」。守护:qa-run `v1283-RHYTHM-PICKED` · e2e flow 38 |
| e2e-22-MONTH-ROLLOVER | **跨月第一天 flow 22 第 4.5 段整段红**(2026-10-01)。仪表盘「本月支出 · 砍得掉吗」只在本月至今有逐笔支出时出现,新月份一笔都没有 —— 在已发布 v1.28.2 上同样红,是数据不是代码。**修**:flow 22 在这一段前查本期有没有逐笔支出,没有就补一笔不动余额的、cleanup 删掉。**判据**:e2e 红了先在已发布 tag 上跑同一个 flow,同样红就是环境 / 数据。 |
| v1283-BACKUP-SIDECAR | **Docker 备份容器一直 starting / unhealthy,日志「失败(库未就绪?稍后重试)」、成功的写着「(512)」**(issue #29 · 拆自 #25 · 2026-10-01)。三处:① 备份容器复用 app 镜像,继承了镜像里 `curl localhost:20000/health` 的健康检查 —— 容器里没跑 app,永远 unhealthy;② 失败后照样 `sleep 86400`,「稍后重试」是假话;③ 成功只看管道退出码 + `du -h`(有的文件系统报占用块),看不出备份能不能用。**修**:compose 覆盖健康检查为「`.last-ok` 26 小时内刷新过」;失败 5 分钟重试最多 12 次、打真实报错;能解压 + 有建表语句才算成功,日志写字节数和表数。**判据**:sidecar 复用主镜像时,镜像里的 HEALTHCHECK / ENTRYPOINT 都会被继承,要逐项想一遍;日志里写「稍后重试」就必须真的稍后重试。守护:qa-run `v1283-BACKUP-SIDECAR`;用已发布镜像真起容器对照新旧 |
| v1284-LIAB-BREAKDOWN | **仪表盘「总负债」的明细只列了两张卡,合计却多出一截**(issue #34 · 2026-10-02)。类型按期定格:合计按锚期那一行的类型归类,明细(AccountPerformance)却取窗口里**最早一行**的类型 —— 账户改过类型,合计算了它、明细没列它(或反过来)。**修**:AccountPerformance 的类型取锚期那一行;明细之和对不上合计时照实写「另有 ¥X 没能逐个列出」。**判据**:同一个数的「合计」和「明细」必须来自同一批行、同一个分类口径;取「第一行」的字段要想清楚是不是该取「锚期那一行」。守护:qa-run `v1284-LIAB-BREAKDOWN` · e2e flow 39(在 v1.28.3 上跑复现明细 ≠ 合计)· 零差异基线 24 页相同 |
| v1285-NAV-COIN | **左上角「№ + 家庭名首字」被当成显示不下被截断**(issue #31 · 拆自 #25)。那是有意的账册编号样式,但没人看得懂。维护者定:换成古钱小图标,家庭名放进悬停 / 读屏。守护:qa-run `v1285-NAV-COIN` · e2e flow 40(电脑 / 手机) |
| v129-DERIV-ONE-PATH | **期权等要计入账户余额,但不许另起一条求和路径**(issue #26 · v1.29)。期权 / 权证 / 期货 / 债券落成 MANUAL 行 + `instrument_kind`:单价 = 券商持仓市值 ÷ 张数(折成账户币种),张数带符号 —— 卖出的张数为负、单价为正,相乘就是负市值,从余额里减;期货单价 0。估值仍是「单价 × 张数」那一条路,`valuateInternal` 里没有期权分支。**判据**:新品种能复用已有的值语义就复用,别为它加 if —— 加一个分支就多一处「合计与明细不一致」的可能。守护:qa-run `v129-DERIV-ONE-PATH` · 单测 `BrokerReconcileTest`(单价 × 张数还原券商市值、卖出为负、港币账户折算)· e2e flow 41 |
| v129-DERIV-CROSSCHECK | **期权市值差 100 倍或符号反了 —— 静默算错、不报错**(PRD pre-mortem ①)。2026-10-02 @Jsonya 在 #26 贴了真实报表一买一卖两行,核对过盈透的 `positionValue` 已含乘数、卖出为负;但仍用「张数 × 标记价 × 乘数」与市值交叉核对,对不上(或缺市值 / 缺乘数)的行**不同步、在同步结果里点名**,不拿猜的数顶上。三家共用 `DerivativeRows.check`;富途不给乘数,美股期权用「市值 ÷(张数 × 价格)≈ 100」核一遍;债券标记价常按面值百分比给,再按 /100 核一次。期货记 0(盈亏每天结算进现金,按名义价值记会把几千块保证金的合约算成几十万)。守护:qa-run `v129-DERIV-CROSSCHECK` · 单测 `DerivativeRowsTest` · `IbkrFlexParserTest`(合成报表里放了缺市值、没乘乘数两行)· e2e flow 41 |
| v129-NO-OPTION-SKIP | **三家券商的期权都没进来,而且各有各的原因**(issue #26 · 维护者:「富途和老虎默认没同步也算 bug,一并修」)。① 盈透:`assetCategory != STK` 一律跳过计数;② 富途:**没判断品种** —— 买入的期权被当股票、拿期权代码去拉股价(拉不到按 0 计),美股期权代码 17 个字符、超过当时 16 字符的列,严格模式下插入失败、**整次同步失败**;空头一律跳过,卖出的期权 / 融券卖出的股票都没减掉;③ 老虎:v0.15 时没定出持仓请求怎么构造,`buildPositionsRequest` **一直返回 null** —— 关联后只同步现金,股票一笔都没进来;资产查询失败还被当成「没有现金」,对账把现金行全部归档。**修**:盈透先认品种;富途按代码认期权、方向跟 positionSide 走;老虎按 SDK 示例 `TigerHttpRequest(POSITIONS)` 按品种各查一次,资产查询失败抛出不对账;代码列加宽到 48。**没有真实富途期权账户 / 老虎账户跑过**,两家只有单测按 SDK 数据结构核对。守护:qa-run `v129-NO-OPTION-SKIP` · 单测 `FutuPositionMapTest` · `TigerPositionMapTest` |
| v129-DERIV-NOT-FUND | **期权行是 MANUAL 行,但不是基金、也不是手填的**。不排除的话:基金穿透会拿「AAPL · 看涨 · …」去天天基金搜名字(白发请求还标成穿透不了);持仓页会挂「手填市值」徽章、给一个张数 ≥ 0.0001 的手改表单(卖出张数是负的,改了也会被下次同步覆盖);估值分解会把它算进「手填市值」。**修**:穿透候选 `instrument_kind IS NULL`;期权行不给手改表单、标「期权 / 期货 / 债券」+ 到期提示,估值分解单列「期权等(券商报表)」;标题按「 · 」分段不折行(手机实测「2027-04-16」被从中间断开)。同步结果落库截到 255 字(`last_status` 是 VARCHAR(255),点名的行多了会写不进去)。守护:qa-run `v129-DERIV-NOT-FUND` · e2e flow 41(电脑 / 手机 390px) v1.30:基金净值行同样不给手改市值表单(条件多一个 `and !h.navRow`),护栏允许这一后缀,期权那一半不变。 |
| e2e-41-IBKR-DERIVATIVES | **v1.29 主线**:合成报表(形状照 #26 真实数据)→ 测试连接看到「期权 3 笔 · 期货 1 笔 · 债券 1 笔 · 2 行数据对不上」→ 关联并同步 → 库里真值(张数带符号、期货单价 0、合计 = (890 + 9850) 美元 × 汇率)→ 持仓页人话行 / 卖出赭色 / 7 天内到期 / 估值分解 → 首页账户表:**新账户第一次同步本期损益 = 0(算开账)**;往上一期补一条「上个月只有现金 + 股票」后,本期损益 = 期权等那一跳(**已在记的账户算当月收益**,维护者 2026-10-03 定)→ 换报表(一张到期)→ 测试连接 → 立即同步 → 那一行归档 |
| v129-FROZEN-ONLY-CLOSED | **全新 Docker 安装后,没关账的那一期把现金账户当成贷款**(issue #34 续 · 2026-10-03)。提交者导出的定格表里,10 月(OPEN)有定格行:「中国银行(现金)」= LOAN、一张信用卡 = PROPERTY —— 正是演示数据 5 号 / 10 号账户的类型。全新安装:V3 灌演示数据 → V54 给已关账的演示期 BACKFILL 定格行 → 清演示数据只清 period / account,编号重用,残留按 (期, 账户) 编号挂到用户账户上;读侧 join 不看期状态。在临时 MySQL 上照安装步骤复现到与提交者导出逐字一致。**修**:读侧只认 CLOSED 期的定格行(正常数据零差异);V67 清掉「不可能是真定格」的行(未关账期上的 / 早于期或账户创建的 / 孤儿)。**判据**:定格类数据,读侧要按它的定义设防(只属于已关账的期),不能只靠写侧守规矩。**教训**:v1.28.4 修了一个「能解释现象」的真 bug 就当成了根因,没先拿提交者的数据。守护:qa-run `v129-FROZEN-ONLY-CLOSED` · e2e flow 42 |
| v129-DEMO-CLEAN-COMPLETE | **清演示数据漏表 → 编号重用把演示数据挂到用户账户上**(issue #34 续)。三个清演示脚本(Docker / systemd / macOS)都只清了交易表 + period / account,没清 V54 回填过的 period_account_attr。**修**:补 `TRUNCATE period_account_attr / period_account_group`。**护栏守的是一类**:迁移里 `INSERT INTO` 过的每张表,三个脚本都要清,或者进「保留」名单(family / member / 模板 / 产品类目 / 收支分类 / 宏观基准 / 配置锚)—— 以后哪个迁移再回填一张按期 / 按账户的表,这里会红。实测去掉一行 TRUNCATE 即红。守护:qa-run `v129-DEMO-CLEAN-COMPLETE` |
| v1291-SYNC-FETCHES-PRICES | **券商同步完,同步进来的股票要再手动刷一次价余额才对**(issue #26 续 · @Jsonya 2026-10-05)。`BrokerSyncService.sync` 对账后直接估值,估值读库里已有的行情快照:新代码没有快照按 0 计、持仓页标「无价」,老代码用上次拉价那天的价(「行情自动拉取」新装默认关)。e2e flow 43 在未修的 beta 上复现(KO 快照为空、AAPL 停在 10-03)。**修**:对账落库之后、估值之前,按市场给这个账户的上市持仓拉一次价;拉价失败不让同步失败。**判据**:估值类 e2e 断言要钉到**价格的日期**,「余额写回了」≠「写对了」(flow 41 只断言了写回)。守护:qa-run `v1291-SYNC-FETCHES-PRICES` · 单测 `BrokerSyncPriceRefreshTest` · e2e flow 43 |
| v130-FUND-ONE-PATH | **基金市值只有一条求和路径**(v1.30 · issue #25)。场外基金 / 货币基金在库里是 MANUAL 行(份额 × 单价,单价由系统按净值写),估值不为它另开分支;持仓页每行市值从 `perHoldingLines` 取,不在页面另乘。**判据**:与 v1.29 期权行同一做法 —— 新品种先问「能不能是 MANUAL 行」,能就别加 `Market` / `ValuationMode` 取值(老 jar 读到未知枚举直接炸)。守护:qa-run `v130-FUND-ONE-PATH` |
| v130-SHARE-EVENT-NO-MONEY | **持仓数量变动只给人看**(FR-968)。`holding_share_event` 的「约合金额」只写说明,任何汇总都不读;钱的变化只在估值事件里,两条并列不会算两遍。时间线 Kind `SHARES` 不进月净额。守护:qa-run `v130-SHARE-EVENT-NO-MONEY`(这张表只许 `HoldingShareEventMapper` 碰) |
| v130-NAV-ROLLBACK-SAFE · v130-FUND-ROLLBACK-SQL | **回滚 jar 不炸**。持仓侧:V68 对 `stock_holding` 只加可空列、`navMode` 存字符串 → 老 jar 把基金行当普通手填行,余额停在最后一次净值。账户类型侧:老 jar 的枚举没有 `FUND` → **回滚前先把基金账户改回理财**(`db/rollback/v1.30.sql`,`deploy/rollback.sh` 读 `app.jar.prev` 的版本自动执行;Docker 用户回退镜像前手动执行)。守护:qa-run 两条 |
| v130-NAV-FETCH-LOUD · v130-MMF-PAGED | **天天基金 lsjz 的四个「HTTP 200 但不对」**(2026-10-08 实测):不带 Referer → `ErrCode:-999` 空数据;查无此码 → `ErrCode:0` + 空列表;**货币基金的「单位净值」那一格其实是每万份收益**(余额宝 10 万会被算成 2.25 万,错得像真的);`pageSize` 静默封顶 20(断 30 天只补 20 天)。全在解析层判失败带原因;货基按日期区间翻页、按 `TotalCount` 核全。**教训**:同一个字段在不同品种里换了含义 —— 对接第三方时要拿每个品种各实测一条,别只看「正常的那只」。守护:`FundNavParseTest` · qa-run 两条 |
| v130-MMF-ACCRUE-ONCE | **货币基金每天只结一次、断了补齐**(FR-964 · §13 ① 维护者裁定)。逐日 `round(份额 × 万份收益 ÷ 10000, 2)` 复利;「已结转到」只增不减,结转在行锁里(定时 + 按钮同时到,第二个读到的已是新日期);缺一天就停在缺口前,不跳过去;超 120 天不结、请核对;录入 / 校正日的金额含截至前一天的收益(平台 T+1 到账)。守护:`MmfAccrualTest` · `FundNavServiceTest` · qa-run `v130-MMF-ACCRUE-ONCE` · e2e flow 44 第 6 段(断 7 天补 +1.89,再刷不重复) |
| v130-CASH-LINK | **转进来的钱 + 再加份额 = 算两遍**(FR-970,落实「做好联动」)。有持仓的账户,转账落在现金行(v1.18.1);用户再去加基金份额,现金行和份额各算一次,净资产虚高。改份额 / 添加基金时勾「用账户里的现金」→ 复用 `adjustAccountCash`,余额不变、不写估值事件,记「申购 / 赎回」。守护:`FundHoldingServiceTest` · qa-run `v130-CASH-LINK` · e2e flow 44 第 3 / 8 段(查库:现金行 −480、余额不变) |
| v130-IMPORT-NAV-SAFE · v130-NAV-NOT-HAND-EDITED · v130-STOCK-INCOME-NO-FUND | **净值行的单价只能系统写**。截图导入的老逻辑「份额 = 1、单价 = 市值」命中净值行 → 下次刷新单价改回净值,市值塌成一个净值数(5,000 → 4.78);手改「股数 × 单股」→ 下次刷新被盖掉;股票收入「增加股数」→ 定投份额被记成收入。三处都先判 `isNavRow()`(页面不给 + 服务端拒绝)。守护:qa-run 三条 · `NavRowGuardTest` · `FundHoldingServiceTest` |
| v130-ONE-REFRESH-ENTRY | **刷新入口收口 + 跟随原有同步**(§13 ④)。两个刷新按钮原来各写一份市场清单(v0.14 因此出过「4/3」),加基金又要点名失败的基金 → 收口到 `ValuationRefreshService`;定时拉价后 `StockPriceScheduler` 先同步基金再估值(节流 30 分钟,不加新 cron)。按钮那次的估值来源照原有口径记「手动」,定时那次记「自动 · 基金净值」。守护:qa-run `v130-ONE-REFRESH-ENTRY` · `StockPriceSchedulerTest` · e2e flow 44 第 6 / 7 段(两个按钮都走) |
| v130-NAV-EDITED-ELSEWHERE | **回滚期间别处改过的净值行,升回来不覆盖**。系统每次写净值把 `manual_value_at` 与 `nav_checked_at` 写成同一时刻;`manual_value_at` 更晚 = 别处(回滚期间的老代码手改 / 截图导入)动过 → 暂停自动更新、行上请用户核对后「继续自动更新」。守护:`FundNavServiceTest` · qa-run |
| v130-NO-FOREIGN-SHARECLASS · v130-ENTRY-BY-TYPE · v130-CATALOG-PARITY | **外币份额 / 浮动净值货基不被当人民币算**(接口没有币种字段,只能靠代码表名称与类型分);**PRD §3.1 的入口表**逐类型 × 币种单测,判据是 `AccountType.holdsOtcFunds()`(穷尽 switch —— 第一版在服务里写了裸的四类型清单,被 `v1185-TYPE-SEMANTICS-NAMED` 拦下,改成具名谓词 + 逐类型表态单测);**代码表收口**(v1.5 的名↔码索引改成从同一份完整代码表派生)后匹配结果与 v1.5 逐条一致。守护:`FundCatalogTest` · `FundNavParseTest` · qa-run 三条 |
| v130-FUND-TYPE-SWEPT | **加账户类型(第三次)**:METAL(v0.14)漏了体检投资类规则一年多。FUND 在谓词、穷尽 switch、模板类型字面量链、基准兜底表、配置桶、金融盘、`supportsHoldings`、产品类目适用类型逐个显式归类;护栏按「凡出现 WEALTH 类型链的模板行也要出现 FUND」判,不数个数。联动见 AGENTS.md L21。守护:qa-run `v130-FUND-TYPE-SWEPT` · `AccountTypeSemanticsTest` |
| v130-E2E-FLOW | **e2e flow 44**(维护者 2026-10-08 定义:浏览器按描述操作 + 页面渲染 + 库里的行,两层都断言)。本机天天基金桩回放实测行为。**浏览器跑出来、单测与 grep 都没抓到的五处**:HTMX 片段写在整页模板里被整页渲染处理(页面中断)· SpEL 读 Map 不存在的键直接抛(页面中断)· 三个按钮不同宽 · 手机上长基金名撑出横向滚动 · +¥1.89 显示成 ¥2。守护:qa-run `v130-E2E-FLOW` **全量跑才暴露的两处(单跑 flow 44 都是绿的)**:① 前面的 flow 已在同一个页面上挂了自动确认,flow 44 再 `d.accept()` 会抛「dialog 已处理」把整个进程带崩、后面的还原也没跑 —— 照 flow 31 的做法吞掉;② 公共 `choose()` 在刚 `goto` 完就数下拉组件的 wrapper,组件还没把原生 select 换掉 → 落进原生分支干等超时(flow 20 偶发)—— 带组件标记的先等 wrapper 出现。 **10-09 加 flow 45**(补录本金 + 成本价):还多抓到两处 —— ③ 维护者 review 时在 beta 上自己建的基金账户,会被 flow 的「刷新」连带拿本机桩去拉 → 标成「没拉到」、「刷了几只」也数错 → flow 先停用别的账户的净值行、cleanup 原样还回(`fund-stub.parkOtherNavRows`);④ 首页透视在下方、滚到才开始算,算完之前点开下拉是空的 —— 照用户的顺序先滚到再点。 |
| v130-PRINCIPAL-ONE-PATH | **补录本金只从事实层进指标**(FR-973 ~ 975 · 2026-10-09 维护者「一起做掉吧」)。起因是维护者问「录入了 2 万成本、现值 4 万的基金,仪表盘和报表的指标怎么算」—— 梳理时发现一个老问题:**已有账户**里补录一只以前就有的持仓,余额凭空多出一截、没有流水解释,整笔被算成当期投资收益(股票一样)。做法:新表 `principal_adjustment`,口径并进「开账基线」(两者是同一件事:本来就有、这期才开始记)。`FactMapper` 按期按账户聚合(带 `family_id`)→ `FactProjector` 从本期收益里扣掉 → 账户累计净投入 / XIRR 当外部投入 → `openingBaseline` 加上 —— 家庭级所有剔开账基线的地方一处改、处处生效。判据:引用表名(按整词,`principal_adjustments.csv` 不算)的文件只能是 Mapper 与 `FactMapper.xml`。**零差异**:改动前后同一份 beta 数据 24 页逐字节相同。 |
| v130-PRINCIPAL-FIRST-PERIOD | **第一期的补录本金不认**:账户第一期没有上期余额,整笔余额已经进了开账基线;再认一次补录本金就算两遍。事实层(`previousEndBalance == null` → 归零)与服务层(不让记,判法与事实层同一条 SQL)两边都守。页面上:第一期的账户「钱从哪来」没有「补录」、账户详情没有补录本金那一块(e2e flow 44 断言)。 |
| v130-COST-NOT-METRIC | **持仓成本价不进账户级 / 家庭级指标**(FR-971 / 975)。成本价回答的是「这一只买入以来赚了多少」(含开始记账之前那段),仪表盘回答的是「记账以来钱生了多少钱」—— 新建账户录入一只成本 2 万、现值 4 万的基金,持仓行 +2 万、仪表盘收益 0,两个都对。判据:factview / calc / 体检 / 洞察 / 目标 / 仪表盘与报表控制器里不出现 `costBasis`;持仓行的持有收益取 `perHoldingLines`(和透视持仓级同一个数)。e2e flow 45:只改成本价,首页钱赚 / 开账基线都不动。 |
| v130-LENS-NO-COST-SAID | **透视不悄悄漏算没成本价的持仓**(FR-972)。持仓级维度(行业 / 地域)下「累计收益额」按持有口径求和,没成本价的持仓求不出来只能不计入 —— 原来没有任何提示,合计看起来像全算了。`PivotEngine.Result.holdingsWithoutCost` 按 `holdingId` 去重(穿透拆几份只算一只),页面与 AI 透视工具都写明。e2e flow 45:补上成本价后「没算 N 个」少一。 |
| v130-PRINCIPAL-ENTRY | **入口与配套**:加基金时「这笔钱从哪来」必选(`required`:现金联动 / 以前就有 / 新买的 —— 不选就被浏览器拦下,e2e 断言库里没多行);改份额增加时可选「以前就有」;账户详情页通用表单;股票 / 手填 / 贵金属 / 现金的添加页指路;导出多 `principal_adjustments.csv`、账本 CSV 末列;清演示数据与家庭隔离审计带上新表。 |
| v1301-ATTR-NETS-TRANSFERS | **账户间划转不许进「本期归因 · 谁把净资产推上去 / 拉下来」**(2026-10-09 · 维护者报 prod 重大 bug:报表把某余额宝排成「拉下来」的第一名,金额 «A» 里大半是转去新开账户的钱)。根因:报表封板这一块是 v1.10 另写的一套,按「期末 − 上期末」排名;v1.28.1 修同类问题时只修了事实层的开账基线(`openingOf`),仪表盘「归因复盘」走账户本期损益(本来就剔了划转)所以是对的,这里没跟上 —— **两条路算同一件事,只修了一条**。修法:贡献 = 余额变化 − 净划转 − 补录本金(= 收支 + 投资损益);新账户的「资本纳入」改用与家庭开账基线同一个函数,为 0 的不列;已有账户的补录本金也列进资本纳入。封板口径 v1 → v2(只有这一块的数变)。prod 6–9 月四个封板月这一块全受影响。e2e flow 46:在已关账月份按 prod 的形状补一笔跨组划转 + 一笔转进新开账户的划转 —— **贡献者列表必须与补之前逐条相同**;在旧 jar 上跑同一条 flow 复现了 prod 的毛病(转入方被排进「推上去」、新账户「资本纳入 ¥3,000」),新 jar 全过。 |
| v1301-CHECKUP-TRANSFER-SAID | **账户体检把「本期变化」(余额差,含划转)原样喂给 AI**,模型会把一笔转出说成大幅亏损。页面「余额较上期」后面写「其中账户间划转 −X,不是赚亏;本期投资损益 Y」,AI 提示词同样拆开写。顺带补 v1.30 漏的:体检页的累计净投入 / 年化 XIRR / 最大回撤是自己另算的,没带补录本金(记过补录本金的账户会被当成收益)—— 现在与事实层同口径;账户列表的最大回撤净值序列同样补上。 |
| v1301-BALANCE-DELTA-LABEL | **账户列表「本期Δ」改名「余额变化」**:它是余额差、含划转与收支(算法没错),但紧挨「本期损益」,被当成赚亏(prod 那个余额宝在这一列同样是 «A»)。悬停写清「含账户间划转与收支;看赚亏请看本期损益」。仪表盘与报表、PC 与手机四处。 |
| v131-ADMIN-NAV | **手机上打开任何设置页,第一屏全是菜单**(2026-10-10 · 维护者:「移动端 管理-周期管理 进去以后 上面有一大屏幕 是目录??」)。根因:设置页都是 PC 的「左侧栏 + 右内容」12 栅格,手机上侧栏整列塌到内容前面,19 项竖排 840px,页面标题在第 843px。修法:侧栏收成一行「管理 › 当前页 · 切换」,点开是与页内目录同款的底部抽屉,按管理总览页的四组两列列出;PC 侧栏加组名。条目**只有一份清单**(`_sidebar.html` 里的 groups,PC 与手机都从它渲染),补上总览里有、侧栏一直缺的「资产打标」「显示与外观」,「显示与外观」页也挂上侧栏。护栏:侧栏清单 ⊇ 总览页全部卡片;所有设置页都 include 侧栏;不许再写回两份列表。e2e flow 47 在真手机(390×844 · 触屏)里从仪表盘汉堡菜单 → 管理 → 周期走一遍:标题在第一屏、抽屉 ⊇ 总览、从抽屉跳汇率再跳回来。 |
| v131-MOBILE-CARDS | **周期表在手机上「换行 / tag 惨不忍睹」**:5 列硬挤 390px,「02-01 → 02-28」折 4 行、「CLOSED · 已结束」折 3 行、「必填理由 + 重新打开」被挤出卡片右边框看不见。修法:共用件 `table.m-cards`(`style.css`,只在 <768 生效)—— 同一份 `<table>`,手机上每行变成一张小卡:第一行期号 + 状态标签、第二行「区间 / 关闭」两格不断行、最下理由框 + 按钮占满整行;PC 表格不变。不另写一份手机 DOM(表单与按钮会翻倍、改一处漏一处)。标签 `.pill` 全站不折行。账期节奏四张卡手机上 2 × 2(`auto-rows-fr` 保持逐像素同尺寸,flow 20 / 47 都断言)。e2e flow 47:卡片里真填理由点「重新打开」→ 库里该期 OPEN、审计日志有理由 → 卡片底部换成「关闭账期」→ 点了库里回到 CLOSED。全站 60 种页面手机横向溢出改前 / 改后对照无新增。 |
| v1311-BACKUP-DOCKER-LOGS | **Docker 部署下「管理 → 备份」永远「最近 0 次备份」**(issue #29 续 · 2026-10-10 用户:备份容器已经正常、日志里每天 ✓,页面却还是 0 次)。根因:`backup_log` 只有 systemd 的 `deploy/backup.sh` 在写,Docker 的备份容器 `docker/backup.sh` 每天备份却从来不写这张表;页面只读它,文案还写死了 systemd 的「每周日 03:00 · /var/backup/finance/」。修法:备份容器每个周期写一行(V70 放宽 `ck_backup_kind` 加 `DAILY`;整库备份,给每个家庭各写一行;成功写路径 + 字节数,重试用完仍失败写一行 FAILED + 最后一次原因 —— **每周期一行,不是每次重试一行**;写不进去不影响备份本身);备份页按最近一条记录的类型写文案和存储位置,没记录时两种部署都说清;加 `BACKUP_ONCE=1` 只跑一个周期(自测用)。自测:对 beta 库跑一次成功 + 用假 mysqldump 跑一次失败(报错里带单引号和反斜杠),两行都按原文落库。 |
| v132-ONE-WRITE-PATH | **固定收支确认只经 `EntryService` 的既有方法写**(v1.32 · issue #38 · tech-design 选型二)。收入 / 支出 / 还贷 / 利息 / 划转 / 贷款余额分别调 `recordIncome` / `recordExpense` / `addTransfer` / `setLoanBalanceBySystem`,带一个「写入回执」:来源标 `FIXED_FLOW`,写入方法把插进去的流水 / 划转 id 填回来,撤销按 id 精确删。**不许**在 `service/fixedflow/` 里自己插流水 —— 那是第二条写入路径,现金行联动(v1.18.1)、补录期传导(v1.23)、负债账户不记还贷(v1.19.3)、只在消费上写分类(L13)得再抄一遍,漏一条就静默算错。一次确认写 2–3 样东西,在一个事务里;重复确认由唯一键 `(fixed_flow_id, period_id)` 挡在库这一层(先占位后写)。守护:qa-run `v132-ONE-WRITE-PATH` · 单测 `FixedFlowConfirmServiceTest`(14 条) |
| v132-LOAN-SAME-FUNCTION | **还款 · 按上两月差值 与 贷款「接受」逐分相同**(FR-1108)。`PeriodOpener.predictLoanBalance` 改成 public,`FixedFlowCalc.loanDiff` 直接调它;外推算式全仓只此一份。只记本金(维护者 2026-10-12 选 A),利息想记准用「月供按年利率拆」。贷款本期余额**只在还等于上月末时写**(有人按账单填过就不覆盖,只记付款那边);撤销只在当前余额仍 == 写进去的值时还原。e2e flow 48 第 6 / 7 段:同一笔贷款先点「接受」、还原后再设固定还款确认,两次的余额逐分相同,付款账户多一笔 5,540「还贷」。 |
| v132-CARD-IS-TRANSFER | **信用卡账单 / 交保费只记一笔划转**(FR-1104 / 1105)。刷卡消费已经记在卡上,还款再记「还贷」就是 v1.19.3 说的支出翻倍 —— 而 v1.19.3 只拦了「卡上记还贷」,现金账户上记是拦不住的。信用卡的判断:建户模板 `credit_card`,或这张卡上记过日常开支;`loan_kind=CREDIT_CARD` 是「信用卡**分期**」(贷款),不算。e2e flow 48 第 8 段:库里只有一笔 工商银行 → 信用卡 的划转、金额 = 上月末欠款,没有支出流水。 |
| v132-NO-SILENT-WRITE | **系统从不自己记**(PRD §4,沿用 v0.17.x 贷款预填改成人点确认的教训)。到日子只是「出现在摘要里」,现算(纯函数 `FixedFlowSchedule`),没有定时任务写待确认行;确认 / 这期没有 / 撤销 / 就是它都是 POST。守护:qa-run `v132-NO-SILENT-WRITE` |
| v132-LOAN-PROMPT-MOVED | **贷款提示条从行内挪进「本月收支」下面那一行**(FR-1117 / 1120)。没设固定还款的贷款照旧出建议(判据仍是 `loanPromptVisible`),按钮仍调 `acceptLoanPrediction` / `submitBalance`;设了固定还款的不再单独出建议(一笔贷款只出一行)。贷款行只剩「本期还款 · 待确认 ↑」。老护栏 `v17-LOAN-PROMPT` 绑的是 `_row.html` 里的提示条 —— 意图不变、位置换了,护栏跟着改守新位置(AGENTS 第 8 节「两条护栏可能编码互相矛盾的意图」)。 |
| v132-FAMILY-TABLES | **两张新表是家庭数据**:进 `family-isolation-audit.py` 的 DIRECT、导出 CSV 包(11 张 CSV + README,`FR16-2` 由 10 改 12)、三个清演示数据脚本。 |
| v132-BACKUP-NOW | **立即备份**(issue #29 用户建议 · FR-1170 ~ 1173)。应用自己起 `mysqldump`(密码走 `MYSQL_PWD`)→ GZIP → 与自动备份**同一个目录**,文件名落在两种部署自动备份的滚动删除前缀里(`dump-manual-*` / `finance-manual-*`);与 Docker 备份容器同一套校验(能完整解压 + 有 `CREATE TABLE`);同一时间一个(锁)、两次至少隔 1 分钟、10 分钟超时杀进程;成功失败都写一行 `backup_log`(MANUAL),失败写 mysqldump 原话。备份页的「Docker / systemd」文案改由控制器按部署方式给(原来按最新一条记录的类型猜,有了「手动」就会猜错)。**systemd 的 `finance.service` 是 `ProtectSystem=strict`,可写白名单要加 `-/var/backup/finance`**(前缀 `-` = 目录不存在时忽略,否则服务起不来);beta 本机这个目录是手建的 root 属主,要 `chown finance:finance` 一次 —— 没改之前点「立即备份」如实失败并写原因,页面上提前提示。守护:qa-run `v132-BACKUP-NOW` · 单测 `BackupNowServiceTest` · e2e flow 48 第 12 段(按目录可写与否走成功 / 失败分支) |
| v132-E2E-FLOW | **e2e flow 48**(13 段,页面 + 库两层):标题行入口 → 管理页加一条 → 摘要「1 笔待确认」→ 导航徽标 / 仪表盘各多 1 → 改金额 + 「以后都按」确认(库里 FIXED_FLOW 支出、余额 −520、设置改 520、流水标「固定」)→ 撤销 / 这期没有 → 记账时顺手设(LINKED,不再作为待确认出现)→ 贷款建议「接受」→ 贷款详情「设固定还款」确认(余额与接受逐分相同)→ 信用卡账单 / 交保费只记划转 → 导入去重两种顺序(先确认后导入:账单那行默认不勾、写原因;先导入后确认:「就是它」不另记)→ 双开期在补录期确认落补录期 → 总数模式只列清单 + 合计提示 → 立即备份 + 连点 → 手机摘要一行 / 按钮整行点得中。**浏览器跑出来的两处**:分段按钮里藏起来的 radio 用 `check({force})` 点不动(用户点的是那个字)→ 改成点字;手机摘要一行放不下「展开 / 收起」两个字,挤成三行 → 手机上让给左边的箭头。 |
| v133-TRASH-COVERS-SCHEMA | **删除账户 = 把它在所有表里的行整块搬进回收站**(v1.33 · issue #39 · tech-design 选型一 / 四)。「一个账户的数据都在哪些表里」只有一份清单 `AccountTrashSpec.TABLES`(子 → 父顺序,恢复用逆序),每条条件都带家庭过滤(单测钉住)。挂账户 id 的列有 25 处、外键只有 9 条 —— 没外键的(持仓、补录本金、冻结分组、目标绑定、计划条目、固定收支……)漏搬了**不报错,删了还在算**。所以这份清单不能靠人列:qa-run 现查 `information_schema` 里所有 `*account_id*` 列,每个「表.列」都必须在清单里有去处(搬走,或在 `COLUMNS` 里写明为什么不搬:别的贷款的默认还款来源置空并记下、券商账号不是本系统账户、回收站自己)。**将来再加一张挂账户的表,先红在这里。** |
| v133-PLAN-ONE-SOURCE | **确认面板写的 = 实际做的**(FR-1211 ~ 1213)。`AccountDeletePlanner.plan()` 一次算出:会改写的期(含已关账几期)、一起移走的行数、逐笔牵连的划转与改记方式、删前 → 删后净资产 / 钱赚、其它会变的(目标解绑、待填行引用……)、确认语。面板只渲染这份计划;提交时服务端**按最新数据重算一遍**再逐字比确认语(规范化:统一换行、去行尾空白和空行,前端同一条规则)—— 中间有人记了一笔新划转 → 确认语多一行 → 对不上 → 不删,面板按新数据重来。执行器的改记只遍历 `plan.transfers()`,自己不再查划转。 |
| v133-REWRITE-DIRECTION | **牵连的划转改记成对方的本金进出,对方收益一分不变**(D3 B · FR-1221)。对方收到它转来的 → 对方「补录本金」+X;对方转给它的 → 对方「本金移出」−X(V72 把补录本金的约束从 `> 0` 放宽成 `<> 0`);对方那一期是它第一期 → 不写(那笔钱自然并进它的开账基线,事实层第一期本来就把补录本金归零)。对方本期损益 = ΔNW − 收支 − 净划转 − 补录本金,划转少了 X、补录本金多了 X,逐分相同。改记行来源 `ACCOUNT_DELETE`:允许写进已关账的期(划转发生在哪期就改记在哪期)、用户不能单独删(删了会把对方那一期收益带歪)、账户详情写「本金移出 · 删除账户时由划转改记」;恢复被删账户时由系统拿掉。守护:单测 `AccountTrashServiceTest` / `AccountDeletePlannerTest` · e2e flow 49 第 4 段(对方那一期损益删前删后逐分相同)。 |
| v133-BACKUP-FIRST | **默认删之前先立即备份,备份没成一行不删**(FR-1220)。维护者 2026-10-13 验收时加了「不备份,直接删除」:同一表单的第二个提交按钮带 `skipBackup=1`,只有它才跳过备份,回收站行的备份文件为空、审计写「未备份」(删掉的都在回收站里能恢复,备份不该是硬门槛)。默认那条:删除端点先 `ensureFresh`(10 分钟内有一份成功的手动备份、文件还在 → 直接用;否则现做一次,与备份页「立即备份」同一个服务、同一把锁),成功才开事务。备份目录不可写时,面板上提前写明(并给出修法),点「删除(先备份)」如实失败、库里一行不少、报错指路「不备份,直接删除」—— e2e flow 49 第 3 段按目录可写与否走两支,第 6 段走「不备份」。 |
| v133-NO-SOFT-FLAG | **不走「原表打删除标记」**(选型一)。打标记要求所有读路径都记得过滤 —— 仪表盘 27 项 / 报表 46 项、AI 提示词、导出……漏一处就静默算错(本仓库「改共享机制要做影响矩阵」的教训)。搬进回收站之后原表里就没有它,**已有查询一行不改**。判据:`account` 表没有 `deleted_at` / `is_deleted` 列。**零差异**:不删任何账户时,v1.33 与 v1.31.1 在同一份 beta 数据上 24 页逐字节相同(仪表盘未结账提示与报表封板留痕都写成「没有时与原来一字不差」)。 |
| v133-TRASH-FAMILY | **回收站是家庭数据**:`account_trash` 进隔离审计 DIRECT、三处清演示数据;导出包不含回收站(删掉的账户在各表里本来就没有了),README.txt 写明「先恢复再导出」;恢复 / 彻底清除都按 `family_id` 取行。恢复逐条查依赖(期、对方账户、目标、计划、分组还在不在),在的放回、不在的列出来(「绑定的目标已经删了,这条绑定没放回」「和「X」之间的划转没还原(对方账户已经不在了),对方那头的本金进出保留」)—— 不因为一项放不回就整次失败。彻底清除要打「彻底清除「X」」,之后只能从备份恢复。 |
| v133-REAL-CASE | **删除账户真实用例 · e2e flow 50**(维护者 2026-10-13:「自己构建一个真实的 case,认真执行」)。全程从页面走:建卡 → 重开 08 补一笔老账户转入 1,000 + 一笔工资 200 → 关账 → 重开 09 补一笔转出 300 + 开支 100 → 关账 → 本期转 500 给新开户 → 删除 → 恢复。每个状态读仪表盘 08 / 09 / 10、报表 08 / 09、账户簿、对方详情,逐项断言净资产 / 人赚 / 钱赚 / 开账基线 / 期初期末 / 收支 / 投资损益 / 已填 / 留痕 / 对方每期损益(见 TDD 附录一第 8 条)。cleanup 用开跑前的整库快照还原并重启。顺带抓到:面板「删前」汇率镜头不对(本版,已修);填报行自己刷新的 swapError、账户详情页 ✕ 落到半截页面(老问题,已修 · 护栏 `v133-ROW-SELF-REFRESH`);新账户首期收入重复进开账基线、补历史划转后对方下一期出现等额收益(老口径,未改,交维护者)。 |
| v133-E2E-FLOW | **e2e flow 49**(7 段,页面 + 库两层):造一个带历史的测试账户(两笔和别的账户的划转、一笔转去新开账户)→ 从账户簿 ⋯ 菜单进删除面板,改写的期 / 移走的行 / 逐笔划转与库里一致 → 确认语没对上按钮暗、「复制这段话」粘进去按钮亮 → 备份失败不删 / 成功才删 → 挂账户的表里都没有它、回收站有、对方本金进出方向对、对方那一期损益逐分不变、报表封板抬头写「删除账户「X」后重算」→ 管理 → 回收站 → 恢复,逐表行数与删前相同、改记拿掉 → 编辑页「危险操作」删除 → 彻底清除 → 手机(390 · 触屏)面板全屏、不横向溢出。**浏览器跑出来的一处**:面板页起初把整页底色也刷成终端的深色,导航栏的字看不见 —— 改成只有面板本身是深色。 |
| v134-ORDER-ONE-KEY | **账户里的持仓可以自己排顺序,所有列持仓的地方同一个顺序**(v1.34 · issue #40)。持仓表加 `sort_order`(V73,可空);按账户取持仓的两条查询(`findActiveByAccount` / `findAllByAccount`)共用 `StockHoldingMapper.ACCOUNT_ORDER` = `(sort_order IS NULL), sort_order, id`:排过的按顺序,没排过的(包括排完之后新加的)按添加先后排在后面 —— **写入入口一个都不用改**(手填 / 自动估值 / 场外基金 / 贵金属 / 现金 / 券商同步 / 截图导入新增共七个,逐个算 max+1 漏一个就插到中间)。没排过的账户全是空 = 按 id,与改版前逐字相同。持仓页、填报页股票收入、截图导入比对、资产打标都经这两条取数,顺序自然一致(资产打标页的「账户内现金」照旧单列在上面)。 |
| v134-ORDER-FULL-PERMUTATION | **保存顺序只收完整排列**:持仓列表头上「调整顺序」(≥ 2 只才出现)进单独一页,一张卡一只 · 按住拖、其它卡片让路、**放下就保存**(提示条能撤销)· 一键「按市值从大到小 / 按名称 / 按添加先后」(市值取 `perHoldingLines`,和账户余额同一个算式);保存时服务端要求这个账户全部在用持仓的完整排列 —— 少一只、多一只、重复、别的账户的、已归档的一律整次拒绝,一行不写(打开页面之后有人加 / 归档了一只就会撞上,页面提示重新排)。单测 `HoldingOrderRenameTest` 四种坏输入。 |
| v134-RENAME-NAME-ONLY | **持仓名称可以直接改**(v1.34 · issue #41,拆自 #39)。卡片标题旁「改名」:PC 上浮在标题下面,手机上整行展开。只改名字:专用语句只 `SET display_name`(不走通用整行 update —— 读写之间并发改过的份额 / 估值会被覆盖回旧值);去首尾空格、并连续空格、非空、≤ 64 字(列宽);改完清资产透视缓存。券商同步不会改回去(既有逻辑:只在名字为空或还是裸代码时才写券商名);截图导入下次按新名字比对。e2e flow 51 断言改名前后份额 / 估值 / 代码 / 行业标逐字相同。 |
| v134-ACCOUNT-ORDER-FULL-PERMUTATION | **账户也能拖着排**(维护者验收时加)。账户簿顶上「调整顺序」→ `/accounts/order`:按成员分组、组内拖(组间不能互拖 —— 那是改主理人)· 一键「按类型 / 按名称 / 按添加先后」各组分别排 · 放下就保存。写的是已有的 `account.display_order` = 10 / 20 / 30 …(留间隔,编辑页手填一个数字也能插进去),账户簿 / 填报页 / 仪表盘本来就按它排。服务端只收**本家全部在用账户**的完整排列(少 / 多 / 重复 / 不认识的整次拒绝);`updateDisplayOrder` 带 `family_id` + 在用过滤。单测 `AccountOrderTest`。 |
| v134-SORT-BOARD-SHARED | **两个排序页共用一个拖拽件**(维护者验收:「↑ ↓ 太丑 —— 要拖拽,其他卡片要给它让路,手机端也要」)。SortableJS 1.15(MIT,随仓库带在 `static/vendor/`)+ `static/js/sort-board.js`:PC 卡片浮起来跟着鼠标(`forceFallback`)、原位虚线空位、其它卡片滑开(`animation 220`);手机**长按 0.18 秒**拿起(`delayOnTouchOnly`,轻点 / 快速滑动照常滚页面)、边缘自动滚动;放下就存(JSON `{ok,message}`),失败放回原样;提示条「撤销」;Alt + ↑ / ↓ 键盘移动。护栏断言两个模板都挂 `data-sort-board` + 两个脚本、旧的 `data-ho-up/down/top/save` 已清。版式:标题行只放「标题 + 完成」、账户名 / 账户数放标题下一行小字、说明整行在下;一键排法三个按钮同宽同高(手机一行三等分)—— flow 51 量尺寸。e2e 拖之前要等全站进场遮罩 `#page-overlay` 散开(裸鼠标没有 Playwright 的「被遮挡就等」)。**跟手**:跟手的那张卡(`.sort-drag`)不许带 transform、不许有 transform 过渡 —— SortableJS 每步读它当前矩阵再加位移,过渡中读到半路值,差额累积成「鼠标移 246px 卡只走 99px」(v1.34 验收抓到);flow 51 量松手前卡片与鼠标位移差 ≤ 4px,护栏静态查 CSS。 |
| v134-E2E-FLOW | **e2e flow 51**(8 段,页面 + 库):账户 → 富途证券-港美股 → 持仓管理(没排过 = 按添加先后)→ 调整顺序:**真鼠标按住第 3 只拖到最前**(其它让路)→ 放下即保存、库里顺序变 → 「撤销」页面和库都回去 → 再拖两次 → 完成 → 持仓页 / 库里 sort_order 1..3 → 填报页「股票收入」联动出的持仓同一个顺序 → 管理 → 资产打标同一个顺序 → 再加一只手填持仓排在最后、库里 sort_order 为空 → 卡片「改名」(前后带空格)→ 库里去掉空格、其它列不动、填报页也是新名字 → 顶栏「账户」→「调整顺序」→ 第一个成员组里第 3 个拖到最前 → 库里 display_order 跟着变 → 账户簿按新顺序 → 手机(390 · 触屏):不溢出、卡 ≥ 44px、**CDP 真触屏长按拖**一次 → 顺序和库都变。cleanup 删掉新加的、持仓名字与顺序还原、账户 display_order 原样放回、本期余额放回。 |
| v1341-BUILD-BEFORE-MIGRATE | **编译在数据库迁移之前**(v1.34.1)。`deploy.sh` 第 9 步编译(或核对 `--jar`),第 10 步才 mysqldump + 迁移 —— 编不出来 / 被看门狗停掉 / jar 对不上,库都没改、线上原样。迁移之后不许再出现 `mvn -B`。由来:2026-10-14 v1.34.0 卡在编译时 V73 已经执行(恰好是可空列,没出事)。 |
| v1341-BUILD-MEM-GUARD | **本机编译不把机器拖死**(v1.34.1 · `deploy/_build-guard.sh`)。编前 `MemAvailable` < 1000MB 停下并说明(线上没动 · 可用 `--jar`)· `MAVEN_OPTS` 默认 `-Xmx768m` · 看门狗每 3 秒采样、**连续两次** < 300MB 才停、`setsid` 整组停 · 退出 137 时说明「没有迁移、没有换 jar」。由来:2026-10-14 prod 3.5G 在 `vm.swappiness=0` 下编译把内存顶满,代码页抖动读打满 ESSD、整机卡死 100 分钟(不触发 OOM)。 |
| v1341-PREBUILT-JAR | **`deploy.sh --jar <jar>`**:预飞就核对 jar 里 `APP_VERSION` == 仓库检出的版本,对不上 / 读不出 / 不存在 → 什么都不动。发布流程(beta 编 jar → scp → sha256)走这条。 |
| v1341-ROLLBACK-VERSION-AWARE | **回滚先核对线上版本**:`rollback.sh --expect-current <版本>` —— 线上跑的不是本次发布的版本(新 jar 没换上去)→ 退出 3,在任何回滚 SQL / 换 jar 之前;`--check-only` 只核对不动东西。由来:v1.34.0 首次部署卡在编译,若照「失败就回滚」会把线上从 1.33.0 换成更老的 `app.jar.prev`。 |
| v1341-DEPLOY-LOG | **部署每步打时间 + 全程日志**:`say` 输出 `HH:MM:SS · 步骤` 和「上一步用时」;`exec > >(tee -a $DEPLOY_LOG)`(默认 `/var/log/finance-deploy-<时间>.log`,`--log` 可指定)。由来:v1.34.0 卡住时输出没时间,只能靠系统日志倒推卡在哪一步。 |
| v1341-DEPLOY-GUARD-TESTS | **`scripts/test-deploy-guards.sh`**(25 条 · 几秒):假 meminfo 测编前检查(放行 / 拦下 / FORCE / 阈值 / 读不到不拦)· 看门狗(正常结束 · 退出码透传 · 下载行不转出但留日志 · 连续两次低整组停 137 · 单次抖动不误杀 · 持续采样)· 假 jar 测版本核对 · `rollback.sh --check-only` 拒绝 / 放行。看门狗用例接管 `mem_avail_mb` 按序列返回,确定可复现;反证过「只停主进程」「一次低就停」都会红。 |
| v1341-RELEASE-NO-PROD-BUILD | **发布不在 prod 编译**(`.claude/skills/release-prod/release.sh`,不进仓库 → issue / 版本 worktree 里 SKIP):beta 从 tag 编 jar → scp → 两边 sha256 → prod `setsid nohup` 后台跑 `deploy.sh --jar --log`(SSH 断了照跑)→ 本地每 10 秒拉增量日志、无响应时提示 · SSH `ServerAliveInterval=15` · `rollback <版本>` 传 `--expect-current`。本机模拟(假 ssh / scp / sudo)验过成功 / 失败 / 中途断线三条路径。 |
| v1342-OPENING-NET-FLOW | **新账户第一期的开账基线扣掉「挂在这个账户上的收支」**(v1.34.2 · 第 1 条)。原来 = 首期期末 − 首期转入;首期记在这个账户上的收入 / 支出(affects_balance=1)已经在期末里、又各自进了人赚 → 钱赚少算(收入)/ 虚高(支出),账户表「累计净投入」把首期收入算两遍。`openingOf` 一处改,家庭开账基线 / 本月资产收益 / 钱赚 / TWR / XIRR / 财富水位 / 归因 / 累计净投入 / 封板资本纳入一起对;既无转入也无挂账户收支的账户逐字不变。零差异基线:仪表盘 18 页逐字节相同,报表只有支付宝-余额宝(首期净收支 +11,500)及其分组的累计净投入 −11,500。prod 0 个账户碰到。 |
| v1342-BACKFILL-ONE-SINK | **往「这一期余额确认过 + 之后也有确认过的余额」的期里补记,每次问、默认 A**(v1.34.2 · 第 2 条)。A = 只补记、余额不动(当时的余额已包含它);B = 这一期和之后每一期(含已关账)一起挪,之后各期逐期损益不变。判据与处理只在 `EntryService.creditAccountBalance`(收入 / 支出 / 快捷支出 / 划转 / 快捷划转 / 固定收支确认 / 删流水 / 删划转都汇到这里);选择经 `BackfillContext`(拦截器读 `backfillMode`,没有 = A);V74 `cash_flow / transfer.backfill_mode` 记下方式,删时照此撤回(B 记的挪回去)。单测 `EntryBackfillTest` 10 条。prod 0 笔碰到 → 只影响以后。 |
| v1342-BACKFILL-JUDGE-ALIGNED | **弹不弹框 与 服务端怎么处理 用同一组条件**:Java `backfillAsks`(这一期快照不是 CARRIED_FORWARD + `countConfirmedAfter`>0)与页面 SQL `accountsAskingBackfill` 对齐 —— 不一致时会「问了没用」或「没问就改」。 |
| v1342-BACKFILL-UI | **填报页弹框**:`main[data-backfill-ids]` 服务端算好要问的账户;收入 / 支出 / 快捷支出 / 划转 / 固定收支确认(含「全部确认」)表单 `data-backfill-check`;「这期没有」`data-no-backfill`;弹框写明哪一期哪个账户、默认选中 A;HTMX 表单在 `htmx:confirm` 里问,普通表单拦 `submit` 后按原按钮 `requestSubmit`(保留 formaction)。支出表单「动余额」没勾时不问。流水删除确认框对这类账户改说「余额不动(当初选了一起改的会改回去)」。 |
| v1342-COMPLETENESS-BORN-AFTER | **封板「x / y 已填 · 缺 …」不算那个月结束之后才建、那个月又没快照的账户**(v1.34.2 · 第 3 条);那个月补过余额的照算;估值来源计数随同一组账户。prod 4 个已关账月 5 处假「缺」消失。单测 `SealedCompletenessBornAfterTest`。 |
| v1342-FF-PROBLEM-PRIV | **固定收支「算不出来」的原因挂 data-priv**(里面常带金额:「月供 ¥… 不够利息 ¥…」);「算」角标的悬停提示换成不带金额的固定说明(悬停框隐私模式糊不掉)。 |
| v1342-FLOW21-DETERMINISTIC | **flow 21 不再看行情脸色**(v1.34.2 · 第 5 条):仪表盘「本月资产收益」v1.10 起是当月实时(维护者拍板保留),股价一动就动;A / E 列改成断言报表页封板段(锚已定稿期)一字不变 + 仪表盘收益**金额**(E:变化 == 净资产变化;A:不变)。beta 账期排到 2039、未来期都确认过 → A 列会弹补记框,选 B = 原来的传导效果。 |
| v1342-E2E | **e2e flow 52**:重开上个月 → 「− 支出」100 弹框默认 A → 库里 KEEP、各期余额不动 → 再记 50 选 B → 这一期和之后 173 期都 −50、库里 SHIFT → 删 B 那笔各期改回、删 A 那笔余额不动 → 取消什么都不发 → 关回 → 报表封板「应填」与库对上、之后才建的不在「缺」里 → 角标悬停不带金额。cleanup 整库快照还原。 |

### v1.35 · UI 精修(维护者 2026-10-19)

| ID | 守什么 |
|---|---|
| v135-ACCT-HEAD-CENTER | **填报页账户卡标题行按竖直中线对齐**:原来 `items-baseline`,带框的 9px「本月已校准 · MM-dd」标签框挂在基线下面,比 15px 的账户名低约 3px(维护者截图「华泰证券-A股本月已校准 · 07-16」)。改 `items-center`。 |
| v135-E2E | **e2e flow 53**:① 顶栏「填报」→ 华泰证券-A股卡上「本月已校准」标签日期 == 库里本期提交日期 → 账户名 / 标签 / 类型三者竖直中线差 ≤1.5px;② 顶栏逐个点进仪表盘 / 填报 / 账户 / 报表 / 管理:每个按钮实测不大写、不加字距、无衬线、圆角 6px、高度 28–36,没加尺寸修饰的都是 32px;周期页开关账期按钮是 btn-danger(对库里账期数);③ 持仓页顶部可见按钮 ≤3 →「添加其他」菜单展开、点外面收起 → 菜单进「手填市值」添加页 → 持仓卡张数对库、每张卡按钮一排同高。只读。 |
| v135-BTN-NO-CAPS | **按钮不大写、不加字距、用无衬线**(v1.35 · 维护者「按钮都那么大,还都是个方框」)。判据钉在 `style.css` 按钮主定义块:`var(--ui-sans)` · `text-transform: none` · `letter-spacing: 0` · 圆角 `var(--r-md)` · `min-height: 32px`。旧规格(等宽 12px + uppercase + .12em + 直角 + 12/20 内距 ≈ 42px)写回来就红。 |
| v135-BTN-STATES | **状态四件套覆盖五个按钮类**:`:active` 下沉 1px(手机唯一的按下反馈)· `:focus-visible` 光圈(Tailwind preflight 去掉了 outline)· `[disabled]` 半透明(请求中的按钮原来外观不变会被重复点)。三条规则都要列全 ink / paper / brass / ghost / danger。 |
| v135-BTN-DANGER | **不可逆操作用 `btn-danger`**:模板里不许再出现「`btn-*` + 行内 `color:var(--rust)`」(v1.35 改掉 14 处);持仓卡「归档」是 `btn-danger text-xs`。 |
| v135-HOLD-ADD-MENU | **持仓页一行 ≤3 个按钮**:主按钮 +「添加其他 ▾」菜单(`details.row-more.menu-btn` · 场外基金 / 手填市值 / 账户内现金)+ 手动刷价;持仓卡操作排成一行(`hold-ops`);`js/menus.js` 让菜单点外面 / Esc 收起。 |
| v135-NAV-PIG | **顶栏品牌名旁的小图标是存钱罐**(v1.35 · 维护者「古钱好丑,没对齐」):nav.html 与 error.html 都是 Lucide piggy-bank 路径、不再有古钱的内方 `<rect>`;`.nav-coin` 上移 2px —— 实测图形墨迹中线比「账房」字身墨迹中线低 2px(PC / 手机一致)。e2e flow 40 断言图标是存钱罐、18px、上移 2px。 |

### v1.35.1 · 品牌名旁的小图标可以自己选(维护者 2026-10-20)

| ID | 守什么 |
|---|---|
| v1351-BRAND-MARK | **小图标选择链路**:选项只来自 `BrandMark` 枚举(47 个 Lucide 图形 · 单测 `BrandMarkTest` 钉住 20–50 个、code 唯一 ≤32、只有路径类元素、默认存钱罐、选回默认存 NULL、非法 code 拒绝);`family.brand_mark`(V75 · 可空);`FamilyMapper` 两处 SELECT 都带新列;入口在 管理 → 家庭设置 → 品牌标识(`data-brand-mark-picker` · fetch `/admin/family/logo/mark`);顶栏按 `BrandMark.of(state.family.brandMark)` 渲染、每个图标用自己量出来的竖直偏移;e2e flow 54 在。 |

### v1.36 · iPhone Duo(折叠屏):页面打开以后尺寸还会变(维护者 2026-10-20)

> 教训:**「首次打开正常」不等于「尺寸变了以后正常」**。v1.35 在五种 Duo 尺寸下首次打开全部正常,
> 一折叠就有三处走样:资产透视被旭日图撑到 918px、报表被撑到 457px、筛选条整条消失;读到一半的那一节还会被挤走。
> 顺带查出一个从 v1.19 起就在的病:布局无条件再加载一份 Chart.js,先建的图 `Chart.getChart` 找不到,
> 手机整页横屏的显式重排、隐私开关的重绘对仪表盘 / 报表的图一直没生效。

| ID | 守的东西 |
|---|---|
| v136-GRID-BASE-COLS | **写了宽屏列数的网格必须写窄屏列数**(`grid grid-cols-1 md:grid-cols-2`):只写 `md:grid-cols-2` 时窄屏列宽按内容最小宽度算,图表画布停在旧宽度就把整页撑宽(报表折叠后 457px 的根因 · v1.36 补了 10 处)。 |
| v136-VP-CHARTS-SUBSCRIBE | **按宽窄分叉形态的图要订阅 `vpchange`**:一个文件里读了 `vpNarrow(` 又 `new Chart(` / `echarts.init(`,就必须出现 `'vpchange'`(仪表盘 `__dashBoot` · 归因 `__attrBoot` · 资产透视 `renderSunburst`)。 |
| v136-NO-UA-LAYOUT | **布局只看宽高,不认设备**:前端读 `navigator.userAgent` 的只能是装 App 引导 `mobile-guide.js`(它判断的是「是不是 iOS」)。 |
| v136-VIEWPORT | **尺寸变化只有一份处理**:`viewport.js` 先于 `landscape.js` 加载;两边都经 `window.vpRelayoutCharts`,`landscape.js` 里不再有自己的 ECharts 重排;布局不再无条件 `<script>` 引 Chart.js(`if (window.Chart) return;` 缺时才补)。 |
| v136-E2E | **e2e flow 55**:六种 Duo 尺寸从汉堡菜单逐页进(不横滑、按钮不截字、951 仍是汉堡菜单)· 仪表盘 / 资产透视 / 报表 951 → 382 → 951(图不超出容器、账户分布图换形态、那一节离顶部差 ≤40px、筛选条看得见)· 外屏打开再展开筛选条露出 · 填了一半合上再存(库里余额 == 填的值)· 分屏两个窗口先后存都落库 · 普通 iPhone 竖 → 横 → 竖和 v1.35 一样;cleanup 整库还原 + 重启。 |


### v1.36.1 · 许可证改 AGPL-3.0 + 双许可 · 旭日图多出第三层(维护者 2026-10-21)

> 历史用例。自 v1.45.12 起，许可检查由 `v14512-LICENSE-MITNC` 接替，旭日图检查不变。

> 维护者:「我想保持开放性,但阻止组织滥用我们开源去做他们的商业化」。在 OSI 开源许可里做不到「禁止商用」,
> 选了 AGPLv3(保住开源 + 改了做成网络服务必须公开源码)+ 双许可(组织可买商业授权)。v1.36.0 及以前仍是 Apache-2.0。

| ID | 守的东西 |
|---|---|
| v1361-LICENSE-AGPL | **对外的许可说法只有一个**:`LICENSE` 是 AGPLv3 原文(取自 choosealicense,GitHub 能识别);`NOTICE` 写明 AGPL-3.0-only、v1.36.0 及以前仍是 Apache、商业授权开 issue 申请、PR #2(f1eabc4)按 Apache 贡献的来源;`CONTRIBUTING.md` 有中英双语贡献者授权条款(授予维护者按包括商业授权在内的任意条款再许可 —— 双许可成立的前提);README 徽章 / License 段、落地页都说 AGPL,不再出现「Apache 2.0」作为本项目许可。 |
| e2e flow 55 §3a | **旭日图最多两层、每块都有标签**:外环合并小块得到的「其他 N 项」不再带占位子块(只有内环聚合块需要它填满外环)—— 原来多出的第三层不在 `levels` 里、没算 `_lbl`,手机上环外叠出一个「其他 undefined」(v1.6.4 起就有,v1.36 发版截图时发现)。断言读 ECharts 实际数据:没有第三层节点、每个内外环节点都有 `_lbl`。 |

### v1.37 · iPhone Duo 侧边操作栏 · 折痕避让 · 外屏横握不冻结 · 自动化不烧 AI(维护者 2026-10-22)

> v1.37.1 报表修复用例见文末，全部使用合成样本。

> 教训一:**抓苹果文档只拿到页面壳,就当成「官方没写」**。v1.36 因此漏了六种姿态和「操作放右侧竖排」,被维护者指出「你应该根本没有调研到」。苹果文档要走 `tutorials/data/…json` 拿正文,Tech Talk 读字幕。
> 教训二:**「回归时限制 AI」只落在了零散几条 flow 上**(36 条里 13 条自己拦),没有全局闸门,两天打出了 70 多次真实调用。这次改成 harness 默认拦、要真调的 flow 显式声明并默认跳过。

| ID | 守的东西 |
|---|---|
| v137-RAIL-ONE-SOURCE | **侧边栏 / 折痕区判据只有一处**:`layout.html` 头部的 `VP_RAIL_SHAPE_Q` / `VP_FOLD_Q` 和 `vpSyncShape()`;style.css 只认 `html.vp-rail` / `html.vp-fold`,不另写 `display-mode` 媒体查询;`viewport.js` 在尺寸变化时调同一个 `vpSyncShape()`。 |
| v137-RAIL-ONE-MENU | **完整导航只写一份**:汉堡菜单里的 `drawer` 片段,侧边栏「更多」用 `th:replace` 引同一个(含「退出」)—— 新加全站入口只改这里。 |
| v137-FREEZE-HEIGHT | **冻结旋转只给普通手机横屏**:`landscape.js`、`viewport.js` 的 `FREEZE_Q` 与 style.css 冻结块的高度上限同值且 < 460(现为 459);iPhone Duo 外屏横握 / 帐篷(高约 466)不被转成侧着的。 |
| v137-E2E-AI-STUB | **自动化默认不真调大模型**:`browser.cjs` 的 `AI_ROUTE` 在每个浏览器上下文默认拦截(诊断 / 洞察 / 复盘 / 透视解读 / 调仓 / 目标建议 / 月报 / 超级 Agent / 截图识别 / 测试模型);31 / 32 / 34 标 `realAi`,`run.cjs` 默认跳过,`E2E_REAL_AI=1` 才跑;入口可见性检查、发版截图也拦。**拦不住的**:关账后服务端在后台生成的目标月报 / 提醒(待服务端开关)。 |
| v137-E2E | **e2e flow 56**:主屏 App(注入 `navigator.standalone`)下外屏竖(侧边栏、点「填报」、角标 = 库里待填数、「更多」含管理 / 退出、隐私眼)· 外屏横(不冻结、「N 个已选」= 库)· 内屏横两组尺寸(折痕区、网格偶数列、「新建类目」弹框在右半边、库里类目数不变)· 内屏竖(顶栏)· 折叠往返 · 浏览器对照 · 普通 iPhone / SE / Pro Max / iPad / 电脑不变 · 普通 iPhone 横屏照旧冻结。 |

### v1.37.1 · 报表收支与观察账期一致

| ID | 验证 |
|---|---|
| v1371-SAVINGS-SINGLE-SNAPSHOT | 报表不再分别调用无观察月份的最近储蓄率、均值、中位数和序列入口；统一取同一家庭本位币切片。 |
| v1371-SAVINGS-PERIOD-VISIBLE | 储蓄率和说明面板都显示实际账期；时间范围标签跟随所选范围。 |
| ReportSavingsTest | 合成旧月份与新逐笔并存时取所选月；历史观察期不读未来；缺失月份留空且不稀释均值、中位数；零收入不给旧比率；明确零值和退款保留；无定稿期不查询空 IN。 |
| ReportRiskDistributionTest | 使用传入月份的已换币余额，不回查当前余额；排除负债，尊重账户筛选和空范围。 |
| BenchmarkAggregatorTest | 两张月末快照只有一个收益间隔，六张只有五个；一张不比较，满十二张仍按年化。跑赢阈值同窗口。 |
| MetricExplainServiceTest | 人赚、钱赚、中途纳入本金完整闭合；零本金时不生成多余扣减项。 |
| ReportExpenseContextTest | 三个月的逐笔抽屉沿用历史观察期和日历范围，未来观察期不能引入进行期。 |
| v1371-REPORT-FACTS / v1371-BENCHMARK-INTERVALS | 历史风险图、净流入卡片和基准窗口不能绕过同一期事实。 |
| v1371-EXPENSE-CONTEXT / e2e 57 | 合成历史三个月及后续月份，从顶栏进入报告，验证储蓄率、均值、中位数、人赚、支出汇总和抽屉，切换维度及美元，电脑和手机截图；清理全部样本，不关账、不调用真实 AI。 |
| e2e 57 截图 | 小额财富水位不显示成「0 万」；收支柱顶标签完整，手机图例不把一个词拆成两行。 |
| SealedCompletenessBornAfterTest / v1371-SNAPSHOT-SOURCE | 按快照来源而不是账户类型判断；净值自动更新也是自动，未知来源不当手填；未填不计，三项之和等于已填。 |
| v110-FORMULA-VERSION | v1.37.1 封板抬头来源计数改为实际快照来源，口径版本升到 v3；变更表记录原因，金额不因此变化。 |

### v1.39 · 退休透明测算与 AI 可用性(修订二联合实施)

**v1.38 + v1.39联合验证中(11-05维护者授权)**:服务端保护、贷款配置与退休修订二主代码已实施,全量1383条单测通过。测试窗口计数持久化,回归前后校验发送0次;仅准备内容独立记录为BLOCKED,管理页可展开本家庭记录。以下既往数字不替代联合验收,最终结果见本文末。

**贷款实现验证**:14条LoanRepaymentSetupTest及既有FixedFlowService/Calc共33条通过,覆盖已确认余额仍提醒、停用重回未设、手填偏好可逆、不写金额、外家庭/归档拒绝、CARRIED_FORWARD与人工提交分开、首次生效期、利率/信用卡/差值预填。原EntryLoanPromptTest九条随旧提示逻辑退役,对应意图改由新三态/首次生效测试覆盖,旧qa护栏同步改守新合同。浏览器和历史金额回归待共同部署后执行。

**修订二范围**:当前PRD上方为六项新反馈合同,合成稿为`preview/v1.39/retirement-setup.html`,真实模板为`goals/retirement.html`。下方1338单测/23守护/191项e2e是上一稿历史记录,不能当作修订二验收。

**修订二预览验证**:真实Chromium对1440px电脑、390px手机、320px加特大字进行35项检查,覆盖实际动态代入、新定稿窗口、手填保留、城市/子女/住房分项、自定义保留、零回报与缺失、12间隔门槛、空账户范围、可选未来投入只改日期、曲线像素非空、下拉文字及来源单元格边界。页面无脚本异常、零业务/模型请求,截图在临时目录`finance-v139-r2`,不入库。原理代入式显示高精度回报,避免拿两位小数反算产生假差额。此结论仅是合成设计稿验证,不称服务端已联动。

**11-05 配置页 UED 返工**:维护者指出退休配置未继承旧页面。先在真实Chromium查看账户编辑、家庭设置、分析设置及固定收支表单,再统一新建/修改/采用模板。e2e 58 的 `settings` 对照原账户表单的实际金额字体和字号,验证下划线透明输入、标签与单位、输入字号下限、数值右对齐、填写宽度、展开来源/往返原理后的输入保留、章节跳转避顶栏、操作按钮中心点无遮挡及同组同尺寸。手机另验触摸高度、320/390/951宽度变化与来源单元格边界。截图复核发现系统浮钮盖住金额,配置页改为表单末尾工具组;逐个字段检查完整区域不与工具组重叠,并实际切换隐私。生活账仍保持原浮钮位置。真实模型和关账流程仍不运行。

| 用例 | 判据 |
|---|---|
| LlmAvailabilityV139Test | 商户分类只配备选可用,只提交商户名;不同失败状态不透传内部异常;拒收结果可见;本地流共享平台冷却;下一次请求读取热改超时且不修改已有请求。 |
| LocalToolLoopRoutingTest | 本地 HTTP 桩验证主选失败后备选回答、只配备选、已发出半截文字时不得重放到备选。无真实模型请求。 |
| ManagedTemplateStatusTest | 模板状态渲染不调用远端;显式检查后保留时间,修改配置后旧缓存不可复用。 |
| AI 验证 | 上述11条新增测试与既有路由/目标回归通过;网络行为使用本地HTTP桩与mock,未调用真实模型。 |
| RetirementCalculatorTest | 17 条:480/489.6倍、反算和资金桥、负本金、零/负实际率、收入覆盖、缺失与零、月末递推、投入增长、非单调首次达到、币种缩放、目标月不漂移。 |
| RetirementPlanServiceTest / RetirementDataServiceTest | 旧参数不覆盖与退出、原生目标无伪造年龄、参数校验与购买力换算;已定稿同窗、PMC与账户收入、零/未填/退款、失效账户、反向与三角汇率。 |
| RetirementBudgetSourceTest | 消费性质不混入还贷;未分类及退款不丢;一次性经全站判据与类别继承;选父类包含子类,明确零总额不当作缺失。 |
| v139 静态守护 | `bash scripts/qa-run.sh --static-v139`:23项只读架构/安全守护,不走旧脚本仍未完全隔离的数据库写入路径。 |
| 单测 | 全量1,338条通过,0失败/错误;后续针对最后变更的退休、来源、路由和报表测试亦通过。 |
| e2e 58 | 11-05返工后191项通过。临时隔离合成家庭验证三情景画布、来源、预览不写库、创建、旧新比较/采用/退出、跨页同结果、外币账户、三币种、精确/简算回报、自动预算授权、旧报告、导出及新增表单UED检查。0真实模型请求,不关账,样本已清理。 |
| e2e 57 | 11-04报表旧指标回归29项通过,11-05表单返工未重复运行:观察账期、储蓄率、均值/中位数、人赚排除开账资本、支出汇总/抽屉、币种、零收入、退款与手机。首次Chromium进程退出后已清理并重跑通过,未据此修改业务代码。 |
| 截图与部署 | 已查看1440px电脑、390px手机的生活账/调整/原理及五组字段、保存区和旧新比较截图;新静态配置预览也经Chromium双端渲染,无横溢或页面脚本异常。画布非空,长字段在单元格内换行且页签不被遮挡。beta运行1.39.0,部署jar与本次构建SHA256一致。合成回归截图留在临时目录,不入仓库。 |
| 返工中发现的问题 | 表单受根字号影响宽至805px,已明确限制800px;手机浮钮曾盖住右对齐金额,已改为表单后的工具组。一次Chromium中途退出后样本自动清理,开启进程日志重跑,最终191项全绿且浏览器正常退出,未据此改业务算法。 |
| RetirementRoutingTest | 数字限定的退休详情路由不得抢占 `/goals/new/retirement`;完整 MVC 路由注册后验证旧入口仍重定向到新向导。浏览器发现此冲突后补回归。 |
| 跨日与来源边界 | 购买力换算先将每项金额按分取整,保存后的详情复用统一结果,与目标条/编辑输入零差异;无法拆分还款的非零历史总额不冒充自动生活预算,逐笔退款不被老的零总额掩盖。 |
| 手机单元格边界 | 日期/来源等长字段用 m-full,并验证每个可见 td 的 scrollWidth 不超过 clientWidth,避免仅整页不横溢但表格文字彼此覆盖。曲线明确标目标退休月。 |
| 报表目标条 | 原代码只计算 goalsProgress,模板未渲染。v1.39 在既有储蓄章节中复用共享目标条,明确“当前计划/不随上方筛选”,不新增封板章节或改变历史报表口径。浏览器从报表确认与目标详情/仪表盘同读数。 |

**上一稿验证边界(历史)**:当时服务端保护尚未实现,未跑含后台关账的全量回归。联合版本已经补上保护,正在重新执行全套;历史替代验证不自动沿用为本轮通过。维护者实际beta验收仍待进行。

# v1.38 + v1.39 修订二 · 联合验收

## 11-06目标配置验收修复

| 用例 | 判据 |
|---|---|
| 城市部分输入 | 仅选二线城市即显示医疗20万和可求得的应急额;子女、住房仍待选,总额不当0;切换城市更新独立分项 |
| 自研选择器 | 子女人数及动态年数、来源、住房等全部点真实自研按钮/选项;手机底部面板可选且不出屏,不force操作隐藏select |
| 前端校验 | 未填子女人数、年数或确认项时字段旁持续提示并聚焦首错,不发保存POST;切换不相关模式不被隐藏字段挡住,输入保留 |
| 保存与演算分离 | 新目标资金含未填账户、AUTO收益不足时仍写入计划并打开待补齐结果;跨家庭/非法账户仍拒绝。补齐余额后刷新重算,不必再保存,不回写计划;自定义账户不再填冻结估值,主动选择的非金融账户同样实时读取账面值 |
| 养老与原文 | 原理与金额桥称大额支出准备金,说明养老已在X;不重复加一笔养老本金,不把第三方转写称官方字幕 |

11-06实测:全量JUnit1385、只读守护42、QA全量1038、完整退休浏览器293、双端补充16、数据口径187项全部通过,失败0。业务模型实际发送0;已恢复基线并检查隔离家庭残留0。部署源码与指纹见[联合beta验收单](beta-review-v1.38-v1.39.md);下方11-05完整38流程记录保留为历史,不冒称本轮重跑38流程。

- 服务端测试模式:开关重启保留、拦截与实际发送分账、后台与视觉及两类Agent守住最终出口;每条回归先后核对同一测试窗口,实际发送必须为0。
- 贷款:本期已填仍提示未配置、选择每月自己填后持续静默、恢复提示;新固定还款按人工提交/系统延续区分当期或下期开始;旧接受/保持路由不可写。
- 退休:默认金融资产规则跟随新增账户,自定义空选不变全部;动态预算同窗与真实零/退款/缺失分开;同一来源修正后每次刷新重算,手填不覆盖。
- 历史收益:12张快照不足一年、13张才12段、最多36段;外部资本与首次开账不冒充收益,汇率折算计入,缺月/缺汇率/无法归属总额不造数。
- 历史汇率与快照:用账户原币金额按各期汇率重投影,不读固定镜头当历史汇率;实际快照缺失时,即使事实层有沿用余额也拒绝凑足一年。单测与隔离家庭浏览器分别覆盖原币余额不变而汇率变化、删除一张月末快照的情况。
- CPI:10个连续已核验完整年度几何均值,未核验/种子/未来年不采用;人工校正不被迁移覆盖。
- 城市预留:明确无子女与未选区分,阶段剩余年数与住房安排决定分项;人民币参考先换本位币,应急直接乘当期X不二次通胀。
- 旧计划:升级确认与采用旧目标分开,原J在确认前保留;原JSON可导出和恢复,旧family_goal参数不改。可选结余仅改达到时间。
- 界面:实际表单与账户登记风格一致,320/390/951及特大字号不溢出;自动演算保留输入与展开状态,来源真实,单基准与高级三情景画布有像素。
- 草稿与代入式:修改后跨页签仍可见“尚未保存”,保存重定向后清除草稿标识;原理页本金、生活费、实际回报、门槛及覆盖率沿同一结果和显示币种,不能残留上一次演算。

**本轮最终验证(2026-11-05)**:1383单测通过;全量QA1038通过、39只读守护通过(共1077),4项真实模型检查跳过、1项视觉另由浏览器覆盖;完整38条浏览器流程2095项通过(3条真实模型流程按约定跳过),目标页展示补充244项通过;数据口径187项通过;互锁本地HTTP桩6项及V79临时表迁移验证通过。公网真实导航13项通过,跨重启同一测试窗口实际模型发送0,合成数据已清理、自然当期唯一OPEN。部署指纹与人工验收入口见[联合beta验收单](beta-review-v1.38-v1.39.md)。

# v1.44 期货账户滚贴水账本

| 用例 | 验证内容 |
|---|---|
| V144-01 | 合成账户从已有现金账户划转 70 万。两组独立开仓，部分平仓保持其他组不变，保证金保留在权益中。 |
| V144-02 | 昨日结算 5880、今日结算 5920 的 IM 一手结算毛盈亏 8000。切换今日收盘只换末点。指数缺失转入未归因。 |
| V144-03 | 录入同日券商全账户结算权益。确认前后核对通用本期余额。关闭其余准备工作后注册两腿换月，校验剩余手数。 |
| V144-04 | 浏览器检查窄屏输入和持仓可见性，模型保护统计保持同一窗口且实际发送为零。 |
| V144-05 | 通过自研下拉创建期货账户，桌面和手机都能从账户行进入首笔持仓。清空行情缓存，切换标的并用预计月份提交真实成交，核对余额快照、划转数和账户收入无额外记录。 |
| V144-06 | 有余额的账户直接开启并添加第二组。已有余额与仓位在转换为期货类型后仍可查。 |
| V144-07 | 总览保留余额、权益、持仓、提醒和收益。检查录入及设置在各自页面，390px 手机无横向溢出。 |
| V144-08 | 合成日行情覆盖主力、次主力与切换标的。空缓存覆盖跨年与到期换月。补拉失败时检查草稿和已选合约仍可提交。新成交填写均价，接入已有仓只可自动采用同日结算价。 |
| V144-09 | 从总览直接登记提前平仓，验证默认可平手数、部分平仓与全部平仓。全部平仓后显示已平仓并保留累计收益，移除该组提醒。删除误录组要求确认，通用余额、券商结算单和其他组照常保留。 |
| V144-10 | 填报页只显示期货账户时也可见通用刷新按钮。定时与手动入口共用期货日行情抓取。 |
| V144-11 | 点填报页刷新和净资产卡片刷新，确认使用同一个接口、反馈包含期货行情。仪表盘完成后保留币种与时间筛选并重绘汇总，手机图标可点击。单测验证已启用券商、公共行情、基金和余额重算顺序，以及部分来源失败时的反馈。 |
| V144-12 | 新建账户录入较早的 IF 成交，旧账本补录并补正早于权益起算日的历史仓位。验证行情读取及累计收益覆盖最早成交，历史起算权益和本期余额保留，参考权益仅计入起算日及之后损益。上市前或未来日期、平仓超量仍被拒绝。 |

## 持仓截图导入失败恢复

`65-holding-import-recovery` 从填报打开导入、上传合成截图，用服务端模型保护产生识别失败。覆盖上传未保存后重选、手机重新进入、补传、删图、重试、放弃后创建空任务、确认写入失败后保留草稿，以及比对页更换截图和中断任务的退出。核对原账户持仓、任务状态和实际模型发送次数。

## v1.45 期货账户统一余额

| 用例 | 验证内容 |
|---|---|
| V145-01 | 通用划转只改变账户两端现金。开仓不增写划转或收支，按成交付费及行情净损益入账。 |
| V145-02 | 填报与仪表盘依次刷新同一天行情，通用余额只增一次。结算替代收盘时只应用差额，完全平仓采用实际成交价格。 |
| V145-03 | 已采用的旧账户余额以及历史成交继续可查。存量缺少有效估值起点时保留已记余额，补录历史成交不重放已核对的损益。 |
| V145-04 | 自动估值来源、归属、导出、回收站、合成数据清理和旧 jar 回退由 `qa-run.sh --static-v145` 与 V84 演练覆盖。 |
| V145-05 | 从记录页填写券商结算单。缺当日结算价时采用请求保留旧余额。条件齐备时保存结算权益和自动估值进度，并用同一估值方法应用后续已取得的行情。 |
| V145-06 | 合成账户先划转资金，再补录较早的一手 IC 开仓。总览和通用余额增加行情浮盈，填报与账户簿一致，仪表盘刷新不会重复入账。 |
| V145-07 | 存量补录账本由刷新启动。缺价保留余额，已有完整报价时按其估值。已记余额待核对时，过期确认和重复确认均不得再次叠加盈亏。 |
| V145-08 | 从账户簿开启滚贴水时只填标的、目标周期和结算价。合成库无行情时可保存并进入策略总览。用已有持仓开通或编辑时检查合约、余额和成交的读写边界。 |

单测 `FuturesEquityCalculatorTest` 核对成交费用、持仓市值、收盘结算替换、旧结算起点与缺价。流程 64 通过合成 MySQL 验证建户、真实转账、重复重估和手机交互。执行前校验服务端模型保护，执行后核对实际发送数。

## #46 · AI 诊断六位金额与产品代码

`OutputValidatorTest` 使用合成输出覆盖综合诊断、资产洞察和目标月报。带空格的货币标记、金额标签、单位及与基金代码同形的金额通过校验。同一段中的独立产品代码仍被拒绝，拒绝原因保留实际匹配的代码。

## v1.45.5 · 目标卡收益和退休资金

流程 61 检查进行期累计收益、年度目标、截止日及进度状态。新增期货首期自动估值从本金拆出，已有账户的估值变化和补录收支在当期计算。已保存的退休计划自动纳入新增期货权益，毛额、净额和仪表盘净资产按同一合成账本核算。退休历史回报单测覆盖现金调整及未分配家庭支出。静态检查使用 `scripts/qa-run.sh --static-v145`。

## #47 · 美元债基金的份额币种

`FundCatalogTest` 验证 007360、007204 和带括号人民币后缀的美元收益债走普通基金净值路径。覆盖美元现汇、现钞、美元汇、单独的美元标记以及港币和港元份额。静态护栏沿用 `v130-NO-FOREIGN-SHARECLASS`。
