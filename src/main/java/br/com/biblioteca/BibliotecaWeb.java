package br.com.biblioteca;

import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.persistencia.sqlite.BancoBibliotecaSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioLivroSqlite;
import br.com.biblioteca.web.CatalogoWebController;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Monta o catálogo web com o mesmo serviço e banco usados pelo terminal. */
@SpringBootConfiguration(proxyBeanMethods = false)
@EnableAutoConfiguration(exclude = UserDetailsServiceAutoConfiguration.class)
@Import(CatalogoWebController.class)
public class BibliotecaWeb {
    public static void main(String[] args) {
        SpringApplication.run(BibliotecaWeb.class, args);
    }

    @Bean
    BancoBibliotecaSqlite bancoBiblioteca(@Value("${biblioteca.banco:biblioteca.db}") String arquivo) {
        return new BancoBibliotecaSqlite(Path.of(arquivo));
    }

    @Bean
    LivroServico catalogo(BancoBibliotecaSqlite banco) {
        return new LivroServico(new RepositorioLivroSqlite(banco));
    }

    @Bean
    SecurityFilterChain segurancaLocal(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(requisicoes -> requisicoes.anyRequest().permitAll()).build();
    }
}
