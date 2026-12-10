package br.com.biblioteca.aplicacao;

import br.com.biblioteca.aplicacao.repositorio.RepositorioCirculacao;
import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.dominio.DadosCadastro;
import br.com.biblioteca.dominio.Emprestimo;
import br.com.biblioteca.dominio.Leitor;
import br.com.biblioteca.dominio.Livro;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Coordena o cadastro de leitores, a circulação e o histórico de empréstimos. */
public final class CirculacaoServico {
    private final RepositorioLivro livros;
    private final RepositorioCirculacao circulacao;
    private final Clock relogio;

    public CirculacaoServico(RepositorioLivro livros, RepositorioCirculacao circulacao, Clock relogio) {
        this.livros = Objects.requireNonNull(livros);
        this.circulacao = Objects.requireNonNull(circulacao);
        this.relogio = Objects.requireNonNull(relogio);
    }

    public void cadastrarLeitor(int id, String nome) {
        if (!circulacao.cadastrarLeitor(new Leitor(id, nome))) {
            throw new IllegalArgumentException("Já existe um leitor com esse ID.");
        }
    }

    public Leitor buscarLeitor(int id) {
        DadosCadastro.validarId(id);
        return circulacao.buscarLeitor(id)
                .orElseThrow(() -> new IllegalArgumentException("Leitor não encontrado."));
    }

    public void emprestar(int livroId, int leitorId) {
        livros.executarEscrita(() -> {
            Livro livro = buscarLivro(livroId);
            livro.validarEmprestimo();
            Leitor leitor = buscarLeitor(leitorId);
            circulacao.registrarEmprestimo(livro, leitor, LocalDate.now(relogio));
            return null;
        });
    }

    public void devolver(int livroId) {
        livros.executarEscrita(() -> {
            Livro livro = buscarLivro(livroId);
            Optional<Emprestimo> ativo = circulacao.buscarEmprestimoAtivo(livroId);
            if (ativo.isEmpty()) {
                // O Nível 3 guardava só a situação do livro.
                livros.salvar(livro.devolver());
            } else {
                Emprestimo emprestimo = ativo.orElseThrow();
                LocalDate hoje = LocalDate.now(relogio);
                if (hoje.isBefore(emprestimo.retirada())) {
                    throw new IllegalStateException("A data atual é anterior ao empréstimo. Verifique o relógio do sistema.");
                }
                circulacao.registrarDevolucao(emprestimo.id(), hoje);
            }
            return null;
        });
    }

    public List<Emprestimo> historicoPorLivro(int id) {
        DadosCadastro.validarId(id);
        return circulacao.historicoPorLivro(id);
    }

    public List<Emprestimo> historicoPorLeitor(int id) {
        return circulacao.historicoPorLeitor(buscarLeitor(id).id());
    }

    private Livro buscarLivro(int id) {
        DadosCadastro.validarId(id);
        return livros.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Livro não encontrado."));
    }
}
