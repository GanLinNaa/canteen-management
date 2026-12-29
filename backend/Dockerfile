# 后端构建：使用 Maven 编译打包
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

# 运行：使用精简 JDK 运行时
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/canteen-backend.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
