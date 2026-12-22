# GBRL-PRO

> Um laboratório de Engenharia de Software disfarçado de e-commerce.

## Sobre o projeto

O **GBRL-PRO** é um projeto pessoal de estudo e experimentação, cujo principal objetivo é aprimorar habilidades práticas de Engenharia de Software por meio do desenvolvimento de uma aplicação full-stack.

O projeto utiliza como domínio de negócio um e-commerce fictício de produtos relacionados a CNC, automação e componentes eletrônicos. Entretanto, o desenvolvimento de uma plataforma comercial não é seu objetivo principal: o sistema funciona como um cenário para explorar problemas, soluções, padrões arquiteturais e tecnologias utilizados no desenvolvimento de software em ambientes profissionais.

A proposta é deliberadamente ambiciosa em relação ao problema que pretende resolver. É, essencialmente, um canhão para matar formigas — e isso é intencional.

A ideia é utilizar um domínio relativamente simples para experimentar soluções arquiteturais mais elaboradas, compreender seus benefícios e limitações e desenvolver a capacidade de tomar decisões técnicas fundamentadas.

## Objetivos de aprendizado

O projeto funciona como um ambiente de experimentação contínua, permitindo estudar e aplicar conceitos de diferentes áreas da Engenharia de Software.

Entre os principais objetivos estão:

- **Arquitetura de Software:** explorar arquiteturas distribuídas, microsserviços, separação de responsabilidades, modularidade e organização de domínios.
- **Design de Software:** aplicar princípios SOLID, Clean Code, Design Patterns e princípios de orientação a objetos.
- **Integração entre serviços:** experimentar comunicação síncrona e assíncrona, mensageria, contratos de APIs e integração entre domínios.
- **Persistência de dados:** estudar modelagem, isolamento de dados, transações e consistência em ambientes distribuídos.
- **Resiliência e confiabilidade:** explorar estratégias de tratamento de falhas, recuperação, idempotência e consistência eventual.
- **Qualidade de software:** desenvolver práticas de testes unitários, integração, testes de contrato e automação de qualidade.
- **DevOps e infraestrutura:** trabalhar com containerização, orquestração, pipelines de CI/CD e infraestrutura como código.
- **Segurança:** estudar autenticação, autorização, gerenciamento de credenciais e proteção de recursos.

Esses objetivos não representam funcionalidades já implementadas. São diretrizes que orientam a evolução técnica do projeto.

## Escopo funcional

Para proporcionar cenários de negócio que permitam experimentar os conceitos propostos, o sistema considera funcionalidades comuns de uma plataforma de e-commerce.

### Jornada do cliente

- Navegação pelo catálogo e visualização de produtos.
- Cadastro, autenticação e gerenciamento de contas.
- Gerenciamento de perfil e informações pessoais.
- Carrinho de compras.
- Criação e acompanhamento de pedidos.
- Processamento de pagamentos.

### Jornada administrativa

- Dashboard administrativo.
- Gerenciamento de produtos.
- Gerenciamento de usuários.
- Controle de estoque.
- Gerenciamento de pedidos.

O escopo funcional serve como referência para os experimentos de engenharia. Não existe a necessidade de implementar todas essas funcionalidades para considerar o projeto bem-sucedido.

## Arquitetura de software

A arquitetura é uma das principais áreas de experimentação do GBRL-PRO.

A arquitetura em desenvolvimento separa as interfaces em três aplicações Angular, os gateways em duas aplicações Node.js e o backend em APIs, orquestradores e serviços Spring Boot. A existência desses projetos não significa que as integrações entre eles já estejam concluídas.

A intenção é explorar os desafios envolvidos na construção e manutenção de sistemas distribuídos, especialmente no que diz respeito à autonomia dos serviços, comunicação, propriedade dos dados e consistência entre domínios.

### Fluxo de execução pretendido

O fluxo abaixo representa a arquitetura desejada, não o comportamento atualmente integrado. Visitantes, clientes e administradores usam o portal externo para as páginas públicas e para iniciar o login. Após a autenticação e identificação do perfil, o cliente segue para sua área e o administrador para uma aplicação administrativa própria. As APIs devem validar autorização no backend; controles de navegação no frontend não substituem essa validação.

