import { criarCirculacaoServico } from './aplicacao/circulacao-servico.ts'
import { criarLivroServico } from './aplicacao/livro-servico.ts'
import { abrirBanco } from './persistencia/banco-sqlite.ts'
import { criarRepositorioCirculacao } from './persistencia/circulacao-repositorio-sqlite.ts'
import { criarRepositorioLivro } from './persistencia/livro-repositorio-sqlite.ts'

function dataLocal() {
  const data = new Date()
  const mes = String(data.getMonth() + 1).padStart(2, '0')
  const dia = String(data.getDate()).padStart(2, '0')
  return `${data.getFullYear()}-${mes}-${dia}`
}

export function criarBiblioteca(arquivo: string, hoje = dataLocal) {
  const { conexao, transacao } = abrirBanco(arquivo)
  try {
    const livros = criarRepositorioLivro(conexao)
    return {
      catalogo: criarLivroServico(livros, transacao),
      circulacao: criarCirculacaoServico(livros, criarRepositorioCirculacao(conexao), transacao, hoje),
      aberta: () => conexao.isOpen,
      fechar: () => { if (conexao.isOpen) conexao.close() },
    }
  } catch (erro) {
    conexao.close()
    throw erro
  }
}
