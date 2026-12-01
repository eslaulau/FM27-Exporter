# 研发路线

> ## 强制边界（最高优先级，不得绕过）
> **它能否帮助证明某项战术参数如何影响比赛胜负？不能，就不做。**
>
> 这是所有研发、逆向、代码修改、实验、分析和文档工作的强制准入条件，不是建议。
> 开始任何工作前，必须明确指出：研究的是哪一项阵型/TI/PI/角色/职责参数，以及本工作将补齐证据链中的哪一环。
> **如果不能明确说明，或证据链关联不直接，立即停止当前分支，不启动、不扩展、不以“可能有用”为理由保留。**
> 停止当前无效分支不等于停止整个项目；存在其他直接相关的合格方向时必须继续推进。

所有任务必须通过唯一准入标准：能否直接帮助确认阵型、TI、PI、角色/职责如何影响 FM27 比赛胜负计算？不能则不做。

唯一证据链：

**战术参数 → 原生引擎计算 → 实际行为/比赛事件 → 正式进球/失球 → 比赛胜负。**

## 1. 从既有生成器参数出发
- [ ] 直接复用 fm-ta 生成的 IP/OOP 阵型、角色/职责、TI、PI，不重建生成器或参数目录。
- [ ] 每项研究先写明具体参数/参数组合，以及要补齐的因果链环节。
- [ ] 从已知写入路径追到实际原生决策/计算消费者，确认读取字段、条件、数据来源和计算结果，排除纯搬运、缓存及候选评分路径。
- [ ] 同一批优先组织 3–5 个彼此关联的研究目标；证据充分时可扩展到 6–10 个。数量不是硬指标，不得凑数。

## 2. 验证对应的实际比赛行为
- [ ] 按参数机制选择观察点：跑位/站位参数追踪相应移动行为；压迫、传球、射门、防守等参数追踪各自动作决策、执行及相关比赛事件。
- [ ] **不把“实际位置提交”设为所有参数的必经步骤**；只有研究参数确实涉及位置/移动时才追踪位置更新。
- [ ] 区分候选生成、候选评分、动作选择、动作执行和事件结果；前几层不能自动等同于后续层。
- [ ] 不把 XG、射门区域门控、事件统计、缓存或通知队列当作正式进球/比分写入。

## 3. 验证正式结果与胜负影响
- [ ] 追踪正式进球、失球、比分及赛果的权威结果来源，确认数据写入/更新语义。
- [ ] **禁止单变量比赛测试。** 不安排只改变一个 TI、PI、角色、职责或阵型参数的比赛测试。
- [ ] 需要验证赛果时，使用与研究机制相符的多参数战术组合、批量样本和重复比较；记录版本、阵容、对手、主客场、比赛条件及随机性等混杂因素。
- [ ] 静态数据流、行为/事件证据与批量赛果证据分别标注；不能排除混杂因素或无法建立可靠归因时，结论必须保持“假设/未验证”。
- [ ] 只有可复核的引擎数据流与足够的重复赛果证据相互支持，才可标记为已验证。

## 4. 连续执行与进度继承
- [ ] 每轮先读取 AI_CONTEXT.md、PROJECT_STATUS.md、CHAT_HANDOFF.md，并检查最新 commit、相关报告、Artifacts 和 Actions Runs。
- [ ] 按已完成、进行中、失败、停止、待研究分类；复用现有产物，不重复已完成扫描。
- [ ] 当前研究分支不合格时只停止该分支，自动切换到下一个满足准入标准的方向；不得把分支停止等同于项目停止。
- [ ] 遇到可修复的脚本、解析或工作流错误，先定位并修复/重试；只有真实权限或技术障碍才升级说明。
- [ ] 每批完成后更新研究报告和 CHAT_HANDOFF.md，记录新增证据、证据等级、停止理由、未解决缺口和下一批明确目标。
- [ ] 不把重复读取、重复扫描、重复报告或任务数量计为研发进展。

## 停止规则
任何无法连接到具体战术输入及其实际行为、比赛事件或正式结果的底层函数、空间/物理通用路径、平台功能、工具扩建或无关系统分析，立即停止当前分支。若存在其他合格方向，继续项目；若确实没有合格方向，才说明阻塞原因及所需的不可替代资料。


## 2026-11-30 接续：PI31 OOP carrier 字段边界
- 当前战术参数：凶狠铲抢 PI option ID 31（类别13：铲抢）。
- 已确认 one-hot 写入算法产生 `1ULL << 31`，以及 `0x180103A10` 将 OOP source record `+0x40` qword 复制到 MATCH_PLAYER `+0x1390`；`0x180027B90` 返回指针尚未核验，不能将 bit31 与 `+0x1390` 宣称为完全闭合。
- 下一步：反编译 `0x180027B90`；扫描 MATCH_PLAYER `+0x1390` 的 bit31 reader；只在命中直接 PI31 消费者后继续铲抢执行、球权/犯规事件与正式比分。没有 reader 则停止该分支。禁止单变量比赛测试，不修改 FMF。