```mermaid
flowchart LR
    CLIENTE[Cliente] --> FRONTEXTERNAL
    ADMIN[Administrador] --> FRONTEXTERNAL

    subgraph PUBLIC["Experiência pública"]
        FRONTEXTERNAL[frontend-external<br/>inicial, login, produtos e catálogo]
    end

    subgraph CUSTOMER["Área autenticada do cliente"]
        FRONTUSER[frontend-user<br/>perfil, dados e pedidos próprios]
    end

    subgraph ADMINAREA["Área administrativa independente"]
        FRONTADMIN[frontend-admin<br/>dashboard e gestão administrativa]
    end

    FRONTEXTERNAL -->|páginas e chamadas públicas| GWEXTERNAL[gateway-external<br/>rotas públicas]
    GWEXTERNAL -->|catálogo e produtos| PRODUCT[product-api]
    GWEXTERNAL -->|autenticação| AUTH[auth-service]
    AUTH --> USER[user-api]
    AUTH -. sessão e perfil autenticados .-> GWEXTERNAL
    GWEXTERNAL -. resposta de login .-> FRONTEXTERNAL

    FRONTEXTERNAL -->|login como cliente| FRONTUSER
    FRONTEXTERNAL -->|login como administrador| FRONTADMIN

    FRONTUSER -->|sessão do cliente| GWPRIVATE[gateway-private]
    FRONTADMIN -->|sessão com perfil administrativo| GWPRIVATE

    GWPRIVATE -->|credencial validada; autorização por recurso| USERORCH[user-orch]
    GWPRIVATE -->|credencial validada; autorização administrativa| ADMINORCH[admin-orch]
    GWPRIVATE -->|credencial validada; autorização no serviço| PRODUCT

    USERORCH -->|somente dados do próprio usuário| USER
    USERORCH --> ORDER[order-api]
    USERORCH --> PRODUCT
    USERORCH --> PAYMENT[payment-service]

    ADMINORCH -->|gerenciar produtos| PRODUCT
    ADMINORCH -->|gerenciar usuários| USER
    ADMINORCH -->|gerenciar pedidos| ORDER

    USER --> DBUSER[(Banco do user-api)]
    PRODUCT --> DBPRODUCT[(Banco do product-api)]
    ORDER --> DBORDER[(Banco do order-api)]
```

### Organização dos serviços

A divisão planejada de responsabilidades considera os seguintes componentes:

| Componente | Responsabilidade |
|---|---|
| `frontend-external` | Portal público: página inicial, login e navegação de produtos/catálogo. |
| `frontend-user` | Área do cliente autenticado, incluindo informações e operações próprias. |
| `frontend-admin` | Experiência administrativa independente, com dashboard e operações administrativas. |
| `gateway-external` | Entrada pública para páginas e operações públicas, como catálogo e autenticação. |
| `gateway-private` | Entrada pretendida para operações autenticadas de cliente e administrador. |
| `auth-service` | Autenticação e emissão/validação da identidade da sessão (objetivo). |
| `user-api` | Dados e operações do domínio de usuários. |
| `product-api` | Catálogo e operações do domínio de produtos. |
| `order-api` | Operações do domínio de pedidos. |
| `user-orch` | Orquestração de casos de uso da jornada do cliente (objetivo). |
| `admin-orch` | Orquestração de casos de uso administrativos (objetivo). |
| `payment-service` | Operações do domínio de pagamentos. |
| Carrinho e estoque | Funcionalidades previstas; não há módulos correspondentes no backend atual. |

As aplicações frontend já existem como projetos separados, mas ainda não estão compostas como microfrontends por um shell compartilhado ou por Module Federation. A separação de pastas, por si só, não configura essa integração.

### Princípios arquiteturais

Alguns princípios orientam as decisões de arquitetura:

