import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { catalogo }) =>
  catalogo.editar(getQuery(event).id, await lerDados(event)))
