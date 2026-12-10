package br.com.biblioteca;

import br.com.biblioteca.aplicacao.CirculacaoServico;
import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.console.MenuConsole;
import br.com.biblioteca.dominio.Emprestimo;
import br.com.biblioteca.dominio.Leitor;
import br.com.biblioteca.dominio.Livro;
import br.com.biblioteca.persistencia.sqlite.BancoBibliotecaSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioCirculacaoSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioLivroSqlite;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Testes de regressão e integração com SQLite, executáveis pelo Maven. */
public final class TesteSistemaBiblioteca {
    private static final Clock RETIRADA = Clock.fixed(Instant.parse("2026-12-10T15:00:00Z"), ZoneOffset.UTC);
    private static final Clock DEVOLUCAO = Clock.fixed(Instant.parse("2026-12-12T15:00:00Z"), ZoneOffset.UTC);
    private int aprovados;

    public static void main(String[] args) throws IOException, SQLException {
        Path pasta = Files.createTempDirectory("biblioteca-testes-");
        try {
            new TesteSistemaBiblioteca().executar(pasta);
        } finally {
            try (var arquivos = Files.list(pasta)) {
                for (Path arquivo : arquivos.toList()) {
                    Files.delete(arquivo);
                }
            }
            Files.delete(pasta);
        }
    }