## 2026-11-30 最新执行批次：PI31 reader 定向扫描
- 研究输入：凶狠铲抢 PI31；目标证据环：OOP bitset accessor → MATCH_PLAYER `+0x1390` 精确 reader → 铲抢决策/执行。
- 已将 `0x180027B90` 加入 Ghidra seeds，并在 `.github/workflows/fm27-instruction-option-tables.yml` 中新增 `+0x1390` 原生字段 xref 扫描，动态反编译命中的 reader。提交：`5647e8bdc875a81487e4d9c0b248e5e295120694`；Run [46361681621](https://github.com/eslaulau/FM27-Exporter/actions/runs/46361681621) 已触发，尚在运行。
- 待 Run 完成后核验 artifact：bitset helper 的返回地址是否等于 source slot 的 `+0x40`；`MATCH_PLAYER+0x1390` 读取是否包含 bit31 检查；reader 是否属于真实铲抢行为决策而非角色镜像、缓存或通用状态搬运。
- 没有直接 reader 时停止 PI31 分支，不把字段 xref 数量当作进展，转向其他具名战术参数。禁止单变量比赛测试，不修改 FMF。


## 2026-11-30 PI31 carrier 纠错（优先级高于此前 +0x1390 假设）
- 新增反编译 `0x180027B90`（Run 46361681621 / Artifact 15351185820）：它在三指针动态数组中按首 qword key 查找/插入 0x18 字节记录，并返回记录 `+0x08` 的位集 qword 地址；不是固定偏移 accessor。
- `0x1828BDF20` 在 OOP option-specific 路径中调用该 helper，并对返回 qword 执行 `1ULL << option_id`；PI31 写入动态记录 bit31（`0x80000000`）。
- `0x180103A10` 将 OOP source record 的 24-byte 动态 option record 数组复制到 MATCH_PLAYER `+0x13A0` 起始描述符，并复制一份镜像到 `+0x1358`；数组记录步长 `0x18`。`param_3[8]` 另行复制到 `+0x13D8/+0x1390` 并派生 OOP compact role/duty，因此 **`+0x1390` 是 OOP flags/role 镜像，不是 PI31 bitset carrier**。先前 +0x1390 载体假设已正式撤销。
- Run 46361681621 的 `+0x1390` 扫描有 126 个引用，但不构成 PI31 reader 证据；该次动态 seeds 因字面量换行转义错误未成功反编译 readers，已修复脚本。修复后的 workflow 改为扫描 `+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368` 的 READ xrefs，并只将读取函数加入 Ghidra seeds。
- 修复 workflow 提交 `db333c58edef4581c96ac33db93123bd1037f61c`；Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 待完成。尚未证明直接 PI31 reader、实际铲抢、球权/犯规/牌或正式比分。下一步按新 artifact 筛选动态数组 READ 消费者，必须确认 MATCH_PLAYER 对象来源、24-byte 记录访问和 bit31 检查。无单变量测试，无 FMF 修改。

## 2026-11-30 PI31 分支停止与切换条件
- Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 成功，Artifact `15351317221`；详见 [PI31 DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。
- 定向扫描覆盖主动态数组 `+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368`。230 个候选函数全部解码；未发现可确认的 PI31 bit31 专用 reader。主要命中为数组复制、对象关联、缓存/栈数据或清理路径。
- 按停止规则关闭 PI31 当前分支；不继续泛化字段扫描，不追铲抢事件链，不安排单变量比赛测试。
- 下一批准入：从 fm-ta 已有目录选择一个不同的具名 PI/TI，必须先确认 option ID、IP/OOP 阶段、角色/位置适用范围及对应动作（传球/传中/射门/防守）映射，再从写入点追真实 reader 与动作执行消费者。映射不清楚时先做最小范围映射核验，不启动宽泛原生扫描。

## 2026-11-30 下一参数切换：IP「减少射门」PI19
- PI31 分支已停止，详见 [TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。
- 新研究参数：IP 球员指令组 ID 6「射门」中的 option ID 19「减少射门」（SHOOTING / SHOOT_LESS_OFTEN）；option ID 18 是「更多射门」。映射来自 fm-ta `catalog.json`（fm-ta main commit `cbb3a0fff0f52b49065723ee777b96acd39671ac`），本轮未修改 fm-ta。
- `0x180103A10` 显示 IP 动态 option 数组主描述符位于 MATCH_PLAYER IP 0x18-byte option-record vector begin/end/capacity `+0x12C8/+0x12D0/+0x12D8`，镜像 `+0x1280/+0x1288/+0x1290`；`+0x12A0/+0x12A8/+0x12B0` 是独立的 0x10-byte-stride vector；与 OOP PI31 的 `+0x13A0/+0x1358` 数组分开。
- `0x1828BD9C0` / `0x1828BEA20` 调用 `0x180093920`；该 helper 作为 IP option record accessor 候选，实际语义待反编译核验。
- 新报告：[IPShootLessPI19_ReaderTraceEntry](../reverse-engineering/FM27_27.1.1_IPShootLessPI19_ReaderTraceEntry_20261130.md)。新 workflow 提交 `d7342664e7806c8b8c13f8196f61eb69837b1166`；Run [46364588791](https://github.com/eslaulau/FM27-Exporter/actions/runs/46364588791) 正在执行 Ghidra 反编译，扫描 IP 数组字段并加入 READ xref 函数 seeds。待 artifact 后判断是否进入真实射门决策/执行；不把写入或候选评分视为射门行为证据。
- 无单变量比赛测试，无 FMF 修改。


## 2026-11-30 PI19 结构纠错
- Run 46364588791 Artifact 15352910473 反编译确认：0x180093920 在 0x18-byte 动态记录中按首 qword key 查找，并返回第二 qword bitset 地址；PI19 option ID 19 对应 bit 19。
- 0x180103A10 的真实 IP option-record vector 为 begin/end/capacity +0x12C0/+0x12C8/+0x12D0，镜像 +0x1278/+0x1280/+0x1288。
- 旧 +0x12A0/+0x12A8/+0x12B0 是另一条 0x10-byte-stride vector，不是 PI option-record vector；Run 46341288092 的负向交集不能关闭 PI19。
- 已提交修正扫描器与 workflow：a63cb8bf28e1d10e70497803c6733b33d9fd2f0d、7483d120741bbda760a1b4009832686947a16d99。新扫描覆盖正确 begin/end/capacity 字段、READ+WRITE 和动态 reader callgraph。
- 尚未确认 bit19 的行为 reader、实际射门执行或正式比分影响；继续核验新 workflow artifact，不做单变量比赛测试，不修改 FMF。


## 2026-11-30 descriptor-base correction (supersedes the immediately preceding offset note)

Re-reading the assignment and subsequent mirror-copy in 0x180103A10 shows that the generic vector-copy helper is called with the address of the vector begin pointer, and the mirror source is read back from that same field. The correct 0x18-byte option-record descriptors are therefore:
- Primary: begin +0x12C8, end +0x12D0, capacity +0x12D8.
- Mirror: begin +0x1280, end +0x1288, capacity +0x1290.
- +0x12C0 and +0x1278 are the adjacent scalar metadata/key fields copied from *param_2; they are not vector begin pointers.
- +0x12A0/+0x12A8/+0x12B0 remains a separate 0x10-byte-stride vector; it is not the 0x18-byte PI option-record array.
The original Run 46364588791 scan offsets for the primary/mirror option-record descriptors were therefore the right descriptor fields, though it also scanned the implicit +0x6D90 default and did not feed dynamic readers into callgraph targets. The workflow commit 7483d120741bbda760a1b4009832686947a16d99 changed the offsets to +0x12C0/+0x12D0 and +0x1278/+0x1288, which is an interim mistake. Run 46366721968 is allowed to finish to recover the new 0x180104010 helper decompilation, but its xref results must not be treated as the final reader set. After it finishes, restore scans to +0x12C8/+0x12D0/+0x12D8 and +0x1280/+0x1288/+0x1290, retaining the READ+WRITE and dynamic-callgraph improvements.


## 2026-11-30 corrected workflow #9 — descriptor offsets restored and direct callers seeded

- Superseding workflow commit: 4d9b491ea8bf3d028f06820c28d83a380888f385. Run [46367696015](https://github.com/eslaulau/FM27-Exporter/actions/runs/46367696015) has been queued.
- Restored the correct primary/mirror 0x18-byte option-record descriptor offsets: +0x12C8/+0x12D0/+0x12D8 and +0x1280/+0x1288/+0x1290. Kept the scanner fix (explicit offsets do not add +0x6D90), READ+WRITE filtering, helper seed 0x180104010, and dynamic reader callgraph targets.
- Added the direct callers of 0x180093920 as Ghidra seeds and callgraph targets: 0x18016EDB0, 0x1828BE450, 0x1828BF080, 0x1848245C0, 0x18484B500, 0x18484EDB0, 0x18492ED70, 0x184991EE0. Existing 0x1848443C0 remains the PI34 structural positive control.
- Run 46366721968 used the interim shifted offsets and is superseded; do not use its descriptor xref set as the final PI19 reader set. Its artifact is not needed for this corrected pass.
- Next: complete Ghidra, inspect 0x180104010 and all accessor callers, identify bit19 readers, then trace the matching caller to shot decision/handler/action. No actual shooting/score effect is claimed yet.


## 2026-11-30 PI19 direct accessor callsite audit

Existing callgraph evidence identifies 11 direct callers / 30 call sites to 0x180093920. 0x1848443C0 is a confirmed dynamic option-bit reader for PI34 (bit34 / option 0x22), serving only as a structural positive control. Eight other direct callers have been added as Ghidra seeds in Run 46367696015; their semantics and any PI19 bit19 check remain unconfirmed. Run 46367696015 is currently at Ghidra decompilation, with no artifact yet. Do not infer PI19 shooting effects from the PI34 control.


## 2026-11-30 Ghidra function-body validation issue found in prior artifact

Review of the actual Run 46364588791 decompilation text shows 149 requested seeds: 148 report `BODY_BYTES=1`, one reports 2687. The 146 successful decompilations and their C output are useful for semantic inspection, but the current script's `getFunctionContaining()` / `createFunction(address, null)` path under `-noanalysis` can leave the Ghidra Function body limited to the first instruction. Therefore `BODY_BYTES=1` must not be interpreted as a true native function length, and a decompiler's apparent control-flow output is not sufficient to validate exact function boundaries. This is a tooling validation defect to fix before accepting new caller bodies as fully bounded evidence.

Ghidra's Function API supports `setBody(AddressSetView)` and FunctionManager supports `createFunction(name, entryPoint, body, source)`. Next instrumentation fix should use the PE x64 Exception Directory (.pdata) runtime-function begin/end ranges to create/replace each seed function body with its exact `[begin, end)` range, disassemble that full range, and emit `ENTRY`, `BODY_START`, `BODY_END`, and `BODY_BYTES` as `end-begin`. Verify no overlapping bodies and preserve per-function decompile timeout/error records. Do not discard the old decompilation results; treat them as provisional until body ranges are validated.


## 2026-11-30 parallel exact-body validation run

- Added `scripts/engine_analysis/extract_native_runtime_function_ranges.py` (commit `6ef9be44555fb6770dd3399aa1ed017a5e8652ca`) to resolve requested VAs against the PE x64 Exception Directory and emit exact `.pdata` `[begin,end)` function ranges.
- Added `scripts/ghidra/CreateAndDecompileNativeSeedsWithRanges.java` (commits `585fea8389c9ba955579889b942ced461c72865f` and null-result guard `77133852fbe4f4af9e55a9a8ad631e5e38102fc4`) to disassemble within the exact range, set the Ghidra Function body explicitly, verify body byte count, then decompile.
- Added independent workflow `.github/workflows/fm27-pi19-accessor-bounded.yml` (commit `9eaf56dd3f418a620a7ac72c8cdf5b96082f739c`), Run [46368887946](https://github.com/eslaulau/FM27-Exporter/actions/runs/46368887946). Native package validation and exact `.pdata` range resolution for all 13 requested seeds completed successfully; step 6 (bounded Ghidra decompilation) is in progress. Artifact not yet available.
- This parallel run targets the 11 direct callers of `0x180093920`, plus the accessor and `0x180104010`. It runs in a separate concurrency group and does not cancel the broader corrected Run 46367696015.
- Broader Run [46367696015](https://github.com/eslaulau/FM27-Exporter/actions/runs/46367696015) has completed step 6 (decompilation) and is now running step 7 (direct-call graph); artifact not yet uploaded. It contains the corrected descriptor scan and the expanded caller seeds.
- No PI19 bit19 behavior reader, shot action execution, or score effect is confirmed yet. Next inspect both artifacts, prioritize the bounded direct-caller decompilation, and reject any function whose exact body-size check fails.


## 2026-11-30 PI19 status after corrected scan and bounded decompilation

- Broad corrected Run 46367696015 completed success, Artifact `15353816172`: correct six descriptor offsets, 237 candidate functions, 710 operands, 104 dynamic reader seeds; Ghidra 146 success / 3 failures. Its callgraph and expanded direct callers are available, but its function body boundaries are not trusted.
- Bounded Run 46368887946 completed success, Artifact `15353347900`: all 13 `.pdata` ranges resolved exactly; all 13 Ghidra functions decompiled with body bytes matching exact `.pdata` size. Sizes are recorded in the PI19 research report.
- New confirmed PI19 read: `0x1828BF080` enumerates dynamic option bitset bits, identifies bit19/option ID 19, calls `0x18484F0E0`, and clears bit19 if validator rejects it. `0x18484B500` performs similar generic bit enumeration/cleanup and reaches option ID 19. This confirms a generic validator/normalizer reader, **not** shot behavior.
- `0x1848245C0`'s `>>0x13` tests are on another 32-bit field, not proven PI record bit19. `0x1848443C0` remains PI34 only.
- Added `0x18484F0E0` to the bounded workflow in commit `947dec2f2fa17781ef14916cf65ae805fa90f1ff`; its next run should classify validator semantics. Next: inspect helper and callers; then trace only a proven behavior reader to shot decision/handler/execution. No score or match-result claim.


## 2026-11-30 latest PI19 validator and xref-quality disposition

- Run 46369445220 success; Artifact 15354116800. Exact `.pdata` range and bounded decompilation succeeded for 14 functions including `0x18484F0E0` (5,675 bytes).
- `0x18484F0E0` explicitly switches on option ID `0x13` (PI19) and validates player/team/match context; it returns whether the option is eligible. `0x1828BF080` uses that result to clear PI19 if rejected. This is confirmed generic eligibility/normalization, not shot behavior.
- Validator callgraph: 12 callers / 40 callsites; addresses and counts are in the research report. Next bounded batch should decompile these callers and classify their roles; only continue if any caller crosses into a true shot/action path.
- Xref audit: 450/710 offset references use RBP/RSP stack bases; only 260 are non-stack, and object identity remains unproven for those. Do not treat raw displacement matches or 104 dynamic seeds as semantic readers. Add stack-base exclusion to scanner later.


## 2026-11-30 branch switch: PI19 stopped, PI41 opened

- PI19 closed: exact-body Run 46370189750 decompiled all 25 seeds successfully. The 12 direct callers of validator `0x18484F0E0` are option validation/compatibility, normalization, option-bit lookup, or settings helpers; no shot/action/score consumer found. PI19's confirmed read is eligibility/cleanup only; do not expand validator callers further without an independent action lead.
- New lead: PI41 `攻击前区` (player instruction group 16, option/bit 41, mask `0x20000000000`) is read in exact-body function `0x1848245C0`; when set it writes internal code `0x29` to a per-player record at `lVar34+0x2C`. PI42 `后插上` maps to `0x2A` in the same function.
- Existing Run #31 documents handler `0x18000CAE0` for code `0x29`, but the same-record lineage from `0x1848245C0`'s `+0x2C` output to the dispatcher is not yet proven.
- First PI41 run 46370714334 failed exact-range validation because `0x18000CAE0` has no `.pdata` entry; that handler is already covered by Run #31 and was removed from the new exact-range batch.
- Corrected PI41 Run 46370938876 is in progress. It includes caller `0x1847DD490`, PI41 reader `0x1848245C0`, coordinator/candidate producer/scorer, dispatcher and downstream processor. Next: close `+0x2C` output record lineage and prove or reject connection to action code 0x29.


## 2026-11-30 PI41 record layout clarification

- `0x1847DD490` exact body 2,219 bytes clears `param_1+0x2D0` for `0x488` bytes, then calls `0x1848245C0(param_1,param_2)`.
- `0x1848245C0` writes two side blocks (`side * 0x244`), each containing per-player slot records with stride `0x34`; PI-derived code is at `slot+0x2C`. Bit41 -> `0x29`; bit42 -> `0x2A`.
- Run 46370938876 Ghidra decompiled the relevant functions, but the callgraph step failed because a shell comment was accidentally included inside the seed heredoc and parsed as a Ghidra VA. Corrected Run 46371415122 removes the comment and asks the direct-callgraph scanner for callers of both `0x1848245C0` and `0x1847DD490`.
- Next: identify the caller that consumes the two-side 0x488 buffer and trace its slot+0x2C reads into action candidate or movement handlers. Do not equate code 0x29 values until same-record lineage is proven.


## 2026-11-30 PI41 caller chain update

- Run 46371415122 success; Artifact 15354093984. All 13 exact-body seeds passed `.pdata` validation.
- Direct call graph: `0x1848245C0` ← `0x1847DD490` (callsite `0x1847DDB8F`); `0x1847DD490` ← `0x1847D3650` (`0x1847D42DF`) and `0x1847D6F60` (`0x1847D774D`).
- `0x1847DD490` initializes the `param_1+0x2D0` 0x488-byte buffer and calls `0x1848245C0` to fill it.
- `0x184731980` calls both `0x180007760` and `0x18000CAE0` on different branches, but no pointer/dataflow link from PI41's slot+0x2C output to either action path is proven.
- Run 46371808480 is the next exact-body batch: it adds `0x1847D3650` and `0x1847D6F60`, and scans their direct callers. Continue tracing the buffer consumers, not just equal numeric code 0x29 values.


## 2026-11-30 PI41 buffer consumers identified

- Run 46371808480 success; Artifact 15354394125; 15/15 exact `.pdata` bodies decompiled.
- `0x1847D3650` calls `0x1847DD490` to build the 0x488 buffer, then immediately calls `0x184993340(lVar23, auStack_7CC)` with that same buffer. Prioritize `0x184993340` as the direct post-builder consumer.
- `0x1847D6F60` calls the same builder, then `0x1847E2780`, copies side blocks to persistent `lVar29+0x8C0/+0xB04`, and calls `0x1847DDD40`/other state update helpers. Treat as a separate cache/update branch until proven behavioral.
- The two builder callers have higher-level callers `0x180053380`, `0x18007EB10`, `0x1800945C0`, `0x1842D3910`, `0x1847C58C0`.
- Run 46372370980 adds `0x184993340`, `0x1847E2780`, `0x1847DDD40`, `0x1847D9AA0`, `0x1847D82E0`, `0x1847D85E0` as exact-body seeds. Next: inspect slot+0x2C reads in `0x184993340` and determine whether code 0x29 reaches an action candidate/handler.


## 2026-11-30 PI41 cache-copy boundary and next orchestration seeds

- Run 46372370980 success; Artifact 15354683324; all 21 `.pdata` seeds passed exact body-size validation.
- `0x184993340` is a cache/persistence copier: copies the 0x488 PI41 buffer from `param_2+0x2D0` into `param_1+0x438`, `+0x8C0`, `+0xB04`; no slot+0x2C behavior read. `0x1847E2780` is a reset/initializer. Do not call these action consumers.
- `0x1847D6F60` also resets and persists two side blocks, then calls `0x1847DDD40`; no direct PI41 slot read confirmed in that function.
- Next Run 46372905890 adds `0x1847C58C0` (caller/orchestrator of both `0x1847D3650` and `0x1847D6F60`) and `0x1847D0E10` (caller of `0x1847DDD40`) to trace upstream/downstream consumers. PI41 still stops at a confirmed internal-code write plus cache copies; actual action path remains open.


## 2026-11-30 PI41 persistent-state lineage and next consumers

- Run 46372905890 success; Artifact 15354594628; 23/23 exact `.pdata` functions.
- `0x1847D3650` and `0x1847D6F60` both use the persistent state object `*(MATCH_CONTEXT+0x15580)`. `0x184993340` copies the PI41 buffer into object offsets `+0x438`, `+0x8C0`, `+0xB04`; these are cache writes, not action reads.
- `0x1847C58C0` orchestrates calls to `0x1847D3650`, `0x1847D6F60`, and `0x1847D0E10`. It also calls `0x1847C82C0`, `0x1847C8120`, `0x1847D6D10`, `0x1847C8EB0`, `0x1847CBE50`, `0x1847C9600`; none yet classified for PI41 slot consumption.
- Run 46373433207 adds those six state/update callees as exact-body seeds and caller targets. Next: inspect for reads of persistent object `+0x438/+0x8C0/+0xB04`, especially slot `+0x2C`, and follow code 0x29 to an action/candidate consumer.


## 2026-11-30 PI41 persistent-state reader audit checkpoint

- Run [46373433207](https://github.com/eslaulau/FM27-Exporter/actions/runs/46373433207) success; Artifact `15355353083`; 29/29 requested `.pdata` ranges resolved, 29 Ghidra decompilations succeeded, 0 failed, exact body sizes matched.
- Inspected the six orchestration/state callees added in this batch: `0x1847C82C0`, `0x1847C8120`, `0x1847C8EB0`, `0x1847CBE50`, `0x1847C9600`, `0x1847D6D10` (plus `0x1847D0E10`). They do not establish a read of the PI41 side-buffer slot `+0x2C` or pointer lineage from persistent state object `*(MATCH_CONTEXT+0x15580)`; treat them as timeline/spatial/event/state orchestration, not PI41 behavior consumers.
- Detailed disposition: [PI41 PersistentStateConsumerBoundary Run46373433207](../reverse-engineering/FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md).
- Precision improvement: scanner `scan_native_field_offset_refs.py` now supports repeatable `--exclude-base`; commit `215f118081d55f09d7c24c3ac1bbd84c7c3d8486`. This removes RBP/RSP stack-relative false positives from focused field scans.
- New workflow `.github/workflows/fm27-pi41-state-readers.yml` committed as `da68b00174c5d24872ece658ea0e0c6ed71d232b`. It scans only persistent-state offsets `+0x438/+0x8C0/+0xB04`, keeps READ/READ+WRITE refs whose memory base is not RBP/RSP, then requires exact `.pdata` bodies before Ghidra decompilation. Await its artifact; displacement hits alone are not semantic readers.
- PI41 remains open only for this precise persistent-state reader check. No live action, match event, formal goal/score or win/loss effect is claimed. No single-variable test; no FMF changes.


## 2026-11-30 PI41 exact code-byte reader scan correction

- Rechecked the PI41 buffer geometry against the actual builder/copy decompilations: each player slot is `0x34` bytes and the PI-derived code is at slot `+0x2C`. Scanning only enclosing state block starts `+0x8C0/+0xB04` was too coarse to prove code-byte reads.
- Correct object-relative code-byte offsets are `+0x464`, `+0x6A8`, `+0x8EC`, and `+0xB30` (combined `+0x438` block's two sides plus the two separately persisted side blocks).
- Updated `.github/workflows/fm27-pi41-state-readers.yml` to scan these four exact displacements, exclude RBP/RSP stack operands, include all candidate reader functions up to a 120-seed safety limit, and require exact `.pdata` ranges/full-body Ghidra validation. Workflow path alignment was corrected in follow-up commit.
- Relevant commits: scanner stack-base exclusion `215f118081d55f09d7c24c3ac1bbd84c7c3d8486`; exact code-slot scan `a59591724580eccb5a94b01f15a6cde1bf9416dc`; workflow path alignment `5c78fbf18da4a7ad65d45906775247331cf0250f`; report correction `4805603610e74a2d1763a7ec9bf9f0f6f84ab2a0`.
- The new workflow is expected to run from the workflow-file pushes; artifact is not yet verified. Do not call a displacement hit a semantic reader until the base pointer is proven to derive from the same persistent object and the same side/player slot.
- Prior PI41 action trace Artifact `15355353083` was downloaded and its exact `.pdata` summary rechecked: 29/29 exact entries, 29 bounded Ghidra bodies, zero decompile failures. No actual action/goal/score effect is established.


## 2026-11-30 state-pointer reader scan and parallel vector research

- Side-block offset scan `+0x8C0/+0xB04` (non-stack) found 54 candidates; exact-body review shows offset collisions with unrelated structures. No new PI41 behavior reader confirmed.
- Code-slot offset scan `+0x464/+0x6A8/+0x8EC/+0xB30` found 159 candidates and hit the bounded pass limit; do not use as semantic evidence.
- Run 46375389870 scans the exact `MATCH_CONTEXT+0x15580` pointer field, found 19 non-stack reader functions / 31 references, and is now in Ghidra step 6. Inspect these for the same persistent state object and slot+0x2C reads.
- Parallel movement-vector/parent workflows Runs 46374038894/46374038876/46374038721 completed (Artifacts 15356240925/15356325603/15355866811). Their vector candidates are supporting context only. The apparent bit41 mask in 0x1847AD440 was a substring false positive (larger bit49 mask); not PI41 evidence.
- Parent trace confirms 0x1847C5350 → 0x1847C58C0; still no PI41 code-slot behavior consumer.


## 2026-11-30 latest native-engine checkpoint (supersedes earlier PI41 pending wording)

### PI41 disposition corrected from completed artifact

- Run `46375389870` completed successfully. The exact `MATCH_CONTEXT+0x15580` scan has 31 references and 12 actual reader functions; 20 total seeds resolved to exact .pdata ranges and decompiled 20/20.
- The earlier status line saying “19 non-stack reader functions” was an intermediate candidate count, not the verified final reader count. Use 12 readers from the final Artifact `15356287329`.
- No inspected function reads PI41 slot byte `+0x2C` as behavior input. `0x184959400` enumerates side/slot addresses for candidate identity/tie-break handling; `0x1848C7810` reads spatial scalars; `0x18492A2B0` is a separate role-conditioned position-candidate path.
- Stop broad PI41 scans unless a new data-flow lead appears. No action dispatch, actual movement, formal event, goal, score, or result effect has been proven for PI41.

### Role-conditioned position candidates and spatial output

- Run `46376310628`: 40/40 exact .pdata ranges and 40/40 Ghidra decompilations.
- `0x180BC560` (actual VA `0x1800BC560`) calls `0x18492A2B0` twice and copies successful candidate XY into caller-provided output. `0x18492A2B0` branches on IP role IDs: `0x21=FreeRole`, `0x0F=CentreForward`, selecting distinct spatial coefficients. This is a candidate output, not a movement commit.
- Run `46377176506`: 38/38 exact .pdata ranges and 38/38 decompilations.
- `0x1800A9E10` is a spatial descriptor builder (candidate/reference XY, side data, boundary, distance, direction sector), not a player-position writer.
- `0x1848B68D0` calls `0x1800CBBF0`, `0x1800A9E10`, `0x1800AA080`, and `0x1800CBED0`. The `0x1800CBBF0` branch uses `0x184959400` to generate a candidate coordinate, then builds a descriptor with `0x1800A9E10`.
- `0x1800AFA30` is an upstream spatial-target coordinator: calls `0x1848B68D0`, conditionally calls `0x1800B73D0` and `0x1801302F0`, and finally writes four floats to caller-provided `param_6[0..3]`. The receiving caller and actual movement/action commit are still unproven.
- Run `46377861799` / workflow `.github/workflows/fm27-spatial-target-output-commit-trace.yml` is the current next trace. It targets `0x1800B73D0`, `0x1801302F0`, `0x1800AA080`, `0x1800CBED0`, `0x1800AFA30` and related callers.

Detailed evidence:
- [PI41 persistent-state boundary](../reverse-engineering/FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md)
- [Position candidate output parents](../reverse-engineering/FM27_27.1.1_PositionCandidateOutputParents_Run46376310628_20261130.md)
- [Position candidate descriptor/commit trace](../reverse-engineering/FM27_27.1.1_PositionCandidateCommitTrace_Run46377176506_20261130.md)

Current classification: native role/phase inputs → spatial candidate → descriptor → target output. The final player movement/action commit, formal goal/score writer, and match-result effect are not yet closed. No FMF changes and no match tests.


## 2026-11-30 native engine checkpoint — structured per-player behavior output

Verified Run `46377861799`: 42/42 exact .pdata ranges and 42/42 Ghidra decompilations, Artifact `15358035337` (SHA-256 `725e82c9d9a031cca8926d0078ab016ab85b36eae51b55aeefde600dfdb28c66`).

Confirmed chain:
`0x184856010 → 0x18485B2B0 → 0x1800AFA30).

The dispatcher `0x18485B2B0` branches on `param_5[6]`; in selector cases `0x0E/0x0F), it can invoke `0x1800AFA30`, which writes four spatial target floats into its caller-owned structured output record `param_6[0..3]). The dispatcher then calls `0x18485CE60` and `0x18485F3A0` as dedicated postprocessors. Parent `0x184856010` continues into `0x18485A2A0` and per-player state updates. This is a stronger behavior-output link than candidate generation alone, but the final action executor/movement writer and formal event/score chain remain unproven.

Helper classification:
- `0x1800B73D0`: context/player association synchronization.
- `0x1800AA080`: trajectory/path sampling.
- `0x1800CBED0`: smoothed target coordinate + validity marker.
- `0x1801302F0`: alternative direction/range target coordinate + state flags.
None directly writes current player XY.

Current trace: Run `46382496390`, workflow `.github/workflows/fm27-action-record-output-consumer-trace.yml`, examining `0x18485BFE0/0x18485CE60/0x18485F3A0`, parent callers, and record consumers. Inspect artifact before claiming action execution.

Detailed report: [Spatial target to action record](../reverse-engineering/FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md).

No FMF edits; no single-variable match tests; no formal goal, score, or win/loss causality claim.


## 2026-11-30 follow-up — behavior output postprocessors and primary named-role path

Run `46382496390` completed successfully; Artifact `15358074992`, SHA-256 `6847744872bbc362b1d9441449681e37f6fec002408c77d8a6368555898405f4`; 22/22 exact .pdata bodies decompiled.
- `0x184856010 → 0x18485B2B0` at `0x184856501); other direct dispatcher callers: `0x184865900`, `0x18487BFE0`, `0x18487F990`, `0x1849812D0).
- Dispatcher postprocessors: `0x18485CE60` (in-place coordinate record adjustment) and `0x18485F3A0` (further coordinate/phase checks; calls `0x184861990` and `0x18485A2A0`). The shared `0x18485A2A0` is next downstream boundary. No direct write to MATCH_PLAYER current XY `+0x140/+0x144` is established.
- Supporting report: [Spatial target to action record](../reverse-engineering/FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md).

### Primary priority is now the same-record role-score lifecycle

Existing static evidence: `MATCH_PLAYER+0x22D8` IP role ID 9 (Winger) → `0x184748AD0(category=4)` role-dependent factor → `0x18473C7C0` multiplies factor into candidate `+0x9C) and applies acceptance → `0x18473A8E0` appends 0xD0-byte record to `context+0x540) → `0x180007760` calls final scorer/selector `0x18474D290` and dispatches selected record.

Unresolved: whether final scorer preserves, recomputes, or overwrites the role-adjusted score on the same candidate object. New workflow `.github/workflows/fm27-role-candidate-same-record-lifecycle.yml`, Run `46383213087`, is active. Verify exact candidate pointer and `+0x9C/+0xB4` field lineage across gate, append, scorer and selected record.

Do not let the auxiliary spatial-output branch displace this named tactical-input route. PI41 stays paused; no FMF edits; no single-variable match tests; no formal goal/score/result claims.


## 2026-11-30 parallel downstream handoff trace

New workflow `.github/workflows/fm27-behavior-output-downstream-handoff.yml`, Run `46383613801`, traces `0x18485A2A0`, `0x184861990`, both behavior-record postprocessors, their owners, and the established MATCH_PLAYER sample writer `0x1847CD7D0` / sample prep `0x1847D3650` plus current-position application candidate `0x182AFB290`. This is an auxiliary branch to determine whether the structured behavior output reaches movement state. Artifact pending; no semantics assigned until exact-body decompilation.

Primary priority remains Run `46383213087`: same-record lifecycle of named IP role ID 9 → category-4 factor → candidate score `+0x9C` → shared append → final scorer/selector. Confirm pointer identity and whether the final scorer preserves or overwrites the role-adjusted score.



## 2026-11-30 role-score lifecycle correction and next acceptance test

Run `46383213087` (Artifact `15359852056`, SHA-256 `869fa34f0ef939c3b92d28f38fb1f6bd825d84e01d4153aa74dc8d265c2bbafe`) decompiled 28/28 exact .pdata functions.

Correction: `0x18473A8E0`'s producer-owned candidate buffer `param_6` is not passed to `0x18473C7C0`. The gate uses a separate scratch record `pfVar50`; category-4 factor `0x184748AD0) reads IP role ID 9 and adjusts scratch `+0x9C), potentially copying it to action-context `+0x470). Producer later appends its separate `param_6` record to shared array `context+0x540) if gate returns true. In this category-4 branch, the gate's return boolean is derived from scratch attribute `+0xB9 < 'd'`, not the role-adjusted score; the role factor is not proven to control append.

Final scorer `0x18474D290` re-computes shared-array `+0x9C); its generic categories are 1/3/2/5/6, not 4, so the Winger-specific category-4 branch is not applied to the shared-array records. Selector `0x180007760` copies the selected array record over `context+0x470). Do not claim role ID 9 changes final candidate score or selected action.

New bounded workflow `.github/workflows/fm27-role-gate-active-record-readers.yml`, Run `46384519095`, scans non-stack reads of `+0x470` and exact-body decompiles relevant readers. Determine whether the role-adjusted scratch/active record is consumed before selector overwrite. If not, park this route and switch to another named PI/TI/role input directly linked to an action handler.

Detailed correction: [Role gate vs shared-array score](../reverse-engineering/FM27_27.1.1_RoleCandidateGateVsSharedArrayScore_Run46383213087_20261130.md).



## 2026-11-30 behavior-record normalization and executor candidate

Run `46383613801` (Artifact `15358914742`, SHA-256 `c6da8684939d72fcad9c9b18583b0d5a7bef480a312253d1b4a6215f0fadf2a3`) decompiled 28/28 exact .pdata functions.
- `0x18485A2A0` mutates the same 0xD0 behavior record passed through `0x184856010`, adjusting target coordinates/flags and sometimes setting action byte `+0xB4 = 0x58). The same record is checked by the parent after normalization.
- `0x182AFB290` is a proven current-XY sample application routine (`+0x150/+0x154 → +0x140/+0x144)), but only direct callers `0x1842D3910/0x1842D58E0) are found; no link from the behavior record to it.
- Separate wrapper `0x18002DA40` builds a 0xD0 action record via `0x18002DCE0` / `0x184731980`, then passes it to `0x1800A32E0` and updates record metadata. `0x1800A32E0` is not yet decompiled; do not label it executor until verified.
- New workflow `.github/workflows/fm27-action-record-execution-writer-trace.yml`, Run `46385352726`, traces this boundary plus current-position/sample writers.

Detailed report: [Behavior record normalizer and executor boundary](../reverse-engineering/FM27_27.1.1_BehaviorRecordToActionNormalizerAndExecutorBoundary_Run46383613801_20261130.md).



## 2026-11-30 central action-record processor and branch trace

Run `46385352726` (Artifact `15360497586`, SHA-256 `9de0cbb2f654276dd10d97e480a0a24a49469e386a2eb61f1978a58405519112`) decompiled 37/37 exact .pdata bodies.
- `0x1800A32E0` is a central 0xD0 action-record processor switching on `+0xB4), reading current player position and match context, mutating action-record target coordinates/flags/status; no direct current-XY write.
- Direct callers include `0x18002DA40`, `0x180052E80`, `0x180096E00`, `0x1842D7AC0/7C90/7DD0/7F00`, `0x18483A490`, `0x184850710`, `0x184C0DB30`.
- New action branch workflow Run `46386161687` traces `0x1842D8BF0`, `0x1842D80A0`, `0x184782B90`, `0x1847F2FA0`, `0x18482FD50`, `0x184746E70), and related callees/callers.

## 2026-11-30 role active-record reader scan refinement

Initial +0x470 scan Run `46384519095`: 434 candidate functions, 671 confirmed operands, 186 READ-bearing functions; 75 exact bodies decompiled. Global top-frequency sample was dominated by unrelated vtable/object offsets and is inconclusive.

Focused workflow Run `46386383058` selects all READ-bearing functions in the native `0x184000000..0x184FFFFFF` range plus relevant low-address action handlers. Await its artifact before deciding whether the role-adjusted scratch record at context `+0x470) is consumed before selector overwrite.



## 2026-11-30 checkpoint — action-family execution path

Latest completed: Run `46386731315` / Artifact `15361127353` (24/24 exact .pdata decompilations). Continue from action wrappers `0x1842D8BF0` and `0x1842D80A0` through shared candidate/spatial helpers. Goal is to find a persistent action/event queue or concrete player sample/current-position writer and prove pointer/object continuity. No formal event/goal/score path is closed yet.

Role branch disposition: Run `46386383058` / Artifact `15361530925` (44/44 exact functions) did not establish a same-pointer reader for the category-4 Winger scratch record at action-context `+0x470`; park this branch. Do not infer no reader anywhere in the binary.

Workflow maintenance: Run `46386161687` failed only because 278 seeds exceeded the 110-body cap. Commit `c5daa853b4061ae27826d725a35a5513964b21a4` bounds parent seeds to 70; Run `46389303891` is the repeat check. Full audit: [Action dispatcher branches + role active-record audit](../reverse-engineering/FM27_27.1.1_ActionDispatcherBranchesAndRoleActiveRecordAudit_20261130.md).


Workflow maintenance follow-up: corrected bounded action-branch workflow Run `46389303891` completed successfully (Artifact `15362730637`; 24/24 exact `.pdata`, 24/24 Ghidra, zero unresolved). The 278-seed overflow is resolved; this adds pipeline confidence, not new engine semantics.


## 当前研发接续：Attack Duty → 行为记录消费者

1. 暂停未知来源的 `0x27/0x28` action-family wrapper；它们只证明目标/轨迹字段计算，不证明具名战术输入或正式动作。
2. 主攻 IP进攻职责 `0x5F`（对照支援职责 `0x5E`）：已知 `0x1848B68D0` 按职责选择空间候选缩放分支，且嵌入 `0x184856010` 的 per-player行为链。
3. 已确认 `0x184856010 → 0x18485B2B0 → 0x1800AFA30 → 0x1848B68D0` 目标生成链，四个目标float进入0xD0结构化行为记录；记录经 `0x18485CE60/0x18485F3A0` 后处理，并由父级传入 `0x18485A2A0`。
4. 下一验收点是同一0xD0记录在 `0x18485A2A0` 后的真实消费者；检查 `+0xB4` action/type 和 `+0x00..+0x0F` 目标字段是否到达动作执行或移动样本写回。与 `0x182AFB290/0x1847CD7D0` 连接必须有指针连续性。
5. 若无直接消费者，停止此参数分支并转向其他具名TI/PI/角色，不扩大通用偏移扫描。

详见 [Action wrapper audit + Attack Duty behavior path](../reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md)。


### 行为记录父级消费边界（已确认，非执行器）
`0x184856010` 在规范化后读取同一0xD0记录的 `+0xB4`：部分类型进入玩家关联列表（`+0x1FC8/+0x20D0`），另一组类型进入父级本地 `+0xF00` event-like缓冲区。当前只证明关联/通知状态；下一步追踪这些条目的真实消费者及坐标到执行器的数据流，不将队列条目当作正式事件或动作。


### 队列所有者线索（已确认，消费者待定）
`0x184850710` 在 `0x184851333` 将 `context+0x12F40` 作为第三参数传给 `0x184856010`；该函数的 `lStack_108` 是 `param_3` 别名。故event-like数组位于context `+0x12F40`，计数位于`+0x13E40`。下一步扫描并反编译这两个偏移的真实读取者，跟踪记录类型`0x0F`的后续消费。不得先称为正式事件/动作执行。


### 行为队列审计后的下一步
Run `46392299931`确认match-context数组`+0x12F40`、count`+0x13E40`、stride`0x14`、capacity`0xC0`，多种native producer写入不同type；球员关联字段`+0x1FC8/+0x21D8/+0x20D0`的添加/删除生命周期已闭合。下一步扫描绝对context offsets `+0x12F40/+0x13E40`和关联count`+0x21D8`，追type`0x0F`真正读取者。必须证明同一context指针连续，不能把count读取当作消费。


### 当前最高优先级：共享队列真实消费者
已证明`0x1842D3910`在同一tick编排中将`context+0x12F40`传给Attack Duty路径`0x1842D7AC0→0x184856010`，也传给位置写回路径`0x1842D58E0→0x182AFB290`。位置写回函数将样本`+0x150..+0x15F`复制到当前坐标`+0x140..+0x14F`，但只向队列追加type`0x56`，未证明读取type`0x0F`。同一owner还在`0x1842D4B8E`调用`0x1800A1AB0`并传入队列指针。下一步精确反编译该helper及其他queue helpers，找实际indexed read/type dispatch。


### 队列分派候选已向下推进一层
Run `46394338168`证明`0x1800A1AB0`仅做side object状态快照/门控，并把共享队列指针转发给`0x180195AB0`；它自己没有indexed read/type dispatch。队列已有多类typed producer，`+0xF00`读取多是count-before-append。下一步只认`0x180195AB0`的精确函数体与相同队列指针链；若其不消费记录，停止把`+0x12F40`称为动作队列，转向`0xD0`行为记录`+0xB4`在`0x18485A2A0`后的具体执行链。


补充：`0x180079B40`已通过完整`.pdata`表验证为无精确入口且无包含范围，不能作为可信函数体继续逆向。下一优先级仍是`0x180195AB0`；等待Run `46395090597`结果。


### 当前最高优先级：验证 `0x1842DE6D0`
Run `46395090597`确认`0x180195AB0`在状态门控通过时将队列指针继续传给`0x1842DE6D0`，但该函数自身没有队列字段读取。Run `46395678052`精确反编译`0x1842DE6D0`及邻近`0x1842DE650/0x1842DE5F0`。必须确认对已有记录的indexed read与type dispatch；若仅追加/转发，则回到0xD0行为记录`+0xB4`后处理执行链。


### 研究路线切换：0xD0行为记录后处理
队列分支的下一跳`0x1842DE6D0`及邻近目标没有精确`.pdata`入口/包含范围，按规范暂停。改追已验证的0xD0行为记录：`0x184856010`调用`0x18485A2A0`后，沿`+0xB4`动作类型与目标坐标追入具体执行器，并与中央分派器`0x1800A32E0`及`0x1842D8BF0/0x1842D80A0`建立同一记录指针链。Run `46395899145`执行中。


### 研究主线重新聚焦：同一0xD0记录的分派后执行
已确认`0x1842D7AC0`将同一0xD0记录依次交给`0x184856010`与`0x1800A32E0`，不是仅共享context或偏移的间接关联。下一步跟踪`0x1800A32E0`按`+0xB4`分派后各action-specific callee的输出，优先找写入球员`+0x140/+0x144`、球员样本`+0x150/+0x154`或球状态的具体函数。必须建立同一记录/球员对象指针连续；只修改record target/flags不算最终执行。


### 下一阶段：中央分派器之后的状态物化
Run `46396163794`已闭合`0x1842D7AC0 → 0x184856010 → 0x1800A32E0`同一0xD0记录指针链。`+0xB4`动作类型进入handler，当前确认`0x27/0x28`与`0x25/0x26`handler只做目标/轨迹记录计算，不写当前球员XY。下一步追踪handler输出记录与dispatcher返回后的同一player对象，寻找具体写入`+0x150/+0x154`样本或`+0x140/+0x144`当前位置的函数；只有建立指针连续后才能接到已知位置物化器。


### 下一优先级：逐球员行为记录批量聚合器
`0x1842D3910`把每个球员的0xD0行为记录放入52个per-player scratch slots（slot byte stride `0x340`），然后将整组slot传给`0x18002D760`，并通过`0x184C27DE0`处理成对player scratch。下一步精确反编译这些函数，确认是否按slot索引读取`+0xB4`动作类型、选择目标并写回球员样本/当前位置；与`0x1847CD7D0`和`0x182AFB290`建立同一player指针链。不得在函数体验证前把它称为执行器。


### 最高优先级：解析 `context+0x153F0` vtable slot `+0x48`
`0x18484D000`把action record传入`0x18002D530`；该函数按`+0xB4`分支后调用`context+0x153F0`对象的vtable `+0x48`，参数含player current-position `+0x140`。下一步确定该slot真实实现，检查是否写入player position/sample、动作状态或只是读/回调；同时反编译`0x18002D0F0/0x1842D95F0/0x180099750`，沿`+0xBC/+0xBD`关联玩家索引闭合指针链。


### 两条并行执行候选
1. **Action type state machine:** 同一D0记录进入`0x1847E44C0`（55.7KB，167个switch cases），`0x27/0x28`转到`0x180045730`。精确反编译该callee，确认是否更新player position/sample或仅状态/轨迹。
2. **Position interface callback:** `0x18002D530`将`player+0x140`传入`context+0x153F0`对象vtable slot `+0x48`。扫描该字段的初始化/赋值与接口对象vtable，解析实际实现。
两条路径必须保留同一D0记录和player pointer lineage，不可把接收当前位置指针等同于写入当前位置。


### 下一步A：player+0x1AE0动作记录消费者
`0x180045730`把0xD0记录写入`player+0x1AE0`。扫描读取者，重点检查字段`+0xB4`(绝对player offset`+0x1B94`)、target`+0x10`(`+0x1AF0`)、tick`+0x98`(`+0x1B78`)以及旧记录块`+0x1BB0`对应字段，找状态交换/样本生成/移动执行器。

### 下一步B：context接口vtable实现
`context+0x153F0`对象由`0x184C045E0`创建，构造函数`0x184C04B40`待精确反编译；从其vtable地址解析slot`+0x48`，并确认`0x18002D530`传入`player+0x140`后是否实际写入。


### 当前优先级：位置接口的thunk目标
1. 精确追踪`vtable 0x184F94038 + 0x48` → `0x1801B0FE0` → `0x186773EF0`，检查跳转目标是否为exact `.pdata` entry；若不是，继续沿thunk/leaf路径记录，不将未经验证的反汇编当成函数体结论。
2. 在`0x18002D530`的调用现场追踪`param_1+0x140`、D0行为记录`param_7`与局部派生结构的参数对应关系；确认接口实现是否写当前位置、写样本，或仅提交移动目标。
3. 动作记录`player+0x1AE0`的全局偏移扫描已显示明显跨类型碰撞。后续只追踪与`0x1847E44C0`同一player base pointer的读者，不能将序列化/对象复制/bitmask命中算作执行消费。

### 新的关键链路：interface action state → behavior queue
已确认`0x186773EF0`写接口active state；`0x1847F5280`快照active到pending，`0x1847DB200`按tick门控提升；`0x18014E330/0x1801502A0`将状态转成队列`+0x12F40`的typed records。下一步必须找到这些`0x04/0x06/0x1B`记录的消费/派发函数，继续连接到实际位置/动作结果。

### 当前追踪中的queue helper候选
`0x180069A30`把队列指针传给`0x18006C530/0x180071CE0/0x1849812D0/0x182702F60`等helper；这些函数的exact body验证由Run `46402937244`完成。`0x183592380`和`0x180079B40`不在exact `.pdata`入口，先作leaf helper线索，不能直接赋予语义。

### 队列读端：必须确认indexed record consumer
producer inventory已覆盖多种typed records；下一步不要继续扩大producer清单。优先反编译read-heavy候选`0x18481A6A0/0x180051820/0x180159960/0x183B31640/0x184579960/0x1847C58C0/0x1847D3650/0x1847D6F60/0x18483A490/0x184C10080`，寻找`queue[index*0x14]`、按type byte switch、或对`+0xF00` count做循环的读路径。只有找到真实indexed read/dispatch，才继续追踪对应type到动作执行/位置样本。


### 已定位queue consumer，研究转入event与movement两条分支
**Event/output branch:** `0x183B31640`按type读取queue并构造事件记录；`0x184579960`按type调用输出handler。追踪`0x184585010/0x184584E80`与关键`0x180A...` handler，确认shot/tackle/foul/save/goal类型与正式事件/score writer。

**Movement branch:** 从`0x1800321F0`追踪`0x184805260/0x184707AA0/0x1800CA460/0x180033320/0x184830710`等辅助函数，确认实际位置/样本字段写入。不得把event queue的消费当成球员移动执行。

### Position materialization search
轨迹辅助函数只证明目标/插值计算与path-state更新，未直接写当前位置或sample。当前用`+0x140..+0x15C`写入命中与player marker offsets交叉筛选，避免把其他对象相同偏移误判为球员位置写者。

### per-player event array and score outcome
追踪`0x18610A990`写入的`param_4+0x540` / count `+0x548` / stride `0xD0`记录，找所有读取者与调用者，确定事件码`+0xB4`含义，并连接到正式shot/goal/score状态。不要把阈值门控直接称作xG。


### Event vector field schema and score follow-through
已确认event queue consumer向16-byte和24-byte event vectors追加记录。下一步追踪调用点构造的两个record schema、event vector downstream readers，以及`0x18610A990`的per-player 0xD0 event array，寻找正式goal/score更新点。

### 剩余position write candidates
Run `46406924018`复核同一base register同时出现player marker与position writes的候选`0x182FCF080/0x180188410`。如果也属于容器或辅助对象，则回到`0x182AFB290`的调用链，沿其sample source pointer查找`player+0x150..+0x15F`真正写者。

### Shared per-player event array: find consumer and semantic record fields
已确认`+0x540/+0x548/+0x54C`的0xD0数组存在多个producer。下一步用direct-call xrefs确认各producer的调用者，再沿实际同一base pointer追踪数组reader，解出record `+0xB4`事件码及概率/结果字段，最后寻找正式goal/score writer。不能只凭相同偏移或事件码0x29将它与PI41内部码关联。


### Best-event candidate → actual action/result
追踪`0x18474D290`的直接调用者如何消费返回索引；确认是否从选中record中提取player/target/action fields并送入动作dispatcher、球/射门处理器或正式比赛事件系统。评分helper只解释候选分值，不等同xG或进球概率；最终目标仍是定位正式goal/score writer。

### Selector wrapper's indirect activation path
`0x18474DE70`的selector/copy分支仅在第八参数非空时执行。`0x184731980`的已知四个调用点都传0，应转向其数据引用槽位`0x1982E2920`及selector槽位`0x1982E2914`，追踪表的owner/dispatcher，找出非空输出buffer调用者；然后沿输出0xD0 record追踪真实动作/正式事件。


### Selector indirect caller search — corrected scope
不要再追`.pdata`地址`0x1982E289C/0x1982E2914/0x1982E2920/0x19830D370`作为表。用现有`scan_native_function_pointer_refs.py`在非执行数据区查找`0x18474DE70/0x18474D290`的absolute VA/RVA/relative pointer及RIP-indirect calls；若无结果，检查相关owner中的register-indirect calls或将该selector-copy分支标为未证实/可能未激活，转查其他事件输出路径。

## 2026-11-30 下一步：核验共享事件数组 wrapper 的新 caller

- 输入参数/证据链环节：目前尚未把该通用候选数组 selector 绑定到某个具名 PI/TI；因此这只是既有动作候选分支的有限收尾，不得无限扩展。当前唯一合格问题是 `0x18007D3B0 → 0x18474DE70` 是否将 wrapper arg8 设为非零，从而实际启用 selector/copy。
- 已修复 workflow 的 caller target 漏项；新 artifact 必须包含 `0x18007D3B0` 的精确 `.pdata` 与 Ghidra body，检查 `0x18007D81C` outgoing stack slots、selector返回值与复制记录的下游。
- 若 arg8=0，或后续仅为候选评分/通知/统计，不继续追该分支；切换到有明确参数字段和实际行为 reader 的 PI/TI。
- 无 FMF 修改、无 fm-ta 修改、无单变量比赛测试。

## 2026-11-30 20:15 +0800 — 章程复核后的执行顺序

- 共享事件数组 selector `0x18474D290/0x18474DE70` 未绑定具名战术参数，只作为有限收尾任务；不得将其升级为新的长期主线。
- Run `46414344437` 虽 success，但 exact seed 缺少 `0x18007D3B0`，故 `0x18007D81C` 的 wrapper arg8 未知。Workflow fix commit `9de41f14fa12fd2ec9810b98d86b166d45c5c2de` 已将 pointer-scan TSV 中 selector/wrapper 的 caller `function_va` 纳入 `.pdata`/Ghidra seeds；Run `46415605234` 正在验证。
- 本轮验收只看三件事：`0x18007D3B0` exact `.pdata` range；完整 Ghidra body 是否覆盖 `0x18007D81C`；调用前第八参数的真实栈槽值及复制记录去向。若 arg8=0 或下游不是具体动作消费者，关闭该分支。
- 随后返回具名主线 IP Attack Duty `0x5F` vs Support Duty `0x5E`，从已闭合的同一0xD0记录进入 `0x1800A32E0` 后，按实际 action type 追 action-specific consumer；不再追无参数归属的通用队列/位置路径。
- 参数对应的下游观察点必须分别选择：跑位/站位看对应位置样本；传球、射门、压迫、防守看各自动作与事件。正式进球/失球、比分及胜负仍需独立证据与符合实验规范的样本验证。
- 保持 exact `.pdata` + Ghidra body、E0–E5分级、版本与模块哈希、无 FMF/fm-ta 修改、无单变量比赛测试。

## 2026-11-30 20:45 +0800 — Attack Duty action-code 0x58 下游路径

- 当前具名参数主线：IP Attack Duty 0x5F vs Support Duty 0x5E。已确认 0x18485B2B0 初始化 0xD0 记录 +0xB4/+0xB5=0x58；空间分支调用 0x1800AFA30 → 0x1848B68D0，后者按职责分化候选缩放。
- 同一记录经 0x184856010/0x18485A2A0，由 0x1842D7AC0 传入 0x1800A32E0；dispatcher case 0x58 调用 0x184996400 做条件 gate。相同 per-player slot 记录进入 0x1847E44C0 case 0x58，条件路径调用 0x184707560 或 0x1801B66D0。
- 下一批只检查这两个 action-specific consumers 的 exact .pdata/body、输入记录字段、实际写入对象和下游调用。若仅为轨迹/历史缓存，停止该子分支，不再扩展通用移动/队列扫描。
- Run 46416862252 正在进行该定向复核；Run 46416295816 仅作共享事件数组 selector caller 的有限收尾。无正式事件/比分证据前不宣称行为或胜率因果。

## 2026-11-30 21:00 +0800 — selector caller 有限分支关闭

- Run 46416295816 / Artifact 15376652692 已将 0x18007D3B0 纳入 exact seeds，28/28 .pdata 与 Ghidra 成功。callsite 0x18007D81C 的 arg8=RBP；wrapper param_8 非零时执行 selector 0x18474D290 并复制 0xD0 候选记录。
- 由于没有该 selector caller 与具名 Attack Duty 0x5F 记录的直接调用/同指针链，按章程关闭共享事件数组 selector 分支，不继续泛化队列和数组研究。详见 closure report。
- 唯一活动逆向批次 Run 46416862252：检查 action-code 0x58 state-machine case 的 0x184707560 与 0x1801B66D0；必须精确证明其写入对象/事件后再决定是否继续。

## 2026-11-30 21:15 +0800 — action-code 0x58 leaf handler 分类

- Run 46416862252 已 exact decompile 0x184707560 与 0x1801B66D0：前者为引用计数/元数据 wrapper，后者为本地描述符 + helper 调用；两者本体均无 live XY/比分/正式事件写入。
- direct-callgraph 指向 0x1847E44C0 的 0x58 case，但 parent seed 因 TSV delimiter bug 未进入 exact batch。commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 已修复 parser 并要求 0x1847E44C0 必须出现在 seeds，同时添加 0x184707690 / 0x184805260 / 0x1800CA460。
- Run 46417727722 为当前唯一活动批次；只检查这三个 leaf helper 是否写入 live player/ball state 或正式事件。若否，关闭 0x58 子分支，不做泛化扩展。

## 2026-11-30 21:20 +0800 — action-code 0x58 workflow guard 修正

- b76168e13ff66012fe6c09b4e389ef6d76ef2934 的 seed guard 首版变量名错误，已由 bb639f5c32c2a5c6086b831daa230609faac4a28 修正。
- 当前复跑 Run 46417922845；必须确认 exact seed 中有 0x1847E44C0，并精确覆盖 0x184707690、0x184805260、0x1800CA460。

## 2026-11-30 21:35 +0800 — action-code 0x58 有限收尾与位置消费者

- 已完成 Run 46417922845：73/73 exact .pdata、0 unresolved。case 0x58 普通路径 → 0x1847F33C0；它写动作/移动描述符和时间历史，不写 live XY；条件路径为 boundary/history helpers。停止扩大这条通用轨迹分支。
- 下一步唯一批次 Run 46419257528：围绕 0x18484D000 → 0x18002D530，精确检查 0x18002D0F0、vtable target 0x186773EF0 及 caller，确认是否有 Attack Duty 具名记录的同指针连续性和 live position commit。
- 若无同记录桥接，关闭该位置消费者支线，返回 Attack Duty 0x5F vs Support Duty 0x5E 的直接动作参数差异；不得以“函数碰到 +0x140”替代因果证据。

## 2026-11-30 21:50 +0800 — 位置命令消费者收窄

- Run 46419257528 的 75/75 exact-body batch 证明 0x186773EF0 只记录 pending command（坐标复制到 interface object +0x230..+0x23C），不写 live XY。
- 0x18484D000 同一 param_6 指针传给 0x18002D530 和 0x1847E44C0，但其上游 caller 未知；不能假定与 Attack Duty 0x5F producer 同对象。
- 0x18002D530 → 0x18002D0F0 → 0x180036E30 / 0x1801A2710 是当前最窄 action-result 候选。Run 46419917873 验收后决定是否存在正式事件/动作消费者和同记录桥接；不扩展通用位置系统。



## 2026-11-30 — Run 46419917873 精确反编译验收与上游参数追踪

- Run 46419917873 成功，Artifact 15377889939，SHA-256 874846f32b24ed823293248e27ebe991da2b2ad35e60c05859a23080789edc3d；77/77 requested seeds 获得 exact `.pdata` 范围，0 unresolved，Ghidra 精确反编译完成。原生包 SHA-256 仍为 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- `0x180036E30` range [0x180036E30, 0x1800395F0)，10,176 bytes：遍历候选项、执行条件过滤/概率门控并使用 PRNG 选择/返回候选结果。它属于候选结果选择逻辑；不能认定为正式比赛事件或比分提交器。
- `0x1801A2710` range [0x1801A2710, 0x1801A33CC)，3,260 bytes：读取比赛状态/时间/类型信息，计算并写入上下文分类字段（含 +0x2021、+0x23C6），并调用若干记录/输出辅助函数；当前函数体没有证明进球或比分提交。
- `0x18484D000` 的直接 caller 已定位为 `0x180051820`、`0x1842D3910`、`0x1847F5280`、`0x18481A6A0`。仍须反编译这些 caller 的完整函数体，确认调用点传入的 `param_6` 是否来自 Attack Duty `0x5F` 具名记录生产路径；不能仅凭调用关系认定同指针桥接。
- 下一批 Run 46422466710（commit 4b3b14629e739f0cc7b34dd21bb284aa874c5516）已增加上述四个 caller 及 `0x1801A33D0`、`0x184C34AC0`、`0x1842D2830` 的精确 seeds。当前处于 action-specific callgraph 追踪阶段，未完成前不得宣称成功或启动重复批次。
- 若 caller 参数链不能回溯至 `0x1848B68D0` / `0x18485B2B0` / `0x184856010` 的 Attack Duty `0x5F` 同一记录，则快速关闭 `0x18484D000` 消费者支线，回到 duty-sensitive 直接动作路径；不得扩展通用位置、事件或队列系统。


## 2026-11-30 — 精确种子范围校验修正

- Run 46422466710 的 callgraph 阶段成功，但 exact `.pdata` 阶段按规范拒绝了一个非函数入口 seed：`0x184C34AC0`（84 个请求中 83 个 exact entry，1 个 unresolved）。这不是引擎证据结论，而是种子地址粒度错误；不得通过猜测向前回溯函数边界来伪造 exact range。
- 已从 fixed/required seeds 移除该非入口地址，保留真实 exact seeds `0x1801A33D0`、`0x1842D2830` 及四个 `0x18484D000` direct callers。修正 commit `2ae12e01f23c30b1a332aa94616db72afd7b1b14`。
- 当前唯一活动复跑 Run 46422886964；要求所有 seeds 100% exact `.pdata` 后才进入 Ghidra。失败 Run 46422466710 不作为反编译验收结果。


## 2026-11-30 — Run 46422886964 完成：关闭 0x18484D000 通用消费者支线

- Run 46422886964 success；Artifact 15379663341；Artifact SHA-256 fcac45d426a760a56c2b8b9fb359ee015f75055b39e39be41234b215648f2f18；83/83 exact .pdata，83/83 bounded Ghidra bodies，0 unresolved。Native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- 0x18484D000 四个 direct callers 为 0x180051820、0x1842D3910、0x1847F5280、0x18481A6A0。四条调用路径都把球员对象 +0x1BB0 的 0xD0 记录复制到局部记录后传入；0x18484D000 内部再将该局部 param_6 同指针传给 0x18002D530 与 0x1847E44C0，并在条件成立时传给 0x18002DA40。
- 没有 caller 证明该局部记录与 Attack Duty 0x5F / Support Duty 0x5E 经 0x184856010 → 0x18485B2B0 → 0x18485A2A0 传递的 caller-owned behavior record 是同一指针。相同 0xD0 大小和 +0xB4 action byte 不构成同记录证据。按章程关闭 0x18484D000 通用消费者支线，不再扩展 +0x1BB0 caller 集合。
- 0x1801A33D0 为 bounded-vector/range insertion/timeline segment helper；0x1842D2830 为时间索引空间/轨迹计算 helper；二者均未证明正式事件或比分写入。0x180036E30 为候选过滤/PRNG 选择；0x1801A2710 为比赛状态分类/记录输出，不是已确认 goal/score writer。
- 新报告：FM27_27.1.1_ActionDispatcherBranchConsumerBoundary_Run46422886964_20261130.md。
- 回到唯一具名参数主线：IP/OOP Attack Duty compact ID 0x5F vs Support Duty 0x5E。下一批只检查 action-code 0x58 的 0x1847F33C0 在同一 per-player object 写入的 +0x100..+0x118 descriptor fields 的真实 READ consumers；扫描排除 RBP/RSP，并按同一 base register 上至少两个不同字段 READ 收敛候选，再 exact .pdata + Ghidra。该任务补齐“具名职责参数→动作记录→后续动作/移动消费者”链，不进行通用位置/事件扫描。
- 无 FMF/fm-ta 修改，无比赛测试，无正式进球/比分/胜负因果结论。


## 2026-11-30 — 下一批唯一活动任务：action-code 0x58 descriptor reader

- Workflow: .github/workflows/fm27-action58-descriptor-consumers.yml；commit db49bd0d58177422e7a4d229405d94065791a2d9；Run [46425274800](https://github.com/eslaulau/FM27-Exporter/actions/runs/46425274800) queued/in progress。
- 研究参数仍为 IP/OOP Attack Duty compact ID 0x5F vs Support Duty 0x5E；本批补齐 duty-sensitive behavior record 经 action-code 0x58 写入 per-player descriptor 后，是否有真实动作/移动消费者读取这些输出字段。
- 仅扫描 0x1847F33C0 写入的 +0x100/+0x104/+0x108/+0x10C/+0x110/+0x114/+0x118；排除 RBP/RSP，按同一 base register 至少读取两个不同字段筛选 reader；之后 exact .pdata + bounded Ghidra。固定锚点 0x1847E44C0、0x1847F33C0。
- 不启动其它 workflow；等本批 artifact 后只检查同一 MATCH_PLAYER 对象身份和字段读者。若无具名动作消费者，关闭 action-code 0x58 descriptor 子分支，切换下一个已映射战术参数，不扩大通用 movement/event 系统。


## 2026-11-30 — action-code 0x58 字段范围精确化

- 复核既有 Run 46417922845 的 0x1847F33C0 完整函数体：[0x1847F33C0, 0x1847F5271)，7,857 bytes。确认它从 param_3[0..3] 写四个 64-bit 槽到同一 param_1 对象 +0x100、+0x108、+0x110、+0x118；另读取 +0x114（位于 +0x110 槽内）。没有证据表明 +0x104 或 +0x10C 是该函数写出的独立字段。
- 因此撤回上一版 workflow 对 +0x104/+0x10C 的扫描，保留准确字段 +0x100/+0x108/+0x110/+0x114/+0x118。修正 commit 3583d30681d6226dea597e6d425ffd279cd62aea。
- 旧 Run 46425274800 仅代表被 supersede 的较宽字段扫描，不采纳其结果；当前唯一批次 Run 46425621993（pending）按精确字段重新执行。验收仍需 non-stack、同一 base register 多字段 READ、exact .pdata 与完整 Ghidra body。


## 2026-11-30 — action-code 0x58 scan workflow shell fix

- Run 46425621993 failed before scanning because the two descriptor-offset command lines contained a doubled trailing backslash; bash passed a literal backslash argument to argparse. No field-xref or engine evidence was produced.
- Fixed the continuation to one shell backslash per line. Commit 07184709e9ecaa88c2d3db9a20c8f871c2b37057. Verified every workflow continuation line now ends in exactly one backslash.
- Current sole run: 46425820558 (queued). It uses the verified descriptor offsets +0x100/+0x108/+0x110/+0x114/+0x118 only; the canceled 46425274800 and failed 46425621993 are not evidence runs.


## 2026-11-30 — action-code 0x58 reader 筛选收敛（当前活动批次）

- Run [46425820558](https://github.com/eslaulau/FM27-Exporter/actions/runs/46425820558) 已完成字段扫描，但筛选因候选超过 100 主动失败；这不是扫描失败。原生包 SHA-256 校验通过；20,305 个函数完成解码，确认 23,207 条内存引用，字段分布：+0x100 6050、+0x108 8244、+0x110 3403、+0x114 591、+0x118 4919。Artifact 15380512736，SHA-256 1418119653ab123ae2c2a8e6916017a4fb0a417a6bf06d97deab7d68df983585。
- 从完整 xref 按同一非栈 base register 分组后，收敛规则改为必须 READ +0x114 且五个字段中至少四个不同 offset；实际得到 96 个函数（再加两个固定锚点，总种子不超过 100）。+0x114 是写入函数在 +0x110 槽内读取的浮点字段，较普通宽泛双字段条件更贴近本对象的描述符形状。
- 工作流修订 commit 14ec617bc977db6054ed55773010f7abc8d0f1d1；新规则：non-stack same-base READ，包含 +0x114 且至少四个不同 descriptor offsets。当前唯一活动批次 Run [46426739872](https://github.com/eslaulau/FM27-Exporter/actions/runs/46426739872)，正在重新扫描；待 exact .pdata 与 Ghidra 完成后才判断字段是否进入真实动作消费者。
- Run 46425820558 的候选上限失败不构成引擎语义证据；不使用其结果宣称存在消费者。研究目标仍为 Attack Duty 0x5F vs Support Duty 0x5E，且不扩展通用 movement/event 分支。


## 2026-11-30 — descriptor reader 候选语义清洗与 RVA/VA 修复

- Run [46426739872](https://github.com/eslaulau/FM27-Exporter/actions/runs/46426739872) 字段扫描成功；失败发生于 .pdata 阶段。Artifact 15381142886，SHA-256 b737e5d215d79c36c733f73900c99eab61d399646b6b51af9e08517bde4675ca。98 个种子中仅两个固定锚点解析成功，原因已核实：scan 输出 function_rva，而 extractor 明确要求 VA；此前将 RVA 原样写入 seeds 是地址空间错误，不是二进制/运行时函数表异常。
- 复用该 artifact 的完整 xref 重新筛选时发现 Capstone 将 LEA 地址计算也标记为 READ；例如 RVA 0x1717D0 仅有对 +0x100/+0x108/+0x110/+0x114 的 LEA，没有数据读取。将 LEA 排除后，满足“同一非栈基址读取 +0x114 且至少四个不同字段”的真实数据读取候选由 96 降为 45 个函数（再加两个固定锚点）。该离线重筛只用于修正规则，不作为 Ghidra 语义证据。
- 修复 RVA→VA：按 PE ImageBase 0x180000000 转换，报告同时保留 selected_reader_function_rvas 与 selected_reader_function_vas。提交 16d2d5f7b52ebe1a76c179b136c07e8f89eb2d02。
- 修复 LEA 误判：候选分组只接受 access 含 READ 且 mnemonic != lea。提交 1eb3b81a3650f86eb69b149fce8dadc675166fb7。地址修复版 Run 46428814753 因新提交触发 concurrency 被取消，不采纳；当前唯一活动 Run [46429159631](https://github.com/eslaulau/FM27-Exporter/actions/runs/46429159631)，使用两项修正后的筛选规则。
- 仍需以新批次 exact .pdata 及完整 Ghidra body 结果确认候选，随后核对同一 MATCH_PLAYER 对象身份；不得把字段 xref 数量或候选排名解释为战术因果。


## 2026-11-30 — 下一条具名战术输入：OOP Duty compact ID

- 已停止 action-code 0x58 descriptor 的全模块偏移 reader 扫描：47 个函数虽已 exact-decompile，但候选结构未通过同一 MATCH_PLAYER/action-record 指针身份验证。
- 推进 OOP duty：读取 MATCH_PLAYER+0x22E4，并与 +0x22D8（IP role）、+0x22DC（IP duty）、+0x22E0（OOP role）在同一基址上的访问关系交叉验证。
- Workflow .github/workflows/fm27-oop-duty-compact-consumers.yml；先做非栈同基址数据 READ 筛选，再做 exact .pdata 与 Ghidra 完整函数体。不得把 OOP Attack/Support 0x5F/0x5E 与 IP 分支混为一谈。
- 下游优先级：同一 MATCH_PLAYER 对象的无球行为决策/候选接受 → 实际动作/位置更新 → 正式事件与比分写入；若字段只是快照/序列化/展示，快速关闭该候选并切换下一具名指令。


## 2026-11-30 — OOP Duty raw-bitfield consumers

- OOP compact ID +0x22E4 is only directly read by MATCH_PLAYER state cloner 0x182B05590; this branch is closed as a direct behavior consumer.
- Follow the original OOP duty source qword +0x13D8 and mask 0x406E00000, including mirror +0x1390 and source record +0x1398.
- Active workflow: .github/workflows/fm27-oop-duty-raw-bitfield-consumers.yml, Run 46432999761. Require exact .pdata, complete Ghidra bodies, same MATCH_PLAYER pointer and a proven OOP decision/action write.


## 2026-11-30 — Verify OOP raw-field numeric consumer

- Raw OOP duty source +0x13D8 has one high-signal numeric consumer candidate: 0x1844D99F0. Under selector/type 2, it adds the raw qword into a numeric accumulator and returns ulonglong.
- Current Run 46433744228 traces direct callers and helper 0x1844837F0; next verify the scalar recipient, branch use, and whether it enters an actual OOP decision/action.
- If it is telemetry/serialization/statistics only, close quickly and move to the next mapped OOP behavior consumer.


## 2026-11-30 — OOP duty mirror +0x1390 consumer trace

- The +0x13D8 numeric consumer candidate was closed as compression/byte-buffer partitioning, not a tactical evaluator.
- Next inspect MATCH_PLAYER+0x1390, the mirror qword populated from +0x13D8 by 0x180103A10. Focus on direct mask tests (0x1800AD790 uses 0x20080120) and qword readers (0x18487EC30, 0x18487F280, 0x1848CF7A0); distinguish per-player refresh from actual OOP decision branches.
- Active Run 46434660266. Require same MATCH_PLAYER pointer, duty-bit branch and actual decision/action output.


## 2026-11-30 — Trace OOP duty position-target output to live movement

- Confirmed OOP Attack Duty bit 23 and OOP Defend Duty bit 21 enter 0x1848CF7A0, a 43 KB player-specific function that calculates and returns a four-float vector.
- Active Run 46435565481 finds direct callers of 0x1848CF7A0. Determine param_2 semantics and trace returned/output floats to actual player movement state/command.
- Only after that, trace match action/event/score path. OOP Support Duty bit 22 remains unconfirmed in this function; do not assume symmetry.


## 2026-11-30 — Trace parent position planner return to live movement state

- Confirmed 0x1848CF7A0 duty-dependent coordinates feed 0x1848B68D0, which further clamps/combines and returns a 16-byte vector through caller-provided param_2.
- Active Run 46436526520 traces direct callers of 0x1848B68D0 and identifies the returned vector recipient. The next proof point is a concrete player movement/target state write, not just another local vector.


## 2026-11-30 — OOP duty position-target upstream trace checkpoint (卡顿保存点)

- Run [46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520) completed successfully. Artifact 15388010401, `FM27-OOP-Duty-Position-Target-Upstream`, ZIP SHA-256 `8c2a4998c44bc9e1974655c420e2f8a3fbf99288f9603e63517f6a43ac72e826`. Native image base `0x180000000`; 26/26 requested seeds resolved to exact `.pdata` ranges, unresolved 0; 26 bounded Ghidra bodies emitted.
- Confirmed chain so far: MATCH_PLAYER OOP duty mirror `+0x1392` bits 23 (OPAttackDuty) and 21 (OPDefendDuty) are tested in `0x1848CF7A0`; it calculates four floats. Its parent `0x1848B68D0` consumes that vector, applies further player/team/boundary constraints, and returns a final 16-byte vector through caller-provided `param_2`.
- Upstream direct-call graph contains 24 direct callers of `0x1848B68D0` (plus one external/indirect-looking entry `0x191F3CC60`). Strongest concrete recipient candidate is `0x180080FF0`: its bounded body calls `0x1848B68D0(lVar19, &fStack_c8, ...)`, computes Euclidean distance from the resulting `fStack_c8/fStack_c4` vector to the current position at `lVar20+0x12D40`, and feeds that distance into subsequent integer candidate scoring/selection branches. This is evidence that the duty-dependent target vector participates in a position/candidate evaluation path; it is NOT yet proof of a live movement command or a committed player position.
- Current proof boundary: OOP Attack/Defend duty → player-specific target-vector calculation → parent planner output → candidate distance/scoring consumer. Still unproven: selected candidate commit into live movement/steering state, actual on-pitch movement, and any formal match event/score consequence. OOP Support Duty bit 22 has not been established in the traced target function; do not infer symmetry.
- Next exact task: trace `0x180080FF0` from the callsite and output vector through winner selection to the first concrete write/dispatch into the same MATCH_PLAYER's live movement/steering state. Track the same `lVar19` player identity and `lVar20` context; distinguish candidate score, temporary vector, queue/telemetry, and actual movement state. Only after a live action is proven should the trace proceed to formal event and scoreboard writers.
- Do not resume broad offset scans, generic event systems, or the closed action-code `0x58` descriptor-reader branch. Do not modify FMF or `fm-ta`; no tactical-performance conclusion is authorized yet.



## 2026-11-30 — Next: action-code-specific event/result trace

- Completed: OOP Attack/Defend duty → same MATCH_PLAYER live position writeback (`+0x140..+0x14C`); selected-player context then reaches the post-writeback action-record coordinator.
- Completed: exact callsite ABI proof that the same 0xD0 record pointer flows from `0x184856010` into `0x1800A32E0`; dispatcher reads action type at `+0xB4`.
- Next: identify which `+0xB4` action code(s) are produced on the `0x18483A490` path, follow only those cases to the first formal event writer, then to goal/score/result writes. Keep same candidate/context/record identities. Do not reopen generic event-array scans or closed descriptor-reader branches.


## 2026-12-01 — Saved checkpoint: OOP Duty action 0x58 acceptance gate

- Integrated evidence report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md` (latest file SHA `e84d7699b611c6457463c902c155c41c27300bce`). It now includes the action-record producer ABI and the exact `0x184996400` acceptance-gate trace.
- Run `46449611665` completed successfully; artifact `15393562329`; exact `.pdata` and Ghidra bodies: 5/5. Run `46447939835` completed successfully; artifact `15393436003`.
- Proven producer path: `0x18483A490` passes the same 0xD0 record to `0x184856010` (arg7), which calls `0x18485B2B0` with that record (arg6); then the same record goes to `0x1800A32E0` (arg4). The producer reads the record's `+0xB4` type after the helper returns.
- `0x18485B2B0` defaults record `+0xB4` to `0x58` (word `0x5858`), with a narrow alternate condition writing `0x0101`. Its target-generation branch calls `0x1848B68D0` with the candidate player and copies the resulting 16-byte target block into the same record.
- Central dispatcher `0x1800A32E0` sends type `0x58/0x6F` through `0x184996400`. The gate checks player state, phase/context flags, movement descriptor consistency, optional heading difference, live-position-to-target distance and target bearing. A failed gate downgrades record type to `0x01`; a passed gate retains the candidate action and updates flags.
- Critical limit: this proves a candidate-action acceptance/suppression gate, not a formal match event, persistent steering write, goal, or scoreboard change. Known player-context persistence copy at `+0x15170` is gated to types `0x02..0x22`, not type `0x58`.
- Next task: trace the same local 0xD0 record after the `0x1800A32E0` gate through the rest of `0x18483A490`; identify its first downstream consumer and whether target/flags/tick/player pointer reach persistent movement or steering state. If discarded, close the 0x58 branch at this gate and resume from the independently proven live XY writeback chain. No broad generic event/telemetry scans; no FMF or `fm-ta` edits.


## 2026-12-01 — OOP duty 0x58 same-player sample path milestone

- Integrated report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, latest commit `c3b6beaa71b04803aba91d0057f0aff5e6c51c0a`.
- Newly connected: `0x18483A490` passes candidate MATCH_PLAYER `lVar28` as arg1 and its exact local 0xD0 record as arg7 to `0x1847E44C0`; the same record is then passed to `0x1800A32E0`. Thus the per-player state machine sees action type 0x58 before the central dispatcher/gate.
- In `0x1847E44C0 case 0x58`, the same player pointer reaches `0x1847F2120` and `0x1847F33C0`. `0x1847F33C0` uses player `+0x80` sample storage and context `+0x170`, calls `0x184709800` for sample/history maintenance, and writes descriptor slots `+0x100..+0x118`.
- Existing `0x1847CD7D0` live-position writer reads the same MATCH_PLAYER sample area and writes live `+0x140..+0x14C`. Object identity is consistent through the global MATCH_PLAYER pointer list. Exact duty-target-to-sample-slot flow and same-cycle readback are still pending; no score/event claim.
- Ordering nuance: `0x1847E44C0` runs before `0x1800A32E0` in `0x18483A490`. The later `0x184996400` downgrade does not prove rollback of the earlier player-state/sample update.
- New exact ABI workflow created: `.github/workflows/fm27-oop-duty-action58-player-sample-writeback.yml`, commit `74a8a849f616c03287f4220d8bbbb1c95e678712`; Run `46543388652` is queued. It resolves exact .pdata/Ghidra bodies and disassembles callsite argument windows for `0x18483A490 → 0x1847E44C0 → 0x1847F2120/0x1847F33C0 → 0x184709800` plus `0x1847C58C0 → 0x1847CD7D0`.
- Next: inspect Run `46543388652` and artifact; verify the target descriptor's qwords and exact sample slots written, then verify `0x1847CD7D0` consumes those slots. If this closes, move to next named tactical input; no FMF/`fm-ta` edits.


## 2026-12-01 — Run 46543388652 exact ABI / live XY consumer update

- Run `46543388652` succeeded; Artifact `15437866467`; artifact SHA-256 `30ea561986dc4e3c7ad55a8cdb3e75c2b238eee42cd1958e472570072072e1b4`; exact .pdata/Ghidra coverage 37/37, unresolved 0; native package SHA remains `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`.
- Exact ABI: `0x18483A490 → 0x1847E44C0` at `0x18483ADF8`; RCX=R15 candidate MATCH_PLAYER, stack arg7 `[RSP+0x30]=RBP` is the same local 0xD0 record. Same record later reaches `0x1800A32E0`.
- Inside the action 0x58 branch, `0x1847E44C0 → 0x1847F2120` at `0x1847E85C4` and `→ 0x1847F33C0` at `0x1847E85E6`; both use RCX=RSI, same player pointer. It also calls `0x184709800` at `0x1847E8634` with RCX=player+0x80, RDX=context+0x170, R8=player+0x80, R9D=-1, stack args context+0x12D40 and zero.
- `0x1847CD7D0` exact body `[0x1847CD7D0,0x1847CE1AE)`, 2,526 bytes: iterates global MATCH_PLAYER list `+0x14EE0`, calls `0x184709800` on each player's `+0x80` sample structure, selects ring/history sample at player `+0x180+(tick%4)*0x20` (or overflow history `+0x170`), and writes four floats to live `+0x140..+0x14C`.
- Confirmed same-player sample/history object and live XY consumer. Still unproven that duty-derived target vector becomes those four sample floats: the immediate sample source is context `+0x170`, while record-derived descriptor also enters `0x1800DD710/0x1800CA460`. Same-cycle ordering and match event/score effects remain unproven.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `fd7c4fb4728db99724818ac3663e6ba0c057e738`.
- Next focused workflow: `46544711423`, `.github/workflows/fm27-oop-duty-action58-target-to-sample-helpers.yml`. It traces only `0x1847F33C0/0x1847E44C0 → 0x1800DD710/0x1800CA460/0x184709800`, with exact .pdata entry disassembly. If target data does not reach sample coordinates, close this branch at scheduling/descriptor state and move to next direct duty consumer. No broad scans or FMF/`fm-ta` changes.


## 2026-12-01 — OOP duty descriptor → sample-coordinate builder handoff

- Run `46544711423` succeeded; Artifact `15439080368`; SHA-256 `bf2743505f6458783958df51262c75d74704d964d8b509c2182f0b774207c1b4`; exact .pdata/Ghidra 7/7, unresolved 0; native package SHA verified.
- Exact `0x1847F33C0 → 0x1800CA460` callsite `0x1847F4BA6`: RCX is candidate `player+0x80` sample object; R9 is the same player's `+0x100` descriptor generated in the 0x58 state path. Stack args select `0x1800CA460 param_8 == NULL` branch.
- `0x1800CA460` stores that `param_4=player+0x100` descriptor pointer in its local request structure and calls `0x184707AA0(param_1, ..., param_3, &uStack_88)`. This is the next direct descriptor consumer.
- `0x1800DD710` writes its own `param_3` vector to sample ring slots `+0x100+(tick%4)*0x20`, but the call from `0x1847F33C0` supplies `player+0x150`, not the duty descriptor. Keep this separate; do not claim it is the duty target sample.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `0be1c7d93d36986a5080a05111c1ee35aaac4399`.
- Next exact workflow: `46545623503`, `.github/workflows/fm27-oop-duty-action58-sample-coordinate-builder.yml`, commit `d409ca7317ed28b0e47b7ae2799ea3cf9a108402`. It decompiles `0x184707AA0` and direct callees and verifies the `0x1800CA460 → 0x184707AA0` ABI. Determine whether the descriptor is dereferenced into sample coordinates; if not, close this branch and move to the next direct OOP duty consumer. No generic scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — OOP duty descriptor reaches the sample-ring record

- Run `46545623503` succeeded; Artifact `15438468400`; SHA-256 `a41c2c6d99e5d36b147899390aa8d8c78634860dbca6454938004b7a4119418f`; exact .pdata/Ghidra 6/6, unresolved 0; native package SHA verified.
- `0x1847F33C0` passes the same player's `+0x100` descriptor and `+0x80` sample object to `0x1800CA460`. `0x1800CA460` saves its incoming descriptor pointer as local `uStack_a8` and calls `0x184707AA0` at exact callsite `0x1800CA7E6`.
- `0x184707AA0` exact body `[0x184707AA0,0x1847097FE)`, 7,518 bytes; its fifth argument is a four-qword pointer. It reads `param_5+0x1F` as a flag and copies `param_5[0..3]` into `param_1[0x10..0x13]`. With `param_1=player+0x80`, this writes the 32-byte ring record at `player+0x180`.
- The established `0x1847CD7D0` reader selects `player+0x180+(tick%4)*0x20` and writes four sample floats to live `player+0x140..+0x14C`. This is a concrete descriptor-to-sample-ring-to-live-position candidate chain.
- Final ABI detail pending: exact full-entry disassembly must confirm RDI at `0x1800CA7E6` is the saved `player+0x100` descriptor pointer placed in stack arg5. Four qwords' scalar interpretation and same-tick ring index/order also pending.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `9cd3bc22d1a4f86a40630e3065bbd07ed44a81b1`.
- Next run `46546340383`, workflow `.github/workflows/fm27-oop-duty-action58-sample-ring-commit-abi.yml`, commit `fe355bb69bda3f3cf6efbe83df88f2f2a1fe1e2a`, disassembles the full exact `.pdata` body of `0x1800CA460` to validate the RDI/stack-arg5 lineage. If proven, close duty-target→sample-ring→live-XY and move to the next named tactical parameter. No broad scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — Final descriptor→sample-ring ABI closure and case attribution correction

- Run `46546340383` succeeded; Artifact `15438024608`; SHA-256 `acf67856ac96a4431bcec6a8fc3aeb66f267a869ace573310a7067fec2609a33`; exact .pdata/Ghidra 5/5, unresolved 0; native package SHA verified.
- Full exact-entry disassembly of `0x1800CA460`: `0x1800CA473 mov r14,r9` saves arg4; `0x1800CA501 mov rdi,r14` preserves it; `0x1800CA7D1 mov [rsp+0x20],rdi` passes it as arg5 to `0x184707AA0` at `0x1800CA7E6`. Thus `184707AA0 param_5 == 1800CA460 param_4` is proven.
- `0x1847F33C0 → 0x1800CA460` at `0x1847F4BA6` supplies arg4=`player+0x100`, arg1=`player+0x80`. `0x184707AA0` copies `param_5[0..3]` into `param_1[0x10..0x13]`, i.e. same player's 32-byte sample record at `+0x180`; it then calls `0x184709800` for sample-history maintenance. `0x1847CD7D0` reads `player+0x180+(tick%4)*0x20` and writes live `+0x140..+0x14C`.
- Corrected case attribution: action `0x58` does **not** call `0x1847F2120`; it builds local target/trajectory data from its 0xD0 record and reaches shared tail `0x1847E4A5D → 0x1847F33C0`. Nearby calls `0x1847E85C4 → 0x1847F2120` and `0x1847E85E6 → 0x1847F33C0` belong to adjacent action `0x62` and are excluded. The exact 0x58 callsite passes the same player in RCX, local target block in R8, record-derived metadata in R9, and match context in RDX/stack arg5.
- Closed mechanism boundary: OOP duty input → same candidate 0xD0 action record → action `0x58` shared tail → same-player `+0x100` descriptor → `0x1800CA460` → `0x184707AA0` → same-player sample ring `+0x180` → `0x1847CD7D0` live XY `+0x140..+0x14C`.
- Remaining task: exact same-tick scheduler ordering and ring cursor/index. Formal match event/goal/scoreboard effect remains unproven. Do not reopen action `0x62` or generic event scans.
- Integrated report latest commit: `2fb530f91404218f3b831b6ed74330224f7b6845`.
- Next: trace only direct callers/common coordinator of `0x18483A490` and `0x1847CD7D0`, and the ring index behavior in `0x184709800`. If same-tick consumption is proven, close this mechanism and move to next named tactical parameter. No FMF/`fm-ta` changes.


## 2026-12-01 — Final descriptor-to-sample-ring ABI closure

- Run `46546340383` succeeded; Artifact `15438024608`; SHA-256 `acf67856ac96a4431bcec6a8fc3aeb66f267a869ace573310a7067fec2609a33`; exact .pdata/Ghidra 5/5, unresolved 0; native package SHA verified.
- Full exact-entry disassembly of `0x1800CA460`: `0x1800CA473 mov r14,r9` saves arg4; `0x1800CA501 mov rdi,r14` preserves it; `0x1800CA7D1 mov [rsp+0x20],rdi` passes it as arg5 to `0x184707AA0` at `0x1800CA7E6`. Therefore `184707AA0 param_5 == 1800CA460 param_4` is exact.
- `0x1847F33C0 → 0x1800CA460` at `0x1847F4BA6` supplies arg4=`player+0x100`, arg1=`player+0x80`. `0x184707AA0` copies `param_5[0..3]` into `param_1[0x10..0x13]`, i.e. the same player's 32-byte sample record at `+0x180`; it then calls `0x184709800` for sample-history maintenance. `0x1847CD7D0` reads `player+0x180+(tick%4)*0x20` and writes live `+0x140..+0x14C`.
- Correct action-case attribution: type `0x58` builds its local target/trajectory block from the 0xD0 record and reaches shared tail `0x1847E4A5D → 0x1847F33C0`. The nearby `0x1847E85C4 → 0x1847F2120` and `0x1847E85E6 → 0x1847F33C0` are action `0x62`, excluded from type-0x58 proof.
- Closed data-object chain: OOP duty input → same candidate 0xD0 action record → action `0x58` shared tail → same-player `+0x100` descriptor → `0x1800CA460` → `0x184707AA0` → same-player sample ring `+0x180` → `0x1847CD7D0` live XY `+0x140..+0x14C`.
- Remaining: exact same-tick scheduling order and ring cursor/index for this candidate. Formal match event/goal/scoreboard effect remains unproven. No broad scans or FMF/`fm-ta` changes.
- Integrated report latest commit: `f02374a5745f41ddc1361063d190285459e83bb3`.
- Next: trace only direct callers/common coordinator of `0x18483A490` and `0x1847CD7D0`, then ring cursor/index in `0x184709800`. If same-tick consumption is proven, close this mechanism and move to next named tactical parameter.


## 2026-12-01 — Bounded same-tick scheduler trace started

- New workflow `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, commit `0fcc6fa966717f405877843c8b3cbfa5a080d247`, Run `46547679292` queued.
- Scope is limited to direct callers of `0x18483A490` (duty-driven candidate action generation) and `0x1847CD7D0` (live XY writeback), then one caller level above those functions. It decompiles only this bounded exact-.pdata caller/coordinator set. No broad scheduler/event scans.
- Goal: establish whether the sample ring record produced by the type-0x58 path is consumed by `0x1847CD7D0` in the same match tick or a later tick, and resolve `tick%4` versus the ring cursor fields `+0x180/+0x188/+0x18C`.
- If a common coordinator/order is not found within this bounded direct-caller set, record that limitation and move to the next named tactical parameter rather than broadening indiscriminately.


## 2026-12-01 — Evidence ledger indexed; action-0x58 callsite attribution corrected

- Integrated report latest commit: `ec52e6068d0fa37db7a3b9abc37bf6f1e401bd46`; evidence ledger now indexes Runs `46543388652`, `46544711423`, `46545623503`, `46546340383` and their exact artifact hashes.
- Important branch correction preserved in the report: type `0x58` reaches `0x1847F33C0` through shared tail `0x1847E4A5D`; the nearby `0x1847F2120` call at `0x1847E85C4` belongs to action type `0x62`, not type `0x58`. The 0x58 evidence uses only the exact shared-tail callsite.
- The exact RDI lineage in `0x1800CA460` is closed: incoming arg4 → R14 → RDI → stack arg5 to `0x184707AA0`. The fifth argument is therefore the same player's `+0x100` descriptor; the callee copies its four qwords into the same player's `+0x180` sample record.
- Current active workflow: Run `46547679292`, `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, bounded direct-caller/common-coordinator trace for `0x18483A490` and `0x1847CD7D0`. It has not yet completed.


## 2026-12-01 — User-requested checkpoint: scheduler trace paused in Ghidra decompilation

- Last confirmed integrated reverse-engineering report SHA: `4d8e69129418a3df36e22fef7f5e52b14f5c5af6`; it includes the duty target → 0x58 record → same-player `+0x100` descriptor → `0x184707AA0` → sample-ring `+0x180` → live XY `+0x140..+0x14C` chain, plus the correction that nearby `0x1847F2120` calls belong to action `0x62`, not `0x58`.
- Evidence ledger now indexes the latest four successful artifacts: Run `46543388652` (37/37 exact .pdata/Ghidra), `46544711423` (7/7), `46545623503` (6/6), and `46546340383` (5/5 with full exact-entry disassembly). Artifact digests and IDs are in the integrated report.
- Current active workflow: Run `46547679292`, `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, commit `0fcc6fa966717f405877843c8b3cbfa5a080d247`. It has successfully completed exact native package verification, direct-caller discovery for `0x18483A490` and `0x1847CD7D0`, one-level caller discovery, and bounded seed construction. At checkpoint time it is still in **Decompile exact action, writeback and coordinator functions**; no artifact or final conclusion exists yet. Do not treat the run as completed.
- Resume instruction: inspect Run `46547679292` status first. If it succeeds, examine the artifact's exact .pdata/Ghidra function bodies to establish same-tick order and ring cursor/index only. If it fails or yields no shared coordinator, stop this branch at the bounded caller boundary; do not expand to generic schedulers.
- After this narrow check, close the OOP-duty movement path and move to the next named tactical parameter, starting with a directly evidenced input consumer. Do not change FMF or `fm-ta`; do not claim match events, goals, scores, or win-rate effects without a separate proven chain and controlled validation.


## 2026-12-01 — Superseding correction: OOP 0x58 descriptor does not prove sample-ring coordinates

- The exact prototype of `0x184707AA0` declares `param_1` as `undefined8 *`. With `param_1=player+0x80`, writes to `param_1[0x10..0x13]` resolve to player `+0x100..+0x118`, **not** player `+0x180`. Its fifth argument is exactly the same player's `+0x100` descriptor (verified through `0x1847F33C0 → 0x1800CA460 → 0x184707AA0` full-entry ABI). The prior claim that the four qwords were written into the `+0x180` sample ring is withdrawn.
- Separately, `0x1847CD7D0` consumes the player's independent sample ring at `+0x180+(tick%4)*0x20` (or overflow history) and writes live XY `+0x140..+0x14C`. The inspected `0x1800DD710` ring writer receives `player+0x150` at the `0x1847F33C0` callsite; no exact value flow from the duty-generated descriptor `+0x100` to these sample coordinates is proven.
- The OOP duty 0x58 position-effect branch is therefore stopped at **same-player descriptor/stage generation and history-helper calls**. It is not confirmed to move the player or influence formal match events, goals, score or results.
- Scheduler run `46547679292` succeeded: Artifact `15438943677`, ZIP SHA-256 `2e704d252662bfa6d939d3895710bfe272cea809cff7053c3efa277a3dca1499`; native package SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 11/11, unresolved 0. In `0x1847C58C0`, `0x1847D3650` runs at `0x1847C59F1`, then live XY writer `0x1847CD7D0` at `0x1847C59FC`; later `0x1847D6F60` runs at `0x1847C622C`. That later branch calls `0x18003FEF0` at `0x1847D7B49`, which calls candidate generator `0x18483A490` at `0x18003FFE6`. Therefore candidate generation occurs after the same coordinator invocation's XY writeback; this establishes order only, not a later-tick consumption.
- New integrated report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `27da50db65d18eabd5ff5efafad01e5015d9470d`. This supersedes earlier 0x58 descriptor→sample-ring→live-XY claims.
- Next research focus returns to the named IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E` same-caller-owned 0xD0 record in `FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`. Follow that exact record after `0x1800A32E0` into a specific action consumer. Do not reopen generic position/sample readers, event-array selector, PI19 or PI31. No FMF/`fm-ta` changes; no one-variable match tests; no formal score claims.


## 2026-12-01 — Selected-player OOP-duty branch closed at descriptor preparation

- Run `46550634430` succeeded; Artifact `15439928327`; ZIP SHA-256 `286c91e68fa2c4e01d34927056269540c71bc6b73f4de740988f8a6526669737`; exact .pdata/Ghidra 15/15, unresolved 0; native package SHA verified.
- Separate selected-player path: `0x1800684E0` calls `0x180080FF0`, stores returned MATCH_PLAYER at context `+0x12D58), and passes same pointer as arg3 to `0x1800552E0`. Match-update path `0x18003FEF0` also reads that pointer and calls `0x1800552E0` with it.
- Exact ABI: `0x1800684E0 → 0x1800552E0` callsite `0x180068740` has stack arg6 `[RSP+0x28]=0); `0x18003FEF0 → 0x1800552E0` callsite `0x1800401A5` also has stack arg6 zero. In exact callee `0x1800552E0`, arg6==0 enters the descriptor-preparation branch (`0x1847F2120/0x184805260/0x1800CA460/0x184707AA0)); the `0x184707690` ring-writer branch only occurs when arg6!=0.
- The arg6==0 path's `0x184707AA0` qword writes target player `+0x100..+0x118), not ring `+0x180). This confirms duty-sensitive selection and descriptor preparation, not sample-ring insertion or live XY change.
- Integrated OOP report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `05f68f58ff7f35dbee01993ad90401d008e560e6`. All OOP position/sample-reader branches are now stopped; no generic ring scans.
- Resume the saved named IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E` path. Current active workflow Run `46551318695`, file `.github/workflows/fm27-ip-duty-record-normalizer-dispatch.yml`, commit `070b030ca001b93d5f5ca0d8eaf06b05e0015e46`, is processing the same 0xD0 record through producer, normalizer `0x18485A2A0), wrapper `0x1842D7AC0), and central dispatcher `0x1800A32E0). Inspect its artifact; next prove the duty-derived target fields and normalized action code stay pointer-continuous through dispatch. No generic scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — IP Attack Duty same-record normalization/dispatch confirmed; pre-dispatch handler active

- Named input remains IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E`. Existing exact body of `0x1848B68D0` compares these IDs and selects different scaling/coefficient paths used in native spatial target calculations.
- Run `46551318695` succeeded; Artifact `15440664011`; ZIP SHA-256 `c184d83a5b4fed338e28cd330aae14d45c9af4240d508df7ea6be5d35d78032c`; exact .pdata/Ghidra 16/16; native package SHA verified.
- Same-record handoff: `0x184856010` calls `0x18485A2A0` at `0x1848569ED` and `0x184859AE3`; full caller ABI windows put RDI into outgoing stack arg5 `[RSP+0x20]` immediately before the normalizer call. This is the caller-owned `param_7` 0xD0 behavior record. The normalizer's arg5 is the 16-byte-chunk record base; it updates target floats and the action byte at `+0xB4` in place (including conditional type-0x58 writes).
- Parent reads the same record's action byte after normalization. Codes `0x53/0x55/0xBA/0xB4` feed player-association bookkeeping; codes `0xAA..0xAF` except `0xAB` can add an internal context record; these are not action/event proof.
- Wrapper `0x1842D7AC0` passes the same output record from `0x184856010` as arg4 to `0x1800A32E0` at `0x1842D7BE5`. Central type `0x58/0x6F) invokes `0x184996400`; false downgrades type to `0x01), true retains it while updating record flags. This is an acceptance/suppression gate, not yet an action executor. Type `0x58) is excluded from the wrapper's persistent record-copy ranges `0x02..0x22` and `0x38..0x49`.
- Detailed report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`, commit `57b8ec2197571dabce1e20566778a75e97bdf4dc`.
- Pre-dispatch handler workflow Run `46552300074` completed with a script failure only in Capstone import (`X86_OP_IMM` imported from wrong module); exact decompilation had succeeded 6/6. Fixed workflow commit `4f70ab7ee6da7ebf233f58b02e4e4ab8f7db8d24` triggered Run `46552799997`, which additionally includes exact target handlers `0x184993770` and `0x18011D910` in the seed set. It is active; inspect its final artifact before conclusions.
- Next decision: if pre-dispatch handlers do not commit or execute the same 0x58 record, close this IP-duty branch at the central acceptance gate and switch to another named tactical parameter with a directly proven action consumer. Do not reopen generic event/position scans. No FMF/`fm-ta` changes, no match trials, no performance/score claims.


