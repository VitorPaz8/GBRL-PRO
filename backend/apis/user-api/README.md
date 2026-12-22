# Documentação proposta da API de usuários e carrinho

> Especificação conceitual para uma API REST de um e-commerce de estudo. Este documento descreve um contrato proposto e não afirma que os recursos ou integrações já estejam implementados.

## Contexto e escopo

O GBRL-PRO usa como domínio de negócio um e-commerce fictício de produtos relacionados a CNC, automação e componentes eletrônicos. A arquitetura descrita no README principal favorece serviços com responsabilidades delimitadas, contratos explícitos e propriedade dos próprios dados.

Esta API é responsável pelos atributos de perfil do **usuário**, pelo seu **carrinho** e pelos itens mantidos nele. Cada item guarda o identificador do produto, que pertence ao domínio de outra API, e a quantidade adicionada. Credenciais e autenticação são responsabilidade do `auth-service`; esta API não recebe nem armazena senhas ou hashes. Esta API também não administra pedidos: cada usuário pode possuir vários pedidos, mas seus dados e operações são responsabilidade de outra API.

O modelo abaixo é uma proposta funcional independente do código atual. A relação com pedidos é mantida pela API responsável por pedidos, que pode associá-los ao usuário por seu identificador. O banco desta API não contém documentos de pedido nem acessa diretamente a coleção de outro serviço.

## Modelo de dados documental (MongoDB)

No MongoDB, o usuário e seu carrinho são representados por um documento na coleção `usuarios`. O carrinho é um subdocumento 1:1 e seus produtos são uma lista de subdocumentos 1:N. Pedidos não são armazenados nesta coleção: pertencem à API de pedidos.

```mermaid
flowchart LR
    subgraph USERDB["Banco da user-api · coleção usuarios"]
        U["Documento USUARIO<br/>_id: UUID<br/>nome, email, status<br/>criadoEm, atualizadoEm"]
        C["carrinho · subdocumento 1:1<br/>itens: array"]
        I["itens · array 1:N<br/>produtoId: UUID<br/>quantidade: int<br/>criadoEm, atualizadoEm"]
        U -->|"embutido"| C
        C -->|"contém"| I
    end

    P["product-api<br/>produto identificado por produtoId"]
    A["auth-service<br/>credenciais e hashes<br/>banco próprio"]
    O["order-api<br/>pedidos associados por usuarioId"]
    I -.->|"referência externa; sem cópia do produto"| P
    U -.->|"associação por usuarioId/contrato"| A
    U -.->|"associação por identificador/contrato"| O
```

### Exemplo de documento

```json
{
  "_id": "0cc31ad9-3e5d-4c8f-bf31-89e86a2a3e76",
  "nome": "Ana Silva",
  "email": "ana@example.com",
  "status": "ATIVO",
  "criadoEm": "2026-12-21T19:58:02Z",
  "atualizadoEm": "2026-12-21T19:58:02Z",
  "carrinho": {
    "itens": [
      {
        "produtoId": "c72656e1-cf8e-4e8d-aef4-e0e3135df943",
        "quantidade": 2,
        "criadoEm": "2026-12-21T19:58:02Z",
        "atualizadoEm": "2026-12-21T19:58:02Z"
      }
    ]
  }
}
```

### Cardinalidades e decisões do modelo

- Cada documento de usuário contém exatamente um subdocumento `carrinho`, inicializado com `itens: []` mesmo quando ainda não há produtos.
- `carrinho.itens` contém zero ou vários subdocumentos. Cada item guarda `produtoId`, referência ao identificador gerenciado pela API de produtos, e `quantidade`, um inteiro positivo.
- `criadoEm` e `atualizadoEm` pertencem a cada item: o primeiro é definido na inclusão e o segundo é atualizado quando a quantidade muda.
- O mesmo `produtoId` deve aparecer no máximo uma vez no array de itens de um carrinho. Como a unicidade dentro de um array do mesmo documento não é garantida por um índice `unique` multikey, a API deve aplicar essa regra ao inserir/atualizar itens.
- `produtoId` é uma referência entre serviços, não uma referência MongoDB (`DBRef`) nem uma chave estrangeira local. Esta API não consulta diretamente o banco de produtos.
- Atributos como nome, preço e estoque do produto não são administrados nem copiados para o documento do usuário.
- Senha e hash de senha não pertencem ao documento `USUARIO`; o `auth-service` mantém credenciais em seu próprio armazenamento e associa cada credencial ao usuário por `usuarioId`.
- Pedidos não fazem parte desta coleção. A API de pedidos armazena seus próprios documentos e os associa ao usuário por meio do identificador definido no contrato entre serviços.

## Estrutura documental

