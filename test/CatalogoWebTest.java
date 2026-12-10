import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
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
    void gravacaoExigeTokenEExibeFalhaDoBanco() throws Exception {
        mvc.perform(post("/livros").param("id", "2")
                        .param("titulo", "Livro").param("autor", "Autora").param("categoria", "História"))
                .andExpect(status().isForbidden());
        banco.acessar("Erro ao preparar o teste.", conexao -> {
            try (var comando = conexao.createStatement()) {
                return comando.executeUpdate("""
                        CREATE TRIGGER rejeitar_cadastro_web BEFORE INSERT ON livros
                        BEGIN SELECT RAISE(ABORT, 'Falha simulada'); END
                        """);
            }
        });
        mvc.perform(post("/livros").with(csrf()).param("id", "2")
                        .param("titulo", "Livro").param("autor", "Autora").param("categoria", "História"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("Não foi possível salvar o livro. Tente novamente.")))
                .andExpect(content().string(containsString("value=\"Livro\"")));
        assertTrue(catalogo.listar().isEmpty(), "falhas de cadastro devem manter o acervo vazio");
    }
}
