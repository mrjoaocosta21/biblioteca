# Sistema de Gerenciamento de Biblioteca

Sistema web local de catálogo e circulação de livros, feito com **Nuxt 4, Vue 3, TypeScript e SQLite**.

## Como executar

Instale o **Node.js 24 LTS** com npm. Depois de clonar o repositório, rode os comandos abaixo na pasta que contém o `package.json`.

```bash
npm ci
npm run dev
```

Abra [http://127.0.0.1:3000](http://127.0.0.1:3000). Se a porta estiver ocupada, use o endereço indicado no terminal. Para encerrar, pressione `Ctrl+C`.

### VS Code via Flatpak

Se o Node estiver instalado no sistema, use estes comandos no terminal integrado do VS Code.

```bash
flatpak-spawn --host --directory="$PWD" npm ci
flatpak-spawn --host --directory="$PWD" npm run dev
```

## Primeiro uso

1. Abra **Catálogo** e cadastre um livro. Use o ID para localizá-lo, editar os dados ou excluí-lo quando estiver disponível.
2. Abra **Leitores** e cadastre um leitor.
3. Em **Circulação**, informe os IDs do livro e do leitor para registrar o empréstimo. Para devolver, informe o ID do livro. O histórico pode ser consultado pelo ID de qualquer um dos dois.

## Banco de dados local

O SQLite é integrado à aplicação. Na primeira consulta, o sistema cria `biblioteca.db` na raiz do projeto se o arquivo ainda não existir. O Git ignora esse arquivo e a pasta `.data/`.

Para experimentar com um acervo separado no Linux ou macOS, defina a variável `NUXT_BIBLIOTECA_BANCO`. A pasta do arquivo precisa existir.

```bash
mkdir -p .data
NUXT_BIBLIOTECA_BANCO=.data/biblioteca-teste.db npm run dev
```

Ao abrir um acervo antigo, a aplicação atualiza o esquema preservando livros, leitores e empréstimos. IDs numéricos de livros já gravados são convertidos para texto no SQLite, e os IDs textuais existentes continuam acessíveis. O histórico guarda o título registrado na retirada, inclusive após edição ou exclusão do livro.

## Testes e build

```bash
npm test
npm run typecheck
npm run build
```

Os testes usam arquivos temporários e verificam migração, persistência após reabertura, recuperação após falha de escrita e empréstimos concorrentes.

Para executar o build localmente, rode `npm start` na raiz do projeto. O servidor compilado usa o mesmo caminho padrão de banco. Defina `NITRO_PORT` para mudar a porta ou `NUXT_BIBLIOTECA_BANCO` para apontar para outro acervo.

## Arquitetura Nuxt

| Caminho | Responsabilidade |
| --- | --- |
| `app/` | Páginas Vue, formulários, navegação e estados de consulta. |
| `server/api/` | Rotas Nitro para o catálogo, os leitores e a circulação. |
| `server/aplicacao/` e `server/dominio/` | Casos de uso, contratos de armazenamento e validações. |
| `server/persistencia/` | Esquema, migração e repositórios SQLite com `node:sqlite`. |
| `shared/` | Tipos e limites usados na interface e no servidor. |

As operações seguem o fluxo **página Vue → rota Nitro → serviço → repositório SQLite**. O empréstimo reserva a escrita antes de verificar a disponibilidade e confirma a retirada na mesma transação. Um índice único também impede a gravação de dois empréstimos ativos para o mesmo livro.

## Regras do acervo

- IDs de novos livros e leitores devem ser únicos em seu cadastro e estar entre 1 e 2.147.483.647.
- O título aceita até 200 caracteres. Autor, categoria e nome do leitor aceitam até 120.
- A edição mantém o ID, a posição no acervo e a situação do livro. Um livro emprestado só pode ser excluído após a devolução.
- O histórico exibe primeiro os empréstimos mais recentes.
