import { definirApi } from '../utils/api-biblioteca.ts'

export default definirApi((event, { circulacao }) => circulacao.buscarLeitor(getQuery(event).id))
