import type { DadosLivro, Emprestimo, Leitor, Livro } from '../../shared/types/biblioteca.ts'

export interface TransacaoEscrita {
  executar<T>(operacao: () => T): T
}

export interface ConsultaLivro {
  buscar(id: string): Livro | undefined
}

export interface RepositorioLivro extends ConsultaLivro {
  listar(): Livro[]
  cadastrar(livro: Livro): void
  editar(id: string, dados: DadosLivro): void
  excluir(id: string): void
}

export interface RepositorioCirculacao {
  cadastrarLeitor(leitor: Leitor): boolean
  buscarLeitor(id: number): Leitor | undefined
  emprestar(livro: Livro, leitor: Leitor, data: string): Emprestimo
  buscarAtivo(livroId: string): Emprestimo | undefined
  devolver(id: string, data: string): void
  devolverLegado(livroId: string): void
  historicoPorLivro(livroId: string): Emprestimo[]
  historicoPorLeitor(leitorId: number): Emprestimo[]
}