| Entidade | Responsabilidade | Campos principais |
|---|---|---|
| Documento `USUARIO` na coleção `usuarios` | Dados de perfil do usuário e seu carrinho embutido. Credenciais e autenticação são responsabilidade do `auth-service`. | `_id`, `nome`, `email`, `status`, datas e subdocumento `carrinho`; não inclui senha nem hash. |
| Subdocumento `carrinho` | Carrinho único, sempre presente e embutido no documento do usuário. | Array `itens`, vazio quando não há produtos. |
| Subdocumentos `carrinho.itens[]` | Produto referenciado, quantidade escolhida e datas do item. | `produtoId`, `quantidade`, `criadoEm`, `atualizadoEm`. |

Pedidos podem aparecer na experiência do usuário, mas não são persistidos nem gerenciados por esta API. A consulta do histórico deve ser feita à API responsável por pedidos. O `auth-service` autentica a identidade da sessão e administra credenciais; senhas, hashes e tokens não fazem parte deste modelo de dados.

## API REST proposta

### Convenções

- Prefixo sugerido: `/api/v1`.
- Formato de payload: JSON (`application/json`).
- Identificadores: UUID.
- Identificador persistido do usuário: `_id` no documento MongoDB, exposto pela API como `id` ou `usuarioId`.
- Datas: ISO 8601 em UTC.
- A identidade do usuário deve ser obtida de uma credencial validada no backend. Não se deve confiar em um `usuarioId` enviado pelo cliente para autorizar acesso.
- Endpoints de usuário e carrinho autenticados devem limitar leitura e alteração aos dados do próprio usuário. Operações administrativas exigem autorização específica no backend.

### Usuários

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/v1/usuarios` | Cria o perfil do usuário, sem credenciais; retorna `201 Created` e o cabeçalho `Location`. |
| `GET` | `/api/v1/usuarios/{usuarioId}` | Consulta usuário por identificador. |
| `GET` | `/api/v1/usuarios?page=0&size=20` | Lista usuários paginados. |
| `PUT` | `/api/v1/usuarios/{usuarioId}` | Substitui nome e e-mail do perfil, preservando status, carrinho e data de criação. |
| `DELETE` | `/api/v1/usuarios/{usuarioId}` | Remove o perfil; retorna `204 No Content`. |

O corpo de criação e atualização contém `nome` e `email`. O identificador UUID, o status inicial `ATIVO`, as datas e o carrinho vazio são gerados pelo servidor. O e-mail é normalizado para minúsculas e deve ser único. O MongoDB conecta por `MONGODB_URI` (padrão local: `mongodb://localhost:27017/userdb`).

O endpoint `POST /api/v1/usuarios` cria somente o perfil e inicializa `carrinho` com `itens: []`; seu payload não contém senha nem hash. O fluxo de cadastro deve ser iniciado pelo `auth-service` ou por um orquestrador de registro: o `auth-service` valida a credencial e armazena o hash em seu próprio banco, enquanto o perfil é criado nesta API. A coordenação deve tratar falhas parciais entre os serviços, por exemplo com idempotência e compensação. Atualizações de perfil não devem permitir alterar campos gerenciados por autenticação ou administração, como status privilegiado. Se o e-mail também for identificador de login, sua alteração precisa ser coordenada com o `auth-service`.

