# Padrões de desenvolvimento da Biblioteca

Estas diretrizes se aplicam ao projeto inteiro. Use-as ao implementar funcionalidades, revisar código, refatorar, escrever testes ou atualizar a documentação. Consulte o [README](README.md) para conhecer as regras do sistema e os comandos de execução.

## Responsabilidades na arquitetura

Use `src/main/java/br/com/biblioteca` para o código da aplicação, `src/main/resources` para os recursos e `src/test/java/br/com/biblioteca` para os testes e seus auxiliares. Organize as classes nos pacotes de domínio, aplicação, persistência, web e console.

| Área | Padrão do projeto |
| --- | --- |
| Domínio | Modele livros, leitores e empréstimos com classes como `Livro`, `Leitor` e `Emprestimo`. Proteja as invariantes nas entidades e prefira objetos imutáveis. |
| Casos de uso | Concentre a lógica de catálogo em `LivroServico` e a de circulação em `CirculacaoServico`. Valide as regras de negócio de forma compartilhada entre as interfaces. |
| Persistência | Use os contratos `RepositorioLivro` e `RepositorioCirculacao`. Mantenha o SQL nos repositórios concretos e o controle das transações em `BancoBibliotecaSqlite`. |
| Interface | Use `MenuConsole` e os controladores Spring MVC para ler entradas, chamar os serviços e apresentar resultados. Mantenha a apresentação web nos templates Thymeleaf e nos recursos estáticos. |
| Composição | Conecte as implementações de repositório, os serviços e a interface em `LibraryManagementSystem` e `BibliotecaWeb`. |

O fluxo de referência para operações da biblioteca é **interface → serviço → contrato do repositório → armazenamento**. Cadastro, busca, listagem, empréstimo, devolução e exclusão seguem esse desenho.

## Dez princípios de boa programação

### 1. Segurança

- Valide entradas no servidor e preserve as invariantes do domínio. Trate a validação na interface como orientação para quem preenche o formulário.
- Use parâmetros JDBC para valores de consultas e mantenha o escape de conteúdo no Thymeleaf e a proteção CSRF nos formulários de escrita.
- Restrinja o acesso a dados e segredos. Mantenha bancos locais, credenciais e arquivos gerados fora do Git. Use mensagens de erro públicas que descrevam o problema sem expor detalhes internos.

### 2. Padronização do código

- Use `PascalCase` em classes, `camelCase` em métodos e variáveis e `UPPER_SNAKE_CASE` em constantes. Prefira nomes do domínio em português, como `buscarPorId`.
- Preserve a formatação do projeto e use nomes que expliquem a intenção. Aplique Clean Code e DRY para manter métodos coesos e reaproveitar regras compartilhadas.

### 3. Documentação e anotações

- Atualize o README quando comandos, fluxos ou regras de uso mudarem. Use comentários e Javadoc para explicar decisões, invariantes e situações que exigem contexto.
- Use anotações Java e Spring de acordo com suas responsabilidades. Documente detalhes do projeto neste repositório para que possam evoluir junto com o código.

### 4. Robustez

- Trate entradas inválidas, itens inexistentes, listas vazias, fim da entrada e falhas de armazenamento com mensagens claras.
- Mantenha juntos, em uma transação, os passos que precisam ter sucesso ou falhar em conjunto. Um empréstimo precisa validar a disponibilidade e registrar a retirada de forma atômica.
- Preserve os dados de bancos já existentes ao alterar o esquema. Só tente novamente uma gravação quando for possível verificar o resultado anterior ou garantir que a repetição não duplica o efeito.

### 5. Princípios SOLID

| Princípio | Como aplicar na biblioteca |
| --- | --- |
| **S — Responsabilidade única** | Mantenha cada classe coesa. Mudanças na aparência do catálogo pertencem à interface. Mudanças nas regras de empréstimo pertencem à circulação. |
| **O — Aberto para extensão, fechado para modificação** | Use contratos estáveis para pontos de extensão. Um novo armazenamento pode implementar `RepositorioLivro` e ser selecionado no ponto de composição. |
| **L — Substituição de Liskov** | Preserve o comportamento prometido pelo contrato ao trocar uma implementação. Verifique busca por ID, ordem de cadastro e atualização dos registros nas implementações aplicáveis. |
| **I — Segregação de interfaces** | Mantenha interfaces pequenas, agrupadas pelas operações que os consumidores realmente usam. Catálogo e circulação têm contratos de armazenamento próprios. |
| **D — Inversão de dependência** | Faça os serviços dependerem dos contratos de repositório e injete as implementações pelo construtor. Injete também dependências variáveis, como o relógio da circulação. |

### 6. Facilidade de testar

- Teste regras de negócio nos serviços e contratos nas implementações que os compartilham. Use um relógio controlado para cenários com datas e um banco SQLite temporário para integração.
- Valide pelo ponto de entrada quando o fluxo envolver o menu ou o navegador. Inclua cenários de regressão para as mudanças de comportamento e concentre os testes nos riscos da alteração.

### 7. Abstração moderada

- Use a estrutura mais simples que preserve as responsabilidades e as regras do sistema. Aplique YAGNI e extraia interfaces ou utilitários quando houver uma necessidade concreta de substituição, reutilização ou isolamento.

### 8. Padrões de projeto

- Aplique o padrão Repository para o acesso a dados e a injeção de dependências pelo construtor para compor os componentes. Adote outros padrões quando resolverem um problema identificado no código.

### 9. Redução de dependências globais

- Crie repositórios, serviços e conexões nos pontos de entrada. Passe as dependências explicitamente e mantenha o estado mutável no componente que o administra.

### 10. Refatoração contínua

- Faça mudanças incrementais. Reaproveite componentes, centralize regras duplicadas e confirme que os fluxos e os dados existentes continuam funcionando durante a evolução.

## Padrões de interface e experiência de uso

- Preserve a hierarquia visual, os rótulos e o vocabulário entre telas semelhantes. Reutilize os componentes, os tokens de estilo e o layout compartilhado do catálogo.
- Garanta layouts responsivos. Verifique contraste, navegação por teclado, foco visível, rótulos de campos e mensagens acessíveis segundo os critérios aplicáveis das WCAG. Expresse estados como **Disponível** e **Emprestado** também por texto.
- Trate carregamento, sucesso, erro, estado vazio e casos-limite relevantes. Preserve os dados preenchidos após erro de validação e confirme o sucesso depois que a operação concluir.
- Use mensagens que indiquem o próximo passo. Para um ID duplicado, informe o problema junto ao campo. Para uma exclusão, identifique o livro na confirmação.

## Verificação de mudanças

1. Confira se a alteração atende ao caso de uso e respeita as regras do catálogo, da circulação e dos dados existentes.
2. Rode `./mvnw -q test` quando houver mudança de código. Para executar o terminal ou o catálogo web, siga o [README](README.md).
3. Valide o fluxo afetado e os casos relevantes. Ao mudar empréstimos, verifique um novo registro, a tentativa de duplicidade, a devolução e a consulta após reabrir a aplicação.
4. Atualize a documentação afetada e registre decisões ou limitações que influenciem o uso ou a manutenção.

## Referências

O guia foi elaborado a partir das imagens *Java Library Management System Project*, *10 Good Coding Principles* da Backend Bytes e *SOLID — 5 Rules for Writing Maintainable Code* da UnsungTech. A [versão inicial da biblioteca](docs/codigo-original.md) registra o ponto de partida do projeto.
