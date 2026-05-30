# 鲜淘优选 - 社区自提柜临期食品荷兰式拍卖系统

## 项目简介

本系统是面向社区自提柜的临期食品荷兰式拍卖平台，通过自动降价机制快速消化临期商品，减少食物浪费，同时为社区居民提供优惠购物渠道。

### 核心特性

- 🎯 **荷兰式拍卖**：商品价格随时间自动递减，越晚越便宜
- ⚡ **实时价格推送**：WebSocket 实时推送价格变化
- 🔒 **一键锁单**：锁定商品后3分钟内扫码取货
- 📊 **动态价格走势**：ECharts 可视化展示价格变化
- 🔄 **定时降价**：每5分钟根据临期公式自动调整价格
- 🛡️ **乐观锁机制**：防止超卖，保证数据一致性

## 技术栈

### 后端
- **框架**: Spring Boot 3.2.x + JDK 17
- **数据库**: MySQL 8.0 + Spring Data JPA
- **WebSocket**: Spring WebSocket + STOMP 协议
- **定时任务**: Spring Scheduled
- **API文档**: SpringDoc OpenAPI (Swagger)

### 前端
- **框架**: Vue 3.4 + Composition API
- **构建工具**: Vite 5.x
- **状态管理**: Pinia 2.x
- **图表库**: Apache ECharts 5.x
- **图标**: Lucide Vue
- **样式**: Tailwind CSS 3.x

## 项目结构

```
aq3/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/community/fridgeauction/
│   │   ├── config/            # 配置类
│   │   ├── controller/        # 控制器
│   │   ├── dto/               # 数据传输对象
│   │   ├── entity/            # 实体类
│   │   ├── enums/             # 枚举类
│   │   ├── repository/        # 数据访问层
│   │   └── service/           # 业务逻辑层
│   ├── src/main/resources/
│   │   ├── application.yml    # 应用配置
│   │   └── schema.sql         # 数据库初始化脚本
│   └── pom.xml
├── src/                        # Vue 3 前端
│   ├── components/             # 组件
│   ├── composables/            # 组合式函数
│   ├── pages/                  # 页面
│   ├── router/                 # 路由
│   ├── stores/                 # 状态管理
│   ├── types/                  # 类型定义
│   └── api/                    # API 接口
└── .trae/documents/           # 项目文档
    ├── prd-community-fridge-auction.md
    └── tech-architecture.md
```

## 快速开始

### 数据库配置

1. 启动 MySQL 服务
2. 创建数据库并执行初始化脚本：
   ```bash
   mysql -u root -p < backend/src/main/resources/schema.sql
   ```
3. 修改 `backend/src/main/resources/application.yml` 中的数据库连接配置

### 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动

- API 文档: http://localhost:8080/swagger-ui.html
- WebSocket 端点: ws://localhost:8080/ws

### 启动前端

```bash
npm install
npm run dev
```

前端服务将在 `http://localhost:3000` 启动

## 核心功能说明

### 荷兰式拍卖定价公式

```
当前价格 = 上一次价格 × (1 - 降价系数 × 临期紧急系数)
```

- 基础降价系数：每5分钟降价 2%
- 临期紧急系数：越接近过期，降价速度越快
- 最低价格保护：不会低于设定的最低价格

### 锁单流程

1. 用户点击「一键锁单」按钮
2. 系统使用乐观锁尝试锁定商品
3. 锁单成功后生成取货码和柜号
4. 用户有 **3分钟** 时间前往自提柜取货
5. 超时未取货则自动取消订单，商品重新上架

### WebSocket 实时推送

- 订阅 `/topic/prices`：接收所有商品价格更新
- 订阅 `/topic/price/{itemId}`：接收特定商品价格更新

## API 接口

### 商品相关
- `GET /api/auction/items` - 获取商品列表
- `GET /api/auction/items/{id}` - 获取商品详情
- `GET /api/auction/items/{id}/price-history` - 获取价格历史

### 订单相关
- `POST /api/auction/lock` - 一键锁单
- `GET /api/auction/orders` - 获取用户订单列表
- `POST /api/auction/orders/{id}/pickup` - 确认取货

## 开发说明

### 后端开发
- 主入口: `FridgeAuctionApplication.java`
- 定时任务: `PriceCalculationService.calculateAndUpdatePrices()` 每5分钟执行
- WebSocket 配置: `WebSocketConfig.java`

### 前端开发
- 主入口: `src/main.ts`
- 价格图表组件: `src/components/PriceChart.vue`
- WebSocket 连接: `src/composables/useWebSocket.ts`

## 注意事项

1. 确保 MySQL 服务已启动
2. 后端启动前请先创建数据库
3. 定时降价任务每5分钟执行一次，实际测试时可调整频率
4. WebSocket 连接需要后端服务正常运行

## 许可证

MIT License
