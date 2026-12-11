import { ErroBiblioteca, idCanonico, validarDadosLivro, validarIdNumerico, validarReferenciaLivro } from '../dominio/validacao.ts'
import type { ConsultaLivro, RepositorioLivro, TransacaoEscrita } from './repositorios.ts'

export function buscarLivro(repositorio: ConsultaLivro, referencia: unknown, campo = 'id') {
  const id = validarReferenciaLivro(referencia, campo)
  const canonico = idCanonico(id)
  const livro = repositorio.buscar(id) ?? (id === canonico ? undefined : repositorio.buscar(canonico))
  if (!livro) throw new ErroBiblioteca(404, 'Livro não encontrado.', campo)
  return livro
}

export function criarLivroServico(repositorio: RepositorioLivro, transacao: TransacaoEscrita) {
  return {
    listar: () => repositorio.listar(),
    buscar: (id: unknown) => buscarLivro(repositorio, id),
    cadastrar(dados: Record<string, unknown>) {
      const id = String(validarIdNumerico(dados.id, 'id'))
      const livro = { ...validarDadosLivro(dados), id, emprestado: false }
      return transacao.executar(() => {
        if (repositorio.buscar(id)) {
          throw new ErroBiblioteca(409, 'Já existe um livro com esse ID.', 'id')
        }
        repositorio.cadastrar(livro)
        return livro
      })
    },
    editar(id: unknown, dados: Record<string, unknown>) {
      const atualizacao = validarDadosLivro(dados)
      return transacao.executar(() => {
        const livro = buscarLivro(repositorio, id)
        repositorio.editar(livro.id, atualizacao)
        return { ...livro, ...atualizacao }
      })
    },
    excluir(id: unknown, tituloConfirmado: unknown) {
      transacao.executar(() => {
        const livro = buscarLivro(repositorio, id)
        if (livro.emprestado) throw new ErroBiblioteca(409, 'Devolva o livro antes de excluí-lo.')
        if (livro.titulo !== tituloConfirmado) {
          throw new ErroBiblioteca(409, 'Confira o título atual do livro e confirme a exclusão novamente.')
        }
        repositorio.excluir(livro.id)
      })
    },
  }
}
