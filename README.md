# 凌极数字语言实验室软件

## 技术栈
- 前端：HTML5 + CSS3 + JavaScript + Bootstrap 5
- 后端：Java 17 + Spring Boot 3 + Spring Data JPA
- 数据库：MySQL 8.0
- 部署：Docker Compose + Nginx

## 启动指南
1. 确保本机已安装并启动 Docker Desktop。
2. 在项目根目录执行：

```bash
docker compose up --build
```

3. 等待容器全部启动完成后访问：
- 前端：`http://localhost:3000`
- 后端接口：`http://localhost:8080`
- MySQL：`localhost:3307`

## 测试账号
- 管理员：`admin` / `123456`
- 教师：`teacher1` / `123456`
- 学生：`student1` / `123456`

## 功能说明
- 登录后根据角色展示不同工作台
- 教师可以发布任务、查看提交、评分、管理用户
- 学生可以查看任务、上传录音提交、查看学习记录
- 管理员可以管理用户、查看系统概览
- 所有列表和操作都连接真实数据库，不使用 Mock 数据

## 说明
- 删除操作使用弹窗确认，不使用浏览器原生 `confirm`
- 页面文案全部为中文
- 启动时会自动写入演示数据，保证页面打开后有内容可见
