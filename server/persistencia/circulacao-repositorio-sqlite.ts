import type { DatabaseSync } from 'node:sqlite'
import type { Emprestimo, Leitor } from '../../shared/types/biblioteca.ts'
import type { RepositorioCirculacao } from '../aplicacao/repositorios.ts'

type LinhaEmprestimo = Omit<Emprestimo, 'leitor'> & { leitorId: number, leitorNome: string }

const CONSULTA = `
  SELECT CAST(e.id AS TEXT) AS id, e.livro_id AS livroId, e.titulo_livro AS tituloLivro,
         e.retirado_em AS retirada, e.devolvido_em AS devolucao,
         l.id AS leitorId, l.nome AS leitorNome
  FROM emprestimos e JOIN leitores l ON l.id = e.leitor_id
`

function emprestimoDaLinha({ leitorId, leitorNome, ...emprestimo }: LinhaEmprestimo): Emprestimo {
  return { ...emprestimo, leitor: { id: leitorId, nome: leitorNome } }
}

export function criarRepositorioCirculacao(banco: DatabaseSync): RepositorioCirculacao {
  const inserirLeitor = banco.prepare('INSERT INTO leitores (id, nome) VALUES (?, ?) ON CONFLICT(id) DO NOTHING')
  const consultarLeitor = banco.prepare('SELECT id, nome FROM leitores WHERE id = ?')
  const registrar = banco.prepare(`
    INSERT INTO emprestimos (livro_id, livro_em_catalogo, titulo_livro, leitor_id, retirado_em)
    VALUES (?, ?, ?, ?, ?) RETURNING CAST(id AS TEXT) AS id
  `)
  const ativo = banco.prepare(`${CONSULTA} WHERE e.livro_em_catalogo = ? AND e.devolvido_em IS NULL`)
  const devolucao = banco.prepare('UPDATE emprestimos SET devolvido_em = ? WHERE id = ?')
  const legado = banco.prepare('UPDATE livros SET emprestado = 0 WHERE id = ?')
  const porLivro = banco.prepare(`${CONSULTA} WHERE e.livro_id = ? ORDER BY e.id DESC`)
  const porLeitor = banco.prepare(`${CONSULTA} WHERE e.leitor_id = ? ORDER BY e.id DESC`)

  return {
    cadastrarLeitor(leitor) {
      return inserirLeitor.run(leitor.id, leitor.nome).changes === 1
    },
    buscarLeitor(id) {
      return consultarLeitor.get(id) as Leitor | undefined
    },
    emprestar(livro, leitor, data) {
      const { id } = registrar.get(livro.id, livro.id, livro.titulo, leitor.id, data) as { id: string }
      return { id, livroId: livro.id, tituloLivro: livro.titulo, leitor, retirada: data, devolucao: null }
    },
    buscarAtivo(livroId) {
      const linha = ativo.get(livroId) as LinhaEmprestimo | undefined
      return linha && emprestimoDaLinha(linha)
    },
    devolver(id, data) {
      devolucao.run(data, id)
    },
    devolverLegado(livroId) {
      legado.run(livroId)
    },
    historicoPorLivro(livroId) {
      return (porLivro.all(livroId) as LinhaEmprestimo[]).map(emprestimoDaLinha)
    },
    historicoPorLeitor(leitorId) {
      return (porLeitor.all(leitorId) as LinhaEmprestimo[]).map(emprestimoDaLinha)
    },
  }
}
