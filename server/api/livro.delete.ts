import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { catalogo }) => {
  const dados = await lerDados(event)
  catalogo.excluir(getQuery(event).id, dados.titulo)
  setResponseStatus(event, 204)
  return null
})
