# Subir no Azure  App Service RUNTIME

Adicionar plugins no pom.xml

```xml
    <properties>
        <java.version>25</java.version>
        <maven.compiler.source>25</maven.compiler.source>
        <maven.compiler.target>25</maven.compiler.target>
        <vaadin.version>25.3.3</vaadin.version>
    
        <azure.resourceGroup>casos-uso-groupo_recursos</azure.resourceGroup>
        <azure.appName>caso-uso-app-spring-h2</azure.appName>
    </properties>
<!-- ... -->
    
<build>
    <plugins>
        <!-- Gera o JAR executável -->
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
        <!-- Deploy para Azure App Service -->
        <plugin>
            <groupId>com.microsoft.azure</groupId>
            <artifactId>azure-webapp-maven-plugin</artifactId>
            <version>2.14.1</version>
            <configuration>
                <schemaVersion>v2</schemaVersion>
                <resourceGroup>${azure.resourceGroup}</resourceGroup>
                <appName>${azure.appName}</appName>
                <runtime>
                    <os>Linux</os>
                    <javaVersion>Java 25</javaVersion>
                    <webContainer>Java SE</webContainer>
                </runtime>
                <deployment>
                    <resources>
                        <resource>
                            <directory>${project.build.directory}</directory>
                            <includes>
                                <include>*.jar</include>
                            </includes>
                        </resource>
                    </resources>
                </deployment>
                <pricingTier>B1</pricingTier>
                <region>westus3</region>
            </configuration>
        </plugin>
    </plugins>
</build>
```

Rodar o build para gerar o *.jar

```shell
mvn install
```

Rode o deploy depois do build
 
```shell
mvn install azure-webapp:deploy
```


# Subir no Azure  App Service container


Rodar o build para gerar o *.jar

```shell
mvn install
```


Rodar para criar uma imagem local

```shell
docker build -t caso-uso-app-spring-h2-container .
```


Cadastro a intancia do registry ""

```bash
az acr login --name casousoappspringh2container --expose-token
```

Enviar essa imagem apra o Registry

```bash
docker tag caso-uso-app-spring-h2-container casousoappspringh2container.azurecr.io/caso-uso-app-spring-h2-container
docker push casousoappspringh2container.azurecr.io/caso-uso-app-spring-h2-container
```