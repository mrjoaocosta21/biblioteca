import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { circulacao }) => {
  const { livroId, leitorId } = await lerDados(event)
  const emprestimo = circulacao.emprestar(livroId, leitorId)
  setResponseStatus(event, 201)
  return emprestimo
})