## 2026-12-01 09:5x JST — Saved checkpoint: IP Duty same-record → pre-dispatch type 0x6E → persistent snapshot

This entry supersedes earlier statements that the IP Duty trace stopped at the type-0x58 central acceptance gate and the prior handoff that Run 46552799997 was still active. The project charter remains the highest gate: only research that directly advances a named tactical parameter → native behavior/action → match event/result chain is admitted.

### Confirmed since the previous checkpoint

- The named comparison remains IP Attack Duty compact ID `0x5F` vs IP Support Duty `0x5E`; `0x1848B68D0` selects different spatial scaling/coefficient branches.
- Run `46551318695` succeeded (Artifact `15440664011`, ZIP SHA-256 `c184d83a5b4fed338e28cd330aae14d45c9af4240d508df7ea6be5d35d78032c`; native package SHA `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 16/16): the same caller-owned 0xD0 record is passed through `0x184856010` and the in-place normalizer `0x18485A2A0` (both exact normalizer callsites preserve RDI as stack arg5), then through wrapper `0x1842D7AC0` into central dispatcher `0x1800A32E0`.
- Run `46554006444` succeeded after fixing pre-dispatch scan direction/seed handling (Artifact `15441379965`; downloaded artifact SHA-256 `1cbb94c81982e5bbf8262e89b13011bbd013f497307226f149105506e46fa273`).
- Run `46555515118` succeeded (Artifact `15443700918`; downloaded ZIP SHA-256 `dd237311f6879c77a0ad71637d02f1c82d94ee755effde01cd4f09fad5da8bbd`; 7/7 exact .pdata entries, unresolved 0). Exact wrapper order: `0x184856010` → `0x184993770`; if AL=true, copy the same 0xD0 working record to player `+0x1D50` at `0x1842D7B85`; then call `0x18011D910` at `0x1842D7B96` with the same working record; then dispatch that same pointer through `0x1800A32E0` at `0x1842D7BE5`.
- Exact `0x18011D910` range `[0x18011D910,0x18011DAE1)`: writes working record `+0xB4=0x6E`, constructs four floats from incoming arg3 `+0x170` relative to player live XY `+0x140`, writes them to record `+0x00..+0x0F`, and also changes record `+0x84)/`+0x70`. The meaning of type 0x6E and its dispatcher jump-table destination are not yet established.
- Exact `0x184993770` range `[0x184993770,0x184993827)`: checks record `+0xB4) against `0x2A) and may call `0x184709800` with the player's `+0x80) object and incoming arg3 `+0x170). It does not pass the record's target vector as the sample-helper coordinates; do not call this live-position application.
- Run `46554757597` succeeded (Artifact `15443420562`; downloaded ZIP SHA-256 `fc97c280c9af602cf2408db94fcbf3f0fe28736ebaad9004f5eaff782491d316`). Targeted `+0x1D50` scan: 144,876 runtime functions; 31 candidate functions / 24 confirmed memory operands; 15 exact seeds .pdata/Ghidra 15/15. Most references are false positives from other object layouts (dynamic-array capacity triples and unrelated subsystem fields).
- One relevant same-layout object-copy path exists: `0x182B05590` copies player-like subobjects at `+0x1BB0), `+0x1D50), `+0x1AE0), `+0x19D0) through the same helper `0x1842D2570`. This shows the snapshot participates in same-layout copy lifecycle, but it does not prove a native action consumer reads/executes it.

