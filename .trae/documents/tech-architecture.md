## 1. 架构设计

```mermaid
graph TD
    subgraph "前端层"
        A["Vue 3 + Vite"]
        A1["ECharts 价格走势图"]
        A2["WebSocket 客户端"]
        A3["Pinia 状态管理"]
        A4["Vue Router 路由"]
    end
    
    subgraph "后端层"
        B["Spring Boot 3.x"]
        B1["WebSocket 服务端"]
        B2["Scheduled 定时任务"]
        B3["AuctionController REST API"]
        B4["价格计算服务"]
        B5["订单锁单服务"]
    end
    
    subgraph "数据层"
        C["MySQL 8.x"]
        C1["商品表 auction_item"]
        C2["价格历史表 price_history"]
        C3["订单表 auction_order"]
        C4["用户表 user"]
    end
    
    A -->|HTTP/REST| B3
    A2 -->|WebSocket| B1
    B2 -->|每5分钟触发| B4
    B4 -->|更新价格| C1
    B4 -->|记录历史| C2
    B4 -->|价格变化| B1
    B3 -->|锁单请求| B5
    B5 -->|更新状态| C1
    B5 -->|创建订单| C3
    B -->|JPA/Hibernate| C
```

## 2. 技术描述

### 2.1 前端技术栈
- **框架**：Vue 3.4.x + Composition API
- **构建工具**：Vite 5.x
- **状态管理**：Pinia 2.x
- **路由**：Vue Router 4.x
- **图表库**：Apache ECharts 5.x（用于价格走势图）
- **UI 框架**：Element Plus 2.x（组件库）
- **HTTP 客户端**：Axios 1.x
- **WebSocket**：原生 WebSocket API + 重连机制
- **样式**：Tailwind CSS 3.x + Scss

### 2.2 后端技术栈
- **框架**：Spring Boot 3.2.x
- **Java 版本**：JDK 17
- **数据库**：MySQL 8.0
- **ORM**：Spring Data JPA + Hibernate 6.x
- **WebSocket**：Spring WebSocket
- **定时任务**：Spring Scheduled
- **连接池**：HikariCP
- **API 文档**：SpringDoc OpenAPI 2.x

### 2.3 关键技术点
- **荷兰式拍卖定价公式**：`当前价格 = 原价 × (1 - 降价系数 × 已过时间比例 × 临期紧急系数)`
- **定时降价**：@Scheduled(cron = "0 */5 * * * *") 每5分钟执行一次
- **WebSocket 实时推送**：订阅主题 `/topic/price/{itemId}` 接收价格更新
- **分布式锁**：使用数据库乐观锁（版本号）防止超卖
- **3分钟超时机制**：订单创建后启动延迟任务，超时自动取消

## 3. 路由定义

| 路由路径 | 页面名称 | 说明 |
|----------|----------|------|
| / | 拍卖大厅首页 | 展示所有正在拍卖的商品列表 |
| /item/:id | 商品详情页 | 展示单个商品详情和价格走势图 |
| /orders | 我的订单页 | 展示用户的锁单记录和取货状态 |
| /admin | 管理后台 | 商品管理、订单查询（预留） |

## 4. API 定义

### 4.1 类型定义

```typescript
// 商品信息
interface AuctionItem {
  id: number;
  name: string;
  description: string;
  imageUrl: string;
  originalPrice: number;
  currentPrice: number;
  minPrice: number;
  stock: number;
  status: 'ACTIVE' | 'LOCKED' | 'SOLD' | 'EXPIRED';
  expireTime: string;
  createTime: string;
  updateTime: string;
  version: number;
}

// 价格历史记录
interface PriceHistory {
  id: number;
  itemId: number;
  price: number;
  timestamp: string;
}

// 锁单请求
interface LockRequest {
  itemId: number;
  userId: number;
}

// 锁单响应
interface LockResponse {
  success: boolean;
  orderId?: number;
  pickupCode?: string;
  lockerNumber?: string;
  expireTime?: string;
  message?: string;
}

// 订单信息
interface AuctionOrder {
  id: number;
  itemId: number;
  userId: number;
  price: number;
  pickupCode: string;
  lockerNumber: string;
  status: 'LOCKED' | 'PICKED_UP' | 'EXPIRED' | 'CANCELLED';
  lockTime: string;
  pickupExpireTime: string;
  pickupTime?: string;
}

// WebSocket 价格更新消息
interface PriceUpdateMessage {
  itemId: number;
  newPrice: number;
  originalPrice: number;
  discount: number;
  timestamp: string;
}
```

### 4.2 REST API 列表

