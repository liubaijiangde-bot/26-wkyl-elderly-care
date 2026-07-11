# 中州养老管理系统

基于 **若依 (RuoYi-Vue)** 框架开发的养老业务管理系统，采用前后端分离架构。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 4.0.6 |
| Java | JDK | 17 |
| ORM | MyBatis + MyBatis-Plus | 3.5.9 |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis | - |
| 连接池 | Druid | 1.2.28 |
| 前端框架 | Vue 3 (Composition API) | 3.4 |
| 构建工具 | Vite | 5.3 |
| UI 组件 | Element Plus | 2.7 |
| 状态管理 | Pinia | 2.1 |
| API 文档 | SpringDoc (Swagger) | 3.0 |

## 项目结构

```
master/
├── backend/zzyl/                    # 后端 Maven 多模块项目
│   ├── zzyl-admin/                  # 启动入口 (Spring Boot)
│   ├── zzyl-common/                 # 通用工具、BaseEntity、SecurityUtils
│   ├── zzyl-framework/              # 安全配置、MyBatis/MyBatis-Plus 配置
│   ├── zzyl-system/                 # 系统管理（用户、角色、菜单、字典）
│   ├── zzyl-quartz/                 # 定时任务
│   ├── zzyl-generator/              # 代码生成器（Velocity 模板已改造）
│   └── zzyl-nursing-platform/       # 护理业务模块 ★
│       └── src/main/java/com/zzyl/nursing/
│           ├── controller/          # NursingProjectController
│           ├── domain/              # NursingProject (MyBatis-Plus 实体)
│           ├── mapper/              # NursingProjectMapper
│           └── service/             # INursingProjectService + impl
└── frontend/ruo-yi-vue3-master/     # Vue3 前端
    └── src/
        ├── api/nursing/             # 护理模块 API (project.js)
        └── views/nursing/project/   # 护理项目页面 (index.vue)
```

## 环境要求

- **JDK** 17+
- **Node.js** 18+
- **MySQL** 8.0
- **Redis**
- **Maven** 3.9+（可通过 IDEA 内置 Maven 使用）

## 快速开始

### 1. 后端

```bash
cd backend/zzyl

# IDEA 方式（推荐）：
# 右键 → Maven → Reload All Maven Projects
# 运行 RuoYiApplication.java

# 命令行方式：
mvn install -DskipTests
mvn -pl zzyl-admin spring-boot:run
```

后端默认运行在 `http://localhost:8080`

### 2. 前端

```bash
cd frontend/ruo-yi-vue3-master
npm install
npm run dev
```

前端默认运行在 `http://localhost:80`

### 3. 访问

浏览器打开 `http://localhost`，默认账号 `admin/admin123`
### 4. 微信小程序

```bash
1.修改配置backend/zzyl-cp423/zzyl-admin/src/main/resources/application.yml
152# 微信小程序配置
wechat:
  appId: 修改成自己的
  appSecret: 修改成自己的

2.修改mp-weixin/project.config.json
 "appid": "修改成自己的"
```

## 代码生成器改造

已对 `zzyl-generator` 模块的 Velocity 模板进行以下改造：

| 改造项 | 说明 |
|--------|------|
| **Lombok** | 实体类自动生成 `@Data`、`@ToString`，不再手写 getter/setter |
| **MyBatis-Plus** | Mapper 继承 `BaseMapper`，Service 使用 `IService`/`ServiceImpl` |
| **Swagger** | Controller 添加 `@Tag`/`@Operation`，字段添加 `@Schema` |
| **LocalDateTime** | 时间类型从 `Date` 改为 `LocalDateTime` |
| **雪花 ID 精度** | 主键添加 `@JsonFormat(Shape.STRING)` 防止 JS 精度丢失 |

修改的模板文件：
- `vm/java/domain.java.vm`
- `vm/java/mapper.java.vm`
- `vm/java/service.java.vm`
- `vm/java/serviceImpl.java.vm`
- `vm/java/controller.java.vm`
- `vm/java/sub-domain.java.vm`
- `vm/xml/mapper.xml.vm`

同步修改的 Java 配置：
- `GenConstants.java` — `TYPE_DATE = "LocalDateTime"`
- `VelocityUtils.java` — import 改为 `java.time.LocalDateTime`
- `VelocityInitializer.java` — 文件系统加载模板 + 防重复初始化

## 护理项目模块

### 数据库表

```sql
CREATE TABLE nursing_project (
  id bigint AUTO_INCREMENT PRIMARY KEY,
  name varchar(100) COMMENT '名称',
  order_no int COMMENT '排序号',
  unit varchar(50) COMMENT '单位',
  price decimal(10,2) COMMENT '价格',
  image varchar(255) COMMENT '图片',
  nursing_requirement varchar(255) COMMENT '护理要求',
  status int DEFAULT 1 COMMENT '状态（0禁用 1启用）',
  create_by varchar(50) COMMENT '创建人',
  create_time datetime COMMENT '创建时间',
  update_by varchar(50) COMMENT '更新人',
  update_time datetime COMMENT '更新时间',
  remark varchar(255) COMMENT '备注'
);
```

### 菜单路径

系统工具 → 护理项目（菜单 SQL 在 `ruoyi_gen/projectMenu.sql`）

## 已知修复项

| 问题 | 修复 |
|------|------|
| `maven-compiler-plugin:4.0.0` 不存在 | 改为 `3.13.0` |
| `DataSourceAutoConfiguration` 被排除 | 移除 `exclude` |
| `SqlSessionFactoryBean` 不兼容 MyBatis-Plus | 改用 `MybatisSqlSessionFactoryBean` |
| 审计字段未自动填充 | Controller 手动设置 `createBy/createTime/updateBy/updateTime` |
| JS Long 精度丢失 | 主键 `@JsonFormat(Shape.STRING)` 序列化为字符串 |
| 前端 form 未定义导致页面崩溃 | 改用简单 `ref()` 替代 `toRefs` |
| 字典下拉不显示 | 改用 `useDict` 直接导入 + 设置 200px 宽度 |

## 注意事项

- 推送 Git 时**不要提交真实数据库 IP 和密码**（`application.yml` 和 `application-druid.yml` 中的 `***REMOVED***`）
- IDEA 点击 Run 前先确保 Maven 已编译（否则 `target/classes` 可能缺少配置文件）
- `devtools.restart.enabled` 已设为 `false`（避免与 MyBatis-Plus 类加载器冲突）