    private void executar(Path pasta) throws SQLException {
        testar("Validação de ID e campos", this::validarLivro);
        testar("Imutabilidade e transições", this::validarTransicoes);
        testarComServico(pasta, "Cadastro e busca", this::cadastrarEBuscar);
        testarComServico(pasta, "ID duplicado sem sobrescrever", this::impedirDuplicidade);
        testarComServico(pasta, "Busca de ID inexistente ou inválido", this::buscarInexistente);
        testarComServico(pasta, "Listagem em ordem e protegida", this::listarComSeguranca);
        testarComServico(pasta, "Edição preserva o ID e a posição no catálogo", this::editarNoCatalogo);
        testarComMenu(pasta, "Empréstimo e devolução", this::emprestarEDevolver);
        testarComMenu(pasta, "Empréstimo e devolução inválidos", this::impedirTransicoesInvalidas);
        testarComMenu(pasta, "Exclusão protegida", this::excluirComSeguranca);
        testar("Instâncias isoladas", this::isolarRepositorios);
        testarComMenu(pasta, "Menu de cadastro, circulação e histórico", this::integrarMenu);
        testarComMenu(pasta, "Entradas inválidas e recuperação", this::recuperarEntradas);
        testarComMenu(pasta, "ID do livro aceita dígitos e os dados preservam texto", this::validarIdDoLivroNoMenu);
        testarComMenu(pasta, "Cancelamento de exclusão", this::cancelarExclusao);
        testarComMenu(pasta, "Edição pelo terminal com campos mantidos e interrupção de entrada", this::editarPeloMenu);
        testarComMenu(pasta, "Fim da entrada sem cadastro ou empréstimo parcial", this::encerrarEntrada);
        testarComMenu(pasta, "Fim da entrada antes da confirmação", this::encerrarConfirmacao);
        testarComMenu(pasta, "Cadastro e consulta de leitores", this::validarLeitores);
        testar("Reabertura preserva os dados, o estado e a ordem", () -> reabrirBanco(pasta));
        testar("Histórico persiste após reinício, devolução e exclusão", () -> preservarHistorico(pasta));
        testar("Duas conexões concorrentes preservam a unicidade do ID", () -> cadastrarEmParalelo(pasta));
        testar("Duas conexões concorrentes permitem um único empréstimo ativo", () -> emprestarEmParalelo(pasta));
        testar("Banco inacessível produz uma mensagem de abertura", () -> impedirAbertura(pasta));

        Path bancoLegado = pasta.resolve("nivel-3.db");
        criarBancoNivel3(bancoLegado);
        testar("Banco do Nível 3 conserva o catálogo e aceita a devolução sem leitor",
                () -> devolverEmprestimoLegado(bancoLegado));

        Path bancoComFalha = pasta.resolve("falha.db");
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(bancoComFalha)) {
            configurarFalhaDeGravacao(bancoComFalha);
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            testar("Menu recupera a sessão após falha real de gravação",
                    () -> recuperarFalhaDeGravacao(new LivroServico(livros), novaCirculacao(banco, livros, RETIRADA)));
        }
        Path bancoCirculacaoComFalha = pasta.resolve("falha-circulacao.db");
        testar("Gravações rejeitadas preservam a disponibilidade e o histórico",
                () -> recuperarFalhaCirculacao(bancoCirculacaoComFalha));
        System.out.println("\nRESULTADO: " + aprovados + " testes aprovados.");
    }

    private void testarComServico(Path pasta, String nome, Consumer<LivroServico> teste) {
        testar(nome + " [memória]", () -> teste.accept(novoServico()));
        testar(nome + " [SQLite]", () -> {
            try (RepositorioLivroSqlite repositorio = new RepositorioLivroSqlite(
                    pasta.resolve("contrato-" + aprovados + ".db"))) {
                teste.accept(new LivroServico(repositorio));
            }
        });
    }

    private void testarComMenu(Path pasta, String nome, BiConsumer<LivroServico, CirculacaoServico> teste) {
        testar(nome + " [SQLite]", () -> {
            try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(pasta.resolve("menu-" + aprovados + ".db"))) {
                RepositorioLivro livros = new RepositorioLivroSqlite(banco);
                teste.accept(new LivroServico(livros), novaCirculacao(banco, livros, RETIRADA));
            }
        });
    }

    private void testar(String nome, Runnable teste) {
        teste.run();
        aprovados++;
        System.out.println("[OK] " + nome);
    }

    private void validarLivro() {
        esperar(IllegalArgumentException.class, () -> new Livro(0, "T", "A", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(-1, "T", "A", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, null, "A", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "  ", "A", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "T", "", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "T", "A", " "));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "a".repeat(201), "A", "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "T", "a".repeat(121), "C"));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "T", "A", "a".repeat(121)));
        esperar(IllegalArgumentException.class, () -> new Livro(1, "T\u001b", "A", "C"));
        Livro livro = new Livro(1, "  Título  ", "Autor", "Categoria");
        verificar(livro.getTitulo().equals("Título"), "Normalização do título");
        verificar(!livro.isEmprestado(), "Livro deve iniciar disponível");
        verificar(new Livro(2, "a".repeat(200), "A", "C").getTitulo().length() == 200,
                "Limite de título válido");
    }

    private void validarTransicoes() {
        Livro original = new Livro(1, "T", "A", "C");
        Livro emprestado = original.emprestar();
        Livro devolvido = emprestado.devolver();
        verificar(!original.isEmprestado(), "Original não pode sofrer alterações");
        verificar(emprestado.isEmprestado(), "Estado emprestado");
        verificar(!devolvido.isEmprestado(), "Estado disponível");
        verificar(devolvido.getId() == 1 && devolvido.getAutor().equals("A")
                && devolvido.getCategoria().equals("C") && devolvido.getTitulo().equals("T"),
                "Transição preserva dados");
    }

    private void cadastrarEBuscar(LivroServico servico) {
        verificar(servico.listar().isEmpty(), "Repositório inicial vazio");
        Livro livro = cadastrar(servico, 101);
        verificarLivro(servico.buscar(101), livro);
    }

    private void impedirDuplicidade(LivroServico servico) {
        cadastrar(servico, 1);
        esperar(IllegalArgumentException.class, () -> servico.cadastrar(1, "Outro", "A", "C"));
        verificar(servico.buscar(1).getTitulo().equals("Java 1") && servico.listar().size() == 1,
                "Duplicidade não altera cadastro");
    }

    private void buscarInexistente(LivroServico servico) {
        esperar(IllegalArgumentException.class, () -> servico.buscar(999));
        esperar(IllegalArgumentException.class, () -> servico.buscar(0));
        esperar(IllegalArgumentException.class, () -> servico.excluir(999));
    }

    private void listarComSeguranca(LivroServico servico) {
        cadastrar(servico, 20);
        cadastrar(servico, 10);
        List<Livro> lista = servico.listar();
        verificar(lista.get(0).getId() == 20 && lista.get(1).getId() == 10, "Ordem de cadastro");
        esperar(UnsupportedOperationException.class, lista::clear);
        cadastrar(servico, 30);
        verificar(lista.size() == 2 && servico.listar().size() == 3, "Snapshot independente");
    }

    private void editarNoCatalogo(LivroServico servico) {
        Livro original = cadastrar(servico, 20);
        cadastrar(servico, 10);
        esperar(IllegalArgumentException.class, () -> servico.editar(20, " ", "Autora", "Categoria"));
        esperar(IllegalArgumentException.class, () -> servico.editar(99, "Título", "Autora", "Categoria"));
        verificarLivro(servico.buscar(20), original);

        Livro editado = servico.editar(20, "  Nova edição  ", "Autora", "Referência");
        verificarLivro(editado, new Livro(20, "Nova edição", "Autora", "Referência"));
        verificarLivro(servico.buscar(20), editado);
        verificar(servico.listar().stream().map(Livro::getId).toList().equals(List.of(20, 10)),
                "A edição deve preservar a ordem de cadastro");
        verificar(original.getTitulo().equals("Java 20"), "O retrato original deve permanecer imutável");
    }

    private void emprestarEDevolver(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        List<Livro> acervoAntes = servico.listar();
        circulacao.cadastrarLeitor(1, "Ana");
        circulacao.emprestar(1, 1);
        verificar(servico.buscar(1).isEmprestado(), "Empréstimo persistido");
        verificar(!acervoAntes.get(0).isEmprestado(), "A lista anterior preserva o estado dos livros");
        servico.editar(1, "Título corrigido", "Autor", "Tecnologia");
        verificar(servico.buscar(1).isEmprestado(), "A edição deve preservar o empréstimo ativo");
        verificar(circulacao.historicoPorLivro(1).get(0).tituloLivro().equals("Java 1"),
                "O histórico deve manter o título registrado na retirada");
        circulacao.devolver(1);
        verificar(!servico.buscar(1).isEmprestado(), "Devolução persistida");
    }

    private void impedirTransicoesInvalidas(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        circulacao.cadastrarLeitor(1, "Ana");
        esperar(IllegalArgumentException.class, () -> circulacao.devolver(999));
        esperar(IllegalStateException.class, () -> circulacao.devolver(1));
        circulacao.emprestar(1, 1);
        esperar(IllegalStateException.class, () -> circulacao.emprestar(1, 1));
        verificar(servico.buscar(1).isEmprestado(), "Estado permanece emprestado");
    }

    private void excluirComSeguranca(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        circulacao.cadastrarLeitor(1, "Ana");
        circulacao.emprestar(1, 1);
        esperar(IllegalStateException.class, () -> servico.excluir(1));
        verificar(servico.listar().size() == 1, "Livro emprestado não foi excluído");
        circulacao.devolver(1);
        servico.excluir(1);
        verificar(servico.listar().isEmpty(), "Livro disponível excluído");
    }

    private void isolarRepositorios() {
        LivroServico a = novoServico();
        LivroServico b = novoServico();
        cadastrar(a, 1);
        verificar(b.listar().isEmpty(), "Não deve existir estado global compartilhado");
    }

    private void integrarMenu(LivroServico servico, CirculacaoServico circulacao) {
        String saida = simular(servico, circulacao, "8\n11\nLia d'Ávila\n9\n11\n10\n101\n"
                + "1\n101\nJava básico\nAutor\nTecnologia\n2\n3\n101\n4\n101\n11\n2\n11\n11\n"
                + "5\n101\n6\n101\ns\n2\n10\n101\n7\n");
        for (String esperado : List.of("Leitor cadastrado com sucesso!", "Leitor 11 | Lia d'Ávila",
                "Nenhum empréstimo registrado.", "Livro cadastrado com sucesso!", "Java básico",
                "Empréstimo realizado com sucesso!", "Emprestado", "Retirada em 10/12/2026 | Em aberto",
                "Devolução realizada com sucesso!", "Devolvido em 10/12/2026", "Livro excluído com sucesso!",
                "Nenhum livro cadastrado.", "Sistema encerrado.")) {
            verificar(saida.contains(esperado), "Saída esperada: " + esperado);
        }
        verificar(servico.listar().isEmpty(), "Fluxo completo removeu o livro");
    }

    private void recuperarEntradas(LivroServico servico, CirculacaoServico circulacao) {
        String saida = simular(servico, circulacao, "abc\n999\n1\nabc\n1\n\nTítulo\nA\nC\n"
                + "1\n1\nOutro\nA\nC\n5\n1\n4\n1\n99\n8\n10\nLeitor\n4\n1\n10\n"
                + "4\n1\n10\n6\n1\ns\n3\n99\n7\n");
        for (String esperado : List.of("Digite um número inteiro válido.", "Opção inválida.",
                "O campo não pode ficar vazio.", "Já existe um livro com esse ID.",
                "O livro não está emprestado.", "O livro já está emprestado.", "Leitor não encontrado.",
                "Devolva o livro antes de excluí-lo.", "Livro não encontrado.", "Sistema encerrado.")) {
            verificar(saida.contains(esperado), "Tratamento esperado: " + esperado);
        }
        verificar(servico.listar().size() == 1 && servico.buscar(1).isEmprestado(), "Dados preservados");
        verificar(circulacao.historicoPorLivro(1).size() == 1, "Somente o empréstimo válido foi registrado");
    }

    private void cancelarExclusao(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        String saida = simular(servico, circulacao, "6\n1\nn\n6\n1\nqualquer\n7\n");
        verificar(saida.contains("Exclusão cancelada.") && servico.listar().size() == 1,
                "Somente s confirma exclusão");
    }

    private void validarIdDoLivroNoMenu(LivroServico servico, CirculacaoServico circulacao) {
        String saida = simular(servico, circulacao, "1\n+21\n21.0\n 21 \n0\n2147483648\n0021\n"
                + "1984\nGrupo 2 d'Ávila\nFicção 2\n3\n0021\n7\n");
        verificar(saida.split("usando apenas dígitos", -1).length == 4, "Sinal, ponto e espaços devem ser rejeitados");
        verificar(saida.contains("O ID deve ser positivo.") && saida.contains("2.147.483.647."),
                "O ID deve estar dentro do intervalo de inteiros positivos");
        verificar(saida.contains("Livro cadastrado com sucesso!") && saida.contains("1984"),
                "O terminal deve aceitar o ID após a correção");
        verificarLivro(servico.buscar(21), new Livro(21, "1984", "Grupo 2 d'Ávila", "Ficção 2"));
    }

    private void editarPeloMenu(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        String incompleto = simular(servico, circulacao, "12\n1\nAlteração incompleta\n");
        verificar(incompleto.contains("Entrada encerrada."), "O menu deve tratar EOF durante a edição");
        verificar(servico.buscar(1).getTitulo().equals("Java 1"), "Edição interrompida deve preservar o título");

        String concluido = simular(servico, circulacao, "12\n1\nTítulo revisto\n\nLiteratura\n3\n1\n7\n");
        verificar(concluido.contains("Livro atualizado com sucesso!") && concluido.contains("Título revisto"),
                "A edição do terminal deve aparecer na consulta");
        verificarLivro(servico.buscar(1), new Livro(1, "Título revisto", "Autor", "Literatura"));
    }

    private void encerrarEntrada(LivroServico servico, CirculacaoServico circulacao) {
        verificar(simular(servico, circulacao, "").contains("Entrada encerrada."), "EOF no menu");
        verificar(simular(servico, circulacao, "1\n1\nTítulo\n").contains("Entrada encerrada."), "EOF no cadastro");
        verificar(servico.listar().isEmpty(), "Cadastro incompleto não grava dados");
        verificar(simular(servico, circulacao, "8\n1\n").contains("Entrada encerrada."), "EOF no cadastro de leitor");
        esperar(IllegalArgumentException.class, () -> circulacao.buscarLeitor(1));
        cadastrar(servico, 1);
        verificar(simular(servico, circulacao, "4\n1\n").contains("Entrada encerrada."), "EOF no empréstimo");
        verificar(!servico.buscar(1).isEmprestado(), "Empréstimo incompleto mantém o livro disponível");
    }

    private void encerrarConfirmacao(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        verificar(simular(servico, circulacao, "6\n1\n").contains("Entrada encerrada."), "EOF na confirmação");
        verificar(servico.listar().size() == 1, "EOF não autoriza exclusão");
    }

    private void validarLeitores(LivroServico livros, CirculacaoServico circulacao) {
        esperar(IllegalArgumentException.class, () -> circulacao.cadastrarLeitor(0, "Ana"));
        esperar(IllegalArgumentException.class, () -> circulacao.cadastrarLeitor(1, " "));
        esperar(IllegalArgumentException.class, () -> circulacao.cadastrarLeitor(1, "a".repeat(121)));
        esperar(IllegalArgumentException.class, () -> circulacao.cadastrarLeitor(1, "Ana\u001b"));
        circulacao.cadastrarLeitor(1, "  Ana  ");
        esperar(IllegalArgumentException.class, () -> circulacao.cadastrarLeitor(1, "Outro nome"));
        verificar(circulacao.buscarLeitor(1).equals(new Leitor(1, "Ana")), "O ID e o nome originais são preservados");
        esperar(IllegalArgumentException.class, () -> circulacao.buscarLeitor(2));
        esperar(IllegalArgumentException.class, () -> circulacao.emprestar(999, 1));
        cadastrar(livros, 1);
        esperar(IllegalArgumentException.class, () -> circulacao.emprestar(1, 2));
        verificar(!livros.buscar(1).isEmprestado() && circulacao.historicoPorLeitor(1).isEmpty(),
                "Entradas inválidas não alteram o livro ou o histórico");
    }

    private void reabrirBanco(Path pasta) {
        Path banco = pasta.resolve("catálogo #1.db");
        Livro emprestado;
        try (RepositorioLivroSqlite repositorio = new RepositorioLivroSqlite(banco)) {
            LivroServico servico = new LivroServico(repositorio);
            emprestado = servico.cadastrar(20, "Programação d'Ávila", "João", "Tecnologia").emprestar();
            repositorio.salvar(emprestado);
            cadastrar(servico, 10);
        }
        try (RepositorioLivroSqlite repositorio = new RepositorioLivroSqlite(banco)) {
            LivroServico servico = new LivroServico(repositorio);
            verificarLivro(servico.buscar(20), emprestado);
            verificar(servico.listar().stream().map(Livro::getId).toList().equals(List.of(20, 10)),
                    "A ordem de cadastro deve sobreviver à reabertura");
            esperar(IllegalStateException.class, () -> servico.excluir(20));
            repositorio.salvar(servico.buscar(20).devolver());
            servico.excluir(20);
            cadastrar(servico, 20);
        }
        try (RepositorioLivroSqlite repositorio = new RepositorioLivroSqlite(banco)) {
            LivroServico servico = new LivroServico(repositorio);
            verificar(servico.listar().stream().map(Livro::getId).toList().equals(List.of(10, 20)),
                    "Um ID reutilizado deve ser listado no fim");
            verificar(!servico.buscar(20).isEmprestado(), "O novo cadastro começa disponível");
        }
    }

    private void preservarHistorico(Path pasta) {
        Path arquivo = pasta.resolve("historico.db");
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            cadastrar(new LivroServico(livros), 20);
            CirculacaoServico circulacao = novaCirculacao(banco, livros, RETIRADA);
            circulacao.cadastrarLeitor(5, "Lia");
            circulacao.emprestar(20, 5);
        }
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            LivroServico catalogo = new LivroServico(livros);
            CirculacaoServico circulacao = novaCirculacao(banco, livros, DEVOLUCAO);
            Emprestimo ativo = circulacao.historicoPorLivro(20).get(0);
            verificar(ativo.leitor().equals(new Leitor(5, "Lia")) && ativo.retirada().equals(LocalDate.of(2026, 12, 10))
                            && ativo.devolucao() == null && catalogo.buscar(20).isEmprestado(),
                    "A reabertura deve recuperar o leitor, a data de retirada e o livro emprestado");
            esperar(IllegalStateException.class, () -> catalogo.excluir(20));
            esperar(FalhaArmazenamento.class, () -> livros.excluir(20));
            circulacao.devolver(20);
            catalogo.excluir(20);
        }
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            CirculacaoServico circulacao = novaCirculacao(banco, livros, DEVOLUCAO);
            Emprestimo devolvido = circulacao.historicoPorLeitor(5).get(0);
            verificar(devolvido.devolucao().equals(LocalDate.of(2026, 12, 12))
                            && devolvido.tituloLivro().equals("Java 20") && livros.buscarPorId(20).isEmpty(),
                    "A devolução e o histórico do livro excluído devem persistir");
            new LivroServico(livros).cadastrar(20, "Novo título", "Autor", "Tecnologia");
            circulacao.emprestar(20, 5);
            List<Emprestimo> historico = circulacao.historicoPorLivro(20);
            verificar(historico.size() == 2 && historico.get(0).tituloLivro().equals("Novo título")
                            && historico.get(1).equals(devolvido),
                    "O histórico por ID conserva os títulos registrados em cada empréstimo");
        }
    }

    private void criarBancoNivel3(Path banco) throws SQLException {
        try (var conexao = DriverManager.getConnection("jdbc:sqlite:" + banco.toUri().toASCIIString());
             var comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    CREATE TABLE livros (
                        ordem INTEGER PRIMARY KEY,
                        id INTEGER NOT NULL UNIQUE CHECK (id BETWEEN 1 AND 2147483647),
                        titulo TEXT NOT NULL,
                        autor TEXT NOT NULL,
                        categoria TEXT NOT NULL,
                        emprestado INTEGER NOT NULL CHECK (emprestado IN (0, 1))
                    )
                    """);
            comando.executeUpdate("""
                    INSERT INTO livros (id, titulo, autor, categoria, emprestado)
                    VALUES (20, 'Livro antigo', 'Autor', 'Categoria', 1),
                           (10, 'Livro disponível', 'Autor', 'Categoria', 0)
                    """);
        }
    }

    private void devolverEmprestimoLegado(Path arquivo) {
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            LivroServico catalogo = new LivroServico(livros);
            CirculacaoServico circulacao = novaCirculacao(banco, livros, DEVOLUCAO);
            verificar(catalogo.listar().stream().map(Livro::getId).toList().equals(List.of(20, 10))
                            && catalogo.buscar(20).isEmprestado(),
                    "O esquema novo deve conservar a ordem e a situação do acervo antigo");
            circulacao.cadastrarLeitor(5, "Lia");
            esperar(IllegalStateException.class, () -> circulacao.emprestar(20, 5));
            esperar(IllegalStateException.class, () -> catalogo.excluir(20));
            verificar(simular(catalogo, circulacao, "5\n20\n7\n").contains("Devolução realizada com sucesso!"),
                    "O menu deve devolver o livro do Nível 3 sem solicitar leitor");
            verificar(!catalogo.buscar(20).isEmprestado() && circulacao.historicoPorLivro(20).isEmpty(),
                    "A devolução antiga libera o livro sem inventar dados históricos");
            circulacao.emprestar(20, 5);
            verificar(circulacao.historicoPorLivro(20).size() == 1, "O empréstimo novo deve ser registrado");
        }
    }

    private void impedirAbertura(Path pasta) {
        try (RepositorioLivroSqlite repositorio = new RepositorioLivroSqlite(pasta.resolve("ausente/acervo.db"))) {
            throw new AssertionError("O banco foi aberto em um diretório inexistente");
        } catch (FalhaArmazenamento e) {
            verificar(e.getMessage().contains("Não foi possível abrir o banco de dados"),
                    "O erro de abertura deve explicar o problema");
        }
    }

    private void cadastrarEmParalelo(Path pasta) {
        Path banco = pasta.resolve("cadastro-concorrente.db");
        try (RepositorioLivroSqlite primeiro = new RepositorioLivroSqlite(banco);
             RepositorioLivroSqlite segundo = new RepositorioLivroSqlite(banco)) {
            boolean primeiroCadastrou = competir(() -> tentarCadastro(primeiro, "Livro A"),
                    () -> tentarCadastro(segundo, "Livro B"));
            verificarLivro(primeiro.buscarPorId(1).orElseThrow(),
                    new Livro(1, primeiroCadastrou ? "Livro A" : "Livro B", "Autor", "Categoria"));
        }
    }

    private boolean tentarCadastro(RepositorioLivro repositorio, String titulo) {
        try {
            new LivroServico(repositorio).cadastrar(1, titulo, "Autor", "Categoria");
            return true;
        } catch (IllegalArgumentException e) {
            verificar(e.getMessage().equals("Já existe um livro com esse ID."), "Erro de ID duplicado");
            return false;
        }
    }

    private void emprestarEmParalelo(Path pasta) {
        Path arquivo = pasta.resolve("emprestimo-concorrente.db");
        try (BancoBibliotecaSqlite primeiro = new BancoBibliotecaSqlite(arquivo);
             BancoBibliotecaSqlite segundo = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(primeiro);
            cadastrar(new LivroServico(livros), 1);
            CirculacaoServico circulacaoA = novaCirculacao(primeiro, livros, RETIRADA);
            CirculacaoServico circulacaoB = novaCirculacao(segundo, new RepositorioLivroSqlite(segundo), RETIRADA);
            circulacaoA.cadastrarLeitor(1, "Ana");
            circulacaoB.cadastrarLeitor(2, "João");
            boolean primeiraVenceu = competir(() -> tentarEmprestimo(circulacaoA, 1),
                    () -> tentarEmprestimo(circulacaoB, 2));
            List<Emprestimo> historico = circulacaoA.historicoPorLivro(1);
            verificar(historico.size() == 1 && historico.get(0).leitor().id() == (primeiraVenceu ? 1 : 2),
                    "Só o leitor do empréstimo aceito deve constar no histórico");
        }
    }

    private boolean tentarEmprestimo(CirculacaoServico circulacao, int leitorId) {
        try {
            circulacao.emprestar(1, leitorId);
            return true;
        } catch (IllegalStateException e) {
            verificar(e.getMessage().equals("O livro já está emprestado."), "Erro de empréstimo duplicado");
            return false;
        }
    }

    private static boolean competir(BooleanSupplier primeira, BooleanSupplier segunda) {
        CountDownLatch inicio = new CountDownLatch(1);
        var tentativaA = CompletableFuture.supplyAsync(() -> aguardarInicio(inicio, primeira));
        var tentativaB = CompletableFuture.supplyAsync(() -> aguardarInicio(inicio, segunda));
        inicio.countDown();
        try {
            CompletableFuture.allOf(tentativaA, tentativaB).get(10, TimeUnit.SECONDS);
            boolean primeiraVenceu = tentativaA.join();
            verificar(primeiraVenceu != tentativaB.join(), "Apenas uma conexão deve realizar a operação");
            return primeiraVenceu;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Teste concorrente interrompido", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new AssertionError("As duas operações concorrentes devem terminar", e);
        }
    }

    private static boolean aguardarInicio(CountDownLatch inicio, BooleanSupplier operacao) {
        try {
            inicio.await();
            return operacao.getAsBoolean();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Operação concorrente interrompida", e);
        }
    }

    private void configurarFalhaDeGravacao(Path banco) throws SQLException {
        try (var conexao = DriverManager.getConnection("jdbc:sqlite:" + banco.toUri().toASCIIString());
             var comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    CREATE TRIGGER rejeitar_cadastro BEFORE INSERT ON livros
                    WHEN NEW.id = 99
                    BEGIN
                        SELECT RAISE(ABORT, 'Falha simulada no banco');
                    END
                    """);
        }
    }

    private void recuperarFalhaDeGravacao(LivroServico servico, CirculacaoServico circulacao) {
        cadastrar(servico, 1);
        String falha = simular(servico, circulacao, "1\n99\nLivro rejeitado\nAutor\nCategoria\n2\n7\n");
        verificar(falha.contains("Não foi possível salvar o livro"),
                "O menu deve informar a falha de gravação");
        verificar(!falha.contains("Livro cadastrado com sucesso!"),
                "Uma gravação rejeitada não pode ser anunciada como sucesso");
        verificar(falha.contains("Java 1") && falha.contains("Sistema encerrado."),
                "Os dados anteriores e a navegação devem continuar disponíveis");

        String recuperacao = simular(servico, circulacao, "1\n2\nLivro recuperado\nAutor\nCategoria\n7\n");
        verificar(recuperacao.contains("Livro cadastrado com sucesso!")
                        && servico.listar().stream().map(Livro::getId).toList().equals(List.of(1, 2)),
                "O banco deve aceitar novas gravações após a falha");
    }

    private void recuperarFalhaCirculacao(Path arquivo) {
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(arquivo)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            LivroServico catalogo = new LivroServico(livros);
            CirculacaoServico circulacao = novaCirculacao(banco, livros, RETIRADA);
            cadastrar(catalogo, 1);
            circulacao.cadastrarLeitor(1, "Ana");
            executarSql(arquivo, """
                    CREATE TRIGGER rejeitar_emprestimo BEFORE INSERT ON emprestimos
                    BEGIN SELECT RAISE(ABORT, 'Falha de empréstimo'); END
                    """);
            esperar(FalhaArmazenamento.class, () -> circulacao.emprestar(1, 1));
            verificar(!catalogo.buscar(1).isEmprestado() && circulacao.historicoPorLivro(1).isEmpty(),
                    "O empréstimo rejeitado não altera a disponibilidade nem o histórico");
            executarSql(arquivo, "DROP TRIGGER rejeitar_emprestimo");
            circulacao.emprestar(1, 1);

            executarSql(arquivo, """
                    CREATE TRIGGER rejeitar_devolucao BEFORE UPDATE ON emprestimos
                    BEGIN SELECT RAISE(ABORT, 'Falha de devolução'); END
                    """);
            esperar(FalhaArmazenamento.class, () -> circulacao.devolver(1));
            verificar(catalogo.buscar(1).isEmprestado() && circulacao.historicoPorLivro(1).get(0).devolucao() == null,
                    "Uma devolução rejeitada mantém o empréstimo ativo");
            executarSql(arquivo, "DROP TRIGGER rejeitar_devolucao");
            circulacao.devolver(1);
            verificar(!catalogo.buscar(1).isEmprestado() && circulacao.historicoPorLivro(1).size() == 1,
                    "A devolução deve poder ser repetida após a falha");
        }
    }

    private void executarSql(Path arquivo, String sql) {
        try (var conexao = DriverManager.getConnection("jdbc:sqlite:" + arquivo.toUri().toASCIIString());
             var comando = conexao.createStatement()) {
            comando.executeUpdate(sql);
        } catch (SQLException e) {
            throw new AssertionError("Falha na preparação do teste.", e);
        }
    }

    private static void verificarLivro(Livro atual, Livro esperado) {
        verificar(atual.getId() == esperado.getId() && atual.getTitulo().equals(esperado.getTitulo())
                        && atual.getAutor().equals(esperado.getAutor())
                        && atual.getCategoria().equals(esperado.getCategoria())
                        && atual.isEmprestado() == esperado.isEmprestado(),
                "A leitura deve preservar os dados e o estado do livro");
    }

    private static LivroServico novoServico() {
        return new LivroServico(new RepositorioLivroMemoria());
    }

    private static Livro cadastrar(LivroServico servico, int id) {
        return servico.cadastrar(id, "Java " + id, "Autor", "Tecnologia");
    }

    private static CirculacaoServico novaCirculacao(BancoBibliotecaSqlite banco, RepositorioLivro livros, Clock relogio) {
        return new CirculacaoServico(livros, new RepositorioCirculacaoSqlite(banco), relogio);
    }

    private static String simular(LivroServico servico, CirculacaoServico circulacao, String comandos) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (Scanner entrada = new Scanner(comandos);
             PrintStream saida = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            new MenuConsole(servico, circulacao, entrada, saida).executar();
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void esperar(Class<? extends RuntimeException> tipo, Runnable acao) {
        try {
            acao.run();
        } catch (RuntimeException e) {
            if (tipo.isInstance(e)) {
                return;
            }
            throw new AssertionError("Exceção inesperada: " + e, e);
        }
        throw new AssertionError("Exceção esperada: " + tipo.getSimpleName());
    }
}