| 请求方法 | 路径 | 说明 | 请求参数 | 响应 |
|----------|------|------|----------|------|
| GET | /api/auction/items | 获取拍卖商品列表 | page, size, status | Page\<AuctionItem\> |
| GET | /api/auction/items/{id} | 获取商品详情 | id | AuctionItem |
| GET | /api/auction/items/{id}/price-history | 获取价格历史 | id | List\<PriceHistory\> |
| POST | /api/auction/lock | 一键锁单 | LockRequest | LockResponse |
| GET | /api/auction/orders | 获取用户订单 | userId, status | List\<AuctionOrder\> |
| POST | /api/auction/orders/{id}/pickup | 确认取货 | id, pickupCode | boolean |

## 5. 后端架构图

```mermaid
graph TD
    subgraph "Controller 控制层"
        C1["AuctionItemController"]
        C2["AuctionOrderController"]
    end
    
    subgraph "Service 服务层"
        S1["AuctionItemService"]
        S2["PriceCalculationService"]
        S3["OrderLockService"]
        S4["WebSocketPushService"]
        S5["ScheduleTaskService"]
    end
    
    subgraph "Repository 数据层"
        R1["AuctionItemRepository"]
        R2["PriceHistoryRepository"]
        R3["AuctionOrderRepository"]
    end
    
    subgraph "Database 数据库"
        D["MySQL"]
    end
    
    C1 --> S1
    C1 --> S2
    C2 --> S3
    S1 --> R1
    S2 --> R1
    S2 --> R2
    S3 --> R1
    S3 --> R3
    S4 -->|推送价格| WebSocket
    S5 -->|定时触发| S2
    S2 -->|价格更新| S4
    R1 --> D
    R2 --> D
    R3 --> D
```

## 6. 数据模型

### 6.1 ER 图

```mermaid
erDiagram
    USER ||--o{ AUCTION_ORDER : "has"
    AUCTION_ITEM ||--o{ PRICE_HISTORY : "has"
    AUCTION_ITEM ||--o{ AUCTION_ORDER : "generates"
    
    USER {
        bigint id PK
        varchar phone
        varchar nickname
        varchar avatar
        datetime create_time
        datetime update_time
    }
    
    AUCTION_ITEM {
        bigint id PK
        varchar name
        varchar description
        varchar image_url
        decimal original_price
        decimal current_price
        decimal min_price
        int stock
        varchar status
        datetime expire_time
        int version
        datetime create_time
        datetime update_time
    }
    
    PRICE_HISTORY {
        bigint id PK
        bigint item_id FK
        decimal price
        datetime timestamp
    }
    
    AUCTION_ORDER {
        bigint id PK
        bigint item_id FK
        bigint user_id FK
        decimal price
        varchar pickup_code
        varchar locker_number
        varchar status
        datetime lock_time
        datetime pickup_expire_time
        datetime pickup_time
    }
```

### 6.2 DDL 语句

