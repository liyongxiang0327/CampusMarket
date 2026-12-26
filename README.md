# 校园集市（CampusMarket）

> 移动应用开发技术课程设计（选题 6：校园集市 / 综合商城）
> 开发者：李勇翔　学号：202434076224　班级：240762　学校：河南财经政法大学

## 一、开发环境

- 操作系统：Windows 10/11（64 位）
- JDK：JDK 17（Temurin 17.0.21；也可用 Android Studio 自带 JBR 17）
- Gradle：8.6（工程自带 `gradlew` / `gradlew.bat`，`gradle-wrapper.properties` 配置了国内镜像分发地址）
- Android Gradle Plugin：8.2.2
- Android SDK：Compile SDK 34、Build-Tools 34.0.0；Min SDK 24（Android 7.0），Target SDK 34
- 依赖下载：根目录 `build.gradle` 优先配置阿里云 Maven 镜像（google / public / central），同时保留 google() 与 mavenCentral()
- 版本管理：Git（仓库按 M1 数据层 → M2 核心交易闭环 → M3 系统机制与扩展 → 测试与文档 分阶段提交）

## 二、编译与运行步骤

### 1. 配置本地 SDK 路径
Android Studio 打开工程根目录会自动生成 `local.properties`。
命令行编译时请确认 `local.properties` 中指向本机 Android SDK：
```properties
sdk.dir=C:\\Users\\你的用户名\\AppData\\Local\\Android\\Sdk
```

### 2. 命令行一键编译与单元测试
Windows：
```bat
gradlew.bat clean assembleDebug testDebugUnitTest
```
产物位置：`app/build/outputs/apk/debug/app-debug.apk`。

也可直接用 Android Studio 点击 **Run 'app'** 安装到模拟器或真机（Android 7.0 / API 24 及以上）。

### 3. 演示账号
- 默认登录账号：`202434076224`，密码：`123456`（登录页有“一键填入演示账号”按钮）
- 备用卖家账号：`seller02` / `123456`、`xiaoming` / `123456`
- 首次启动自动写入 3 个用户与 10 条在售商品种子数据；其中 3 件商品归属默认账号，方便直接测试编辑与删除。

## 三、目录与模块说明

| 包 / 目录 | 说明 |
| --- | --- |
| `data/DBHelper.java` | SQLiteOpenHelper 单例封装，开启外键，创建 5 张表与索引 |
| `data/*Dao.java` | `UserDao`、`ProductDao`、`CartDao`、`OrderDao` 业务数据访问；商品写操作统一经自定义 ContentProvider，订单下单使用 SQLite 事务 |
| `data/SeedData.java` | 首次启动初始化演示账号与商品 |
| `provider/MarketContentProvider.java` | 自定义 ContentProvider，authority 为 `com.liyx.campusmarket.provider`，支持 query/insert/update/delete、getType，写操作后调用 `notifyChange` 并发送全局广播 |
| `receiver/DataChangeReceiver.java` | 接收全局数据变更广播，把广播信息写入 SharedPreferences；收到 Service 的提醒消息时发送系统通知 |
| `service/ReminderService.java` | 前台 Service，启动时及按周期定时检查购物车/在售商品，通过广播交给 Receiver 发通知 |
| `util/PrefUtils.java` | SharedPreferences 封装（会话、记住我、深色模式、通知开关、默认排序、定时周期） |
| `util/ImageUtils.java` | 图片解码采样、压缩为最长边 1080px 的 JPEG 并保存到私有 File 目录 |
| `util/BackupUtils.java` | 商品数据导出为 JSON 文件备份与从备份恢复 |
| `util/SecurityUtils.java` | 密码加盐 SHA-256 哈希 |
| `ui/` | 16 个 Activity：Welcome、Login、Register、Main、ProductList、ProductEdit、ProductDetail、Cart、Checkout、OrderList、OrderDetail、Contacts、Settings、Profile、Network、ChatBot |
| `adapter/` | `ProductAdapter`、`CartAdapter`、`OrderAdapter`、`TwoLineAdapter`（RecyclerView 适配器） |
| `src/test/` | `MarketLogicUnitTest` 纯 JVM 单元测试（价格校验、手机号、金额格式化、哈希） |

## 四、功能与课程知识点对应

1. **账号体系**：登录、注册（含确认密码、账号唯一与手机号校验）、记住我自动登录、退出登录清理会话（SharedPreferences）。
2. **商品闭环**：列表展示 → 新增（非法输入拦截）→ 修改（Intent `startActivityForResult` + `setResult` 回传）→ 删除（AlertDialog 确认）→ 关键词/分类/状态筛选与价格排序，支持下拉刷新、左右滑动删除与“只看我的发布”。
3. **购物车与结算**：数量加减、勾选合计、左滑/按钮删除；结算页支持 `ACTION_PICK` 拉起系统联系人选择器，或进入通讯录模块用运行时权限读取 `ContactsContract` 后通过 Intent 回传姓名与电话。
4. **订单快照**：SQLite 事务写入 `order`（保留字用双引号包裹）与 `order_item`（保存名称、价格、数量、封面快照），同步修改商品状态并清理购物车；支持确认收货与查看明细。
5. **自定义 ContentProvider**：跨组件 URI `content://com.liyx.campusmarket.provider/product` 查询与 `notifyChange`，列表页 ContentObserver 自动刷新。
6. **广播机制**：商品/购物车/订单变更发送自定义显式广播，主界面、商品列表、购物车、订单页动态 Receiver 接收后自动刷新并显示同步时间。
7. **Service**：前台定时提醒服务，启动立即执行一次检查并按设置周期循环；通过广播与 Receiver 联动发送系统通知；设置页可启动、停止、立即执行一次检查并查看运行日志摘要。
8. **网络编程与多媒体**：`HttpURLConnection` 子线程请求 JSON + `org.json` 解析 + `WebView` 展示公告；相机拍照与相册选图保存封面。
9. **体验与加分项**：深色模式（DayNight 主题）、JSON 数据导出/导入备份、下拉刷新与滑动删除、拍照上传、内置问答机器人小助手。

## 五、测试与验收记录

- 单元测试：`app/src/test/java/com/liyx/campusmarket/MarketLogicUnitTest.java`，覆盖商品价格正数校验、手机号格式校验、金额格式化与加盐 SHA-256 一致性，离线执行 `testDebugUnitTest` 全部通过。
- 集成验收：在 Android 14（API 34，1080×2400）模拟器完成 9 个阶段端到端回归测试，产出 37 张实测运行截图（编号 01～37，逐张对应实验报告正文引用），覆盖注册回传、登录会话、商品 CRUD（列表/新增/修改/删除/查询双证据）、通讯录读取与 ACTION_PICK、事务下单与快照、Provider 跨进程写入自动刷新、前台 Service 通知、深色模式与版权署名、JSON 备份恢复、HTTP JSON 与问答助手。
- 离线编译：如本机已缓存 AGP 8.2.2 与 Gradle 8.6 依赖，可加 `--offline` 加速构建；未联网环境下 `gradle-wrapper.properties` 已指向腾讯云镜像。
