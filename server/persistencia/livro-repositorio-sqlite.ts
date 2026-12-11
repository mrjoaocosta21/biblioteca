import type { DatabaseSync } from 'node:sqlite'
import type { Livro } from '../../shared/types/biblioteca.ts'
import type { RepositorioLivro } from '../aplicacao/repositorios.ts'

type LinhaLivro = Omit<Livro, 'emprestado'> & { emprestado: number }

const CONSULTA = `
  SELECT l.id, l.titulo, l.autor, l.categoria,
         l.emprestado OR EXISTS (
           SELECT 1 FROM emprestimos e
           WHERE e.livro_em_catalogo = l.id AND e.devolvido_em IS NULL
         ) AS emprestado
  FROM livros l
`

function livroDaLinha(linha: LinhaLivro): Livro {
  return { ...linha, emprestado: Boolean(linha.emprestado) }
}

export function criarRepositorioLivro(banco: DatabaseSync): RepositorioLivro {
  const listar = banco.prepare(`${CONSULTA} ORDER BY l.ordem`)
  const buscar = banco.prepare(`${CONSULTA} WHERE l.id = ?`)
  const inserir = banco.prepare('INSERT INTO livros (id, titulo, autor, categoria, emprestado) VALUES (?, ?, ?, ?, 0)')
  const atualizar = banco.prepare('UPDATE livros SET titulo = ?, autor = ?, categoria = ? WHERE id = ?')
  const remover = banco.prepare('DELETE FROM livros WHERE id = ?')

  return {
    listar() {
      return (listar.all() as LinhaLivro[]).map(livroDaLinha)
    },
    buscar(id) {
      const linha = buscar.get(id) as LinhaLivro | undefined
      return linha && livroDaLinha(linha)
    },
    cadastrar(livro) {
      inserir.run(livro.id, livro.titulo, livro.autor, livro.categoria)
    },
    editar(id, dados) {
      atualizar.run(dados.titulo, dados.autor, dados.categoria, id)
    },
    excluir(id) {
      remover.run(id)
    },
  }
}