### Carrinho

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/v1/carrinho` | Obtém ou consulta o carrinho do usuário autenticado. |
| `POST` | `/api/v1/carrinho/itens` | Adiciona um produto ou incrementa sua quantidade. |
| `PUT` | `/api/v1/carrinho/itens/{produtoId}` | Define a quantidade do produto no carrinho. |
| `DELETE` | `/api/v1/carrinho/itens/{produtoId}` | Remove um item do carrinho. |
| `DELETE` | `/api/v1/carrinho/itens` | Remove todos os itens do carrinho do usuário autenticado. |

O corpo para adicionar ou atualizar um item contém `produtoId` e `quantidade`. Esta API persiste esses campos; não administra nome, preço ou estoque do produto. O serviço de produtos continua sendo a fonte desses atributos.

## Exemplos de contrato

### Adicionar item ao carrinho

`POST /api/v1/carrinho/itens`

```json
{
  "produtoId": "c72656e1-cf8e-4e8d-aef4-e0e3135df943",
  "quantidade": 2
}
```

Resposta `200 OK`:

```json
{
  "itens": [
    {
      "produtoId": "c72656e1-cf8e-4e8d-aef4-e0e3135df943",
      "quantidade": 2,
      "criadoEm": "2026-12-21T19:58:02Z",
      "atualizadoEm": "2026-12-21T19:58:02Z"
    }
  ]
}
```

## Regras de negócio

### Carrinho

- O carrinho é criado junto com o documento do usuário e permanece presente, inclusive quando não contém itens.
- A quantidade deve ser um inteiro positivo.
- A inclusão de um produto já presente no carrinho atualiza sua quantidade, sem criar uma segunda linha para o mesmo `produtoId`.
- `criadoEm` e `atualizadoEm` são gerados pelo servidor; clientes não podem definir ou sobrescrever essas datas.
- Validar que `produtoId` tenha formato válido. A existência, disponibilidade e preço do produto são informações do serviço de produtos; podem ser validadas por integração quando necessário, mas não são persistidas como propriedade desta API.
- O carrinho não contém preços, totais ou informações de pagamento.
- A criação e o ciclo de vida dos pedidos ocorrem fora desta API. A API de pedidos pode usar o `usuarioId` para associar pedidos ao cliente, sem armazenar pedidos neste banco.

## Erros HTTP

| Status | Uso |
|---|---|
| `400 Bad Request` | Payload inválido ou regra de validação não atendida. |
| `401 Unauthorized` | Credencial ausente ou inválida. |
| `403 Forbidden` | Usuário autenticado sem permissão para a operação. |
| `404 Not Found` | Recurso inexistente ou não acessível pelo usuário. |
| `409 Conflict` | E-mail duplicado ou conflito com o estado atual do recurso. |
| `422 Unprocessable Entity` | Dados válidos sintaticamente, mas incompatíveis com regras de usuário ou carrinho. |
| `500 Internal Server Error` | Falha inesperada; não incluir detalhes internos na resposta. |

Formato sugerido:

```json
{
  "codigo": "QUANTIDADE_INVALIDA",
  "mensagem": "A quantidade deve ser um inteiro positivo.",
  "correlacaoId": "b8e4a8f3-691f-4160-a1ce-dced12a2a133"
}
```

## Persistência e consistência

- A coleção `usuarios` pertence a esta API. Outros serviços devem consumir contratos da API ou eventos, nunca acessar diretamente sua coleção.
- Criar um índice `unique` para `email` para impedir cadastros duplicados, normalizando o e-mail de forma consistente antes de persistir e consultar.
- Usar validação de esquema da coleção (por exemplo, `$jsonSchema`) para exigir `carrinho` e seu array `itens`, inclusive quando vazio, e garantir que cada quantidade seja um inteiro maior que zero.
- A unicidade de `produtoId` entre os itens do mesmo carrinho deve ser garantida pela lógica de atualização da API; um índice `unique` multikey não impede valores duplicados dentro do mesmo documento.
- `produtoId` é um identificador externo. Não criar `DBRef` nem duplicar dados que pertencem à coleção da API de produtos.
- Como usuário e carrinho estão no mesmo documento, a atualização do documento é atômica no MongoDB. Pedidos e seus itens são persistidos pela coleção da API de pedidos.
- O `auth-service` é a única fonte de verdade para credenciais e hashes. O vínculo com o perfil deve usar `usuarioId` por contrato, sem chave estrangeira ou acesso ao banco entre serviços.
- O fluxo de cadastro abrange gravações em mais de um serviço e não é uma transação MongoDB única. Deve prever falha parcial, repetição segura e, se necessário, compensação ou estado de cadastro pendente.
- Integrações com outros serviços, se necessárias, devem usar contratos ou eventos; uma falha externa não deve ser convertida em sucesso aparente.
- Manter o documento do usuário dentro do limite de tamanho do MongoDB (16 MiB). O carrinho deve conter apenas os dados mínimos previstos; se seu crescimento deixar de ser limitado, reavaliar a estratégia de embedding.

## Segurança e privacidade

- Validar autenticação e autorização em cada endpoint protegido; controles no frontend não substituem a validação no backend.
- Derivar o proprietário do recurso da identidade autenticada e impedir acesso horizontal a dados de outros usuários.
- Não retornar credenciais, tokens ou dados de pagamento.
- Não aceitar nem registrar senha ou hash de senha nesta API. Credenciais devem ser enviadas diretamente ao `auth-service` por canal seguro; nunca devem aparecer em logs ou respostas da `user-api`.
- O `auth-service` deve armazenar senhas somente como hashes de função adaptativa, preferencialmente Argon2id, com parâmetros mantidos conforme as recomendações da implementação escolhida; hash não é criptografia reversível.
- Validar e limitar campos recebidos, quantidades e tamanho de payload.
- Usar HTTPS nos ambientes integrados e manter segredos fora do repositório.
- Registrar operações relevantes sem gravar credenciais ou informações pessoais desnecessárias nos logs.

## Fora do escopo desta proposta

- Cadastro, consulta e administração do catálogo de produtos.
- Controle de estoque.
- Criação, consulta, atualização ou cancelamento de pedidos. Esses dados pertencem a outra API.
- Autenticação, emissão de tokens e gerenciamento de credenciais.
- Captura ou processamento de pagamentos.
- Interface frontend, gateway e orquestração completa entre serviços.
- Garantia de que os endpoints, documentos ou integrações descritos já existam no repositório.

## Evolução e alinhamento arquitetural

Esta especificação delimita a API ao domínio de usuários e carrinhos. O README principal define `user-api` como domínio de usuários, `order-api` como domínio de pedidos e registra carrinho como funcionalidade ainda sem módulo próprio. A implementação do carrinho deve preservar essa separação: esta API controla o subdocumento do carrinho e seus itens, enquanto a API de pedidos mantém sua própria coleção e associa os pedidos ao usuário por identificador/contrato. Documentos de pedido não devem ser adicionados à coleção `usuarios`.
