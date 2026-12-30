# Chat geral com Azure Storage Queue

Chat simples em Spring Boot, com H2, Flyway, Azure Storage Queue e WebSocket. Requer Java 25.

## Fluxo

1. O navegador envia `POST /api/messages` com nome e mensagem.
2. O produtor (`ChatQueue`) coloca a mensagem na fila.
3. O consumidor (`ChatConsumer`) consulta a fila a cada 3 segundos, grava no H2,
   envia pelo WebSocket `/ws/chat` e apaga a mensagem da fila.

A Storage Queue não avisa sobre mensagens novas, por isso o consumidor precisa consultá-la.

## Configuração

No arquivo `.env` (não versionado):

```
AZURE_STORAGE_QUEUE_CONNECTION_STRING=<cadeia-de-conexao>
AZURE_STORAGE_QUEUE_NAME=chat-geral
```

Se usar SAS, gere uma **Account SAS** (Conta de armazenamento > Assinatura de acesso compartilhado) com:

| Campo | Valor |
|---|---|
| Serviços permitidos | Queue (`ss=q`) |
| Tipos de recurso permitidos | Contêiner e Objeto (`srt=co`) |
| Permissões | Read, Write, Add, Create, Process (`sp=rwacp`) |

"Contêiner" corresponde à fila e "Objeto" às mensagens. A SAS expira na data `se`.

## Executar

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

Acesse `http://localhost:8080`. O histórico fica no arquivo `chatdb.mv.db`.

## Limitações

* Não há autenticação: qualquer pessoa pode usar qualquer nome.
* Com várias instâncias, cada mensagem é consumida por apenas uma, então só os navegadores
  conectados a ela recebem o aviso em tempo real. Use uma instância.
* Mensagens inválidas colocadas na fila por fora da aplicação são tentadas novamente até expirarem.
* No App Service, habilite **Web sockets** nas configurações gerais, se a opção aparecer.