- **Responsabilidade única:** cada componente deve possuir responsabilidades bem delimitadas.
- **Separação de domínios:** cada serviço deve controlar as regras de negócio e os dados de sua responsabilidade.
- **Autonomia dos serviços:** alterações internas em um serviço devem exigir o mínimo possível de mudanças nos demais.
- **Baixo acoplamento:** integrações devem ocorrer por contratos bem definidos.
- **Encapsulamento de dados:** cada API deve ser responsável por seus dados; uma API não deve acessar diretamente o banco de outra.
- **Separação de responsabilidades entre camadas:** regras de negócio não devem ficar concentradas em gateways ou interfaces.
- **Evolução incremental:** novas abstrações e padrões devem ser introduzidos quando houver justificativa técnica.

### Padrões e conceitos em experimentação

O projeto também pretende servir como ambiente para experimentar padrões arquiteturais e de integração, como:

- **Saga Pattern:** coordenação de transações distribuídas e operações de compensação.
- **Transactional Outbox:** publicação confiável de eventos associados a transações de negócio.
- **Factory Pattern:** encapsulamento e centralização de regras de criação de objetos.
- **API Gateway:** centralização de pontos de entrada e roteamento de requisições.
- **Database per Service:** propriedade e isolamento dos dados por serviço.
- **Event-Driven Architecture:** comunicação orientada a eventos entre componentes.
- **CQRS:** separação dos modelos de leitura e escrita quando fizer sentido.

A utilização desses padrões é uma possibilidade de evolução, não uma afirmação de que estejam implementados. Cada implementação deve ser precedida pela compreensão do problema que pretende resolver, considerando também a complexidade adicional introduzida.

## Tecnologias

Tecnologias e evidências observadas nos manifests do repositório:

| Camada | Tecnologias | Finalidade |
|---|---|---|
| Frontend | Angular 20, TypeScript, RxJS e SCSS | Três aplicações Angular independentes. |
| Renderização | Angular SSR | Configurado nos projetos Angular. |
| Microfrontends | Nenhuma solução de composição/federação identificada | A integração entre as aplicações ainda precisa ser implementada. |
| Gateway | Node.js, Express e `http-proxy-middleware` | Proxy e roteamento; as configurações atuais dos dois gateways ainda são cópias. |
| Backend | Java 17, Spring Boot 3.5.x e Maven Wrapper | APIs, orquestradores e serviços Spring Boot. |
| Persistência | Spring Data JPA | Dependência encontrada em `product-api` e `user-api`; configuração de conexão não identificada. |
| Banco de dados | PostgreSQL 15 referenciado pelo Docker Compose existente | O Compose está desalinhado com o layout atual; não há configuração de conexão por API nos `application.properties`. |
| Mensageria | Não identificada nos módulos backend atuais | RabbitMQ aparece apenas em referências de configuração antigas; não há serviço correspondente no Compose atual. |
| Documentação | Springdoc OpenAPI | Dependência identificada em `product-api` e `user-api`. |
| Build e testes | npm e Maven Wrapper | Scripts presentes nos projetos frontend e backend. |
| Containers | Dockerfiles e Docker Compose | Há Dockerfiles por componente, mas o Compose da raiz ainda referencia a estrutura anterior. |

A presença de uma dependência ou Dockerfile não significa que a funcionalidade esteja integrada ou pronta para execução ponta a ponta.

## Estrutura do repositório

```text
GBRL-PRO/
├── frontend/
│   ├── frontend-admin/
│   ├── frontend-external/
│   └── frontend-user/
├── gateway/
│   ├── gateway-external/
│   └── gateway-private/
├── backend/
│   ├── apis/
│   │   ├── order-api/
│   │   ├── product-api/
│   │   └── user-api/
│   ├── orch/
│   │   ├── admin-orch/
│   │   └── user-orch/
│   └── services/
│       ├── auth-service/
│       └── payment-service/
├── docker-compose.yml  # configuração antiga, ainda não alinhada
├── .env
└── README.md
```

Carrinho, estoque e dashboard administrativo ainda não possuem módulos próprios na árvore atual do backend; consulte a seção Estado atual e pendências antes de assumir que esses componentes estão disponíveis.

## Pré-requisitos

Para trabalhar com os componentes do projeto, são necessárias as seguintes ferramentas:

- Node.js e npm compatíveis com o projeto Angular.
- Java 17.
- Docker e Docker Compose, para experimentos de containerização.
- Git.

