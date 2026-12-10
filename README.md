# Sistema de Gerenciamento de Biblioteca

Projeto Java com um MVP web de cadastro, consulta, edição e exclusão de livros. A interface de terminal também oferece operações de leitores e empréstimos. Os dois modos usam o acervo SQLite.

## Funcionalidades

1. Cadastrar livros com ID, título, autor e categoria.
2. Listar livros na ordem de cadastro, exibindo a situação atual.
3. Pesquisar pelo ID.
4. Emprestar um livro disponível a um leitor cadastrado.
5. Devolver livros emprestados.
6. Excluir livros disponíveis, mediante confirmação.
7. Encerrar normalmente, inclusive quando a entrada termina.
8. Cadastrar leitor com ID e nome.
9. Consultar leitor pelo ID.
10. Consultar empréstimos pelo ID do livro.
11. Consultar empréstimos pelo ID do leitor.
12. Editar título, autor e categoria de um livro.

### Regras

- Um livro novo começa disponível.
- IDs são inteiros positivos e únicos dentro do próprio cadastro de livros ou leitores.
- Digite o ID do livro apenas com dígitos de 0 a 9. O valor deve estar entre 1 e 2.147.483.647.
- Título, autor e categoria são textos obrigatórios. Acentos, pontuação e dígitos fazem parte do texto em valores como o título `1984`. Espaços nas extremidades são removidos.
- A edição mantém o ID, a ordem de cadastro e a situação do empréstimo.
- O título aceita até 200 caracteres (unidades UTF-16). Autor, categoria e nome do leitor aceitam até 120.
- Caracteres de controle não são aceitos nos atributos.
- Um livro emprestado não pode ser emprestado novamente nem excluído antes da devolução.
- Cada novo empréstimo associa um livro a um leitor e registra a data de retirada. A devolução encerra o registro com a data do sistema.
- O histórico exibe primeiro os registros mais recentes. O título registrado na retirada continua disponível após a exclusão do livro.
- Livros disponíveis não podem ser devolvidos.
- Apenas a confirmação `s` (maiúscula ou minúscula) autoriza a exclusão.
- Falhas de validação não alteram os dados existentes.
- O arquivo `biblioteca.db` é criado automaticamente na pasta de execução.

### Atualização do Nível 3

Ao abrir um acervo existente, o programa cria as tabelas de leitores e empréstimos no próprio arquivo. Os livros que já estavam emprestados podem ser devolvidos com a opção `5`. O histórico começa nos empréstimos registrados com leitor nesta versão.

## Estrutura de pastas

```text
biblioteca-java/
├── src/
│   ├── main/
│   │   ├── java/br/com/biblioteca/
│   │   │   ├── BibliotecaWeb.java
│   │   │   ├── LibraryManagementSystem.java
│   │   │   ├── aplicacao/
│   │   │   │   ├── CirculacaoServico.java
│   │   │   │   ├── LivroServico.java
│   │   │   │   └── repositorio/
│   │   │   │       ├── FalhaArmazenamento.java
│   │   │   │       ├── RepositorioCirculacao.java
│   │   │   │       └── RepositorioLivro.java
│   │   │   ├── console/
│   │   │   │   └── MenuConsole.java
│   │   │   ├── dominio/
│   │   │   │   ├── DadosCadastro.java
│   │   │   │   ├── Emprestimo.java
│   │   │   │   ├── Leitor.java
│   │   │   │   └── Livro.java
│   │   │   ├── persistencia/sqlite/
│   │   │   │   ├── BancoBibliotecaSqlite.java
│   │   │   │   ├── EsquemaBibliotecaSqlite.java
│   │   │   │   ├── RepositorioCirculacaoSqlite.java
│   │   │   │   └── RepositorioLivroSqlite.java
│   │   │   └── web/
│   │   │       └── CatalogoWebController.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       └── templates/
│   └── test/java/br/com/biblioteca/
│       ├── CatalogoWebTest.java
│       ├── RepositorioLivroMemoria.java
│       └── TesteSistemaBiblioteca.java
├── docs/
│   └── codigo-original.md
├── AGENTS.md
├── pom.xml
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw
├── mvnw.cmd
├── .gitignore
└── README.md
```

| Arquivo | Responsabilidade |
| --- | --- |
| Livro.java | Entidade imutável, validação e transições de empréstimo. |
| LivroServico.java | Regras de cadastro, pesquisa, listagem, edição e exclusão de livros. |
| RepositorioLivro.java | Interface que define como salvar, buscar, listar e excluir. |
| RepositorioLivroMemoria.java | Implementação do armazenamento em memória para os testes, usando LinkedHashMap. |
| RepositorioLivroSqlite.java | Catálogo em SQLite e consulta de disponibilidade. |
| Leitor.java e Emprestimo.java | Cadastro do leitor e registro de circulação. |
| CirculacaoServico.java | Casos de uso de leitores, empréstimos, devoluções e histórico. |
| RepositorioCirculacao.java e RepositorioCirculacaoSqlite.java | Contrato e implementação do armazenamento de leitores e empréstimos. |
| BancoBibliotecaSqlite.java e EsquemaBibliotecaSqlite.java | Conexão, transações e criação das tabelas e índices. |
| DadosCadastro.java | Validação de IDs e campos de cadastro. |
| FalhaArmazenamento.java | Erro de acesso ao catálogo com uma mensagem para o terminal e a causa técnica. |
| MenuConsole.java | Leitura, formatação, mensagens e interação pelo terminal. |
| LibraryManagementSystem.java | Método main e montagem das dependências. |
| BibliotecaWeb.java e CatalogoWebController.java | Inicialização local do Spring Boot e rotas do catálogo. |
| src/main/resources | Páginas Thymeleaf, estilos e configuração local da aplicação web. |
| TesteSistemaBiblioteca.java | Testes automatizados de modelo, serviço, armazenamento e integração do menu. |
| CatalogoWebTest.java | Testes de cadastro, busca, edição, exclusão e tratamento de falhas na interface web. |
| [docs/codigo-original.md](docs/codigo-original.md) | Código enviado inicialmente e versão anterior preservados para comparação. |