### Current evidence boundary

**Confirmed:** IP duty differential → spatial scaling → same 0xD0 record → in-place normalization → pre-dispatch transformation to action type 0x6E → same record reaches central dispatcher. When the pre-dispatch boolean passes, the pre-transform 0xD0 record is copied to player `+0x1D50` before the working record is transformed.

**Not confirmed:** action-code 0x6E's case/handler; use of the `+0x1D50) snapshot by an actual action executor; player/ball state mutation; formal match event, goal, score or result effect. No win-rate claim.

### One next bounded task

Resolve exact .pdata/body and ABI for helper `0x1842D2570`, called by `0x182B05590` on paired same-layout player subobjects `+0x1BB0` and `+0x1D50`. Determine whether it simply clones/normalizes the record or hands the +1D50 snapshot into an active behavior consumer. Then resolve the central dispatch jump-table entry for type `0x6E` from the full `0x1800A32E0` table. Only follow the exact destination of that entry; do not resume displacement-only generic scans.

No FMF/`fm-ta` changes, no match interventions, no unrelated tool work, and no score/result claims. Detailed report: `docs/reverse-engineering/FM27_27.1.1_IPDutyPersistentRecordAndType6Reentry_20261201.md` (commit `bfd6bd63d17d0cdc6684c56a818e28c044f9dac9`). Integrated duty report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md` (commit `b4f2e8cd11ad22f35d83d0fdaf409980d745771a`).


## 2026-12-01 09:51 JST — Superseding correction: +0x1D50 has a confirmed behavior-record re-entry consumer

Run `46555696299` succeeded; Artifact `15444040071`; downloaded ZIP SHA-256 `fe9597f3e0457e95a59c1cab423d5bece8adf1666d708a35a2d4cb53f56327dc`; native package SHA `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 5/5, unresolved 0.

