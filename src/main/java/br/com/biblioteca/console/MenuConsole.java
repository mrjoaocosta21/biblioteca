package br.com.biblioteca.console;

import br.com.biblioteca.aplicacao.CirculacaoServico;
import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.dominio.DadosCadastro;
import br.com.biblioteca.dominio.Emprestimo;
import br.com.biblioteca.dominio.Leitor;
import br.com.biblioteca.dominio.Livro;
import java.io.PrintStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/** Interface de terminal; não contém regras de armazenamento ou empréstimo. */
public final class MenuConsole {
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final LivroServico servico;
    private final CirculacaoServico circulacao;
    private final Scanner entrada;
    private final PrintStream saida;

    public MenuConsole(LivroServico servico, CirculacaoServico circulacao, Scanner entrada, PrintStream saida) {
        this.servico = Objects.requireNonNull(servico);
        this.circulacao = Objects.requireNonNull(circulacao);
        this.entrada = Objects.requireNonNull(entrada);
        this.saida = Objects.requireNonNull(saida);
    }

    /** Executa o menu até o usuário sair ou a entrada terminar. */
    public void executar() {
        try {
            while (true) {
                exibirMenu();
                int opcao = lerInteiro("Escolha uma opção: ");
                try {
                    switch (opcao) {
                        case 1 -> cadastrar();
                        case 2 -> listar();
                        case 3 -> pesquisar();
                        case 4 -> emprestar();
                        case 5 -> devolver();
                        case 6 -> excluir();
                        case 7 -> {
                            saida.println("Sistema encerrado.");
                            return;
                        }
                        case 8 -> cadastrarLeitor();
                        case 9 -> consultarLeitor();
                        case 10 -> historicoPorLivro();
                        case 11 -> historicoPorLeitor();
                        case 12 -> editar();
                        default -> saida.println("Opção inválida.");
                    }
                } catch (IllegalArgumentException | IllegalStateException | FalhaArmazenamento e) {
                    saida.println("Erro: " + e.getMessage());
                }
            }
        } catch (FimDaEntrada e) {
            // Encerrar normalmente permite reutilizar e testar o menu sem System.exit().
            saida.println("\nEntrada encerrada.");
        }
    }

    private void exibirMenu() {
        saida.println("\n===== SISTEMA DE BIBLIOTECA =====");
        saida.println("1. Cadastrar livro");
        saida.println("2. Listar livros");
        saida.println("3. Pesquisar livro");
        saida.println("4. Emprestar livro");
        saida.println("5. Devolver livro");
        saida.println("6. Excluir livro");
        saida.println("7. Sair");
        saida.println("8. Cadastrar leitor");
        saida.println("9. Consultar leitor");
        saida.println("10. Histórico por livro");
        saida.println("11. Histórico por leitor");
        saida.println("12. Editar livro");
    }

    private void cadastrar() {
        int id = lerIdLivro("ID do livro: ");
        String titulo = lerTexto("Título: ");
        String autor = lerTexto("Autor: ");
        String categoria = lerTexto("Categoria: ");
        servico.cadastrar(id, titulo, autor, categoria);
        saida.println("Livro cadastrado com sucesso!");
    }

    private void listar() {
        List<Livro> livros = servico.listar();
        if (livros.isEmpty()) {
            saida.println("Nenhum livro cadastrado.");
            return;
        }
        exibirCabecalho();
        livros.forEach(this::exibirLivro);
    }

    private void pesquisar() {
        Livro livro = servico.buscar(lerIdLivro("ID do livro para pesquisar: "));
        exibirCabecalho();
        exibirLivro(livro);
    }

    private void editar() {
        Livro livro = servico.buscar(lerIdLivro("ID do livro para editar: "));
        saida.println("Pressione Enter para manter o valor atual.");
        String titulo = lerEdicao("Título", livro.getTitulo());
        String autor = lerEdicao("Autor", livro.getAutor());
        String categoria = lerEdicao("Categoria", livro.getCategoria());
        servico.editar(livro.getId(), titulo, autor, categoria);
        saida.println("Livro atualizado com sucesso!");
    }

    private void emprestar() {
        int livroId = lerIdLivro("ID do livro para emprestar: ");
        int leitorId = lerInteiro("ID do leitor: ");
        circulacao.emprestar(livroId, leitorId);
        saida.println("Empréstimo realizado com sucesso!");
    }

