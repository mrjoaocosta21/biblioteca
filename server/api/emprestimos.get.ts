import { ErroBiblioteca } from '../dominio/validacao.ts'
import { definirApi } from '../utils/api-biblioteca.ts'

export default definirApi((event, { circulacao }) => {
  const { livroId, leitorId } = getQuery(event)
  if (livroId !== undefined && leitorId === undefined) return circulacao.historicoPorLivro(livroId)
  if (leitorId !== undefined && livroId === undefined) return circulacao.historicoPorLeitor(leitorId)
  throw new ErroBiblioteca(400, 'Informe o ID de um livro ou de um leitor para consultar o histórico.')
})
