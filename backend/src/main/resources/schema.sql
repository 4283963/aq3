CREATE DATABASE IF NOT EXISTS fridge_auction DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE fridge_auction;

CREATE TABLE IF NOT EXISTS `user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `phone` varchar(20) NOT NULL,
  `nickname` varchar(50) DEFAULT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `auction_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `original_price` decimal(10,2) NOT NULL,
  `current_price` decimal(10,2) NOT NULL,
  `min_price` decimal(10,2) NOT NULL DEFAULT '0.01',
  `stock` int NOT NULL DEFAULT '1',
  `status` varchar(20) NOT NULL DEFAULT 'ACTIVE',
  `expire_time` datetime NOT NULL,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍卖商品表';

CREATE TABLE IF NOT EXISTS `price_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `timestamp` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_item_id` (`item_id`),
  KEY `idx_timestamp` (`timestamp`),
  CONSTRAINT `fk_price_history_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格历史表';

CREATE TABLE IF NOT EXISTS `auction_order` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `pickup_code` varchar(50) NOT NULL,
  `locker_number` varchar(20) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'LOCKED',
  `lock_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `pickup_expire_time` datetime NOT NULL,
  `pickup_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pickup_code` (`pickup_code`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_item_id` (`item_id`),
  KEY `idx_status` (`status`),
  KEY `idx_pickup_expire_time` (`pickup_expire_time`),
  CONSTRAINT `fk_order_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`),
  CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍卖订单表';

CREATE TABLE IF NOT EXISTS `price_reservation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `target_price` decimal(10,2) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ACTIVE',
  `notified` tinyint(1) NOT NULL DEFAULT '0',
  `notify_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expire_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_item_user` (`item_id`, `user_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_target_price` (`target_price`),
  CONSTRAINT `fk_reservation_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`),
  CONSTRAINT `fk_reservation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格预约表';

CREATE TABLE IF NOT EXISTS `system_notification` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `type` varchar(50) NOT NULL,
  `title` varchar(100) NOT NULL,
  `content` varchar(500) NOT NULL,
  `item_id` bigint DEFAULT NULL,
  `reservation_id` bigint DEFAULT NULL,
  `read` tinyint(1) NOT NULL DEFAULT '0',
  `read_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_read` (`read`),
  KEY `idx_create_time` (`create_time`),
  CONSTRAINT `fk_notification_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_notification_item` FOREIGN KEY (`item_id`) REFERENCES `auction_item` (`id`),
  CONSTRAINT `fk_notification_reservation` FOREIGN KEY (`reservation_id`) REFERENCES `price_reservation` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表';

INSERT INTO `user` (`phone`, `nickname`) VALUES 
('13800138000', '测试用户')
ON DUPLICATE KEY UPDATE `nickname` = `nickname`;

INSERT INTO `auction_item` (`name`, `description`, `image_url`, `original_price`, `current_price`, `min_price`, `stock`, `status`, `expire_time`) VALUES 
('有机牛奶 1L', '荷兰进口有机纯牛奶，保质期至明天', 'https://images.unsplash.com/photo-1563636619-e9143da7973b?w=400&h=400&fit=crop', 29.90, 29.90, 5.00, 5, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 24 HOUR)),
('新鲜草莓 500g', '云南有机草莓，当日现摘', 'https://images.unsplash.com/photo-1464965911861-746a04b4bca7?w=400&h=400&fit=crop', 49.90, 49.90, 10.00, 3, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 12 HOUR)),
('进口牛排 200g', '澳洲和牛M7西冷牛排', 'https://images.unsplash.com/photo-1603048297172-c92544798d5a?w=400&h=400&fit=crop', 128.00, 128.00, 30.00, 2, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 8 HOUR)),
('希腊酸奶 4杯装', '原味希腊风味酸奶，高蛋白', 'https://images.unsplash.com/photo-1488477181946-6428a0291777?w=400&h=400&fit=crop', 35.80, 35.80, 8.00, 8, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 18 HOUR)),
('三文鱼刺身 300g', '挪威冰鲜三文鱼，刺身级别', 'https://images.unsplash.com/photo-1574781330855-d0db8cc4a2c1?w=400&h=400&fit=crop', 89.00, 89.00, 20.00, 4, 'ACTIVE', DATE_ADD(NOW(), INTERVAL 6 HOUR))
ON DUPLICATE KEY UPDATE `name` = `name`;