Os módulos Spring Boot possuem Maven Wrapper (`mvnw` e `mvnw.cmd`), dispensando a instalação global do Maven para executá-los individualmente.

## Execução local

Os comandos abaixo executam componentes isolados. Como as aplicações ainda não estão integradas de ponta a ponta, executá-las não inicia automaticamente toda a plataforma.

### Aplicações Angular

Cada aplicação tem seu próprio `package.json` e `package-lock.json`. Para iniciar uma delas:

```powershell
cd frontend\frontend-external
npm install
npm start
```

O Angular CLI usa normalmente a porta `4200`. Para executar mais de uma aplicação ao mesmo tempo, escolha portas diferentes, por exemplo `npm start -- --port 4201` e `npm start -- --port 4202`.

Os mesmos comandos aplicam-se a `frontend-user` e `frontend-admin`. Os três projetos ainda têm rotas e telas scaffold muito semelhantes; a separação funcional pretendida não está concluída.

### Gateways

```powershell
cd gateway\gateway-external
npm install
npm start
```

`gateway-private` possui os mesmos comandos. Ambos escutam na porta `30` por padrão, então não podem ser iniciados simultaneamente sem alterar a configuração. Além disso, suas rotas ainda apontam para nomes de serviços e portas que não correspondem integralmente ao backend atual.

### Backend Spring Boot

Para executar um módulo individualmente, use o Maven Wrapper presente em cada projeto. Exemplo:

```powershell
cd backend\apis\product-api
.\mvnw.cmd spring-boot:run
```

O comando pode ser aplicado aos demais módulos listados na estrutura do repositório. A inicialização isolada não garante que as dependências externas estejam configuradas ou que o fluxo completo funcione.

### Portas declaradas nas aplicações

| Serviço | Porta |
|---|---:|
| `admin-orch` | 8082 |
| `user-orch` | 8082 |
| `auth-service` | 8081 |
| `order-api` | 8085 |
| `payment-service` | 8086 |
| `product-api` | 8087 |
| `user-api` | 8088 |
| `gateway-external` | 30 |
| `gateway-private` | 30 |

Os dois orquestradores declaram a mesma porta, assim como os dois gateways. As portas `EXPOSE` de alguns Dockerfiles também diferem das portas `server.port`; a configuração de containers precisa ser alinhada antes de uma execução integrada.

## Testes e qualidade

A qualidade de software é parte importante dos objetivos do projeto.

A intenção é desenvolver uma estratégia de testes que permita validar componentes individualmente e também o comportamento das integrações.

### Frontend

```powershell
cd frontend\frontend-external

npm install
npm run test -- --watch=false --browsers=ChromeHeadless
npm run build
```

Repita no diretório de `frontend-user` ou `frontend-admin` para validar essas aplicações. Os testes headless dependem de um Chrome compatível instalado no ambiente.

### Backend

Para executar os testes de uma API:

```powershell
cd backend\apis\product-api

.\mvnw.cmd test
```

O procedimento pode ser repetido nos outros módulos Spring Boot. A maior parte dos testes atuais é scaffold de inicialização do contexto, não uma validação de integração completa.

Conforme a evolução do projeto, novas estratégias de validação poderão ser incorporadas, como testes de integração, testes de contrato e testes de ponta a ponta.

## Documentação das APIs

`product-api` e `user-api` possuem dependência do Springdoc OpenAPI. Não foi identificada essa dependência nos demais módulos atuais.

Com o serviço em execução, a interface Swagger pode ser consultada em:

`http://localhost:<porta>/swagger-ui/index.html`

A disponibilidade da interface depende da inicialização do serviço e de sua configuração. Não há configuração de datasource identificada nos `application.properties`; portanto, recursos que dependam de persistência podem não funcionar apenas com a inicialização local.

## Estado atual e pendências

O repositório está em transição para a arquitetura descrita acima. Os diretórios e projetos abaixo existem, mas a integração entre eles ainda não representa um sistema executável de ponta a ponta.

