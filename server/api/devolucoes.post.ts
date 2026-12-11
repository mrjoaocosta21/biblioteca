import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { circulacao }) => {
  const { livroId } = await lerDados(event)
  circulacao.devolver(livroId)
  setResponseStatus(event, 204)
  return null
})
