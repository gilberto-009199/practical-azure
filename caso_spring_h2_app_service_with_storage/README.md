# Galeria de fotos

Aplicação Spring Boot com Thymeleaf, API multipart, H2 em memória, Flyway e Azure Blob Storage.
Requer Java 25 e uma conta de armazenamento Azure. Configure a cadeia de conexão por variável
de ambiente, sem incluí-la no código ou no controle de versão:

```powershell
$env:AZURE_STORAGE_APPLICATION_CONNECTION_STRING = "<cadeia-de-conexao-da-aplicacao>"
$env:AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING = "<cadeia-com-AccountName-e-AccountKey>"
$env:AZURE_STORAGE_CONTAINER_NAME = "fotos"
.\mvnw.cmd spring-boot:run
```

O nome do contêiner é opcional (padrão `fotos`). A identidade configurada precisa permitir
criar/acessar o contêiner e gravar, ler e excluir blobs. Acesse `http://localhost:8080`.
Também é possível fornecer a variável no arquivo local `.env`, que não deve ser compartilhado.

As duas conexões devem apontar para a **mesma conta e serviço Blob**, usando o mesmo contêiner:

* `AZURE_STORAGE_APPLICATION_CONNECTION_STRING`: usada no upload multipart, leitura,
  validação e exclusão das fotos de ambos os modos. Pode usar SAS com as permissões necessárias.
  Por compatibilidade, `AZURE_STORAGE_CONNECTION_STRING` continua aceita como alternativa
  quando a nova variável da aplicação não estiver definida.
* `AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING`: usada exclusivamente para criar o
  contêiner e assinar URLs do upload direto. Deve conter `AccountName` e `AccountKey`,
  não apenas `SharedAccessSignature`. Continua no servidor e não é enviada ao navegador.
  Sem essa configuração, o upload pela aplicação continua funcionando.

No menu, escolha **Upload pela API** (multipart existente) ou **Upload direto ao Azure**.
No modo direto, a API gera uma SAS HTTPS válida por 10 minutos, limitada à criação de um único
blob; o navegador envia o arquivo ao Azure e solicita a finalização à API. A API confere o tamanho
e valida a imagem antes de cadastrá-la. Para assinar a SAS, a cadeia de conexão precisa conter
uma chave da conta; uma cadeia que contenha apenas outra SAS não permite gerar essa assinatura.
Não compartilhe URLs assinadas: elas dão permissão de upload até expirarem.

Para o modo direto funcionar no navegador, configure **CORS do serviço Blob** na conta Azure:

* Origens permitidas: a origem exata da aplicação, por exemplo `http://localhost:8080`.
* Métodos permitidos: `PUT`.
* Cabeçalhos permitidos: `content-type`, `if-none-match`, `x-ms-blob-type`, `x-ms-version`.
* Cabeçalhos expostos: nenhum é exigido; defina a duração de cache do preflight conforme necessário.

A API oferece `GET /api/photos`, `GET /api/photos/{id}`, `GET /api/photos/{id}/content`,
`POST /api/photos` (multipart com `description` e `file`) e `DELETE /api/photos/{id}`.
Para upload direto, `POST /api/photos/direct-uploads` recebe JSON com `description`, `filename`
e `size`; retorna `uploadId`, `uploadUrl` e `expiresAt`. Faça um `PUT` para `uploadUrl`
com `x-ms-blob-type: BlockBlob`, `x-ms-version: 2023-11-03`, `If-None-Match: *` e o conteúdo
do arquivo. Em seguida, chame `POST /api/photos/direct-uploads/{uploadId}/complete`.

São aceitas imagens JPG/JPEG e PNG de até 10 MB e 20 megapixels. O conteúdo é servido pela
aplicação; o contêiner não precisa ser público. A exclusão remove o blob e marca o registro
como excluído.

**Limitação:** reiniciar a aplicação apaga os registros do H2, mas não os blobs do Azure.
Eles podem ficar órfãos e exigir remoção manual. O H2 em memória é destinado a demonstração,
não a dados persistentes ou múltiplas instâncias. A aplicação não implementa autenticação;
restrinja seu acesso antes de publicá-la.
Uploads diretos abandonados, expirados ou interrompidos podem deixar blobs órfãos: a SAS não
impõe limite de tamanho no Azure, portanto configure controle de acesso e limpeza de blobs.
As autorizações pendentes ficam em memória e não sobrevivem à reinicialização; finalizar um
upload deve ocorrer na mesma instância em até 10 minutos.
