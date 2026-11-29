# SDC 领域词汇表与工程术语规范（`CONTEXT.md`）

本文件为 `mall` 课程实验的共享领域词典，只界定领域概念与不可混淆边界，不含实现细节。

## 一、核心工程词汇（基于 `codebase-design`）

- **Module（模块）**：具有明确对外 **Interface** 与内部 **Implementation** 的独立单元（可为类、包或子模块）。
- **Interface（接口）**：调用方与测试必须知道的全部契约（含签名、前/后置条件、不可变约束、异常语义、排序规则及性能/调用次数上限），不仅指 Java `interface` 关键字。
- **Seam（接缝）**：不修改调用处即可替换行为或依赖的边界位置；**只有当存在两类及以上真实适配器（如生产与内存替身）时才是真接缝，单适配器抽象只是假想间接层**。
- **Adapter（适配器）**：位于接缝处满足接口契约的具体实现角色。
- **Depth / Leverage / Locality**：窄接口背后封装高复杂度即深模块，能提高调用方复用杠杆并把变更局限在单一模块内。

## 二、业务与架构领域术语

- **订单取消四入口 vs 三路启用 vs 两份基线补偿（`oms_order`）**：
  - 基线 `baseline-dcaa93b3` 中，用户取消接口（`POST /order/cancelUserOrder`）、延迟消息消费者（`CancelOrderReceiver`）与管理员超时取消接口（`POST /order/cancelTimeOutOrder`）三路启用，另有注释未启用的定时任务 `OrderTimeOutCancelTask`，合称 4 处历史取消入口；`POST /order/cancelOrder` 仅发送延迟取消消息，本身不直接改库关闭订单。
  - 基线 `OmsPortalOrderServiceImpl` 在 `cancelTimeOutOrder`（267–294）与 `cancelOrder`（297–325）两处各写一份补偿逻辑。
- **权威库存源（`pms_sku_stock` vs `pms_product`）**：SKU 级实时库存（`stock`）与下单锁定库存（`lock_stock`）以 `pms_sku_stock` 为权威数据源，`可售库存 = stock - lock_stock`；`pms_product.stock` 与 `low_stock` 为非实时维护的冗余字段，不得作为锁库、扣库或阈值预警的权威源。
- **逆向生成边界（`mall-mbg`）**：`mall-mbg/src/main/java/com/macro/mall/model` 与 `mapper` 均为代码生成器产物，课程实验中**禁止直接手工修改**，定制 SQL 与映射放在各应用模块 `src/main/resources/dao/` 及对应 `Dao` 接口。
- **有效业务红灯（`Failures > 0, Errors == 0, Skipped == 0`）**：测试代码成功编译、进入目标业务逻辑并因当前行为不符合新规格而触发断言失败；依赖下载、编译报错、Mockito Agent 初始化异常与容器连接失败均归类为环境/前置问题（`error`/`absent`/`skipped`），不得冒充业务红灯。
- **AI 能力边界（W7）**：只读自然语言解析在严密输入验证、字段白名单与确定性数据库查询护栏之后工作；LLM 不得直接生成可执行 SQL、不越权读取跨会员隐私数据、不执行写库或金额计算。