### Confirmed correction to prior +0x1D50 boundary

- Exact body of `0x184856010` directly tests `MATCH_PLAYER+0x1C64 == 0x6E` (Ghidra char `'n'`) and, when true, copies `0xD0` bytes from the same player's `+0x1D50` into current caller-owned behavior output `param_7`.
- Therefore `+0x1D50` is a confirmed same-player persistent behavior-record **re-entry source** inside the named per-player behavior generator. This supersedes the previous statement that its consumer had not been confirmed.
- Keep two numerically equal 0x6E fields separate: `0x18011D910` sets working-record `+0xB4=0x6E`; `0x184856010` checks player-state `+0x1C64=0x6E` before reloading `+0x1D50`. No dataflow edge from the first write to the second state field is proven.
- Exact +0x1C64 scan: 144,876 functions; 253 candidate functions; 965 confirmed memory operands; 25 direct writes. No direct immediate 0x6E store. A priority register-fed writer is `0x18481A6A0), instruction RVA `0x481E915`: `mov byte ptr [rsi + 0x1c64], al`.

### New next task — trace the state producer, not another offset scan

Resolve exact .pdata/body of `0x18481A6A0` and its direct callers. Trace the source of AL and prove whether it can be 0x6E for the same MATCH_PLAYER object. Follow only exact same-object value flow. If that state producer is not linked to the current duty record, stop. Do not repeat the +0x1D50 offset scan or reopen OOP position branches.

Detailed report: `docs/reverse-engineering/FM27_27.1.1_IPDutyPersistentRecordAndType6Reentry_20261201.md`, latest addendum commit `c35edcec764b06abc05b16c6fdc12387ca3ab16e`. Integrated duty report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`, update commit `0019060ae1650f1d5635c26f7d98e6c3f84e1a47`.

