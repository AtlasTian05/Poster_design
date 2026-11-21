# Java 后端

Java 17 / Spring Boot 3.5.7 / MyBatis / MySQL 8，Maven多模块。

- common：业务异常等通用组件。
- model：经过Jakarta Validation校验的请求记录。
- server：Security、Controller、事务Service、MyBatis访问及14项MySQL集成测试。

当前不依赖Redis、MinIO、云短信或Knife4j，也没有/doc.html接口文档页。
完整接口见[API](../docs/api.md)，运行见[运行与验收](../docs/运行与验收.md)。
配置在server/src/main/resources/application.yaml，密码和JWT密钥由环境变量注入。
先准备数据库并执行sql/schema.sql，再通过工程根目录tools/manage.py构建和启动。
Spring Boot3采用Jakarta体系，不把可执行JAR当作Tomcat8兼容WAR。
