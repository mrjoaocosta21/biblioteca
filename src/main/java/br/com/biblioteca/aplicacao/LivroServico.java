package br.com.biblioteca.aplicacao;

import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.dominio.DadosCadastro;
import br.com.biblioteca.dominio.Livro;
import java.util.List;
import java.util.Objects;

/** Coordena o cadastro, a consulta, a edição e a exclusão no catálogo. */
public final class LivroServico {
    private final RepositorioLivro repositorio;

    public LivroServico(RepositorioLivro repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "Repositório obrigatório.");
    }

    public Livro cadastrar(String id, String titulo, String autor, String categoria) {
        Livro livro = new Livro(id, titulo, autor, categoria);
        return repositorio.executarEscrita(() -> {
            if (repositorio.buscarPorId(livro.getId()).isPresent()) {
                throw new IllegalArgumentException("Já existe um livro com esse ID.");
            }
            repositorio.salvar(livro);
            return livro;
        });
    }

    public List<Livro> listar() {
        return repositorio.listarTodos();
    }

    public Livro buscar(String id) {
        return repositorio.buscarPorId(DadosCadastro.validarIdLivro(id))
                .orElseThrow(LivroNaoEncontrado::new);
    }

    public Livro editar(String id, String titulo, String autor, String categoria) {
        return repositorio.executarEscrita(() -> {
            Livro editado = buscar(id).editar(titulo, autor, categoria);
            if (!repositorio.atualizarDados(editado)) {
                throw new LivroNaoEncontrado();
            }
            return editado;
        });
    }

    public void excluir(String id) {
        excluir(id, null);
    }

    public void excluir(String id, String tituloConfirmado) {
        repositorio.executarEscrita(() -> {
            Livro livro = buscar(id);
            if (livro.isEmprestado()) {
                throw new IllegalStateException("Devolva o livro antes de excluí-lo.");
            }
            if (tituloConfirmado != null && !livro.getTitulo().equals(tituloConfirmado)) {
                throw new IllegalStateException("O título do livro mudou. Confira o título atual e confirme a exclusão.");
            }
            repositorio.excluir(livro.getId());
            return null;
        });
    }
}