The named IP Attack Duty `0x5F` vs Support Duty `0x5E` path remains active. No FMF/`fm-ta` edits, no match interventions, no formal event/goal/score/result or win-rate claims.


## 2026-12-01 — IP Duty +1BB0 action-byte provenance and persistent-record copy boundary

- Named input: IP Attack Duty compact ID \`0x5F\` versus IP Support Duty compact ID \`0x5E\`. The already-proven same-record path remains: \`0x1848B68D0\` selects different spatial scaling branches; the caller-owned 0xD0 behavior record passes through \`0x184856010\`, normalizer \`0x18485A2A0\`, and wrapper \`0x1842D7AC0\`.
- Layout correction: \`MATCH_PLAYER+0x1C64 == MATCH_PLAYER+0x1BB0+0xB4\`. The \`0x6E\` check in \`0x184856010\` reads the action byte inside the stored \`+0x1BB0\` 0xD0 input record. When it equals \`0x6E\`, the generator reloads the same player's \`+0x1D50\` 0xD0 snapshot into its current output record.
- Run \`46558855015\`, Artifact \`15445020842\`: exact writer \`0x18481A6A0\` and its two direct callers were decompiled. At store \`0x18481E915\`, the byte comes from stack local \`[rsp+0x68]\`; the local was loaded from \`BL\`, explicitly set to \`0x82\` at \`0x18481E744\`. This writer does not produce \`0x6E\`; close this writer candidate. Direct callers: \`0x1847C58C0\` and \`0x1847FD470\`.
- Exact type-\`0x6E\` dispatcher slot: \`0x1800A32E0\` reads action byte \`record+0xB4\`, subtracts 2, and indexes a signed-relative jump table. Type \`0x6E\` uses index \`0x6C\`, slot VA \`0x18520E6A0\`, and resolves to \`0x1800A61FB\`, the same target as the out-of-range default. There is no type-specific \`0x6E\` action handler in this dispatcher.
- Run \`46559972949\`, Artifact \`15444848177\`: \`0x1842D2570\` has no independent \`.pdata\` entry and is not inside another registered runtime function. It was not represented as a Ghidra/.pdata function. Its bounded 89-instruction leaf disassembly, from the call entry through the first RET, shows source record \`+0xB4\` copied to destination \`+0xB4\`, plus pointer remapping for \`+0x60\` and \`+0x68\`; all pre-RET branch targets stay inside the bounded block.
- Exact caller \`0x182B05590\` invokes that helper for paired source/destination subrecords \`+0x1BB0\`, \`+0x1D50\`, \`+0x1AE0\`, and \`+0x19D0\`. Direct caller \`0x182AFC710\` invokes \`0x182B05590\` across its pointer slots. This establishes action-byte propagation in an object-copy path, not the original producer of \`0x6E\`.
- Run \`46561130355\`, Artifact \`15444699828\`, performed the corrected intersection scan: 19,445 direct calls to helper \`0x184C35210\`; 259 non-stack references to \`+0x1BB0\`; 23 functions had a nearby \`+0x1BB0\` reference and direct helper call; 44 callsites were direction-classified (29 \`READ_INPUT_1BB0\`, 2 \`WRITE_INPUT_1BB0\`, 1 \`READ_SNAPSHOT_1D50\`, 1 \`WRITE_SNAPSHOT_1D50\`, 14 unresolved). All 24 selected function seeds resolved to exact \`.pdata\` entries, unresolved 0.
- Two destination-\`+0x1BB0\` writes were confirmed: \`0x1800A1AB0\` at \`0x1800A1BF8\` (copies a stack-local 0xD0 buffer back into \`[RSI+0x1BB0]\`); and \`0x184C0E300\` at \`0x184C0E34D\` (copies the function's incoming source pointer in RDX into \`[R14+0x1BB0]\`). These are new direct writer candidates, not yet proof that either sets byte \`+0xB4\` to \`0x6E\`.
- Run \`46561130355\` failed only in the Ghidra step before decompilation: the workflow read stale key \`candidate_writer_functions\`, whereas the produced JSON correctly uses \`confirmed_destination_1bb0_writer_functions\`. It is a workflow/report-key bug, not a native-analysis failure.
- Corrected workflow commit: \`191e0d7bfe3ff0ce6424736abc7f7fe1d0fecdb3\`. New Run \`46561706731\` is the current retry; inspect its final artifact and exact-body results before attributing semantics to either writer.
- Evidence boundary remains: type \`0x6E\` is a persistent input-record marker read from \`MATCH_PLAYER+0x1BB0+0xB4\`; one alternative field writer \`0x18481A6A0\` writes \`0x82\`; the central dispatcher routes \`0x6E\` to its default; and the object-copy helper propagates the action byte. The two newly found writeback callers still need exact bodies and source-byte lineage. Do not claim a player action, formal match event, goal, score or result effect yet.
- No FMF or \`fm-ta\` changes; no match interventions; no general memcpy caller expansion. Next: complete exact decompilation of the two \`+0x1BB0\` writeback callers, trace the source byte at record \`+0xB4\`, and stop this subbranch if neither writes \`0x6E\`.
