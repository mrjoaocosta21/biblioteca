import { LIMITE_NOME } from '../../shared/utils/limites.ts'
import { ErroBiblioteca, idCanonico, validarIdNumerico, validarReferenciaLivro, validarTexto } from '../dominio/validacao.ts'
import { buscarLivro } from './livro-servico.ts'
import type { ConsultaLivro, RepositorioCirculacao, TransacaoEscrita } from './repositorios.ts'

export function criarCirculacaoServico(
  livros: ConsultaLivro,
  repositorio: RepositorioCirculacao,
  transacao: TransacaoEscrita,
  hoje: () => string,
) {
  function buscarLeitor(referencia: unknown, campo = 'id') {
    const id = validarIdNumerico(referencia, campo)
    const leitor = repositorio.buscarLeitor(id)
    if (!leitor) throw new ErroBiblioteca(404, 'Leitor não encontrado.', campo)
    return leitor
  }

  return {
    buscarLeitor,
    cadastrarLeitor(dados: Record<string, unknown>) {
      const id = validarIdNumerico(dados.id, 'id')
      const nome = validarTexto(dados.nome, 'nome', 'Nome', LIMITE_NOME)
      const leitor = { id, nome }
      if (!repositorio.cadastrarLeitor(leitor)) {
        throw new ErroBiblioteca(409, 'Já existe um leitor com esse ID.', 'id')
      }
      return leitor
    },
    emprestar(livroId: unknown, leitorId: unknown) {
      return transacao.executar(() => {
        const livro = buscarLivro(livros, livroId, 'livroId')
        if (livro.emprestado) throw new ErroBiblioteca(409, 'O livro já está emprestado.', 'livroId')
        const leitor = buscarLeitor(leitorId, 'leitorId')
        return repositorio.emprestar(livro, leitor, hoje())
      })
    },
    devolver(livroId: unknown) {
      transacao.executar(() => {
        const livro = buscarLivro(livros, livroId, 'livroId')
        if (!livro.emprestado) throw new ErroBiblioteca(409, 'O livro não está emprestado.', 'livroId')
        const ativo = repositorio.buscarAtivo(livro.id)
        if (!ativo) {
          repositorio.devolverLegado(livro.id)
          return
        }
        const data = hoje()
        if (data < ativo.retirada) {
          throw new ErroBiblioteca(409, 'A data atual é anterior à retirada. Verifique o relógio do sistema.')
        }
        repositorio.devolver(ativo.id, data)
      })
    },
    historicoPorLivro(referencia: unknown) {
      const id = validarReferenciaLivro(referencia)
      const historico = repositorio.historicoPorLivro(id)
      const canonico = idCanonico(id)
      if (historico.length > 0 || id === canonico || livros.buscar(id)) return historico
      return repositorio.historicoPorLivro(canonico)
    },
    historicoPorLeitor(referencia: unknown) {
      return repositorio.historicoPorLeitor(buscarLeitor(referencia).id)
    },
  }
}