    private void devolver() {
        circulacao.devolver(lerIdLivro("ID do livro para devolver: "));
        saida.println("Devolução realizada com sucesso!");
    }

    private void cadastrarLeitor() {
        int id = lerInteiro("ID do leitor: ");
        String nome = lerTexto("Nome do leitor: ");
        circulacao.cadastrarLeitor(id, nome);
        saida.println("Leitor cadastrado com sucesso!");
    }

    private void consultarLeitor() {
        Leitor leitor = circulacao.buscarLeitor(lerInteiro("ID do leitor: "));
        saida.printf("Leitor %d | %s%n", leitor.id(), leitor.nome());
    }

    private void historicoPorLivro() {
        int id = lerIdLivro("ID do livro: ");
        exibirHistorico(circulacao.historicoPorLivro(id));
    }

    private void historicoPorLeitor() {
        int id = lerInteiro("ID do leitor: ");
        exibirHistorico(circulacao.historicoPorLeitor(id));
    }

    private void exibirHistorico(List<Emprestimo> emprestimos) {
        if (emprestimos.isEmpty()) {
            saida.println("Nenhum empréstimo registrado.");
            return;
        }
        for (Emprestimo emprestimo : emprestimos) {
            String situacao = emprestimo.devolucao() == null
                    ? "Em aberto"
                    : "Devolvido em " + FORMATO_DATA.format(emprestimo.devolucao());
            saida.printf("Livro %d — %s | Leitor %d — %s | Retirada em %s | %s%n",
                    emprestimo.livroId(), emprestimo.tituloLivro(), emprestimo.leitor().id(),
                    emprestimo.leitor().nome(), FORMATO_DATA.format(emprestimo.retirada()), situacao);
        }
    }

    private void excluir() {
        int id = lerIdLivro("ID do livro para excluir: ");
        Livro livro = servico.buscar(id);
        String resposta = lerLinha("Excluir \"" + livro.getTitulo() + "\"? (s/n): ");
        if (!resposta.equalsIgnoreCase("s")) {
            saida.println("Exclusão cancelada.");
            return;
        }
        servico.excluir(id, livro.getTitulo());
        saida.println("Livro excluído com sucesso!");
    }

    private void exibirCabecalho() {
        saida.printf("%-5s | %-25s | %-20s | %-18s | %s%n",
                "ID", "Título", "Autor", "Categoria", "Status");
        saida.println("-".repeat(90));
    }

    private void exibirLivro(Livro livro) {
        saida.printf("%-5d | %-25s | %-20s | %-18s | %s%n",
                livro.getId(), livro.getTitulo(), livro.getAutor(), livro.getCategoria(),
                livro.isEmprestado() ? "Emprestado" : "Disponível");
    }

    private String lerEntrada(String mensagem) {
        saida.print(mensagem);
        saida.flush();
        if (!entrada.hasNextLine()) {
            throw new FimDaEntrada();
        }
        return entrada.nextLine();
    }

    private String lerLinha(String mensagem) {
        return lerEntrada(mensagem).strip();
    }

    private String lerEdicao(String campo, String valorAtual) {
        String valor = lerLinha(campo + " [" + valorAtual + "]: ");
        return valor.isEmpty() ? valorAtual : valor;
    }

    private int lerInteiro(String mensagem) {
        while (true) {
            try {
                return Integer.parseInt(lerLinha(mensagem));
            } catch (NumberFormatException e) {
                saida.println("Digite um número inteiro válido.");
            }
        }
    }

    private int lerIdLivro(String mensagem) {
        while (true) {
            try {
                return DadosCadastro.converterId(lerEntrada(mensagem));
            } catch (IllegalArgumentException e) {
                saida.println(e.getMessage());
            }
        }
    }

    private String lerTexto(String mensagem) {
        while (true) {
            String valor = lerLinha(mensagem);
            if (!valor.isBlank()) {
                return valor;
            }
            saida.println("O campo não pode ficar vazio.");
        }
    }

    /** Sinaliza apenas o fim da entrada, sem confundir com falhas de negócio. */
    private static final class FimDaEntrada extends NoSuchElementException {
        private static final long serialVersionUID = 1L;
    }
}