## Como executar

Use o JDK 17 ou superior. Na primeira execução, o Maven Wrapper baixa a versão de Maven configurada pelo projeto, e o Maven baixa as dependências. O SQLite roda dentro da aplicação. No Linux e no macOS, use `./mvnw`. No Windows, use `.\mvnw.cmd`.

### Catálogo no navegador

Na pasta que contém o `pom.xml`, rode:

```bash
./mvnw -q spring-boot:run
```

Abra o catálogo para buscar livros por ID, verificar a disponibilidade e cadastrar novos títulos. Use **Editar** na linha do livro para alterar título, autor e categoria. Para remover um livro disponível, escolha **Excluir** e confirme na página que identifica o livro. A aplicação usa o arquivo `biblioteca.db` da pasta do projeto. [Abrir catálogo](http://127.0.0.1:8080/)

Se você usa o VS Code via Flatpak e instalou o JDK no sistema, inicie o catálogo pelo terminal integrado com o Java do sistema:

```bash
flatpak-spawn --host --directory="$PWD" bash -lc './mvnw -q spring-boot:run'
```

Para usar outro acervo ao iniciar a interface web, passe a propriedade como argumento do Spring Boot. A pasta indicada deve existir.

```bash
./mvnw -q spring-boot:run "-Dspring-boot.run.arguments=--biblioteca.banco=outro-acervo.db"
```

### Interface de terminal

```bash
java -version
./mvnw -version
./mvnw -q compile exec:java
```

Execute os comandos na pasta que contém o `pom.xml`. Para guardar o catálogo em outro arquivo, informe a propriedade `biblioteca.banco`. A pasta indicada deve existir.

```bash
./mvnw -q "-Dbiblioteca.banco=outro-acervo.db" compile exec:java
```

### Experimente o fluxo completo

1. Use `8` para cadastrar um leitor e `1` para cadastrar um livro.
2. Use `4` e informe os IDs do livro e do leitor. Encerre com `7`.
3. Execute novamente `./mvnw -q compile exec:java`. Escolha `10` e informe o ID do livro para consultar o empréstimo em aberto.
4. Use `5` para devolver. Consulte a opção `11` com o ID do leitor para ver a data da devolução.

## Como executar os testes

```bash
./mvnw -q test
```

Saída final esperada:

```text
RESULTADO: 32 testes aprovados.
```

Os cenários de catálogo rodam com repositórios em memória e SQLite. Os testes de menu e circulação usam arquivos temporários e verificam a atualização de um banco do Nível 3, a reabertura, a concorrência e a recuperação após falhas reais de gravação. A suíte também executa os testes web em bancos temporários.

## Arquitetura

```mermaid
flowchart TD
    Main[LibraryManagementSystem] --> Menu[MenuConsole]
    Web[BibliotecaWeb] --> Controller[CatalogoWebController]
    Menu --> Catalogo[LivroServico]
    Menu --> Circulacao[CirculacaoServico]
    Controller --> Catalogo
    Catalogo --> Livros[RepositorioLivro]
    Circulacao --> Livros
    Circulacao --> Historico[RepositorioCirculacao]
    LivrosSQLite[RepositorioLivroSqlite] -. implementa .-> Livros
    CirculacaoSQLite[RepositorioCirculacaoSqlite] -. implementa .-> Historico
    LivrosSQLite --> Banco[BancoBibliotecaSqlite]
    CirculacaoSQLite --> Banco
```

O `main` monta os serviços com os repositórios SQLite. A circulação valida o acervo e registra o empréstimo na mesma transação. A disponibilidade dos novos empréstimos vem do registro ativo, e o banco garante que apenas um registro fique ativo por livro. Os livros do Nível 3 também usam a situação gravada originalmente até a devolução.

### Como a ordem é preservada?

O SQLite registra a ordem em uma coluna própria. Atualizar o estado de um livro mantém sua posição, e cadastrar novamente um ID excluído coloca o novo registro no fim do catálogo. Em memória, o `LinkedHashMap` oferece o mesmo comportamento. As duas implementações devolvem listas imutáveis.

### Os dez princípios aplicados

O [padrão de desenvolvimento da Biblioteca](AGENTS.md) detalha como aplicar estes princípios em todo o projeto.

| Princípio | Implementação |
| --- | --- |
| Segurança | Campos privados e finais, validação de dados e confirmação de exclusão. |
| Padronização | PascalCase em classes, camelCase em métodos e atributos, imports explícitos, vocabulário em português. |
| Documentação | Javadoc nas classes, comentários sobre decisões e README. |
| Robustez | Tratamento de entradas inválidas, fim da entrada e falhas de acesso ao catálogo. |
| SOLID | Responsabilidade única, inversão de dependência, uma interface pequena e possibilidade de substituir o repositório. |
| Facilidade de testar | Serviço independente do console, entrada e saída injetáveis, e integração com banco temporário. |
| Abstração moderada | Entidades, serviços, repositórios e menu com responsabilidades definidas. |
| Design Patterns | Repository e injeção de dependências pelo construtor. |
| Redução de dependências globais | Instâncias do armazenamento, serviço e menu são compostas no main. |
| Refatoração contínua | Código original preservado, busca centralizada e testes de regressão para a próxima etapa. |

## O que ficou para o futuro

O projeto é voltado ao uso local. O catálogo inaugura a interface web. As telas de leitores e empréstimos são as próximas etapas dessa interface.
