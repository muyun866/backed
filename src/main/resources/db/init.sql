-- 适用于 MySQL 8.0.16 及以上版本。仅建库建表和初始化，不删除既有数据。
-- 首次执行前确认目标实例；数据库名与 application.yml 默认配置一致。
CREATE DATABASE IF NOT EXISTS meeting_project
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE meeting_project;

CREATE TABLE IF NOT EXISTS employee (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '员工编号',
    emp_no VARCHAR(20) NOT NULL COMMENT '工号',
    password_hash VARCHAR(100) NOT NULL COMMENT '密码哈希，本期不实现登录',
    real_name VARCHAR(50) NOT NULL COMMENT '姓名',
    position VARCHAR(30) NULL COMMENT '职位',
    department VARCHAR(50) NULL COMMENT '部门',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常，0冻结',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_emp_no (emp_no),
    CONSTRAINT ck_employee_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工';

CREATE TABLE IF NOT EXISTS manager (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '管理员编号',
    mgr_no VARCHAR(20) NOT NULL COMMENT '管理员账号',
    password_hash VARCHAR(100) NOT NULL COMMENT '密码哈希，本期不实现登录',
    real_name VARCHAR(50) NOT NULL COMMENT '姓名',
    position VARCHAR(30) NULL COMMENT '职位',
    department VARCHAR(50) NULL COMMENT '部门',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常，0冻结',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mgr_no (mgr_no),
    CONSTRAINT ck_manager_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员';

CREATE TABLE IF NOT EXISTS meeting_room (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会议室编号',
    room_no VARCHAR(20) NOT NULL COMMENT '门牌号',
    room_name VARCHAR(50) NOT NULL COMMENT '会议室名称',
    location VARCHAR(100) NOT NULL COMMENT '位置',
    capacity INT NOT NULL COMMENT '容量',
    need_approval TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1需要审批，0免审批',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用，0停用',
    remark VARCHAR(200) NULL COMMENT '备注',
    is_deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1已删除，0正常',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_no (room_no),
    CONSTRAINT ck_room_capacity CHECK (capacity > 0),
    CONSTRAINT ck_room_approval CHECK (need_approval IN (0, 1)),
    CONSTRAINT ck_room_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_room_deleted CHECK (is_deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会议室';

CREATE TABLE IF NOT EXISTS booking (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预约编号',
    room_id BIGINT UNSIGNED NOT NULL COMMENT '会议室编号',
    employee_id BIGINT UNSIGNED NOT NULL COMMENT '预约员工编号',
    manager_id BIGINT UNSIGNED NULL COMMENT '人工审批人，未审批或免审批时为空',
    start_time DATETIME NOT NULL COMMENT '开始时间',
    end_time DATETIME NOT NULL COMMENT '结束时间',
    attendee_count INT NOT NULL COMMENT '参会人数',
    purpose VARCHAR(200) NULL COMMENT '会议用途',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0待审批，1已通过，2已拒绝，3已取消',
    reject_reason VARCHAR(200) NULL COMMENT '拒绝理由',
    approved_at DATETIME NULL COMMENT '人工通过或拒绝的动作时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_booking_room_period (room_id, start_time, end_time),
    KEY idx_booking_employee_period (employee_id, start_time),
    KEY idx_booking_status_start (status, start_time),
    KEY idx_booking_manager (manager_id),
    CONSTRAINT fk_booking_room FOREIGN KEY (room_id)
        REFERENCES meeting_room (id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_employee FOREIGN KEY (employee_id)
        REFERENCES employee (id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_manager FOREIGN KEY (manager_id)
        REFERENCES manager (id) ON DELETE RESTRICT,
    CONSTRAINT ck_booking_period CHECK (end_time > start_time),
    CONSTRAINT ck_booking_attendees CHECK (attendee_count > 0),
    CONSTRAINT ck_booking_status CHECK (status IN (0, 1, 2, 3))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预约';

-- 按业务唯一键补充缺失的演示数据，重复执行不修改已有记录。
-- 以下为 BCrypt 演示哈希；本期仅按编号操作，不提供登录接口。
START TRANSACTION;

INSERT INTO employee (emp_no, password_hash, real_name, position, department)
SELECT 'E1001', '$2a$10$bxtAMft6ylOqilbuCZjVEO/qCkHSjoOisqsuiyMREy7QYuhgm3lc6', '张三', '开发工程师', '研发部'
WHERE NOT EXISTS (SELECT 1 FROM employee WHERE emp_no = 'E1001');

INSERT INTO employee (emp_no, password_hash, real_name, position, department)
SELECT 'E1002', '$2a$10$bxtAMft6ylOqilbuCZjVEO/qCkHSjoOisqsuiyMREy7QYuhgm3lc6', '李四', '测试工程师', '研发部'
WHERE NOT EXISTS (SELECT 1 FROM employee WHERE emp_no = 'E1002');

INSERT INTO manager (mgr_no, password_hash, real_name, position, department)
SELECT 'M1001', '$2a$10$bxtAMft6ylOqilbuCZjVEO/qCkHSjoOisqsuiyMREy7QYuhgm3lc6', '王管理员', '行政主管', '行政部'
WHERE NOT EXISTS (SELECT 1 FROM manager WHERE mgr_no = 'M1001');

INSERT INTO meeting_room (room_no, room_name, location, capacity, need_approval, remark)
SELECT 'A-301', '第一会议室', '一号楼三层', 20, 1, '需要管理员审批，配备投影仪'
WHERE NOT EXISTS (SELECT 1 FROM meeting_room WHERE room_no = 'A-301');

INSERT INTO meeting_room (room_no, room_name, location, capacity, need_approval, remark)
SELECT 'A-302', '第二会议室', '一号楼三层', 8, 0, '免审批，小型讨论室'
WHERE NOT EXISTS (SELECT 1 FROM meeting_room WHERE room_no = 'A-302');

INSERT INTO meeting_room (room_no, room_name, location, capacity, need_approval, remark)
SELECT 'B-201', '第三会议室', '二号楼二层', 12, 0, '免审批，配备白板'
WHERE NOT EXISTS (SELECT 1 FROM meeting_room WHERE room_no = 'B-201');

COMMIT;
