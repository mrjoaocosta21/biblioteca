package br.com.biblioteca;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.biblioteca.aplicacao.CirculacaoServico;
import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.persistencia.sqlite.BancoBibliotecaSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioCirculacaoSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioLivroSqlite;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.FlashMap;

@SpringBootTest(classes = BibliotecaWeb.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CatalogoWebTest {
    @TempDir
    static Path pasta;

    @Autowired
    MockMvc mvc;

    @Autowired
    LivroServico catalogo;

    @Autowired
    BancoBibliotecaSqlite banco;

    @Value("${biblioteca.banco}")
    String arquivoBanco;

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry configuracao) {
        Path arquivo = pasta.resolve("catalogo-" + UUID.randomUUID() + ".db");
        configuracao.add("biblioteca.banco", arquivo::toString);
    }

    @Test
    void informaQuandoAcervoEstaVazio() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhum livro cadastrado no acervo.")))
                .andExpect(content().string(containsString("href=\"/livros/novo\"")));
    }

    @Test
    void mostraSituacoesReaisEFiltraPorId() throws Exception {
        catalogo.cadastrar(20, "Java básico", "Autora A", "Programação");
        catalogo.cadastrar(10, "Banco de dados", "Autor B", "Tecnologia");
        RepositorioLivro livros = new RepositorioLivroSqlite(banco);
        CirculacaoServico circulacao = new CirculacaoServico(
                livros, new RepositorioCirculacaoSqlite(banco), Clock.systemUTC());
        circulacao.cadastrarLeitor(1, "Ana");
        circulacao.emprestar(10, 1);

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Java básico")))
                .andExpect(content().string(containsString("Disponível")))
                .andExpect(content().string(containsString("Banco de dados")))
                .andExpect(content().string(containsString("Emprestado")));
        mvc.perform(get("/livros").param("id", "10"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Banco de dados")))
                .andExpect(content().string(not(containsString("Java básico"))));
        mvc.perform(get("/livros").param("id", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhum livro encontrado")));
        mvc.perform(get("/livros").param("id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Informe um ID inteiro positivo")))
                .andExpect(content().string(containsString("aria-describedby=\"erro-busca\"")));
    }

    @Test
    void cadastraLivroEConfirmaNoCatalogo() throws Exception {
        mvc.perform(get("/livros/novo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));

        FlashMap aviso = mvc.perform(post("/livros").with(csrf()).param("id", "42")
                        .param("titulo", "Java <17>").param("autor", "Autora").param("categoria", "Tecnologia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn().getFlashMap();
        mvc.perform(get("/").flashAttrs(aviso))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Livro cadastrado com sucesso.")))
                .andExpect(content().string(containsString("Java &lt;17&gt;")));
    }

    @Test
    void preservaPreenchimentoAposDadosInvalidosOuIdDuplicado() throws Exception {
        mvc.perform(post("/livros").with(csrf()).param("id", "0")
                        .param("titulo", "V".repeat(201)).param("autor", "Joana").param("categoria", "História"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Título deve ter até 200 caracteres.")))
                .andExpect(content().string(containsString("value=\"Joana\"")))
                .andExpect(content().string(containsString("aria-describedby=\"erro-titulo\"")));

        catalogo.cadastrar(1, "Título original", "Autor", "Categoria");
        mvc.perform(post("/livros").with(csrf()).param("id", "1")
                        .param("titulo", "Tentativa duplicada").param("autor", "Autora").param("categoria", "História"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Já existe um livro com esse ID.")))
                .andExpect(content().string(containsString("value=\"Tentativa duplicada\"")));
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("Título original")))
                .andExpect(content().string(not(containsString("Tentativa duplicada"))));
    }

    @Test
    void aceitaSomenteDigitosNoIdEConservaCamposDeTexto() throws Exception {
        mvc.perform(get("/livros/novo"))
                .andExpect(content().string(containsString("pattern=\"[0-9]+\"")));

        for (String id : List.of("abc", "+21", "-21", "21.0", "2e1", "２１", " 21 ", " ", "0", "2147483648")) {
            mvc.perform(get("/livros").param("id", id)).andExpect(status().isBadRequest());
            mvc.perform(post("/livros").with(csrf()).param("id", id)
                            .param("titulo", "1984").param("autor", "Grupo 2").param("categoria", "Ficção"))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(catalogo.listar().isEmpty(), "IDs inválidos devem manter o catálogo vazio");

        mvc.perform(post("/livros").with(csrf()).param("id", "0021")
                        .param("titulo", "1984").param("autor", "Grupo 2 d'Ávila").param("categoria", "Ficção 2"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/livros").param("id", "0021"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1984")));
        mvc.perform(get("/livros/{id}/editar", "+21")).andExpect(status().isBadRequest());
        mvc.perform(post("/livros/{id}/excluir", "+21").with(csrf()).param("tituloConfirmado", "1984"))
                .andExpect(status().isBadRequest());
        assertEquals("Grupo 2 d'Ávila", catalogo.buscar(21).getAutor());
        assertEquals("Ficção 2", catalogo.buscar(21).getCategoria());
    }

    @Test
    void editaLivroComFormularioPreenchidoEIdFixo() throws Exception {
        catalogo.cadastrar(20, "Título original", "Autor original", "Categoria");
        mvc.perform(get("/livros/20/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar livro")))
                .andExpect(content().string(containsString("action=\"/livros/20/editar\"")))
                .andExpect(content().string(containsString("value=\"Título original\"")))
                .andExpect(content().string(containsString("readonly")));
        mvc.perform(post("/livros/20/editar").with(csrf()).param("id", "99")
                        .param("titulo", "Título corrigido").param("autor", "Nova autora").param("categoria", "Referência"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        assertEquals("Título corrigido", catalogo.buscar(20).getTitulo());
        assertEquals("Nova autora", catalogo.buscar(20).getAutor());
        assertEquals("Referência", catalogo.buscar(20).getCategoria());
        assertEquals(1, catalogo.listar().size());
    }

    @Test
    void edicaoInvalidaMantemDadosDigitadosETrataIdAusente() throws Exception {
        catalogo.cadastrar(20, "Título salvo", "Autor salvo", "Categoria");
        mvc.perform(post("/livros/20/editar").with(csrf())
                        .param("titulo", "").param("autor", "Autora digitada").param("categoria", "Referência"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Título não pode ficar vazio.")))
                .andExpect(content().string(containsString("value=\"Autora digitada\"")))
                .andExpect(content().string(containsString("aria-describedby=\"erro-titulo\"")));
        assertEquals("Autor salvo", catalogo.buscar(20).getAutor());
        mvc.perform(get("/livros/999/editar"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Livro não encontrado.")));
        mvc.perform(get("/livros/abc/excluir"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Informe um ID inteiro positivo")));
    }

    @Test
    void excluiSomenteAposConfirmacaoDoTituloAtual() throws Exception {
        catalogo.cadastrar(20, "Título original", "Autor", "Categoria");
        mvc.perform(get("/livros/20/excluir"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirmar exclusão")))
                .andExpect(content().string(containsString("value=\"Título original\"")));
        assertEquals(1, catalogo.listar().size());
        mvc.perform(post("/livros/20/excluir").with(csrf()))
                .andExpect(status().isConflict());

        catalogo.editar(20, "Título corrigido", "Autor", "Categoria");
        mvc.perform(post("/livros/20/excluir").with(csrf()).param("tituloConfirmado", "Título original"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("O título do livro mudou.")))
                .andExpect(content().string(containsString("value=\"Título corrigido\"")));
        mvc.perform(post("/livros/20/excluir").param("tituloConfirmado", "Título corrigido"))
                .andExpect(status().isForbidden());
        assertEquals(1, catalogo.listar().size());
        FlashMap aviso = mvc.perform(post("/livros/20/excluir").with(csrf())
                        .param("tituloConfirmado", "Título corrigido"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn().getFlashMap();
        assertEquals("Livro excluído com sucesso.", aviso.get("sucesso"));
        mvc.perform(get("/livros?id=20"))
                .andExpect(content().string(containsString("Nenhum livro encontrado")));
    }

    @Test
    void protegeExclusaoSeLivroForEmprestadoAposAbrirAConfirmacao() throws Exception {
        catalogo.cadastrar(20, "Livro disponível", "Autor", "Categoria");
        mvc.perform(get("/livros/20/excluir")).andExpect(status().isOk());
        RepositorioLivro livros = new RepositorioLivroSqlite(banco);
        CirculacaoServico circulacao = new CirculacaoServico(
                livros, new RepositorioCirculacaoSqlite(banco), Clock.systemUTC());
        circulacao.cadastrarLeitor(1, "Ana");
        circulacao.emprestar(20, 1);

        mvc.perform(post("/livros/20/excluir").with(csrf()).param("tituloConfirmado", "Livro disponível"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Devolva o livro antes de excluí-lo.")))
                .andExpect(content().string(not(containsString("Confirmar exclusão"))));
        mvc.perform(get("/livros/20/excluir")).andExpect(status().isConflict());
        assertTrue(catalogo.buscar(20).isEmprestado());
    }

    @Test
    void gravacaoExigeTokenEExibeFalhaDoBanco() throws Exception {
        mvc.perform(post("/livros").param("id", "2")
                        .param("titulo", "Livro").param("autor", "Autora").param("categoria", "História"))
                .andExpect(status().isForbidden());
        try (var conexao = DriverManager.getConnection("jdbc:sqlite:" + Path.of(arquivoBanco).toUri().toASCIIString());
             var comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    CREATE TRIGGER rejeitar_cadastro_web BEFORE INSERT ON livros
                    BEGIN SELECT RAISE(ABORT, 'Falha simulada'); END
                    """);
        }
        mvc.perform(post("/livros").with(csrf()).param("id", "2")
                        .param("titulo", "Livro").param("autor", "Autora").param("categoria", "História"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("Não foi possível salvar o livro. Tente novamente.")))
                .andExpect(content().string(containsString("value=\"Livro\"")));
        assertTrue(catalogo.listar().isEmpty(), "falhas de cadastro devem manter o acervo vazio");
    }
}