- **Frontends:** existem três aplicações Angular 20 (`frontend-external`, `frontend-user` e `frontend-admin`). As três têm rotas/telas muito semelhantes: início, produto, login, primeiro acesso, dashboard, carrinho e pagamento. As jornadas ainda não estão diferenciadas de forma funcional; os serviços de produtos apontam para uma URL de exemplo (`https://api.exemplo.com/produtos`).
- **Microfrontends:** não foi encontrada configuração de Module Federation, carregamento remoto ou shell compartilhado. No estado atual, são três aplicações independentes, não microfrontends compostos.
- **Gateways:** `gateway-external` e `gateway-private` existem, mas seus arquivos de servidor e rotas são cópias. Ambos escutam na porta 30 e encaminham para nomes de serviços e portas herdados da estrutura anterior; não há distinção efetiva entre políticas públicas e privadas.
- **Backend:** existem `product-api`, `user-api`, `order-api`, `user-orch`, `admin-orch`, `auth-service` e `payment-service`. Produtos e usuários possuem controllers e estruturas de persistência JPA; os demais módulos são majoritariamente scaffolds Spring Boot.
- **Funcionalidades ausentes:** não existem atualmente módulos backend para carrinho, estoque ou dashboard administrativo. Algumas referências a esses componentes permanecem nos gateways e no Compose antigo.
- **Autenticação e autorização:** a separação de frontends não constitui uma barreira de segurança. A autenticação, o encaminhamento por perfil e a autorização em cada API ainda precisam ser implementados e integrados.
- **Persistência:** há dependências JPA e entidades em `product-api` e `user-api`, mas os `application.properties` atuais declaram apenas portas. Não foi identificada configuração de conexão com banco por API; portanto, o objetivo Database per Service ainda não está configurado.
- **Integração backend:** `user-orch` e `admin-orch` declaram ambos a porta 8082. As portas `EXPOSE` dos Dockerfiles também divergem das portas de aplicação em alguns módulos.
- **Docker Compose:** o arquivo da raiz ainda referencia diretórios e serviços da organização anterior, além de um PostgreSQL compartilhado. Seus caminhos não correspondem à árvore atual, então não deve ser tratado como orquestração funcional do projeto.
- **Mensageria e padrões distribuídos:** não foram identificadas dependências de RabbitMQ ou integração de eventos nos módulos atuais. Saga, Transactional Outbox, CQRS e Factory permanecem possibilidades de experimentação.
- **Testes e documentação de API:** há scripts de teste nos projetos Angular e testes Spring Boot nos módulos. Springdoc foi identificado em `product-api` e `user-api`; isso não comprova integração ponta a ponta ou cobertura dos fluxos de negócio.

As próximas mudanças devem manter explícita a diferença entre componentes existentes, scaffolds e decisões ainda planejadas. A prioridade de implementação pode variar, mas deve incluir contratos e rotas coerentes, jornadas distintas, autenticação/autorização no backend, configurações de execução alinhadas e propriedade de dados por serviço.

## Diretrizes de desenvolvimento

Algumas diretrizes devem orientar as decisões técnicas durante o desenvolvimento:

- Priorizar clareza e manutenibilidade do código.
- Evitar acoplamento desnecessário entre componentes.
- Manter responsabilidades e regras de negócio nos domínios apropriados.
- Documentar decisões arquiteturais relevantes e seus respectivos motivos.
- Não introduzir padrões ou tecnologias apenas por sua popularidade.
- Avaliar os benefícios e custos das soluções adotadas.
- Manter testes compatíveis com a complexidade das funcionalidades.
- Não versionar credenciais, tokens ou informações sensíveis.
- Refatorar componentes quando novas descobertas justificarem mudanças estruturais.

## Filosofia do projeto

O GBRL-PRO não possui a pretensão de ser uma solução comercial ou de representar uma arquitetura ideal para todos os cenários.

Seu propósito é proporcionar um ambiente no qual seja possível sair da teoria e experimentar, na prática, os desafios envolvidos na construção de software.

A complexidade adicional é intencional: o domínio de negócio é apenas o meio utilizado para estudar problemas maiores.

**O objetivo não é construir o e-commerce mais sofisticado possível, mas desenvolver a capacidade de projetar, implementar, testar, integrar e evoluir sistemas de software com qualidade.**