```sql
-- 用户表
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 拍卖商品表
CREATE TABLE `auction_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL COMMENT '商品名称',
  `description` varchar(500) DEFAULT NULL COMMENT '商品描述',
  `image_url` varchar(255) DEFAULT NULL COMMENT '商品图片',
  `original_price` decimal(10,2) NOT NULL COMMENT '原价',
  `current_price` decimal(10,2) NOT NULL COMMENT '当前价格',
  `min_price` decimal(10,2) NOT NULL DEFAULT '0.01' COMMENT '最低价格',
  `stock` int NOT NULL DEFAULT '1' COMMENT '库存数量',
  `status` varchar(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE-拍卖中, LOCKED-已锁定, SOLD-已售出, EXPIRED-已过期',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍卖商品表';

-- 价格历史表
CREATE TABLE `price_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL COMMENT '商品ID',
  `price` decimal(10,2) NOT NULL COMMENT '价格',
  `timestamp` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '时间戳',
  PRIMARY KEY (`id`),
  KEY `idx_item_id` (`item_id`),
  KEY `idx_timestamp` (`timestamp`),
  CONSTRAINT `fk_price_history_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格历史表';

-- 拍卖订单表
CREATE TABLE `auction_order` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL COMMENT '商品ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `price` decimal(10,2) NOT NULL COMMENT '成交价格',
  `pickup_code` varchar(50) NOT NULL COMMENT '取货码',
  `locker_number` varchar(20) NOT NULL COMMENT '柜号',
  `status` varchar(20) NOT NULL DEFAULT 'LOCKED' COMMENT '状态：LOCKED-已锁定待取货, PICKED_UP-已取货, EXPIRED-已过期, CANCELLED-已取消',
  `lock_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '锁定时间',
  `pickup_expire_time` datetime NOT NULL COMMENT '取货过期时间',
  `pickup_time` datetime DEFAULT NULL COMMENT '实际取货时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pickup_code` (`pickup_code`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_item_id` (`item_id`),
  KEY `idx_status` (`status`),
  KEY `idx_pickup_expire_time` (`pickup_expire_time`),
  CONSTRAINT `fk_order_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`),
  CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍卖订单表';

-- 初始化测试数据
INSERT INTO `user` (`phone`, `nickname`) VALUES 
('13800138000', '测试用户');

INSERT INTO `auction_item` (`name`, `description`, `image_url`, `original_price`, `current_price`, `min_price`, `stock`, `status`, `expire_time`) VALUES 
('有机牛奶 1L', '荷兰进口有机纯牛奶，保质期至明天', 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=organic%20milk%20carton%201L%20on%20white%20background&image_size=square', 29.90, 29.90, 5.00, 5, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 24 HOUR)),
('新鲜草莓 500g', '云南有机草莓，当日现摘', 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=fresh%20strawberries%20500g%20in%20container&image_size=square', 49.90, 49.90, 10.00, 3, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 12 HOUR)),
('进口牛排 200g', '澳洲和牛M7西冷牛排', 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=premium%20australian%20wagyu%20steak%20200g&image_size=square', 128.00, 128.00, 30.00, 2, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 8 HOUR)),
('希腊酸奶 4杯装', '原味希腊风味酸奶，高蛋白', 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=greek%20yogurt%204%20pack%20plain&image_size=square', 35.80, 35.80, 8.00, 8, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 18 HOUR)),
('三文鱼刺身 300g', '挪威冰鲜三文鱼，刺身级别', 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=fresh%20norwegian%20salmon%20sashimi%20300g&image_size=square', 89.00, 89.00, 20.00, 4, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 6 HOUR));
```

## 7. 核心算法

### 7.1 荷兰式拍卖定价公式

```java
/**
 * 计算商品当前价格
 * @param item 拍卖商品
 * @return 新价格
 */
public BigDecimal calculatePrice(AuctionItem item) {
    // 已过时间比例 = （当前时间 - 创建时间） / （过期时间 - 创建时间）
    long totalDuration = item.getExpireTime().getTime() - item.getCreateTime().getTime();
    long elapsedDuration = System.currentTimeMillis() - item.getCreateTime().getTime();
    double timeRatio = Math.min(1.0, (double) elapsedDuration / totalDuration);
    
    // 临期紧急系数 = 1 + (1 - 剩余时间比例) * 紧急系数
    double remainingRatio = 1.0 - timeRatio;
    double urgencyCoefficient = 1.0 + (1.0 - remainingRatio) * 0.5;
    
    // 降价系数（基础每5分钟降价2%，临期越快降价越多）
    double discountRate = 0.02 * urgencyCoefficient;
    
    // 当前价格 = 上一次价格 * (1 - 降价系数)
    BigDecimal newPrice = item.getCurrentPrice()
        .multiply(BigDecimal.valueOf(1 - discountRate))
        .setScale(2, RoundingMode.HALF_UP);
    
    // 不能低于最低价格
    return newPrice.max(item.getMinPrice());
}
```

### 7.2 锁单流程伪代码

```java
@Transactional
public LockResponse lockItem(LockRequest request) {
    // 1. 查询商品（加乐观锁）
    AuctionItem item = itemRepository.findById(request.getItemId())
        .orElseThrow(() -> new BusinessException("商品不存在"));
    
    // 2. 校验状态
    if (item.getStatus() != AuctionItemStatus.ACTIVE) {
        return LockResponse.fail("商品已被锁定或已过期");
    }
    
    if (item.getStock() <= 0) {
        return LockResponse.fail("商品库存不足");
    }
    
    // 3. 乐观锁更新状态和库存
    int updated = itemRepository.lockItem(
        request.getItemId(), 
        item.getVersion(),
        AuctionItemStatus.LOCKED,
        item.getStock() - 1
    );
    
    if (updated == 0) {
        return LockResponse.fail("手慢了，商品已被他人锁定");
    }
    
    // 4. 创建订单
    AuctionOrder order = new AuctionOrder();
    order.setItemId(item.getId());
    order.setUserId(request.getUserId());
    order.setPrice(item.getCurrentPrice());
    order.setPickupCode(generatePickupCode());
    order.setLockerNumber(generateLockerNumber());
    order.setStatus(OrderStatus.LOCKED);
    order.setPickupExpireTime(Date.from(Instant.now().plus(3, ChronoUnit.MINUTES)));
    
    order = orderRepository.save(order);
    
    // 5. 注册3分钟后超时取消任务
    scheduleExpireTask(order.getId(), order.getPickupExpireTime());
    
    return LockResponse.success(order);
}
```
